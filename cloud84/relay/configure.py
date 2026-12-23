"""Prepare a private coturn file without modifying any service or cloud resource."""
import argparse
import ipaddress
import os
from pathlib import Path
import re

PRIVATE = [ipaddress.IPv4Network(n) for n in ('10.0.0.0/8','172.16.0.0/12','192.168.0.0/16')]

def render(host, public, private, cert, key, secret):
    address = ipaddress.IPv4Address(public)
    if not address.is_global or address.is_multicast or address.is_reserved:
        raise ValueError('A public unicast IPv4 address is required')
    if not re.fullmatch(r'(?=.{1,253}$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\.)+[a-zA-Z]{2,63}',host) and host != str(address):
        raise ValueError('Use a DNS hostname or the assigned public IP')
    local = ipaddress.IPv4Address(private) if private else address
    if private and not any(local in network for network in PRIVATE):
        raise ValueError('Use the RFC1918 address assigned to this VM')
    if not re.fullmatch('[0-9a-fA-F]{64,128}', secret):
        raise ValueError('DU_RELAY_SECRET must contain 64 to 128 hexadecimal characters')
    for path in (cert,key):
        if not re.fullmatch('/[a-zA-Z0-9._/-]+',path) or not Path(path).is_file():
            raise ValueError('Provide absolute paths to existing certificate and key files')
    if Path(cert).samefile(key):
        raise ValueError('Certificate and key must be distinct files')
    fields = dict(HOST=host.lower(), BIND=str(local), SECRET=secret, CERT=cert, KEY=key,
                  MAPPING=f'external-ip={address}/{local}' if private else '')
    text = Path(__file__).with_name('turnserver.conf.in').read_text()
    for name,value in fields.items():
        text = text.replace('@'+name+'@',value)
    return text

def write_new(path, text):
    fd = os.open(path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    with os.fdopen(fd, 'w') as f:
        f.write(text)

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['host','public','cert','key','output']:
        parser.add_argument(name)
    parser.add_argument('--private-ip', help='Oracle VNIC IPv4 address for one-to-one NAT')
    args=parser.parse_args()
    try:
        write_new(args.output,render(args.host,args.public,args.private_ip,args.cert,args.key,
                                     os.environ.get('DU_RELAY_SECRET','')))
    except (ValueError,OSError) as error:
        parser.error(str(error))
