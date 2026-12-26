#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof94
app=com.sentongoharuna.pulse.camera90
if [ "$1" = fold ];then adb shell wm size 1768x2208;else adb shell wm size 1080x1920;fi
adb shell wm density 400
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
trap 'adb logcat -d -s AndroidRuntime Film961 CameraX |tail -70; adb exec-out run-as "$app" cat files/Error-16.png >proof94/Error.png' EXIT
adb shell pm revoke "$app" android.permission.CAMERA
timeout 90s adb shell am instrument -w -e duCheck deny20 "$runner" | tee proof94/denied.txt
grep -F 'OK (1 device tests)' proof94/denied.txt
adb shell pm grant "$app" android.permission.CAMERA
for attempt in 1 2;do
  adb shell am force-stop "$app"
  timeout 195s adb shell am instrument -w -e duCheck launch19 "$runner" | tee -a proof94/launch.txt
done
test "$(grep -Fc 'OK (1 device tests)' proof94/launch.txt)" = 2
adb exec-out run-as "$app" cat files/launch20.txt |tee proof94/launch20.txt
for name in CrystalMain Main MainLater Icons973 Recovery973 Spectrum973 Presets973 Golden973 Coach Readings DarkPanel AfterPanel Independent Dialogue Logo; do
  adb exec-out run-as "$app" cat "files/$name-16.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
timeout 420s adb shell am instrument -w -e duCheck glass16 "$runner" | tee proof94/glass.txt
grep -F 'OK (1 device tests)' proof94/glass.txt
for name in Workflow Tasks CoachStyle DeliverCoach Production Glass Style Cards Personal Spectrum Ring Picture Layout Blur Original Prepare Shoot Direct Review Deliver Advanced Settings Lighting Safety RunSheet Overlay; do
  adb exec-out run-as "$app" cat "files/$name-16.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
trap 'adb logcat -d -s Cinema94 Studio943 AndroidRuntime Film961 CameraX |tail -70; for name in Coach Shots Deliver Studio986 Wipe986 Initial Autumn972 Applied972 RGB972 Luma972 Film0 Film1 Film2 Film3 Film4 Film5 Film6 Film7 Film8 Film9 Print Depth34 DepthRecording34 Film Developed Skin Drive Tone Split Lights Input Checks Compare Diagnostics Engine Lenses Thermal Lab LogSetup Rates History Field Economy Timing Loop Reference Stocks Suggest Chemistry Scopes Versions Motion Delivery Report Halation Texture Lens Output Trio TrioFull Camera Exposure Focus Meter Parade Vector Grade Bypass Confirm Recording Takes Source Cooling Studio Wheels Curves Windows Layers Match Finish;do adb exec-out run-as "$app" cat "files/$name-94.png" >"proof94/$name.png";done' EXIT
adb exec-in run-as "$app" dd of=files/timing35.mp4 bs=65536 < runner/timing35.mp4
timeout 1190s adb shell am instrument -w -e duCheck cinema94 "$runner" | tee proof94/result.txt
grep -F 'OK (1 device tests)' proof94/result.txt
adb exec-out run-as "$app" cat files/check35.txt | tee proof94/check35.txt
adb exec-out run-as "$app" cat files/depth34.txt | tee proof94/depth34.txt
for name in Coach Shots Deliver Studio986 Wipe986 Wheels983 Primary983 Selective983 Reference982 MatchLive982 Autumn972 Applied972 RGB972 Luma972 Film0 Film1 Film2 Film3 Film4 Film5 Film6 Film7 Film8 Film9 Print Depth34 DepthRecording34 Film Developed Skin Drive Tone Split Lights Input Checks Compare Diagnostics Engine Lenses Thermal Lab LogSetup Rates History Field Economy Timing Loop Reference Stocks Suggest Chemistry Scopes Versions Motion Delivery Report Halation Texture Lens Output Trio TrioFull Camera Exposure Focus Meter Parade Vector Grade Bypass Confirm Recording Takes Source Cooling Studio Wheels Curves Windows Layers Match Finish; do
  adb exec-out run-as "$app" cat "files/$name-94.png" >"proof94/$name.png"
  test -s "proof94/$name.png"
done
adb exec-out run-as "$app" cat files/take94.json > proof94/take94.json

# Test severe thermal warnings only on a disposable CI emulator.
if [[ "${GITHUB_ACTIONS:-}" == true && "$(adb get-serialno)" == emulator-* ]];then
  adb shell am force-stop "$app"
  function finish_heat_check() {
    adb shell cmd thermalservice reset
    adb logcat -d -s Cinema94 AndroidRuntime CameraX Sync36 DU98 | tail -110
    adb exec-out run-as "$app" cat files/sync36.txt >proof94/sync36.txt
  }
  trap finish_heat_check EXIT
  adb shell cmd thermalservice override-status 3
  adb shell run-as "$app" rm -f files/waiting9721.txt
  (
    for _ in $(seq 1 260);do
      if adb exec-out run-as "$app" cat files/waiting9721.txt 2>/dev/null | grep -q ready;then
        adb shell cmd thermalservice reset
        exit 0
      fi
      sleep 1
    done
    exit 1
  ) &
  reset_pid=$!
  timeout 740s adb shell am instrument -w -e duCheck heat9713 "$runner" | tee proof94/heat.txt
  grep -F 'OK (1 device tests)' proof94/heat.txt
  wait "$reset_pid"
  adb exec-out run-as "$app" cat files/main-recovery.txt | tee proof94/main-recovery.txt
  adb exec-out run-as "$app" cat files/desk32.txt |tee proof94/desk32.txt
  grep -F "next shot 2" proof94/desk32.txt
  grep -F 'durationMs=' proof94/main-recovery.txt
  for name in HotFilm HotReady HotRecording Guard98 Sound98 Mix98 Armed98 Files98 MainHeat MainRecovered Access32 Plan32 Review32 Sound32 Exposure32 Frame32 Guides32 Coach32 Coach33 Coach34 Coach35 Receipt34 Flow35 Input35 Delivery32 Export32 Photo32;do
    adb exec-out run-as "$app" cat "files/$name-94.png" > "proof94/$name.png"
    test -s "proof94/$name.png"
  done
  adb exec-out run-as "$app" cat files/heat-proof.json >proof94/heat-proof.json
  adb exec-out run-as "$app" cat files/studio98.txt |tee proof94/studio98.txt
  adb exec-out run-as "$app" cat files/sync36.txt |tee proof94/sync36.txt
  test "$(grep -Fc 'Longest audio interval' proof94/sync36.txt)" = 2
  test "$(grep -Fc 'Mic   ' proof94/sync36.txt)" = 2
  ! grep -E 'Audio ends early|Check audio continuity' proof94/sync36.txt || exit 1
fi
