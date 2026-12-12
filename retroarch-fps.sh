#!/bin/bash
# Usage: retroarch-fps.sh <adb serial> <core> <game> [screenshot.png]
#   <core>: the core's file name without _libretro_android.so (snes9x, mamearcade, ...)
#   <game>: its path under the synced content folder ("19901121 Super Famicom/Chrono Trigger.sfc")
#
# Starts the game in RetroArch (AArch64) and prints the frame rate it shows after 30 s, from
# SurfaceFlinger's frame times: 58.5 or more is full speed (the readings wander by about a frame).
# The shader presets are the device's own (config/), so this measures the one in place: change it,
# then measure again. Keeps the screen on and unlocks it (a game behind the lock screen shows
# nothing); saves a screenshot when a file is given, to check the picture.
#
# Not for the TV: its RetroArch is com.retroarch and SurfaceFlinger gives no frame times there
# (tv.md, *RetroArch*: its frame counter instead).
set -euo pipefail
serial=$1 core=$2 game=$3 shot=${4:-}
adb=(timeout 60 adb -s "$serial")
package=com.retroarch.aarch64
activity=$package/com.retroarch.browser.retroactivity.RetroActivityFuture
layer_pattern="$activity(\\\$_[0-9]+)?#[0-9]+"  # The game is drawn in the activity's SurfaceView ($_<n>)

# A copy of the device's settings whose saves go to a folder of its own, deleted after: a run must
# never write a save, which Syncthing sends to every device (a blank one would replace real progress)
config=/storage/emulated/0/Android/data/$package/files/retroarch.cfg
scratch=/storage/emulated/0/Download/retroarch-fps
"${adb[@]}" shell "mkdir -p $scratch/saves; grep -v -e '^savefile_directory' -e '^savestate_directory' $config > $scratch/retroarch.cfg; printf 'savefile_directory = \"$scratch/saves\"\nsavestate_directory = \"$scratch/saves\"\n' >> $scratch/retroarch.cfg" </dev/null
"${adb[@]}" shell "svc power stayon true; input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; am force-stop $package; am start -n $activity -e ROM '/storage/emulated/0/consume#play#digital#content/$game' -e LIBRETRO /data/data/$package/cores/${core}_libretro_android.so -e CONFIGFILE $scratch/retroarch.cfg -e QUITFOCUS '' >/dev/null 2>&1" </dev/null
sleep 30
"${adb[@]}" shell "dumpsys SurfaceFlinger --latency-clear" >/dev/null </dev/null
sleep 5
fps=$(for layer in $("${adb[@]}" shell dumpsys SurfaceFlinger --list </dev/null | grep -oE "$layer_pattern" | sort -u); do
  # One line per frame: its desired, actual and finish times; the actual ones give the rate
  "${adb[@]}" shell "dumpsys SurfaceFlinger --latency '$layer'" </dev/null \
    | awk 'NR == 1 { next } NF == 3 && $2 > 0 && $2 < 9e18 { t[n++] = $2 } END { if (n > 2) printf "%.1f\n", (n - 1) / ((t[n - 1] - t[0]) / 1e9) }'
done | sort -n | tail -1)
if [ -n "$shot" ]; then
  "${adb[@]}" exec-out screencap -p > "$shot" </dev/null
fi
"${adb[@]}" shell "am force-stop $package; svc power stayon false; rm -rf $scratch" </dev/null
echo "$core ${fps:-?} fps ($game)"
