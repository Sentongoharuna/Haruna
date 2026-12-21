#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera62
mkdir -p stop-evidence
save27(){
  if [[ -n "${observer:-}" ]]; then kill "$observer" 2>/dev/null || true; fi
  adb exec-out screencap -p >stop-evidence/final.png || true
  adb logcat -d -t 1600 >stop-evidence/camera-log.txt || true
  for filename in $(adb shell run-as "$pkg" ls files/stop49 | tr -d '\r'); do
    [[ "$filename" =~ ^[a-zA-Z0-9._-]+$ ]] || continue
    adb exec-out run-as "$pkg" cat "files/stop49/$filename" > "stop-evidence/$filename"
  done
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. stop-evidence/ || true
  adb logcat -d -s DU27 DU49 DU50 DU51 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > stop-evidence/log.txt || true
}
trap save27 EXIT
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 27
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera62)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
# Only handle an ANR belonging to the emulator launcher. Leave any app
# failure in place so the screen capture and exit status still report it.
(
  while sleep 3; do
    current=$(timeout 6s adb shell dumpsys window windows | grep 'mCurrentFocus=' || true)
    if [[ "$current" == *"Application Not Responding: com.google.android.apps.nexuslauncher"* ]] ||
       [[ "$current" == *"Application Not Responding: com.android.launcher3"* ]]; then
      echo "Restarting hung emulator launcher"
      timeout 5s adb shell am force-stop com.google.android.apps.nexuslauncher || true
      timeout 5s adb shell am force-stop com.android.launcher3 || true
    fi
  done
) &
observer=$!
mode="$1"
get_state(){
  adb exec-out run-as "$pkg" cat shared_prefs/du.interview49.jobs.xml >stop-evidence/state.xml || true
  sed -nE 's/.*percent" value="(-?[0-9]+)".*/\1/p' stop-evidence/state.xml
}
trace(){
  echo "$(date -u '+%T') $*" | tee -a stop-evidence/checks.txt
}
timeout 43m adb shell am instrument -w -e duCheck stop49 "$runner" >stop-evidence/instrumentation.txt 2>&1 &
running=$!
end=$((SECONDS+1850))
last=x
interrupted=0
while ((SECONDS<end)); do
    sleep 3
    p=$(get_state)
    [[ "$p" =~ ^-?[0-9]+$ ]] || continue
    if [[ "$last" != "$p" ]]; then
       trace "$mode processing at $p"
       last="$p"
    fi
    if ((p<0 || p==100)); then break; fi
    if [[ "$mode" == "resume" && "$interrupted" == "0" ]] && (( p>1 && p<68 )); then
       trace "Interrupting the running app and its export after Stop"
       adb exec-out screencap -p >stop-evidence/before.png
       old=$(adb shell pidof "$pkg" | tr -d '\r')
       adb shell am force-stop "$pkg"
       wait "$running" || true
       sleep 4
       adb shell am start -W -n "$pkg/com.sentongoharuna.pulse.DevelopUgandaGeneralHubActivity"
       sleep 7
       fresh=$(adb shell pidof "$pkg" | tr -d '\r')
       test -n "$fresh" && test "$fresh" != "$old" || exit 1
       trace "Normal app restart. PID $old -> $fresh. Leaving the camera now."
       adb shell input keyevent KEYCODE_HOME
       sleep 3
       adb exec-out screencap -p >stop-evidence/home.png
       interrupted=1
    fi
done
cat stop-evidence/state.xml
if [[ "$mode" == "resume" ]]; then
   [[ "$interrupted" == 1 && "$p" == 100 ]]
   for name in source two three; do grep -F "${name}\">content://" stop-evidence/state.xml; done
   adb shell 'find /sdcard/Movies/ -iname "*.mp4"' | tr -d '\r' | tee stop-evidence/movies.txt
   test "$(wc -l <stop-evidence/movies.txt)" -eq 3
   for album in "DU Interview Clean" "DU Facial Analysis" "DU Interview Review"; do
       adb pull "/sdcard/Movies/$album" "stop-evidence/$album"
       count=$(find "stop-evidence/$album" -iname '*.mp4' | wc -l)
       test "$count" -eq 1
       movie=$(find "stop-evidence/$album" -iname '*.mp4' | head -1)
       ffprobe -v error -show_entries stream=codec_type,duration -of csv "$movie" | tee -a stop-evidence/checks.txt
       ffmpeg -v error -xerror -i "$movie" -map 0:v:0 -map 0:a:0 -f null -
   done
   trace "PASS. Export recovered after interruption. Three distinct albums in Gallery, each with one playable MP4."
else
   [[ "$p" == -1 ]]
   wait "$running" || true
   adb exec-out run-as "$pkg" cat files/stop49/record.txt >stop-evidence/negative.txt
   grep -F "Retry 1" stop-evidence/negative.txt
   grep -F "Retry 2" stop-evidence/negative.txt
   grep -F "No measurable video frames" stop-evidence/state.xml
   grep -F 'source">content://' stop-evidence/state.xml
   ! grep -F 'two">content://' stop-evidence/state.xml || exit 1
   ! grep -F 'three">content://' stop-evidence/state.xml || exit 1
   adb shell 'find /sdcard/Movies/ -iname "*.mp4"' | tr -d '\r' | tee stop-evidence/movies.txt
   grep 'DU Interview Clean' stop-evidence/movies.txt
   test "$(wc -l <stop-evidence/movies.txt)" -eq 1
   trace "PASS. No measurements, two automatic retries, clean master retained, no false analysis or review."
fi

