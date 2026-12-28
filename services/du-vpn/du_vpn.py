#!/usr/bin/env python3
"""Provision a private DU WireGuard gateway on a dedicated Linux machine."""
import argparse
import fcntl
import ipaddress
import os
from pathlib import Path
import re
import subprocess
import tempfile

PORT = 51820
PREFIX = "10.84.19."
CONFIG = "du0.conf"


def validate(endpoint, uplink):
    ip = ipaddress.IPv4Address(endpoint)
    if not ip.is_global or ip.is_multicast:
        raise ValueError("use the gateway's public unicast IPv4 address")
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_.-]{0,14}", uplink) or uplink in ("lo", "du0"):
        raise ValueError("invalid uplink")


def firewall(uplink):
    # Dedicated host only. Block other forwarding while the gateway is up.
    return f"""table inet du_vpn {{
  chain local {{
    type filter hook input priority -10; policy accept;
    iifname "du0" drop
  }}
  chain forward {{
    type filter hook forward priority -10; policy drop;
    ct state invalid drop
    iifname "du0" ip daddr {{ 0.0.0.0/8, 10.0.0.0/8, 100.64.0.0/10, 127.0.0.0/8, 169.254.0.0/16, 172.16.0.0/12, 192.168.0.0/16, 198.18.0.0/15, 224.0.0.0/3, 168.63.129.16 }} drop
    iifname "du0" oifname "{uplink}" ip saddr {PREFIX}0/24 accept
    iifname "{uplink}" oifname "du0" ip daddr {PREFIX}0/24 ct state established,related accept
  }}
  chain nat {{
    type nat hook postrouting priority srcnat; policy accept;
    ip saddr {PREFIX}0/24 oifname "{uplink}" masquerade
  }}
}}
"""


def wg(action, secret=None):
    return subprocess.run(["wg", action], input=secret, text=True, check=True,
                          stdout=subprocess.PIPE).stdout.strip()


def write(path, data, replace=False):
    with tempfile.NamedTemporaryFile(mode="w", dir=path.parent, delete=False) as f:
        temp = Path(f.name)
        try:
            f.write(data)
            f.flush()
            os.fsync(f.fileno())
            if replace:
                os.replace(temp, path)
            else:
                os.link(temp, path)
        finally:
            temp.unlink(missing_ok=True)


def init(root, endpoint, uplink):
    validate(endpoint, uplink)
    key = wg("genkey")
    root.mkdir(mode=0o700)
    write(root / "endpoint", endpoint)
    write(root / "server.pub", wg("pubkey", key))
    write(root / "du0.nft", firewall(uplink))
    write(root / CONFIG, f"""[Interface]
Address = {PREFIX}1/24
ListenPort = {PORT}
PrivateKey = {key}
PreUp = nft -f /etc/wireguard/du0.nft
PostDown = nft delete table inet du_vpn
""")


def change(root, action, slot):
    if not 2 <= slot <= 254 or action not in ("add", "revoke"):
        raise ValueError("use a slot from 2 to 254")
    if root.is_symlink() or root.stat().st_uid != os.geteuid() or root.stat().st_mode & 0o077:
        raise ValueError("use a private directory you own, mode 0700")
    with (root / "lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        config = root / CONFIG
        text = config.read_text()
        client = root / f"DU-{slot}.conf"
        mark = f"# DU phone {slot}\n"
        if action == "revoke":
            if mark not in text:
                raise ValueError("slot not provisioned")
            old, rest = text.split(mark, 1)
            _, separator, after = rest.partition("# DU phone ")
            write(config, old + separator + after, replace=True)
            client.unlink(missing_ok=True)
            return
        if mark in text or client.exists():
            raise ValueError("slot already in use")
        private = wg("genkey")
        public = wg("pubkey", private)
        address = f"{PREFIX}{slot}/32"
        write(client, f"""[Interface]
PrivateKey = {private}
Address = {address}
DNS = 1.1.1.1, 1.0.0.1
MTU = 1280

[Peer]
PublicKey = {(root / 'server.pub').read_text().strip()}
Endpoint = {(root / 'endpoint').read_text().strip()}:{PORT}
AllowedIPs = 0.0.0.0/0, ::/0
PersistentKeepalive = 25
""")
        write(config, text + mark + f"[Peer]\nPublicKey = {public}\nAllowedIPs = {address}\n", replace=True)


if __name__ == "__main__":
    os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    start = commands.add_parser("init")
    start.add_argument("directory", type=Path)
    start.add_argument("endpoint")
    start.add_argument("uplink")
    for name in ["add", "revoke"]:
        sub = commands.add_parser(name)
        sub.add_argument("directory", type=Path)
        sub.add_argument("slot", type=int)
    args = parser.parse_args()
    try:
        if args.action == "init":
            init(args.directory, args.endpoint, args.uplink)
        else:
            change(args.directory, args.action, args.slot)
    except (OSError, ValueError, subprocess.CalledProcessError) as e:
        parser.error(str(e))
    print("Private files updated. Install or reload the gateway to activate changes.")
