#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof86
app=com.sentongoharuna.pulse.camera90
if [ "$1" = fold ];then adb shell wm size 1768x2208;else adb shell wm size 1080x1920;fi
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 235s python3 -u ci/peer86.py >proof86/peer.txt 2>&1 &
pid=$!
trap 'set +e; if test -f /tmp/turn85.log; then grep -E "ALLOCATE|CREATE_PERMISSION|permission|allocation|relay addr|network error|session.*closed|ERROR|WARNING" /tmp/turn85.log |tail -40; adb logcat -d |grep -Ei "TurnPort|TurnServer|RelayPort|TURN allocate|PortAllocator" | grep -vEi "cred|pass|secret" | tail -16; fi; cat proof86/peer.txt; kill "$pid" 2>/dev/null || true; adb logcat -d -s DU93proof:I | tee proof86/elapsed.txt; adb logcat -d -s AndroidRuntime |tail -45' EXIT
for i in $(seq 1 50);do test ! -s /tmp/du86.peer || break;sleep 1;done
test -s /tmp/du86.peer
adb shell "run-as $app mkdir -p files"
adb shell -T "run-as $app sh -c 'cat > files/test-peer86'" </tmp/du86.peer
timeout 200s adb shell am instrument -w -e duCheck chat86 "$runner" | tee proof86/camera.txt
grep -F 'OK (1 device tests)' proof86/camera.txt
for name in Thread Connect Widget Compact Standard Transfer Lab Archive Resized Coach Compare Island Favourites;do
  adb exec-out run-as "$app" cat "files/$name-86.png" >"proof86/$name-86.png"
  test -s "proof86/$name-86.png"
done
wait "$pid"
grep -F 'PASS' proof86/peer.txt
