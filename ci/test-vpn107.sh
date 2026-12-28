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
for state in ON OFF; do
    adb exec-out run-as "$app" cat "files/DU-VPN-$state.png" >"DU-VPN-$state.png"
    file "DU-VPN-$state.png" |grep -F "PNG image"
done
