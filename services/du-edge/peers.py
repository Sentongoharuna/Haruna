#!/usr/bin/env python3
"""Outbound-only enrollment for an exclusively managed du0 interface."""
import base64
import json
from pathlib import Path
import os
import re
import subprocess
import sys
import time
import urllib.request

URL = 'https://du-call-network.haruna52.chatgpt.site/vpn-peers'
MAX_STALE = 120

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        raise ValueError('redirect refused')

def validate_key(value):
    if not isinstance(value, str) or not re.fullmatch('[A-Za-z0-9+/]{43}=', value):
        raise ValueError('invalid peer key')
    raw = base64.b64decode(value, validate=True)
    if len(raw) != 32 or not any(raw) or base64.b64encode(raw).decode() != value:
        raise ValueError('invalid peer key')
    return value

def parse(data, server):
    if data.get('server') != server or not isinstance(data.get('peers'), list) or len(data['peers']) > 32:
        raise ValueError('gateway mismatch')
    peers = {}
    for row in data['peers']:
        slot, key = row['slot'], validate_key(row['key'])
        if type(slot) is not int or not 2 <= slot <= 254 or key in peers or key == server:
            raise ValueError('invalid assignment')
        addr = f'10.84.19.{slot}/32'
        if addr in peers.values():
            raise ValueError('duplicate slot')
        peers[key] = addr
    return peers

def pull(token, server):
    if not re.fullmatch('[a-f0-9]{64}',token):
        raise ValueError('invalid gateway credential')
    req = urllib.request.Request(URL, data=b'', headers={'Authorization':'Bearer '+token},method='POST')
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
    with opener.open(req, timeout=7) as reply:
        if reply.status != 200 or reply.headers.get_content_type() != 'application/json':
            raise ValueError('unexpected reply')
        return parse(json.loads(reply.read(16384)),server)

def wg(*args):
    return subprocess.run(['/usr/bin/wg',*args], capture_output=True, text=True, check=True,timeout=5).stdout.strip()

def reconcile(desired):
    old = dict(line.split(None,1) for line in wg('show','du0','allowed-ips').splitlines())
    changes = []
    for key in old.keys() - desired.keys():
        changes += ['peer', validate_key(key), 'remove']
    for key,route in desired.items():
        if old.get(key) != route:
            changes += ['peer',key,'allowed-ips',route]
    if changes:
        wg('set','du0',*changes)

def main():
    token = (Path(os.environ['CREDENTIALS_DIRECTORY'])/'sync').read_text().strip()
    last = None
    while True:
        try:
            server = validate_key(wg('show','du0','public-key'))
            reconcile(pull(token,server))
            last = time.monotonic()
        except Exception as exc:
            print('Gateway synchronization unavailable:',type(exc).__name__,file=sys.stderr,flush=True)
            if last is None or time.monotonic()-last >= MAX_STALE:
                reconcile({})
        time.sleep(10)

if __name__ == '__main__':
    if sys.argv[1:]==['--clear']:
        reconcile({})
    elif len(sys.argv)==1:
        main()
    else:
        raise SystemExit('unexpected option')
