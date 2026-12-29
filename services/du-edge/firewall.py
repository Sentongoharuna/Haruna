#!/usr/bin/env python3
"""Own only specific IPv4 rules. Preserve OCI platform, forwarding and SSH rules."""
import ipaddress
import json
from pathlib import Path
import re
import subprocess
import sys

DENY = ('0.0.0.0/8','10.0.0.0/8','100.64.0.0/10','127.0.0.0/8','169.254.0.0/16',
        '172.16.0.0/12','192.168.0.0/16','198.18.0.0/15','224.0.0.0/3','168.63.129.16/32')
NET = '10.84.19.0/24'

def policy(uplink,public,private):
    if not re.fullmatch('[A-Za-z0-9][A-Za-z0-9_.-]{0,14}',uplink) or uplink in ('lo','du0'):
        raise ValueError('invalid VNIC')
    pub,local=map(ipaddress.IPv4Address,(public,private))
    if not pub.is_global or pub.is_multicast or not any(local in ipaddress.ip_network(net) for net in ('10.0.0.0/8','192.168.0.0/16','172.16.0.0/12')):
        raise ValueError('invalid Oracle mapping')
    if local in ipaddress.ip_network(NET):
        raise ValueError('VPN subnet collision')
    rules=[]
    def add(chain,match,target,table='filter'):
        rules.append((table,chain,(match+' -m comment --comment du-edge -j '+target).split()))
    # Keep calls to the host's public TURN endpoint working from its own VPN.
    for proto,ports in [('tcp','3478,5349'),('udp','3478,49160:50159')]:
        match=f'-p {proto} -m multiport --dports {ports}'
        add('INPUT',f'-i {uplink} -d {local} {match}','ACCEPT')
        add('PREROUTING',f'-i du0 -s {NET} -d {pub} {match}',f'DNAT --to-destination {local}','nat')
        add('INPUT',f'-i du0 -s {NET} -d {local} {match} -m conntrack --ctstate DNAT','ACCEPT')
    add('INPUT',f'-i {uplink} -d {local} -p udp --dport 51820','ACCEPT')
    add('INPUT','-i du0','DROP')
    add('FORWARD','-i du0 -m conntrack --ctstate INVALID','DROP')
    for net in (*DENY, str(pub)+'/32'):
        add('FORWARD',f'-i du0 -d {net}','DROP')
    add('FORWARD',f'-i du0 -o {uplink} -s {NET}','ACCEPT')
    add('FORWARD',f'-i {uplink} -o du0 -d {NET} -m conntrack --ctstate ESTABLISHED,RELATED','ACCEPT')
    add('FORWARD','-i du0','DROP')
    add('FORWARD','-o du0','DROP')
    add('POSTROUTING',f'-s {NET} -o {uplink}','MASQUERADE','nat')
    return rules

def apply(rules,up):
    # Insert from the end so the final order is deterministic, including after a restart.
    for table,chain,rule in reversed(rules):
        cmd=['/usr/sbin/iptables','-w','5','-t',table]
        check=subprocess.run(cmd+['-C',chain]+rule,stderr=subprocess.DEVNULL)
        if check.returncode not in (0,1):
            raise RuntimeError('firewall unavailable')
        if check.returncode==0:
            subprocess.run(cmd+['-D',chain]+rule,check=True)
        if up:
            subprocess.run(cmd+['-I',chain,'1']+rule,check=True)

if __name__=='__main__':
    if sys.argv[1:] not in (['up'],['down']):
        raise SystemExit('expected up or down')
    apply(policy(**json.loads(Path('/etc/du-edge/network.json').read_text())),sys.argv[1]=='up')
