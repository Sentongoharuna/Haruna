#!/usr/bin/env bash
set -euo pipefail
# A reconfiguration at first boot can stall Pixel Launcher and put its
# system dialogue over the camera. Set the initial density before the test.
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 39
mkdir -p skin-evidence
save30(){
  if [[ -n "${cap:-}" ]]; then
    adb shell 'pkill -INT screenrecord' || true
    wait "$cap" || true
    adb pull /sdcard/islands57.mp4 skin-evidence/ || true
  fi
  if [[ -n "${observer:-}" ]]; then kill "$observer" 2>/dev/null || true; fi
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. skin-evidence/ || true
  adb exec-out run-as com.sentongoharuna.pulse.camera85r2 tar cf - -C files census53 | tar xf - -C skin-evidence/ || true
  adb logcat -d -s DU28 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > skin-evidence/log.txt || true
}
trap save30 EXIT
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
suite="${DU_LAYOUT_TEST:-skins30}"
if [[ "$suite" == tool06 || "$suite" == gridfold ]]; then
  if [[ "$suite" == gridfold ]]; then
    adb shell wm size 1768x2208
    adb shell wm density 380
    sleep 5
  fi
  # A real host in a separate Android process. Only a temporary invitation crosses the pipe.
  adb install -g runner/server.apk
  adb install -g runner/server-test.apk
  hostrunner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.callserver51)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
  test -n "$hostrunner"
  adb shell am instrument -w -e seed77 true "$hostrunner" > /tmp/du77-host.txt &
  hostpid=$!
  for i in $(seq 1 60); do
    if adb shell 'run-as com.sentongoharuna.callserver51 test -s files/session.tmp' 2>/dev/null; then break;fi
    sleep 1
  done
  adb shell 'run-as com.sentongoharuna.pulse.camera85r2 mkdir -p files'
  adb exec-out run-as com.sentongoharuna.callserver51 cat files/session.tmp | adb shell -T 'run-as com.sentongoharuna.pulse.camera85r2 sh -c "cat > files/seed77"'
  adb exec-out run-as com.sentongoharuna.callserver51 cat files/peer.tmp | adb shell -T 'run-as com.sentongoharuna.pulse.camera85r2 sh -c "cat > files/peer77"'
  adb exec-out run-as com.sentongoharuna.callserver51 cat files/third.tmp | adb shell -T 'run-as com.sentongoharuna.pulse.camera85r2 sh -c "cat > files/third79"'
  timeout 320s adb shell am instrument -w -e duCheck phone76 "$runner" | tee skin-evidence/phone76.txt
  adb shell am force-stop com.sentongoharuna.callserver51
  wait "$hostpid" || true
  for page76 in Cloud Hub Account Dialler Profile Settings Ringing Voice Setup Network Devices Checks TextCall Video Both Schedule PrivateQR Meetings Preflight Queue Group People Locked Focus Waiting Move Attendance Reminders Hands Speaker Audio Report RSVP Calendar Topics Personal Timer Consent Minutes Restored Dashboard Alternatives Tasks Follow Summary Files Multitask Poll Rejoined; do
    adb exec-out run-as com.sentongoharuna.pulse.camera85r2 cat "files/$page76-85.png" > "skin-evidence/$page76-85.png"
  done
  grep -F "OK (1 device tests)" skin-evidence/phone76.txt
  for page in Dashboard Alternatives Tasks Follow Summary Files Multitask Poll Rejoined; do test -s "skin-evidence/$page-85.png"; done
  for format in pdf xlsx; do
    adb exec-out run-as com.sentongoharuna.pulse.camera85r2 cat "files/Meeting85.$format" > "skin-evidence/Meeting85.$format"
    test -s "skin-evidence/Meeting85.$format"
  done
  adb shell am force-stop com.sentongoharuna.pulse.camera85r2
  adb shell wm size 1080x1920
  adb shell wm density 400
  sleep 5
fi
if [[ "$suite" == tool06 ]]; then
  timeout 120s adb shell am instrument -w -e duCheck calls74 "$runner" | tee skin-evidence/calls74.txt
  grep -F "OK (1 device tests)" skin-evidence/calls74.txt
fi
if [[ "$suite" == monitorphone ]]; then
  adb shell screenrecord --time-limit 170 --bit-rate 4300000 --size 720x1280 /sdcard/islands57.mp4 &
  cap=$!
elif [[ "$suite" == touchphone ]]; then
  adb shell screenrecord --time-limit 145 --bit-rate 3000000 --size 540x960 /sdcard/islands57.mp4 &
  cap=$!
fi
timeout 42m adb shell am instrument -w -e duCheck "$suite" "$runner" | tee skin-evidence/instrumentation.txt
case "$suite" in
  skins30) grep -F 'OK (4 device tests)' skin-evidence/instrumentation.txt ;;
  stage56) grep -F 'OK (2 device tests)' skin-evidence/instrumentation.txt ;;
  touchphone|touchfold|modes57|record57) grep -F 'OK (2 device tests)' skin-evidence/instrumentation.txt ;;
  tool06|gridphone|gridfold|monitorphone|monitorfold) grep -F 'OK (1 device tests)' skin-evidence/instrumentation.txt ;;
  *) exit 1 ;;
esac
