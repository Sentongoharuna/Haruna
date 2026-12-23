#!/usr/bin/env bash
set -euo pipefail
mkdir -p island-checks
save_island_results() {
  timeout 20s adb pull /sdcard/Pictures/develop.uganda/. island-checks/ || true
  timeout 12s adb pull /sdcard/Download/develop.uganda/Stage1-Continuous.csv.b64.txt island-checks/live.b64 && base64 --decode island-checks/live.b64 >island-checks/live.csv || true
  timeout 10s adb logcat -d -s DU_Island DU_Screen AndroidRuntime DU_DESIGN >island-checks/android.log || true
}
trap save_island_results EXIT
# Wait for the cold-boot image to finish provisioning before driving the UI.
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera85r2)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 35m adb shell am instrument -w -e duCheck island15 "$runner" | tee island-checks/checks.txt
grep -F 'OK (8 device tests)' island-checks/checks.txt
(cd island-checks && bash ../ci/collect-workflow-screenshots.sh CompositionCamera24{Main,Tint,Workflow}{Phone,Fold} Island17Picture23{MAIN,LIVE,TIKTOK,STATUS,INTERVIEW}{Phone,Fold} Island17IdlePhone Island17IdleFold Island18Recording Island18Saved Island17SetupPhone Island17OpenPhone Island17MAINPhone Island17LIVEPhone Island17TIKTOKPhone Island17STATUSPhone Island17INTERVIEWPhone Island17SetupFold Island17OpenFold Island17MAINFold Island17LIVEFold Island17TIKTOKFold Island17STATUSFold Island17INTERVIEWFold IslandBasePhone IslandPathPhone IslandCompactPhone IslandExpandedPhone IslandSignalsPhone IslandBaseFold IslandPathFold IslandCompactFold IslandExpandedFold IslandSignalsFold IslandMotionPhone IslandFramesPhone IslandInspectPhone IslandMotionFold IslandFramesFold IslandInspectFold Stage7TonePhone Stage7ColourPhone Stage7MotionPhone Stage8Recording Stage7ToneFold Stage7ColourFold Stage7MotionFold)
