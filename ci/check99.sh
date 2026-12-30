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
if [ "$1" = phone ] || [ "${2:-}" = widgets ];then
  trap 'adb logcat -d -b crash |tail -50' EXIT
  timeout 200s adb shell am instrument -w -e duCheck picker104 "$runner" | tee proof94/layout-test.txt
  grep -F "OK (1 device tests)" proof94/layout-test.txt
  adb exec-out run-as "$app" cat files/picker/layout105.csv | tee proof94/layout105.csv
  test "$(wc -l <proof94/layout105.csv)" = 124
  adb exec-out run-as "$app" cat files/picker/accepted.txt
  mkdir -p proof94/Widgets
  for png in $(adb shell run-as "$app" ls files/picker | tr -d '\r' | grep -E '^preview_[a-z0-9_]+[.]png$');do
    adb exec-out run-as "$app" cat files/picker/"$png" >proof94/Widgets/"$png"
    test "$(stat -c %s "proof94/Widgets/$png")" -gt 1024
  done
  test "$(find proof94/Widgets -name '*.png' | wc -l)" -eq 41
  if [ "${2:-}" = widgets ];then
    # Only the disposable emulator grants the host permission. The app never
    # requests BIND_APPWIDGET in its manifest or on a customer's phone.
    adb shell appwidget grantbind --package "$app"
    trap 'adb shell appwidget revokebind --package "$app" || true' EXIT
    adb shell appops set "$app" GET_USAGE_STATS allow
    timeout 1200s adb shell am instrument -w -e duCheck widgets1071 "$runner" | tee proof94/controls-test.txt
    adb shell appops set "$app" GET_USAGE_STATS default
    if ! grep -F "OK (1 device tests)" proof94/controls-test.txt; then
      adb logcat -d -b crash | tail -50
      adb logcat -d -s DU1074 DUWidget AndroidRuntime | tail -50
      adb exec-out run-as "$app" cat files/control1071/step.txt || true
      echo "::error::$(grep -m3 -E 'Exception|Error|FAIL|crash|WidgetProof1071.kt|Pages1072Proof.kt' proof94/controls-test.txt | cut -c1-2000 | tr '\n' ' ')"
      exit 1
    fi
    adb exec-out run-as "$app" cat files/control1071/actions.txt >proof94/actions.txt
    adb exec-out run-as "$app" cat files/control1071/Control-centre.png >proof94/Control-centre.png
    test "$(grep -c 'accepted$' proof94/actions.txt)" = 41
    test "$(stat -c %s proof94/Control-centre.png)" -gt 1024
    adb exec-out run-as "$app" cat files/control1071/pages.csv >proof94/pages.csv
    test "$(grep -c 'ok,ok,ok$' proof94/pages.csv)" = 41
    adb exec-out run-as "$app" cat files/control1071/buttons.csv >proof94/buttons.csv
    test "$(grep -c ,pass$ proof94/buttons.csv)" = 41
    adb exec-out run-as "$app" cat files/control1071/tools.csv >proof94/tools.csv
    test "$(grep -c ,ok,ok$ proof94/tools.csv)" -ge 259
    mkdir -p proof94/Pages
    adb exec-out run-as "$app" tar cf - -C files/control1071/Pages . | tar xf - -C proof94/Pages
    test "$(find proof94/Pages -name '*.png' | wc -l)" -ge 123
    # Disposable emulator. Exercise launcher onboarding with a missing permission.
    adb shell pm revoke "$app" android.permission.READ_CALENDAR
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$app/com.sentongoharuna.pulse.DevelopUgandaGeneralHubActivity"
    sleep 4
    adb exec-out screencap -p >proof94/Widget-access.png
    adb shell dumpsys activity activities >proof94/first-launch.txt
    grep -E 'ResumedActivity.*WidgetAccess107Activity|topResumedActivity.*WidgetAccess107Activity' proof94/first-launch.txt
    exit 0
  fi
fi
timeout 940s adb shell am instrument -w -e duCheck cinema99 "$runner" | tee proof94/preview.txt
adb logcat -d -s AndroidRuntime Cinema94 DU98 Film961 Recorder |tail -80
for name in Camera Film99 Compact99 Adjust99 Clean99 Sound99 Exposure99 Grade99 Studio992 Colour992 Layers992 Aurora992 Tools992 Restored992 Rings993 Stocks993 LUTs993 Wheel993 Curve993 Scopes993 Touch994 Follow994 Detail995 Focus995 Studio100 Path100 Check100 Clear100 Lens102 Light102 Guide102 Privacy103 Options103 Demo103 Checks104 Engine104 Autumn104 Tone104 Grain104 Lens104 Sync105 Adjust105 Copy105 Sound105 Detail101 Focus101 Capture101 Glass101 Zoom12 Light12 Assist12 Record13 Steady13 Recovery13 Armed13 Report13 Looks14 Capture14 Quick14 Layout14 Moment14 Compare14 Coach15 Frame15 Health15 Timing16 Sync16 Quality102 Bench102 Routes102 Ready103 Density103 Dial103 World103 Radar115 Scope115 Deck104 Camera104 Clock104 Phone104 Speed104 Details104 Internet104 Diagnostics105 Rings105 Orbit107 Tiles106 Sizes106 Picker104_0 Picker104_1 Picker104_2 Picker104_3 Picker104_4 Picker104_5 Picker104_6;do
  adb exec-out run-as "$app" cat "files/$name-94.png" >"proof94/$name.png"
  test "$(stat -c %s "proof94/$name.png")" -gt 1024
done
grep -F 'OK (1 device tests)' proof94/preview.txt
