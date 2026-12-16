#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera27
mkdir -p interview-evidence
save27(){
  adb exec-out run-as "$pkg" tar -cf - -C files/evidence27 . | tar -xf - -C interview-evidence || true
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. interview-evidence/ || true
  adb logcat -d -s DU27 AndroidRuntime MediaCodecVideoRenderer TransformerInternal > interview-evidence/log.txt || true
}
trap save27 EXIT
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell run-as "$pkg" mkdir -p files
adb exec-in run-as "$pkg" sh -c "'cat > files/fixture27.mp4'" </tmp/interview.mp4
adb shell run-as "$pkg" ls -lh files/fixture27.mp4
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera27)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 17m adb shell am instrument -w -e duCheck interview27 "$runner" | tee interview-evidence/instrumentation.txt
grep -F 'OK (1 device tests)' interview-evidence/instrumentation.txt
