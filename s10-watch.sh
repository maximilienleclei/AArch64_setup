# The S10's root watcher (s10.md, *GPU clock* and *Night tint*), started at boot by s10-gpu-boot.sh
# through adb as root, from /data/local/tmp/s10-watch.sh; it runs until the next restart.
# - The power service's *expensive rendering* mode (GPU minimum 572 MHz) goes off whenever the
#   system changes power modes: it is set again within 2 s.
# - Night tint, 17:00-07:00: Android's Night Light isn't available on this phone, so the display's
#   own colour gains (LineageOS's display_color_adjustment) are turned down for green and blue.
# Logs each change to /data/local/tmp/s10-watch.log.
WARM="1.0 0.78 0.55"
NEUTRAL="1.0 1.0 1.0"
log=/data/local/tmp/s10-watch.log
pidfile=/data/local/tmp/s10-watch.pid
# One copy only: another start while one runs (its PID in the file, still this script) ends here
old=$(cat $pidfile 2>/dev/null)
if [ -n "$old" ] && grep -q s10-watch "/proc/$old/cmdline" 2>/dev/null; then exit 0; fi
echo $$ > $pidfile
echo "$(date '+%F %T') start" >> $log
tint=  # The tint last written: set at start, then only at 17:00 and 07:00 (content starts a Java process)
while :; do
	if [ "$(cat /sys/kernel/gpu/gpu_min_clock)" != 572000 ]; then
		service call android.hardware.power.IPower/default 1 i32 6 i32 1 >/dev/null
		echo "$(date '+%F %T') expensive rendering set again" >> $log
	fi
	hour=$(date +%H); hour=${hour#0}
	if [ "$hour" -ge 17 ] || [ "$hour" -lt 7 ]; then want=$WARM; else want=$NEUTRAL; fi
	if [ "$tint" != "$want" ]; then
		content insert --uri content://lineagesettings/system --bind name:s:display_color_adjustment --bind value:s:"$want"
		tint=$want
		echo "$(date '+%F %T') tint $want" >> $log
	fi
	sleep 2
done
