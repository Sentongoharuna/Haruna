#!/usr/bin/env bash
# Only on a fresh dedicated Ubuntu 24.04 VM with SSH-only ingress and trusted TLS files.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
[[ "$EUID" == 0 && "$#" == 5 ]] || { echo 'Usage: sudo bash install.sh relay.domain public-ip private-ip fullchain.pem privkey.pem'; exit 2; }
host=$1; public=$2; private=$3; cert=$4; key=$5
for tool in wg wg-quick iptables turnserver openssl systemctl systemd-analyze flock python3; do command -v "$tool" >/dev/null; done
getent passwd turnserver >/dev/null
for path in /etc/du-edge /opt/du-edge /etc/wireguard/du0.conf /etc/systemd/system/du-{network,turn,peers}.service /etc/sysctl.d/80-du-edge.conf; do
    [[ ! -e "$path" ]] || { echo "Refusing to overwrite $path"; exit 1; }
done
if systemctl is-enabled --quiet coturn || systemctl is-active --quiet coturn || ip link show du0 >/dev/null 2>&1; then
    echo 'A relay or du0 already exists. Stop and review the host.'; exit 1
fi
if { ip -4 route show match 10.84.19.0/24; ip -4 route show root 10.84.19.0/24; } | grep -v '^default ' | grep . >/dev/null; then
    echo 'VPN network overlaps another route'; exit 1
fi
uplink=$(ip -4 route get 1.1.1.1 | awk 'NR==1 {for(i=1;i<NF;i++) if($i=="dev") print $(i+1)}')
ip -4 -o address show dev "$uplink" | awk '{split($4,a,"/");print a[1]}' | grep -Fxq "$private"
getent ahostsv4 "$host" | awk '{print $1}' | grep -Fxq "$public"
bash certificate.sh check "$host" "$cert" "$key"
python3 - "$uplink" "$public" "$private" "$host" "$cert" "$key" <<'PY'
import sys
from firewall import policy
sys.path.insert(0,'../../cloud84/relay')
from configure import render
_,uplink,public,private,host,cert,key=sys.argv
policy(uplink,public,private)
render(host,public,private,cert,key,'0'*64)
PY
install -d -m 700 /etc/wireguard
install -d -m 750 -g turnserver /etc/du-edge
install -d -m 755 /opt/du-edge
install -m 644 peers.py firewall.py /opt/du-edge/
install -m 644 du-{turn,peers,network}.service /etc/systemd/system/
install -m 700 certificate.sh /opt/du-edge/
bash certificate.sh first "$host" "$cert" "$key"
openssl rand -hex 32 > /etc/du-edge/sync
openssl rand -hex 32 > /etc/du-edge/relay
printf '{"uplink":"%s","public":"%s","private":"%s"}\n' "$uplink" "$public" "$private" > /etc/du-edge/network.json
DU_RELAY_SECRET=$(cat /etc/du-edge/relay) python3 ../../cloud84/relay/configure.py "$host" "$public" \
    /etc/du-edge/chain.pem /etc/du-edge/key.pem /etc/du-edge/turn.conf --private-ip "$private"
chgrp turnserver /etc/du-edge/turn.conf
chmod 640 /etc/du-edge/turn.conf
wg genkey > /etc/du-edge/server.key
wg pubkey < /etc/du-edge/server.key > /etc/du-edge/server.pub
{
    printf '[Interface]\nAddress = 10.84.19.1/24\nListenPort = 51820\nPrivateKey = '
    cat /etc/du-edge/server.key
} > /etc/wireguard/du0.conf
install -d -m 755 /etc/systemd/system/wg-quick@du0.service.d
printf '[Unit]\nRequires=du-network.service\nAfter=du-network.service\n' > /etc/systemd/system/wg-quick@du0.service.d/du-network.conf
systemd-analyze verify /etc/systemd/system/du-{network,turn,peers}.service
systemctl daemon-reload
systemctl enable --now du-network.service
systemctl enable --now wg-quick@du0.service du-turn.service
systemctl is-active --quiet du-turn.service
printf 'net.ipv4.ip_forward=1\n' > /etc/sysctl.d/80-du-edge.conf
sysctl -p /etc/sysctl.d/80-du-edge.conf
echo 'Private setup complete. Verify TLS and configure the worker before enabling du-peers.'
