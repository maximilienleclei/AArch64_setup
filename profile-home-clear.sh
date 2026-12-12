# home.sh: clears the launcher of the profile on screen (home page and dock). Sourced after lib.sh.
# Removing works (long press with input swipe, then the menu's Remove); dragging icons can't be scripted:
# input draganddrop and input motionevent don't drag in this launcher, and sendevent is denied by SELinux.
icons(){ # visible launcher icons: label|x|y
  uiautomator dump /data/local/tmp/h.xml >/dev/null 2>&1
  grep -o '<node [^>]*>' /data/local/tmp/h.xml | grep 'package="com.android.launcher3"' | sed -nE 's/.*text="([^"]+)".*content-desc="([^"]*)".*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1|\2|\3|\4|\5|\6/p' | awk -F'|' '$1!="" && $1==$2 {printf "%s|%d|%d\n",$1,($3+$5)/2,($4+$6)/2}'; }
home_clear(){ # removes every icon except those named: home_clear "Label" ...
  input keyevent KEYCODE_HOME; sleep 1; input keyevent KEYCODE_HOME; sleep 2
  keep="|"; for t in "$@"; do keep="$keep$t|"; done
  for pass in $(seq 1 12); do
    sleep 4; all=$(icons); [ -n "$all" ] || { sleep 4; all=$(icons); }
    l=$(echo "$all" | while IFS='|' read n x y; do [ -n "$n" ] || continue; case "$keep" in *"|$n|"*) ;; *) echo "$n|$x|$y";; esac; done | head -1)
    [ -n "$l" ] || break
    x=$(echo "$l" | cut -d'|' -f2); y=$(echo "$l" | cut -d'|' -f3)
    input tap 540 900; sleep 0.5
    log "remove $(echo "$l" | cut -d"|" -f1)"; input swipe $x $y $x $y 1200; sleep 1; tapre 'Remove' first || { input keyevent KEYCODE_HOME; sleep 1; }
  done
  u=$(am get-current-user); icons > $D/home_$u.txt; screencap -p $D/home_$u.png; }
