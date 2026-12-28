#!/bin/bash
# Run only in a disposable Ubuntu 24.04 CI job. No route to the public network.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
test "$(id -u)" = 0
test "$(. /etc/os-release && echo "$VERSION_ID")" = 24.04
install -d -m 700 /etc/wireguard
dir=$(mktemp -d /etc/wireguard/du-install-test.XXXXXXXX)
test -n "$dir"
ns="du-install-$$"
cleanup() {
    ip netns del "$ns" || true
    find "$dir" -depth -delete
}
trap cleanup EXIT
ip netns add "$ns"
run() { ip netns exec "$ns" "$@"; }
run ip link add wan0 type dummy
run ip addr add 9.9.9.9/24 dev wan0
run ip link set wan0 up
run ip route add default dev wan0
run sysctl -qw net.ipv4.ip_forward=0
mkdir -p "$dir"/{root,usr/local/sbin,etc,run,bin}
# Substitute private paths, package installation and service management only.
# wg-quick, nft, sysctl and the installer's health checks run in the isolated namespace.
python3 bootstrap.py | sed -e "s|/root/|$dir/root/|g" \
    -e "s|/etc/wireguard/|$dir/etc/wireguard/|g" \
    -e "s|/usr/local/sbin/|$dir/usr/local/sbin/|g" \
    -e "s|/run/du-vpn-install.lock|$dir/run/du-vpn-install.lock|g" > "$dir/user-data.sh"
bash -n "$dir/user-data.sh"
ln -s /bin/true "$dir/bin/apt-get"
ln -s /bin/false "$dir/bin/ufw"
cat > "$dir/bin/systemctl" <<'SERVICE'
#!/bin/bash
set -eu
case "$*" in
    'enable --now wg-quick@du0.service') wg-quick up "$TEST_CONFIG";;
    'is-active --quiet wg-quick@du0.service') wg show du0 listen-port >/dev/null;;
    'disable --now wg-quick@du0.service') wg-quick down "$TEST_CONFIG";;
    *) exit 2;;
esac
SERVICE
chmod 700 "$dir/bin/systemctl"
install_test() {
    run env "PATH=$dir/bin:$PATH" "TEST_CONFIG=$dir/etc/wireguard/du0.conf" bash "$dir/user-data.sh"
}
install_test
test "$(stat -c %a "$dir/root/du-vpn/DU-2.conf")" = 600
test "$(cat "$dir/root/du-vpn/endpoint")" = 9.9.9.9
if install_test; then echo 'Unexpected reinstall'; exit 1; fi
run wg-quick down "$dir/etc/wireguard/du0.conf"
test "$(run sysctl -n net.ipv4.ip_forward)" = 0
if run nft list table inet du_vpn 2>/dev/null; then exit 1; fi
echo 'Isolated bootstrap, service health, overwrite refusal and shutdown OK'
