#!/data/data/com.termux/files/usr/bin/sh
# The GPU watcher started at every boot on the S9 and the S10 (retroarch.md, *GPU watcher*): Termux:Boot runs this from
# ~/.termux/boot/. Root here is adb's: this connects Termux's adb (its key authorised in
# /data/misc/adb/adb_keys) to the phone's own adbd (persist.adb.tcp.port 5555, *Rooted debugging*
# on), restarts adbd as root and starts /data/local/tmp/gpu-watch.sh (this repository's
# gpu-watch.sh), which raises the GPU clock for RetroArch. adbd stays root until the
# next restart: going back to the shell user would end the watcher. What it did goes to
# ~/gpu-boot.log. The watcher keeps a single copy itself (its PID file).
a=127.0.0.1:5555
log=$HOME/gpu-boot.log
exec >"$log" 2>&1
echo "$(date '+%F %T') start"
adb start-server
up() {  # Connected and answering, within about 2 minutes
	for _ in $(seq 40); do
		adb connect $a >/dev/null 2>&1
		[ "$(adb -s $a get-state 2>/dev/null)" = device ] && return 0
		sleep 3
	done
	return 1
}
up || { echo "adbd never answered on $a"; adb kill-server; exit 1; }
adb -s $a root
sleep 3
up || { echo "adbd didn't come back as root"; adb kill-server; exit 1; }
adb -s $a shell 'setsid nohup sh /data/local/tmp/gpu-watch.sh </dev/null >/dev/null 2>&1 & sleep 2'  # The session held a moment, or its end can take the watcher along
sleep 2
# shellcheck disable=SC2016 # Expanded on the phone's side
adb -s $a shell 'cat /proc/$(cat /data/local/tmp/gpu-watch.pid)/cmdline >/dev/null 2>&1 && echo "watcher running"'
adb kill-server
echo "$(date '+%F %T') done"
