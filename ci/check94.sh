#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof94
app=com.sentongoharuna.pulse.camera90
if [ "$1" = fold ];then adb shell wm size 1768x2208;else adb shell wm size 1080x1920;fi
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
trap 'adb logcat -d -s AndroidRuntime CameraX |tail -70; adb exec-out run-as "$app" cat files/Error-16.png >proof94/Error.png' EXIT
timeout 120s adb shell am instrument -w -e duCheck launch19 "$runner" | tee proof94/launch.txt
grep -F 'OK (1 device tests)' proof94/launch.txt
for name in Main MainLater; do
  adb exec-out run-as "$app" cat "files/$name-16.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
timeout 225s adb shell am instrument -w -e duCheck glass16 "$runner" | tee proof94/glass.txt
grep -F 'OK (1 device tests)' proof94/glass.txt
for name in Workflow Glass Style Cards Personal Spectrum Ring Picture Layout Blur Original Prepare Shoot Direct Review Deliver Advanced Settings Lighting Safety RunSheet Overlay; do
  adb exec-out run-as "$app" cat "files/$name-16.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
trap 'adb logcat -d -s Cinema94 Studio943 AndroidRuntime CameraX |tail -70; for name in Initial Camera Exposure Focus Meter Parade Vector Grade Bypass Confirm Recording Takes Source Cooling Studio Wheels Curves Windows Layers Match Finish;do adb exec-out run-as "$app" cat "files/$name-94.png" >"proof94/$name.png";done' EXIT
timeout 450s adb shell am instrument -w -e duCheck cinema94 "$runner" | tee proof94/result.txt
grep -F 'OK (1 device tests)' proof94/result.txt
for name in Camera Exposure Focus Meter Parade Vector Grade Bypass Confirm Recording Takes Source Cooling Studio Wheels Curves Windows Layers Match Finish; do
  adb exec-out run-as "$app" cat "files/$name-94.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
adb exec-out run-as "$app" cat files/take94.json > proof94/take94.json
