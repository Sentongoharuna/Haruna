#!/usr/bin/env bash
set -euo pipefail
adb shell locksettings set-disabled false
adb shell settings put secure lock_screen_lock_after_timeout 0
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure immersive_mode_confirmations confirmed
sleep 25
pkg=com.sentongoharuna.pulse.camera75
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
if [[ -d /tmp/du-speech-en15 ]]; then
  tar cf - -C /tmp du-speech-en15 | adb shell -T run-as "$pkg" sh -c "'mkdir -p no_backup && cd no_backup && tar xf -'"
fi
adb shell -T run-as "$pkg" sh -c "'cat > no_backup/du.pcm'" < /tmp/du.pcm
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera75)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
trap 'adb logcat -d -s Private75 AndroidRuntime DU28 | tail -110' EXIT
timeout 240s adb shell am instrument -w -e duCheck calls75 "$runner" | tee /tmp/result
grep -F "OK (1 device tests)" /tmp/result
