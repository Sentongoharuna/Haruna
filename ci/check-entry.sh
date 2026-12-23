#!/usr/bin/env bash
set -euo pipefail
mkdir -p entry-checks
save_entry_results() {
  if [[ -n "${observer:-}" ]]; then kill "$observer" 2>/dev/null || true; fi
  timeout 20s adb pull /sdcard/Pictures/develop.uganda/. entry-checks/ || true
  timeout 10s adb logcat -d -s DU_Island DU_Screen AndroidRuntime DU_DESIGN >entry-checks/android.log || true
}
trap save_entry_results EXIT
# Wait for the cold-boot image to finish provisioning before driving the UI.
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 39
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera85r2)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
# Only handle an ANR belonging to the emulator launcher. Leave any app
# failure in place so the screen capture and exit status still report it.
(
  while sleep 3; do
    current=$(timeout 6s adb shell dumpsys window | grep -E 'mCurrentFocus=|mFocusedApp=' || true)
    if [[ "$current" == *"Application Not Responding: com.google.android.apps.nexuslauncher"* ]] ||
       [[ "$current" == *"Application Not Responding: Pixel Launcher"* ]] ||
       [[ "$current" == *"Application Not Responding: com.google.android.apps.launcher"* ]] ||
       [[ "$current" == *"Application Not Responding: com.android.launcher3"* ]]; then
      echo "Restarting hung emulator launcher"
      timeout 5s adb shell am force-stop com.google.android.apps.nexuslauncher || true
      timeout 5s adb shell am force-stop com.android.launcher3 || true
    fi
  done
) &
observer=$!
timeout 19m adb shell am instrument -w -e duCheck entry24 "$runner" | tee entry-checks/checks.txt
grep -F 'OK (2 device tests)' entry-checks/checks.txt
(cd entry-checks && bash ../ci/collect-workflow-screenshots.sh CompositionCentre26Stage{0,1,2,3,4}{Phone,Fold} CompositionCentre26Page{1,2,3,4,5,6,7}{Phone,Fold} CompositionIsland25{Panel,Floating,Inbox,Apps,Display,Access}{Phone,Fold} CompositionCamera24{Main,Tint,Workflow}{Phone,Fold} Island17{LIVE,TIKTOK,STATUS,INTERVIEW}{Phone,Fold})
