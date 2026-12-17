# Home screens of the Pixel's profiles, from a script on the phone (AGENTS.md, point 8).
# Push as /data/local/tmp/home.sh and source it after lib.sh (profile-script-lib.sh), in the profile on screen:
#   layout "Label@row,col" ...   clears the page and dock, places each app (rows 1-6 from the top,
#                                columns 1-4), then empties a second page if one appeared
#   home_clear ["Label" ...]     removes every icon but those named (dock included)
#   unfold "Label" row col       turns a folder at that cell back into that one icon
# Labels are the launcher's (phone.md's home-screen table). Dragging goes through monkey (mdrag):
# input draganddrop and input motionevent don't start a drag here, and sendevent is denied by SELinux.
icons(){ # visible launcher icons: label|x|y
  uiautomator dump /data/local/tmp/h.xml >/dev/null 2>&1
  grep -o '<node [^>]*>' /data/local/tmp/h.xml | grep 'package="com.android.launcher3"' | sed -nE 's/.*text="([^"]+)".*content-desc="([^"]*)".*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1|\2|\3|\4|\5|\6/p' | awk -F'|' '$1!="" && $1==$2 {printf "%s|%d|%d\n",$1,($3+$5)/2,($4+$6)/2}'; }
home_clear(){ # removes every icon except those named: home_clear "Label" ...
  input keyevent KEYCODE_HOME; sleep 1; input keyevent KEYCODE_HOME; sleep 2
  keep="|"; for t in "$@"; do keep="$keep$t|"; done
  for pass in $(seq 1 40); do
    sleep 4; all=$(icons); [ -n "$all" ] || { sleep 4; all=$(icons); }
    l=$(echo "$all" | while IFS='|' read n x y; do [ -n "$n" ] || continue; case "$keep" in *"|$n|"*) ;; *) echo "$n|$x|$y";; esac; done | head -1)
    [ -n "$l" ] || break
    x=$(echo "$l" | cut -d'|' -f2); y=$(echo "$l" | cut -d'|' -f3)
    input tap 540 900; sleep 0.5
    log "remove $(echo "$l" | cut -d"|" -f1)"; input swipe $x $y $x $y 1200; sleep 1; tapre 'Remove' first || { input keyevent KEYCODE_HOME; sleep 1; }
  done
  u=$(am get-current-user); icons > $D/home_$u.txt; screencap -p $D/home_$u.png; }
mdrag(){ # x1 y1 x2 y2: one continuous touch through monkey: long press, move, hold, release
  f=/data/local/tmp/drag.mks
  { echo "type= raw events"; echo "count= 30"; echo "speed= 1.0"; echo "start data >>"
    echo "DispatchPointer(0,0,0,$1,$2,1.0,1.0,0,1.0,1.0,0,0)"; echo "UserWait(1200)"
    echo "DispatchPointer(0,0,2,$(( $1 + 20 )),$(( $2 + 20 )),1.0,1.0,0,1.0,1.0,0,0)"; echo "UserWait(400)"
    for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20; do
      echo "DispatchPointer(0,0,2,$(( $1 + ($3-$1)*i/20 )),$(( $2 + ($4-$2)*i/20 )),1.0,1.0,0,1.0,1.0,0,0)"; echo "UserWait(40)"; done
    echo "UserWait(1000)"; echo "DispatchPointer(0,0,1,$3,$4,1.0,1.0,0,1.0,1.0,0,0)"; } > $f
  monkey -f $f 1 >/dev/null 2>&1; sleep 2
  settings put --user "$(am get-current-user)" system accelerometer_rotation 0; } # monkey turns auto-rotate on when it ends
# while an icon from the drawer is held, the home page shrinks: its cells are here
sx(){ echo $(( 845 - (4-$1)*186 )); }
sy(){ echo $(( 1720 - (6-$1)*227 )); }
labels(){ # every launcher label on screen with its centre: label|x|y (text only)
  uiautomator dump /data/local/tmp/h.xml >/dev/null 2>&1
  grep -o '<node [^>]*>' /data/local/tmp/h.xml | grep 'package="com.android.launcher3"' | sed -nE 's/.*text="([^"]+)".*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1|\2|\3|\4|\5/p' | awk -F'|' '{printf "%s|%d|%d\n",$1,($2+$4)/2,($3+$5)/2}'; }
place(){ # "Label" row col: finds it with the drawer's search, drags it to the shrunk page's cell
  input keyevent KEYCODE_HOME; sleep 2; input swipe 540 2000 540 400 300; sleep 2
  input text "$(echo "$1" | sed 's/ /%s/g')"; sleep 3
  d=$(labels | grep -F "$1|" | grep "^$(echo "$1" | sed 's/[]!.*[]/\\&/g')|" | awk -F'|' '$3>300' | head -1)
  [ -n "$d" ] || { log "not found: $1"; labels > $D/nf_$(am get-current-user)_$(echo "$1" | tr -c 'A-Za-z0-9' _).txt; input keyevent KEYCODE_BACK; input keyevent KEYCODE_HOME; return 1; }
  x=$(echo "$d" | cut -d'|' -f2); y=$(( $(echo "$d" | cut -d'|' -f3) - 90 ))
  mdrag $x $y $(sx $3) $(sy $2); sleep 2
  input keyevent KEYCODE_HOME; sleep 2; log "placed $1 at $2,$3"; }
pages(){ # number of home pages, from the width of the page indicator's dots (31 px per dot)
  uiautomator dump /data/local/tmp/h.xml >/dev/null 2>&1
  w=$(grep -o '<node [^>]*>' /data/local/tmp/h.xml | grep 'id/page_indicator_dots' | grep -o 'bounds="[^"]*"' | grep -o '[0-9][0-9]*' | sed -n '1p;3p' | tr '\n' ' ' | awk '{print $2-$1}')
  [ -n "$w" ] || w=31; echo $(( (w + 20) / 50 )); }
page2_clear(){ # removes every icon from page 2 when there is one
  for i in 1 2 3 4 5 6 7 8; do
    input keyevent KEYCODE_HOME; sleep 2
    [ "$(pages)" -ge 2 ] || break
    input swipe 900 1200 150 1200 300; sleep 3
    l=$(icons | awk -F'|' '$3<2100' | head -1); [ -n "$l" ] || break
    input tap 540 900; sleep 0.5
    x=$(echo "$l" | cut -d'|' -f2); y=$(echo "$l" | cut -d'|' -f3); log "page 2: remove $(echo "$l" | cut -d'|' -f1)"
    input swipe $x $y $x $y 1200; sleep 1; tapre 'Remove' first; sleep 4; done
  input keyevent KEYCODE_HOME; sleep 2; }
layout(){ # "Label@row,col" ...: clears page and dock, places these, clears page 2
  home_clear; for t in "$@"; do n=${t%@*}; rc=${t#*@}; place "$n" ${rc%,*} ${rc#*,}; done
  page2_clear; u=$(am get-current-user); icons > $D/home_$u.txt; screencap -p $D/home_$u.png; }
unfold(){ # "Label" row col: in the folder at that cell, removes every item but one "Label"
  for k in 1 2 3 4 5; do
    input keyevent KEYCODE_HOME; sleep 2; input tap $(cx $3) $(( $(cy $2) - 60 )); sleep 2
    labels > $D/f.txt; n=$(wc -l < $D/f.txt)
    # the open folder's items come last in the dump, after the workspace's
    items=$(tail -n 4 $D/f.txt | awk -F'|' -v y=$(cy $2) '$3 < y - 150')
    cnt=$(echo "$items" | grep -c "^$1|")
    other=$(echo "$items" | grep -v "^$1|" | grep -v '^$' | tail -1)
    if [ -n "$other" ]; then victim=$other; elif [ "$cnt" -ge 2 ]; then victim=$(echo "$items" | grep "^$1|" | tail -1); else log "$1 at $2,$3: ok"; input keyevent KEYCODE_HOME; return 0; fi
    x=$(echo "$victim" | cut -d'|' -f2); y=$(( $(echo "$victim" | cut -d'|' -f3) - 90 ))
    log "$1 at $2,$3: remove $(echo "$victim" | cut -d'|' -f1) from folder"
    input swipe $x $y $x $y 1200; sleep 1; tapre 'Remove' first; sleep 4
  done; }
# the home page's cells at full size (row 1-6 from the top, column 1-4)
cx(){ echo $(( 158 + ($1-1)*255 )); }
cy(){ echo $(( 1858 - (6-$1)*311 )); }
