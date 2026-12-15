#!/usr/bin/env bash
set -euo pipefail
# Run a focused check on an isolated emulator and publish results before the full suite.
mkdir -p steady-checks
# Keep screenshots and the last log messages even if the emulator disconnects mid-run.
mkdir -p steady-checks/early
timeout 29m adb logcat -v time -s DU_DESIGN DU_STARTUP AndroidRuntime ActivityManager:W lmkd:I DU_Screen:I DisplayManagerService:I >steady-checks/android.log 2>&1 &
trace=$!
(
  while sleep 19; do
    date -u
    free -m
    df -h . /tmp
    ps -eo comm,rss,%cpu --sort=-rss | head -8 || true
    timeout 10s adb pull -a /sdcard/Pictures/develop.uganda/. steady-checks/early/ >/dev/null 2>&1 || true
    if [[ -s steady-checks/early/Workflow-Stage9FlatCameraFold.png ]]; then break; fi
  done
) >steady-checks/monitor.log 2>&1 &
observer=$!
finish_capture() {
  if ! timeout 3s adb get-state >/dev/null; then
    sudo dmesg | grep -Ei "oom|killed process|segfault|qemu" | tail -20 >> steady-checks/monitor.log || true
  fi
  kill "$trace" "$observer" 2>/dev/null || true
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. steady-checks/ || true
  if [[ -s steady-checks/Workflow-Stage9FlatCameraFold.png ]]; then rm -rf steady-checks/early; fi
}
trap finish_capture EXIT
# Wait for the cold-boot image to finish provisioning before driving the UI.
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.widgets14)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 28m adb shell am instrument -w -e duCheck graphite9 "$runner" | tee steady-checks/checks.txt
grep -F 'OK (22 device tests)' steady-checks/checks.txt
(cd steady-checks && bash ../ci/collect-workflow-screenshots.sh SixCERAMICWidgetPhone SixLINESWidgetPhone SixSAMPLERWidgetPhone SixMIXERWidgetPhone SixDASHWidgetPhone SixTAPEWidgetPhone SixWidgetPickerPhone SixCERAMICWidgetFold SixLINESWidgetFold SixSAMPLERWidgetFold SixMIXERWidgetFold SixDASHWidgetFold SixTAPEWidgetFold SixWidgetPickerFold SixPickerPhone SixPickerFold SixSAMPLERPhone SixMIXERPhone SixDASHPhone SixTAPEPhone SixSAMPLERFold SixMIXERFold SixDASHFold SixTAPEFold SixSAMPLERCamPhone SixMIXERCamPhone SixDASHCamPhone SixTAPECamPhone SixNightPhone SixPanPhone SixCERAMICPhone SixLINESPhone SixCERAMICFold SixLINESFold SixDASHVolumePhone SixMIXERVolumePhone SixSAMPLERVolumePhone SixTAPEVolumePhone SixCERAMICAdjustPhone SixLINESAdjustPhone SixSAMPLERAdjustPhone SixMIXERAdjustPhone SixDASHAdjustPhone SixTAPEAdjustPhone Stage9LinesPhone Stage9LinesFold Stage9LineOptionsPhone Stage9LineOptionsFold Stage9CeramicPhone Stage9CeramicFold Stage9DetailPhone Stage9DetailFold Stage9HomePhone Stage9SwitchesPhone Stage9ControlsPhone Stage9FlatPhone Stage9FlatSwitchesPhone Stage9FitPhone Stage9FramingPhone Stage9FillPhone Stage9FlatCameraPhone Stage9HomeFold Stage9SwitchesFold Stage9ControlsFold Stage9FlatFold Stage9FlatSwitchesFold Stage9FitFold Stage9FramingFold Stage9FillFold Stage9FlatCameraFold Stage8HomePhone Stage8ControlsPhone Stage8ShutterPhone Stage8PanelPhone Stage8SlidersPhone Stage8HomeFold Stage8ControlsFold Stage8ShutterFold Stage8PanelFold Stage8SlidersFold Stage8MAIN Stage8LIVE Stage8TIKTOK Stage8STATUS Stage8INTERVIEW Stage8Recording TactileSwitchesPhone TactileMotion TactileContrast)
