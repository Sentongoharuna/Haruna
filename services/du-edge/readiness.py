#!/usr/bin/env python3
"""Read-only gateway commissioning checks. Never print keys or peer endpoints."""
import http.client
import json
import subprocess
import sys
import time
from pathlib import Path

WORKER = "du-call-network.haruna52.chatgpt.site"


def worker_status():
    conn = http.client.HTTPSConnection(WORKER, timeout=8)
    try:
        conn.request("POST", "/vpn-peers", b"{}",
                     {"Content-Type": "application/json"})
        # An unconfigured worker returns 404. No credential is sent.
        return conn.getresponse().status
    finally:
        conn.close()


def command(*args):
    return subprocess.check_output(args, text=True, timeout=8,
                                   stderr=subprocess.DEVNULL).strip()


def check(run=command, probe=worker_status, forwarding="/proc/sys/net/ipv4/ip_forward"):
    checks = {}
    for unit in ("du-network", "wg-quick@du0", "du-peers"):
        checks[unit] = run("systemctl", "is-active", unit) == "active"
    checks["ipv4Forward"] = Path(forwarding).read_text().strip() == "1"
    checks["udp51820"] = run("wg", "show", "du0", "listen-port") == "51820"
    checks["workerRequiresAuth"] = probe() == 403
    rows = run("wg", "show", "du0", "latest-handshakes").splitlines()
    now = int(time.time())
    checks["recentHandshake"] = any(
        0 <= now - int(row.split()[1]) <= 180
        for row in rows if len(row.split()) == 2 and row.split()[1].isdigit()
    )
    return checks


if __name__ == "__main__":
    try:
        report = check()
    except (OSError, http.client.HTTPException, subprocess.SubprocessError):
        sys.exit("Gateway check unavailable. Verify local services, permissions and HTTPS.")
    print(json.dumps(report, sort_keys=True))
    sys.exit(0 if all(report.values()) else 1)
