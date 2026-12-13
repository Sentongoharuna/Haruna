#!/usr/bin/env bash
set -euo pipefail
# Run a focused check on an isolated emulator and publish results before the full suite.
mkdir -p steady-checks
trap 'timeout 20s adb pull /sdcard/Pictures/develop.uganda/. steady-checks/ || true; timeout 15s adb logcat -d -s DU_DESIGN DU_STARTUP AndroidRuntime >steady-checks/android.log || true' EXIT
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '/target=com.sentongoharuna.pulse.stage6\)/{sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 7m adb shell am instrument -w -e duCheck steady6 "$runner" | tee steady-checks/checks.txt
grep -F 'OK (8 device tests)' steady-checks/checks.txt
(cd steady-checks && bash ../ci/collect-workflow-screenshots.sh Stage6MotionPhone Stage6LightPhone Stage6MotionFold Stage6LightFold)
