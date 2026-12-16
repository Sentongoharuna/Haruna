#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera30
mkdir -p detail-evidence
save28(){
  for filename in $(adb shell run-as "$pkg" ls files/evidence28 | tr -d '\r'); do
    [[ "$filename" =~ ^[a-zA-Z0-9._-]+$ ]] || continue
    adb exec-out run-as "$pkg" cat "files/evidence28/$filename" > "detail-evidence/$filename"
  done
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. detail-evidence/ || true
  adb logcat -d -s DU28 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > detail-evidence/log.txt || true
}
trap save28 EXIT
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera30)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 17m adb shell am instrument -w -e duCheck detail28 "$runner" | tee detail-evidence/instrumentation.txt
grep -F 'OK (5 device tests)' detail-evidence/instrumentation.txt
