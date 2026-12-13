# The GPU's minimum clock raised while RetroArch is on screen, on the S9 and the S10 (retroarch.md,
# *GPU watcher*), as root, from /data/local/tmp/gpu-watch.sh; started at boot by gpu-boot.sh, it runs
# until the next restart. Android's governor lets the GPU sink to its lowest clock between frames
# and the CRT looks then miss frames; the power service also writes the minimum back whenever an
# app starts or the screen or a controller is touched (every few seconds in play, to 156 or 377
# MHz: the sound then chops). So every second it looks for RetroArch in front, and while it is
# there the minimum is the floor of the core it runs (below), put back within 0.1 s when changed. RetroArch
# leaving the front gives the minimum back (the lowest step), once. The maximum stays the top of
# the GPU's table, and heat still wins: the thermal limit (G3D past 65 °C on the S10, 80 on the S9; held at 88) lowers it.
# A frequency in /data/local/tmp/gpu-floor, if the file exists, replaces every floor (for
# measuring). Logs each change to /data/local/tmp/gpu-watch.log.
# Being root and always running, it also answers Clipboard Sync's log-access prompt (phone.md,
# *Clipboard Sync*), which Android shows after each restart: every 2 s it looks at the window in
# front, and on that prompt, for Clipboard Sync only, taps *Allow one-time access*.
gpu=/sys/kernel/gpu
override=/data/local/tmp/gpu-floor
log=/data/local/tmp/gpu-watch.log
pidfile=/data/local/tmp/gpu-watch.pid
table=$(cat $gpu/gpu_freq_table)
lowest=$(echo "$table" | awk '{ print $1 }')
top=$(echo "$table" | awk '{ print $NF }')
# Floors: the cores in $heavy get the top of the table, every other core $light
case $(getprop ro.product.device) in
beyond1lte) light=572000; heavy="genesis_plus_gx gearsystem snes9x" ;;  # S10, 702 MHz top: the Mega Drive and Super Famicom dip at 572; the Mark III measured at the top
starlte) light=$top; heavy="" ;;  # S9, 572 MHz top: every core
*) echo "$(date '+%F %T') not an S9 or S10" >> $log; exit 1 ;;
esac
# One copy only: another start while one runs (its PID in the file, still this script) ends here
# (its command line exactly: the file outlives a restart, and boots hand out much the same PIDs, so
# the old PID can be the shell starting this one, whose command line names the script too)
old=$(cat $pidfile 2>/dev/null)
if [ -n "$old" ] && [ "$old" != $$ ] && [ "$(tr '\0' ' ' < "/proc/$old/cmdline" 2>/dev/null)" = "sh /data/local/tmp/gpu-watch.sh " ]; then
	echo "$(date '+%F %T') already running ($old)" >> $log
	exit 0
fi
echo $$ > $pidfile
echo "$(date '+%F %T') start: lowest $lowest, light $light, top $top, heavy: $heavy" >> $log
front=0 last_pid='' core='' n=0 tick=0 prompt=''
ui=/data/local/tmp/gpu-watch-ui.xml
allow_logs() {  # The log-access prompt in front: Clipboard Sync's gets its Allow tapped, another app's is left (once)
	uiautomator dump $ui >/dev/null 2>&1
	dump=$(cat $ui 2>/dev/null); rm -f $ui
	if ! echo "$dump" | grep -q 'text="Allow Clipboard Sync to access all device logs?" resource-id="com.android.systemui:id/log_access_dialog_title"'; then
		echo "$(date '+%F %T') a log-access prompt for another app: left alone" >> $log
		return 1
	fi
	# shellcheck disable=SC2046 # The four numbers of the button's bounds, split on purpose
	set -- $(echo "$dump" | grep -oE 'resource-id="com.android.systemui:id/log_access_dialog_allow_button"[^>]*bounds="[^"]*"' | grep -oE '[0-9]+' | tail -4)
	[ $# = 4 ] || return 1
	input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
	echo "$(date '+%F %T') Clipboard Sync's log-access prompt: allowed" >> $log
}
while :; do
	tick=$((tick + 1))
	if [ $((tick % 2)) = 0 ]; then
		focus=$(dumpsys window displays 2>/dev/null | grep -m1 mCurrentFocus)
		case $focus in
		*LogAccessDialogActivity*) [ "$prompt" = "$focus" ] || { allow_logs || prompt=$focus; } ;;
		*) prompt='' ;;
		esac
	fi
	pid=$(pidof com.retroarch.aarch64)
	if [ -n "$pid" ] && grep -qx "$pid" /dev/cpuset/top-app/cgroup.procs 2>/dev/null; then
		n=$((n + 1))
		if [ "$pid" != "$last_pid" ] || [ $((n % 5)) = 0 ]; then  # The core, read again every 5 s
			core=$(grep -o '[a-z0-9_]*_libretro_android\.so' "/proc/$pid/maps" 2>/dev/null | head -1)
			core=${core%_libretro_android.so}
			last_pid=$pid
		fi
		floor=$light
		for c in $heavy; do [ "$c" = "$core" ] && floor=$top; done
		[ -f $override ] && floor=$(cat $override)
		if [ "$(cat $gpu/gpu_min_clock)" != "$floor" ]; then
			echo "$floor" > $gpu/gpu_min_clock
			[ $front = 1 ] || echo "$(date '+%F %T') RetroArch in front (${core:-no core}): minimum $floor" >> $log
		fi
		front=1
	elif [ $front = 1 ]; then
		echo "$lowest" > $gpu/gpu_min_clock
		echo "$(date '+%F %T') RetroArch left: minimum $lowest" >> $log
		front=0 last_pid=''
	fi
	if [ $front = 1 ]; then  # In front: the floor put back within 0.1 s (`read`, no process started)
		for _ in 1 2 3 4 5 6 7 8 9 10; do
			sleep 0.1
			read -r m < $gpu/gpu_min_clock
			[ "$m" = "$floor" ] || echo "$floor" > $gpu/gpu_min_clock
		done
	else
		sleep 1
	fi
done
