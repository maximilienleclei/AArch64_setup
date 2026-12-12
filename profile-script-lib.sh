# Helpers for scripts that run on the Pixel and go through several profiles
# (AGENTS.md, adb point 7). Push it with the script to /data/local/tmp/ and
# source it there: . /data/local/tmp/lib.sh
#   goto <N>              switch to profile N, wait until it is in front and unlocked
#   tapre <regex> [last]  tap the first (or last) element whose text or
#                         content description matches
#   dump <name>           save the screen to /data/local/tmp/w/<name>.xml
D=/data/local/tmp/w
mkdir -p $D
log(){ echo "$(date +%T) $*"; }
dump(){ uiautomator dump $D/$1.xml >/dev/null 2>&1; }
# tapre <regex on text or content-desc> [first|last]
tapre(){
  uiautomator dump /data/local/tmp/x.xml >/dev/null 2>&1
  b=$(grep -o '<node [^>]*>' /data/local/tmp/x.xml | grep -E "(text|content-desc)=\"$1\"" | if [ "$2" = last ]; then tail -1; else head -1; fi | grep -o 'bounds="[^"]*"' | grep -o '[0-9][0-9]*' | tr '\n' ' ')
  [ -n "$b" ] || { log "no match: $1"; return 1; }
  set -- $b; input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); log "tapped $(( ($1+$3)/2 )),$(( ($2+$4)/2 ))"; sleep 2; }
goto(){
  input keyevent KEYCODE_WAKEUP; am switch-user $1; sleep 5
  for i in $(seq 1 45); do
    [ "$(am get-current-user)" = "$1" ] && dumpsys window | grep -q 'isKeyguardShowing=false' && { sleep 2; log "in $1"; return 0; }
    input keyevent KEYCODE_WAKEUP
    case $i in 5|15|25) wm dismiss-keyguard;; 10|20|30) input keyevent KEYCODE_SLEEP; sleep 2; input keyevent KEYCODE_WAKEUP;; esac
    sleep 1; done
  log "could not reach $1"; return 1; }
