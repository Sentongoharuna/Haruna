#!/usr/bin/env bash
# Disposable local network only. No client packets can reach an external host.
set -euo pipefail
umask 077
test "$(id -u)" = 0
cd "$(dirname "$0")"
install -d -m700 /etc/wireguard
work=$(mktemp -d /etc/wireguard/ducheck.XXXXXXXX)
phone=phone-$$
gate=gateway-$$
web=web-$$
cleanup(){
    for node in "$phone" "$gate" "$web"; do ip netns del "$node" || true; done
    find "$work" -type f -delete
    rmdir "$work/profiles" "$work"
}
trap cleanup EXIT
for n in "$phone" "$gate" "$web";do ip netns add "$n"; ip -n "$n" link set lo up;done
ip -n "$gate" link add wan0 type veth peer name net0 netns "$web"
ip -n "$gate" link add underlay type veth peer name radio netns "$phone"
assign(){
    ip -n "$1" address add "$3" dev "$2"
    ip -n "$1" link set "$2" up
}
assign "$gate" wan0 203.0.113.1/24
assign "$web" net0 203.0.113.2/24
assign "$web" net0 169.254.169.254/32
assign "$gate" underlay 9.9.9.9/24
assign "$phone" radio 9.9.9.10/24
ip -n "$gate" route add 169.254.169.254/32 dev wan0
ip netns exec "$gate" sysctl -qw net.ipv4.ip_forward=1
dir=$work/profiles
python3 du_vpn.py init "$dir" 9.9.9.9 wan0
for n in 2 3 4;do python3 du_vpn.py add "$dir" "$n";done
test "$(stat -c %a "$dir/DU-2.conf")" = 600
test "$(stat -c %a "$dir/du0.conf")" = 600
if python3 du_vpn.py add "$dir" 2 2>/dev/null;then exit 1;fi
ip netns exec "$gate" nft -f "$dir/du0.nft"
iface(){
    ip -n "$1" link add du0 type wireguard
    wg-quick strip "$2" > "$work/stripped"
    ip netns exec "$1" wg setconf du0 "$work/stripped"
    assign "$1" du0 "$3"
}
iface "$gate" "$dir/du0.conf" 10.84.19.1/24
iface "$phone" "$dir/DU-2.conf" 10.84.19.2/32
ip -n "$phone" route add default dev du0
check(){ ip netns exec "$phone" ping -q -c 1 -W 3 "$1" >/dev/null; }
check 203.0.113.2
echo 'Authenticated tunnel, forward, source NAT and return traffic OK'
if check 169.254.169.254 || check 10.84.19.1;then exit 1;fi
echo 'Cloud metadata and gateway-local traffic blocked'
for n in 3 2;do
    python3 du_vpn.py revoke "$dir" "$n"
    wg-quick strip "$dir/du0.conf" > "$work/stripped"
    ip netns exec "$gate" wg syncconf du0 "$work/stripped"
    if [[ "$n" == 3 ]];then check 203.0.113.2;fi
done
if check 203.0.113.2;then exit 1;fi
test "$(ip netns exec "$gate" wg show du0 peers|wc -l)" = 1
echo 'Only selected devices were revoked, revoked client cannot forward'
