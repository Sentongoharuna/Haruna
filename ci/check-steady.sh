#!/usr/bin/env bash
set -euo pipefail
# Run a focused check on an isolated emulator and publish results before the full suite.
mkdir -p steady-checks
trap 'timeout 20s adb pull /sdcard/Pictures/develop.uganda/. steady-checks/ || true; timeout 15s adb logcat -d -s DU_DESIGN DU_STARTUP AndroidRuntime >steady-checks/android.log || true' EXIT
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '/target=com.sentongoharuna.pulse.stage9\)/{sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 13m adb shell am instrument -w -e duCheck graphite9 "$runner" | tee steady-checks/checks.txt
grep -F 'OK (18 device tests)' steady-checks/checks.txt
(cd steady-checks && bash ../ci/collect-workflow-screenshots.sh Stage9LinesPhone Stage9LinesFold Stage9LineOptionsPhone Stage9LineOptionsFold Stage9CeramicPhone Stage9CeramicFold Stage9DetailPhone Stage9DetailFold Stage9HomePhone Stage9SwitchesPhone Stage9ControlsPhone Stage9FlatPhone Stage9FlatSwitchesPhone Stage9FitPhone Stage9FramingPhone Stage9FillPhone Stage9FlatCameraPhone Stage9HomeFold Stage9SwitchesFold Stage9ControlsFold Stage9FlatFold Stage9FlatSwitchesFold Stage9FitFold Stage9FramingFold Stage9FillFold Stage9FlatCameraFold Stage8HomePhone Stage8ControlsPhone Stage8ShutterPhone Stage8PanelPhone Stage8SlidersPhone Stage8HomeFold Stage8ControlsFold Stage8ShutterFold Stage8PanelFold Stage8SlidersFold Stage8MAIN Stage8LIVE Stage8TIKTOK Stage8STATUS Stage8INTERVIEW Stage8Recording TactileSwitchesPhone TactileMotion TactileContrast)
