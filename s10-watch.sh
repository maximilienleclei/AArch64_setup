# The S10's root watcher (s10.md, *GPU clock*), started at boot by s10-gpu-boot.sh through adb as
# root, from /data/local/tmp/s10-watch.sh; it runs until the next restart. The power service's
# *expensive rendering* mode (GPU minimum 572 MHz) goes off again on its own: it is set again
# within 2 s. Logs each change to /data/local/tmp/s10-watch.log.
log=/data/local/tmp/s10-watch.log
pidfile=/data/local/tmp/s10-watch.pid
# One copy only: another start while one runs (its PID in the file, still this script) ends here
old=$(cat $pidfile 2>/dev/null)
if [ -n "$old" ] && grep -q s10-watch "/proc/$old/cmdline" 2>/dev/null; then exit 0; fi
echo $$ > $pidfile
echo "$(date '+%F %T') start" >> $log
while :; do
	if [ "$(cat /sys/kernel/gpu/gpu_min_clock)" != 572000 ]; then
		service call android.hardware.power.IPower/default 1 i32 6 i32 1 >/dev/null
		echo "$(date '+%F %T') expensive rendering set again" >> $log
	fi
	sleep 2
done
