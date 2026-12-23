#!/usr/bin/env bash
set -euo pipefail
mkdir -p voice-evidence
app=com.sentongoharuna.pulse.camera87
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 24
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera87)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 235s python3 -u ci/peer87.py >voice-evidence/peer.txt 2>&1 &
pid=$!
trap 'set +e; if test -f /tmp/turn85.log; then grep -E "ALLOCATE|CREATE_PERMISSION|permission|allocation|relay addr|network error|session.*closed|ERROR|WARNING" /tmp/turn85.log |tail -40; adb logcat -d |grep -Ei "TurnPort|TurnServer|RelayPort|TURN allocate|PortAllocator" | grep -vEi "cred|pass|secret" | tail -16; fi; cat voice-evidence/peer.txt; kill "$pid" 2>/dev/null || true; adb logcat -d -s AndroidRuntime |tail -45' EXIT
for i in $(seq 1 50);do test ! -s /tmp/du84.peer || break;sleep 1;done
test -s /tmp/du84.peer
adb shell "run-as $app mkdir -p files"
adb shell -T "run-as $app sh -c 'cat > files/test-peer84'" </tmp/du84.peer
set +e
timeout 218s adb shell am instrument -w -e duCheck continuity87 "$runner" | tee voice-evidence/camera.txt
for name in CallWide CallNarrow; do
  adb exec-out run-as "$app" cat "files/$name-87.png" >"voice-evidence/$name.png" || true
done
adb exec-out run-as "$app" cat files/extra87.txt >voice-evidence/result.txt
set -e
cat voice-evidence/result.txt
grep -F 'OK (1 device tests)' voice-evidence/camera.txt
wait "$pid"
grep 'PASS' voice-evidence/peer.txt
