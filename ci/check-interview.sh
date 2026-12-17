#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera42
mkdir -p interview-evidence
save27(){
  for filename in $(adb shell run-as "$pkg" ls files/evidence27 | tr -d '\r'); do
    [[ "$filename" =~ ^[a-zA-Z0-9._-]+$ ]] || continue
    adb exec-out run-as "$pkg" cat "files/evidence27/$filename" > "interview-evidence/$filename"
  done
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. interview-evidence/ || true
  adb logcat -d -s DU27 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > interview-evidence/log.txt || true
}
trap save27 EXIT
timeout 90s adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera42)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 17m adb shell am instrument -w -e duCheck interview27 "$runner" | tee interview-evidence/instrumentation.txt
grep -F 'OK (3 device tests)' interview-evidence/instrumentation.txt
