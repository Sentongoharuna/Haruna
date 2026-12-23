#!/usr/bin/env bash
# CI only, on an empty Android Virtual Device.
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.sentongoharuna.pulse.camera90
adb install -g runner/device.apk
adb install -g runner/test.apk
runner=$(adb shell pm list instrumentation |tr -d '\r'|awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
adb shell cmd appops set "$app" USE_FULL_SCREEN_INTENT allow
adb shell svc wifi disable
adb shell svc data disable
adb shell locksettings set-disabled false
adb shell input keyevent KEYCODE_SLEEP
sleep 7
timeout 65s adb shell am instrument -w -e duCheck lock91 "$runner" | tee locked-result.txt
grep -F 'OK (1 device tests)' locked-result.txt
