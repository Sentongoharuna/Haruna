#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof94
app=com.sentongoharuna.pulse.camera90
if [ "$1" = fold ];then adb shell wm size 1768x2208;else adb shell wm size 1080x1920;fi
adb shell wm density 400
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
trap 'adb shell cmd thermalservice reset; adb logcat -d -s AndroidRuntime DU_DESIGN DU27 WM-WorkerWrapper |tail -85' EXIT
if [ "$1" = fold ];then adb shell cmd thermalservice override-status 3;fi
timeout 750s adb shell am instrument -w -e duCheck director116 "$runner" |tee proof94/test.txt
for name in $(adb shell run-as "$app" ls files/proof116|tr -d '\r');do
  [[ "$name" = "Example.mp4" || "$name" =~ ^[A-Za-z]+\.(png|txt)$ ]] || exit 1
  adb exec-out run-as "$app" cat "files/proof116/$name" >"proof94/$name"
done
grep -F "OK (1 device tests)" proof94/test.txt
cat proof94/audit.txt proof94/movement.txt proof94/sound.txt proof94/review.txt proof94/results.txt
test "$(ls proof94/*.png|wc -l)" = 55
