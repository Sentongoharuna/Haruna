"""Build Ubuntu user data locally. Only public provisioning code is embedded."""
from pathlib import Path
import sys

TEMPLATE = r'''#!/bin/bash
# DU VPN on a new, dedicated Ubuntu 24.04 server. Never include keys here.
set -euo pipefail
umask 077
die() { echo "DU VPN: $*" >&2; exit 1; }
[[ $EUID = 0 ]] || die "Run as root on a dedicated server."
source /etc/os-release
[[ $ID = ubuntu && $VERSION_ID = 24.04 ]] || die "Requires Ubuntu 24.04."
exec 9>/run/du-vpn-install.lock
flock -n 9 || die "Installer already running."
for path in /root/du-vpn /etc/wireguard/du0.{conf,nft} /usr/local/sbin/du-vpn-admin; do
    [[ ! -e $path && ! -L $path ]] || die "Existing installation at $path. Refusing to replace keys or configuration."
done
[[ $(sysctl -n net.ipv4.ip_forward) = 0 ]] || die "This host is already forwarding traffic."
if ip link show dev du0 >/dev/null 2>&1; then die "du0 already exists."; fi
[[ -z $(ss -H -lun 'sport = :51820') ]] || die "UDP 51820 already in use."
[[ -z $(ip -4 route show match 10.84.19.0/24 | grep -v ^default || true) &&
   -z $(ip -4 route show root 10.84.19.0/24) ]] || die "VPN subnet overlaps a route."
if command -v ufw >/dev/null && LC_ALL=C ufw status | grep -q '^Status: active'; then
    die "Existing UFW rules require manual forwarding setup. See README."
fi
# The kernel route lookup sends no packets. A NAT host needs an explicit public address.
read -r nic address < <(ip -j -4 route get 1.1.1.1 | python3 -c 'import json,sys
route=json.load(sys.stdin)[0]
print(route["dev"],route["prefsrc"])')
endpoint=${DU_PUBLIC_IPV4:-$address}
tmp=$(mktemp -d /root/du-install.XXXXXXXX)
trap 'rm -f "$tmp/du_vpn.py"; rmdir "$tmp"' EXIT
cat >"$tmp/du_vpn.py" <<'DU_PUBLIC_CODE'
@CODE@
DU_PUBLIC_CODE
python3 -B - "$tmp" "$endpoint" "$nic" <<'DU_CHECK'
import sys
sys.path.insert(0,sys.argv[1])
from du_vpn import validate
try:
    validate(sys.argv[2],sys.argv[3])
except ValueError as e:
    raise SystemExit(f"{e}. Set DU_PUBLIC_IPV4 to the assigned public address on a NAT host.")
DU_CHECK
export DEBIAN_FRONTEND=noninteractive
apt-get -o DPkg::Lock::Timeout=120 update -qq
apt-get -o DPkg::Lock::Timeout=120 install -y --no-install-recommends wireguard-tools nftables
if nft list table inet du_vpn >/dev/null 2>&1; then die "Existing DU firewall table."; fi
[[ -z $(wg show interfaces) ]] || die "Use a dedicated host without other tunnels."
admin=/usr/local/sbin/du-vpn-admin
install -m 700 "$tmp/du_vpn.py" "$admin"
"$admin" init /root/du-vpn "$endpoint" "$nic"
# Forward only between successful firewall installation and interface shutdown.
sed -i '/^PreUp = /a PostUp = sysctl -qw net.ipv4.ip_forward=1\nPreDown = sysctl -qw net.ipv4.ip_forward=0' /root/du-vpn/du0.conf
"$admin" add /root/du-vpn 2
nft -c -f /root/du-vpn/du0.nft
wg-quick strip /root/du-vpn/du0.conf >/dev/null
install -d -m 700 /etc/wireguard/
install -m 600 /root/du-vpn/du0.{nft,conf} /etc/wireguard/
unit=wg-quick@du0.service
rollback() {
    sysctl -qw net.ipv4.ip_forward=0
    systemctl disable --now "$unit" || true
    echo "DU VPN startup failed. Preserved private files under /root/du-vpn." >&2
}
trap rollback ERR
systemctl enable --now "$unit"
systemctl is-active --quiet "$unit"
nft list table inet du_vpn >/dev/null
test "$(wg show du0 listen-port)" = 51820
test "$(wg show du0 public-key)" = "$(cat /root/du-vpn/server.pub)"
test "$(wg show du0 allowed-ips | awk '{print $2}')" = 10.84.19.2/32
test "$(sysctl -n net.ipv4.ip_forward)" = 1
trap - ERR
echo "DU VPN started. Allow inbound UDP 51820. Securely import /root/du-vpn/DU-2.conf on one phone."
echo "Verify a recent handshake, DNS and the exit IP from the phone before relying on the tunnel."
'''


def render():
    code = Path(__file__).with_name("du_vpn.py").read_text()
    if "DU_PUBLIC_CODE" in code:
        raise ValueError("embedded code conflicts with script delimiter")
    return TEMPLATE.replace("@CODE@", code.rstrip())


if __name__ == "__main__":
    sys.stdout.write(render())
