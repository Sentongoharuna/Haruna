#!/usr/bin/env bash
# Run only on a new disposable emulator. No user data is needed to illustrate a provider.
set -eu -o pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.sentongoharuna.pulse.camera90
test -z "$(adb shell pm list packages "$app")"
adb shell wm size 1080x1920
adb shell wm density 400
adb shell wm dismiss-keyguard
adb shell settings put global animator_duration_scale 1
sleep 12
adb install runner/device.apk
adb install runner/test.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 200s adb shell am instrument -w -e duCheck picker104 "$runner" | tee outcome.log
grep -F 'OK (1 device tests)' outcome.log
for f in app/src/main/res/drawable-nodpi/preview_*.png; do
  adb exec-out run-as "$app" cat "files/picker/$(basename "$f")" >"$f"
done
if adb shell run-as "$app" test -s files/picker/layout105.csv; then
  adb exec-out run-as "$app" cat files/picker/layout105.csv > layout105.csv
  cat layout105.csv
fi
adb exec-out run-as "$app" cat files/picker/accepted.txt
python3 ci/check_widget_previews.py
