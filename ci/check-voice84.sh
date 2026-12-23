#!/usr/bin/env bash
set -euo pipefail
mkdir -p voice-evidence
app=com.sentongoharuna.pulse.camera86
adb shell wm size 1080x1920
adb shell wm density 400
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 22
adb install -g runner/device.apk
adb install -g runner/test.apk
test -z "$(adb shell pm list packages com.sentongoharuna.callserver)"
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera86)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 235s python3 -u ci/peer84.py >voice-evidence/peer.txt 2>&1 &
pid=$!
trap 'set +e; if test -f /tmp/turn85.log; then grep -E "ALLOCATE|CREATE_PERMISSION|permission|allocation|relay addr|network error|session.*closed|ERROR|WARNING" /tmp/turn85.log |tail -40; adb logcat -d |grep -Ei "TurnPort|TurnServer|RelayPort|TURN allocate|PortAllocator" | grep -vEi "cred|pass|secret" | tail -16; fi; cat voice-evidence/peer.txt; kill "$pid" 2>/dev/null || true; adb logcat -d -s AndroidRuntime |tail -45' EXIT
for i in $(seq 1 50);do test ! -s /tmp/du84.peer || break;sleep 1;done
test -s /tmp/du84.peer
adb shell "run-as $app mkdir -p files"
adb shell -T "run-as $app sh -c 'cat > files/test-peer84'" </tmp/du84.peer
if [[ "${RELAY85:-0}" == 1 ]]; then
  pass=$(openssl rand -hex 16)
  ip=$(ip -4 route get 1.1.1.1 | awk '{for (i=1;i<=NF;i++) if ($i=="src") print $(i+1)}' | head -1)
  test -n "$ip"
  sudo systemctl stop coturn || true
  if ss -ltn | grep -q ':3478 ';then echo 'test listener already occupied';exit 1;fi
  turnserver -n -v --log-file=stdout --userdb=/tmp/du85.db -a --no-cli --no-tls --no-dtls --no-multicast-peers --listening-ip=127.0.0.1 --relay-ip="$ip" --listening-port=3478 --min-port=50010 --max-port=50050 -r du85 -u "du85:$pass" --pidfile=/tmp/du85.pid >/tmp/turn85.log 2>&1 &
  sleep 2
  kill -0 $!
  ss -ltn |grep 3478
  adb shell "toybox nc -w 2 -z 10.0.2.2 3478" || echo 'relay listener preflight did not complete'
  printf %s "$pass" | adb shell -T "run-as $app sh -c 'cat > files/relay85'"
  unset pass
fi
timeout 160s adb shell am instrument -w -e duCheck net84 "$runner" | tee voice-evidence/camera.txt
grep -F 'OK (1 device tests)' voice-evidence/camera.txt
adb exec-out run-as "$app" cat files/LiveCall-85.png >voice-evidence/LiveCall-85.png
adb exec-out run-as "$app" cat files/Incoming-85.png >voice-evidence/Incoming-85.png
adb exec-out run-as "$app" cat files/media85 >voice-evidence/route.txt
adb exec-out run-as "$app" cat files/Log-86.png >voice-evidence/Log-86.png
cat voice-evidence/route.txt
if [[ "${RELAY85:-0}" == 1 ]]; then grep -F "TURN relay" voice-evidence/route.txt; fi
wait "$pid"
grep 'PASS' voice-evidence/peer.txt
