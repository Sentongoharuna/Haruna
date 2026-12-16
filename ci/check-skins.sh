#!/usr/bin/env bash
set -euo pipefail
pkg=com.sentongoharuna.pulse.camera30
mkdir -p skin-evidence
save30(){
  timeout 25s adb pull /sdcard/Pictures/develop.uganda/. skin-evidence/ || true
  adb logcat -d -s DU28 DU_DESIGN AndroidRuntime MediaCodecVideoRenderer TransformerInternal > skin-evidence/log.txt || true
}
trap save30 EXIT
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell setprop debug.hwui.renderer skiagl
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera30)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 17m adb shell am instrument -w -e duCheck skins30 "$runner" | tee skin-evidence/instrumentation.txt
grep -F 'OK (2 device tests)' skin-evidence/instrumentation.txt
