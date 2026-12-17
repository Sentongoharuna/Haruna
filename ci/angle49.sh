#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera49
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
  adb logcat -d -s DU27 DU49 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > stop-evidence/log.txt || true
}
trap save27 EXIT
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 10
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera49)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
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
if [[ "$1" == "landscape" ]]; then
   adb shell settings put system accelerometer_rotation 0
   adb shell settings put system user_rotation 1
   adb shell wm user-rotation lock 1
   sleep 2
else
   # A double tap switches lenses in the viewfinder before taking the recording.
   (
     for j in {1..500}; do
        if adb shell run-as "$pkg" cat files/stop49/record.txt 2>/dev/null | grep -F 'Consent granted' >/dev/null; then
          sleep 1.5
          adb shell 'input tap 424 690; input tap 424 690'
          sleep 7
          adb shell dumpsys media.camera >stop-evidence/lens.txt || true
          exit 0
        fi
        sleep .4
     done
   ) &
fi
timeout 43m adb shell am instrument -w -e duCheck stop49 "$runner" | tee stop-evidence/instrumentation.txt
grep -F 'OK (1 device tests)' stop-evidence/instrumentation.txt
# The test image is new. Inspect all Movies folders, including the older automatic colour export.
adb shell 'find /sdcard/Movies/ -iname "*.mp4"' | tr -d '\r' | tee stop-evidence/movies.txt
test "$(wc -l <stop-evidence/movies.txt)" -eq 3
grep -F 'DU Interview Clean/' stop-evidence/movies.txt
grep -F 'DU Facial Analysis/' stop-evidence/movies.txt
grep -F 'DU Interview Review/' stop-evidence/movies.txt
ffprobe -v error -show_entries stream=width,height,codec_type:stream_side_data=rotation -of csv stop-evidence/Video2.mp4 | tee stop-evidence/format.txt
