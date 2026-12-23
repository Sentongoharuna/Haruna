#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof09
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
trap 'adb logcat -d -s AndroidRuntime |tail -40' EXIT
timeout 120s adb shell am instrument -w -e duCheck maintenance09 "$runner" | tee proof09/result.txt
grep -F 'OK (1 device tests)' proof09/result.txt
for name in Studio0 Studio4 Island0 Island4; do
  adb exec-out run-as "$app" cat "files/$name-09.png" >"proof09/$name.png"
  test -s "proof09/$name.png"
done
