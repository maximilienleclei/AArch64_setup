#!/bin/bash
# shellcheck disable=SC2016 # The single-quoted commands are expanded on the phone
# Usage: gpu-watch-setup.sh <adb serial>
# Sets up the GPU watcher on the S9 or the S10 (retroarch.md, *GPU watcher*) from a PC, nothing on the
# phone's screen: Termux and Termux:Boot (their GitHub builds: debuggable, so `run-as com.termux`
# reaches Termux's files), Termux's bootstrap, adb in Termux, Termux's adb key authorised on the
# phone's adbd, gpu-watch.sh in /data/local/tmp, gpu-boot.sh in Termux's ~/.termux/boot, and the
# first run (which also takes Termux:Boot out of the *stopped* state of a never-opened app, so it
# gets the boot broadcast). Needs the phone's adb as root (*Rooted debugging*) and this machine on
# the internet. Run again after changing gpu-watch.sh or gpu-boot.sh: done steps are skipped.
set -euo pipefail
serial=$1
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
TERMUX=https://github.com/termux/termux-app/releases/download/v0.118.3/termux-app_v0.118.3%2Bgithub-debug_arm64-v8a.apk
TERMUX_BOOT=https://github.com/termux/termux-boot/releases/download/v0.8.1/termux-boot-app_v0.8.1%2Bgithub.debug.apk
REPO=https://packages-cf.termux.dev/apt/termux-main
FILES=/data/data/com.termux/files
adb=(timeout 300 adb -s "$serial")
sh_() { "${adb[@]}" shell "$@" </dev/null; }
as_termux() { "${adb[@]}" shell "run-as com.termux sh -c '$1'" </dev/null; }
to_termux() { "${adb[@]}" exec-in run-as com.termux sh -c "cat > '$2'" <"$1"; }
in_termux() {  # A command in Termux's environment (a login shell: the bootstrap's second stage runs in the first), as Termux
	"${adb[@]}" shell "run-as com.termux sh $FILES/tx.sh '$1'" </dev/null
}

adb connect "$serial" >/dev/null || true
"${adb[@]}" root >/dev/null; sleep 3; adb connect "$serial" >/dev/null || true
[ "$(sh_ id -u | tr -d '\r')" = 0 ] || { echo "adb isn't root on $serial (Rooted debugging?)"; exit 1; }

echo "Termux and Termux:Boot"
for app in termux:"$TERMUX" termux.boot:"$TERMUX_BOOT"; do
	package=com.${app%%:*} url=${app#*:}
	if ! sh_ pm path "$package" | grep apk >/dev/null; then
		curl -sfL -o "$work/app.apk" "$url"
		"${adb[@]}" install "$work/app.apk" >/dev/null
	fi
done

echo "Out of the background limits (otherwise Android cuts their network, loopback included)"
for package in com.termux com.termux.boot; do
	sh_ "dumpsys deviceidle whitelist +$package >/dev/null; am set-standby-bucket $package active"
done

echo "Termux's bootstrap (as Termux does on its first launch)"
if ! as_termux "test -x $FILES/usr/bin/bash"; then
	release=$(curl -sf "https://api.github.com/repos/termux/termux-packages/releases?per_page=20" |
		python3 -c "import json,sys; print(next(a['browser_download_url'] for r in json.load(sys.stdin) for a in r['assets'] if a['name']=='bootstrap-aarch64.zip'))")
	curl -sfL -o "$work/bootstrap.zip" "$release"
	as_termux "mkdir -p $FILES/home"
	to_termux "$work/bootstrap.zip" "$FILES/bootstrap.zip"
	# Android's unzip wants absolute paths; each SYMLINKS.txt line, target←link, becomes a symlink
	as_termux "set -e; cd $FILES; rm -rf usr-staging; mkdir usr-staging; unzip -q -o $FILES/bootstrap.zip -d $FILES/usr-staging; cd usr-staging; while IFS= read -r l; do t=\${l%%←*}; k=\${l#*←}; mkdir -p \$(dirname \$k); ln -sf \$t \$k; done < SYMLINKS.txt; rm SYMLINKS.txt; chmod -R 700 bin libexec lib/apt/apt-helper lib/apt/methods; cd ..; mv usr-staging usr; rm bootstrap.zip; chmod 700 . home"
fi

printf '%s\n' 'P=/data/data/com.termux/files/usr' \
	'export PREFIX=$P HOME=/data/data/com.termux/files/home TMPDIR=$P/tmp PATH=$P/bin TERM=dumb' \
	'for l in $P/lib/libtermux-exec-ld-preload.so $P/lib/libtermux-exec.so; do [ -f $l ] && export LD_PRELOAD=$l && break; done' \
	'mkdir -p $TMPDIR; exec $P/bin/bash -lc "$*"' >"$work/tx.sh"
to_termux "$work/tx.sh" "$FILES/tx.sh"
in_termux "true" >/dev/null 2>&1 || true

echo "adb in Termux"
if ! as_termux "test -x $FILES/usr/bin/adb"; then
	# Termux's apt can't resolve names when run through run-as: the packages come from here
	curl -sf -o "$work/Packages" "$REPO/dists/stable/main/binary-aarch64/Packages"
	as_termux "mkdir -p $FILES/usr/tmp/debs"
	for p in abseil-cpp brotli fmt libprotobuf android-tools; do
		f=$(awk -v p="$p" '$1=="Package:"{x=($2==p)} x&&$1=="Filename:"{print $2; exit}' "$work/Packages")
		want=$(awk -v f="$f" '$1=="Filename:"{x=($2==f)} x&&$1=="SHA256:"{print $2; exit}' "$work/Packages")
		curl -sf -o "$work/p.deb" "$REPO/$f"
		[ "$(sha256sum "$work/p.deb" | cut -d' ' -f1)" = "$want" ] || { echo "$f: wrong checksum"; exit 1; }
		to_termux "$work/p.deb" "$FILES/usr/tmp/debs/$p.deb"
	done
	# android-tools' postinst runs `adb kill-server`, which hangs here: ended after 20 s
	in_termux "(sleep 20; pkill -f \"adb kill-server\") & dpkg -i \$TMPDIR/debs/*.deb >/dev/null 2>&1; rm -rf \$TMPDIR/debs" || true
	as_termux "test -x $FILES/usr/bin/adb"
fi

echo "Termux's adb key, authorised on the phone's adbd (taken at adbd's next restart)"
in_termux "mkdir -p ~/.android; [ -f ~/.android/adbkey ] || adb keygen ~/.android/adbkey >/dev/null 2>&1; chmod 700 ~/.android; chmod 600 ~/.android/adbkey"
key=$(as_termux "cat $FILES/home/.android/adbkey.pub" | tr -d '\r')
if ! sh_ cat /data/misc/adb/adb_keys | grep -F "${key%% *}" >/dev/null; then
	printf '%s\n' "$key" >"$work/key.pub"
	"${adb[@]}" push "$work/key.pub" /data/local/tmp/termux_key.pub >/dev/null
	sh_ 'f=/data/misc/adb/adb_keys; [ -z "$(tail -c1 $f)" ] || echo >> $f; cat /data/local/tmp/termux_key.pub >> $f; rm /data/local/tmp/termux_key.pub'
	"${adb[@]}" unroot >/dev/null; sleep 4; adb connect "$serial" >/dev/null || true  # adbd takes the key when it restarts
	"${adb[@]}" root >/dev/null; sleep 4; adb connect "$serial" >/dev/null || true
fi

# Some systems (the S9's /e/OS) write adb_keys over from their own list: then the key goes in
# through Android's prompt, which this taps, after checking its fingerprint is this key's
state() { in_termux "timeout 8 adb connect 127.0.0.1:5555 >/dev/null 2>&1; adb -s 127.0.0.1:5555 get-state 2>&1; adb kill-server" | tr -d '\r' | tail -1; }
if [ "$(state)" != device ]; then
	fp=$(printf '%s' "${key%% *}" | base64 -d | md5sum | cut -c1-32 | tr a-f A-F | sed 's/../&:/g; s/:$//')
	sh_ 'svc power stayon true; input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard'
	in_termux "timeout 8 adb connect 127.0.0.1:5555" >/dev/null 2>&1 || true
	sleep 3
	ui=$(sh_ 'uiautomator dump /data/local/tmp/ui.xml >/dev/null; cat /data/local/tmp/ui.xml; rm /data/local/tmp/ui.xml')
	grep -qF "$fp" <<<"$ui" || { echo "No prompt with this key's fingerprint ($fp) on screen"; exit 1; }
	centre() { grep -oE "resource-id=\"android:id/$1\"[^>]*bounds=\"\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]" <<<"$ui" | grep -oE '[0-9]+' | tail -4 | tr '\n' ' ' | awk '{ print int(($1 + $3) / 2), int(($2 + $4) / 2) }'; }
	sh_ "input tap $(centre alwaysUse); sleep 1; input tap $(centre button1); svc power stayon false"
	sleep 2
	[ "$(state)" = device ] || { echo "Termux's adb still isn't authorised"; exit 1; }
fi

echo "The watcher and the boot script"
"${adb[@]}" push "$here/gpu-watch.sh" /data/local/tmp/gpu-watch.sh >/dev/null
as_termux "mkdir -p $FILES/home/.termux/boot; chmod 700 $FILES/home/.termux $FILES/home/.termux/boot"
to_termux "$here/gpu-boot.sh" "$FILES/home/.termux/boot/gpu-boot.sh"
as_termux "chmod 700 $FILES/home/.termux/boot/gpu-boot.sh"

echo "First run: a running watcher is replaced by the new one"
sh_ 'p=$(cat /data/local/tmp/gpu-watch.pid 2>/dev/null); [ -n "$p" ] && grep -q gpu-watch /proc/$p/cmdline 2>/dev/null && kill $p; true'
sh_ "am broadcast --include-stopped-packages -a android.intent.action.BOOT_COMPLETED -n com.termux.boot/.BootReceiver >/dev/null"
sleep 25
adb connect "$serial" >/dev/null || true
as_termux "cat $FILES/home/gpu-boot.log"
# Termux:Boot runs its scripts on the first broadcast only (until the next boot): later runs start
# the watcher here, the session held a moment as in gpu-boot.sh
running='p=$(cat /data/local/tmp/gpu-watch.pid 2>/dev/null); [ -n "$p" ] && grep -q gpu-watch /proc/$p/cmdline 2>/dev/null'
if ! sh_ "$running"; then
	sh_ 'setsid nohup sh /data/local/tmp/gpu-watch.sh </dev/null >/dev/null 2>&1 & sleep 2'
	sh_ "$running" || { echo "The watcher didn't start"; exit 1; }
fi
sh_ 'tail -2 /data/local/tmp/gpu-watch.log'
