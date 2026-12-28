#!/usr/bin/env bash
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.sentongoharuna.pulse.camera90
test -z "$(adb shell pm list packages "$app")"
adb shell wm dismiss-keyguard
sleep 12
adb install runner/device.apk
adb install runner/test.apk
adb shell run-as "$app" mkdir -p files
bash ci/vpn107.sh
