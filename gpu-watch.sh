# The GPU's minimum clock raised while RetroArch is on screen, on the S9 and the S10 (retroarch.md,
# *GPU watcher*), as root, from /data/local/tmp/gpu-watch.sh; started at boot by gpu-boot.sh, it runs
# until the next restart. Android's governor lets the GPU sink to its lowest clock between frames
# and the CRT looks then miss frames; the power service also writes the minimum back whenever an
# app starts or the screen is touched. So every second, while RetroArch is the app in front: the
# minimum is the floor of the core it runs (below), set again if anything changed it. RetroArch
# leaving the front gives the minimum back (the lowest step), once. The maximum stays the top of
# the GPU's table, and heat still wins: the thermal limit (G3D past 65 °C on the S10, 80 on the S9; held at 88) lowers it.
# A frequency in /data/local/tmp/gpu-floor, if the file exists, replaces every floor (for
# measuring). Logs each change to /data/local/tmp/gpu-watch.log.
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
front=0 last_pid='' core='' n=0
while :; do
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
	sleep 1
done
