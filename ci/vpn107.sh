#!/usr/bin/env bash
# Test only. No traffic forwarding, persistent server, provider account or user profile.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=com.sentongoharuna.pulse.camera90
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
umask 077
sudo install -d -m 700 /etc/wireguard
wg genkey | sudo install -m 600 /dev/stdin /etc/wireguard/du107.key
sudo cat /etc/wireguard/du107.key | wg pubkey > "$RUNNER_TEMP/test-server.pub"
echo 'Installing temporary peer on emulator'
adb shell -T "run-as $app sh -c 'cat > files/test-server.pub'" < "$RUNNER_TEMP/test-server.pub"
echo 'Preparing test interface'
sudo ip link add du107 type wireguard
trap 'sudo ip link del du107; sudo unlink /etc/wireguard/du107.key' EXIT
sudo ip addr add 192.0.2.1/32 dev du107
echo 'Setting test peer key'
sudo wg set du107 listen-port 51909 private-key /etc/wireguard/du107.key
echo 'Starting test peer'
sudo ip link set du107 up
sudo ip route add 192.0.2.2/32 dev du107
python3 - <<'PY' &
import socket
s=socket.socket(socket.AF_INET,socket.SOCK_DGRAM)
s.bind(("192.0.2.1",51910))
s.settimeout(90)
msg,addr=s.recvfrom(64)
assert msg==b'DU Android emulator' and addr[0]=='192.0.2.2'
s.sendto(b'DU peer acknowledged',addr)
print('Received test datagram through WireGuard')
PY
server=$!
timeout 95s adb shell am instrument -w -e duCheck vpn107 "$runner" >vpn-result.log &
test_pid=$!
for i in {1..40};do
  if adb shell run-as "$app" test -s files/test-client.pub;then break;fi
  sleep 1
done
if ! adb shell run-as "$app" test -s files/test-client.pub;then cat vpn-result.log; exit 1;fi
echo "Connecting emulator peer"
client=$(adb exec-out run-as "$app" cat files/test-client.pub)
sudo wg set du107 peer "$client" allowed-ips 192.0.2.2/32
wait "$test_pid"
cat vpn-result.log
if ! grep -F "OK (1 device tests)" vpn-result.log; then
  adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" || true
  adb logcat -d -s AndroidRuntime GoBackend WireGuard/GoBackend |tail -50
  exit 1
fi
wait "$server"
echo 'Verified profile, Android approval, widget start, handshake, round trip and widget stop'
