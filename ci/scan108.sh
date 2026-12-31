#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof94
app=com.sentongoharuna.pulse.camera90
if [ "$1" = fold ];then adb shell wm size 1768x2208;else adb shell wm size 1080x1920;fi
adb shell wm density 400
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put system screen_off_timeout 1800000
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
launchers=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p "$app")
grep -q "$app/" <<<"$launchers"
if grep -q Scanner108Activity <<<"$launchers"; then echo "Unexpected standalone Scanner launcher"; exit 1; fi
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
timeout 345s adb shell am instrument -w -e duCheck scanner108 "$runner" |tee proof94/result.txt
if ! grep -F 'OK (1 device tests)' proof94/result.txt;then
  adb logcat -d -b crash |tail -45
  echo "::error::$(grep -m4 -E 'Scanner|Exception|Error|FAIL|crash|Scan108Proof' proof94/result.txt | cut -c1-1200 | tr '\n' ' ')"
  exit 1
fi
for name in ModePicker Camera ScannerTools PageTools Magic FullPaper Paper ColourPro Crop Geometry Corrected NewDocument Original MyScans Library Range Options Enhance Mono Tools Proof Stack Workspace Structure Insights Export Identity Pages Book Spine Expenses Report Forms Review;do
 adb exec-out run-as "$app" cat "files/proof108/$name.png" >"proof94/$name.png"
 test "$(stat -c %s "proof94/$name.png")" -gt 5000
done
