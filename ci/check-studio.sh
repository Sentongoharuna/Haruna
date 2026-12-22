#!/usr/bin/env bash
set -euo pipefail
mkdir -p studio-checks
save_island_results() {
  timeout 20s adb pull /sdcard/Pictures/develop.uganda/. studio-checks/ || true
  timeout 12s adb pull /sdcard/Download/develop.uganda/Stage1-Continuous.csv.b64.txt studio-checks/live.b64 && base64 --decode studio-checks/live.b64 >studio-checks/live.csv || true
  timeout 10s adb logcat -d -s DU_Island DU_Screen AndroidRuntime DU_DESIGN >studio-checks/android.log || true
}
trap save_island_results EXIT
# Wait for the cold-boot image to finish provisioning before driving the UI.
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera70)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 14m adb shell am instrument -w -e duCheck clarity22 "$runner" | tee studio-checks/clarity22.txt
grep -F 'OK (2 device tests)' studio-checks/clarity22.txt
(cd studio-checks && bash ../ci/collect-workflow-screenshots.sh Quality22{Dials0,Dials1,Dials2,Copies,Response,Path23,Entry,Home,Prepare,Shoot,Direct,Review,Off,Card81,Card85,Card88,Card91,Card94,Card97,Card98,Card99,Card100}{Phone,Fold})
timeout 14m adb shell am instrument -w -e duCheck studio19 "$runner" | tee studio-checks/checks.txt
grep -F 'OK (4 device tests)' studio-checks/checks.txt
