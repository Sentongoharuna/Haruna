#!/usr/bin/env python3
"""Prepare a single OCI ARM VM in an existing public subnet. Read-only by default."""
import argparse
import ipaddress
import json
from pathlib import Path
import subprocess
import sys

SHAPE = 'VM.Standard.A1.Flex'
NAME = 'du-edge'

def oci(*args):
    result = subprocess.run(['oci',*args,'--output','json'],capture_output=True,text=True)
    if result.returncode:
        raise RuntimeError(result.stderr[:420])
    return json.loads(result.stdout)['data'] if result.stdout.strip() else None

def ingress(admin=None):
    if admin is not None:
        address=ipaddress.IPv4Address(admin)
        if not address.is_global or address.is_multicast:
            raise ValueError('A public SSH administrator IPv4 is required')
    rules=[]
    for protocol,first,last in [('tcp',22,22),('tcp',3478,3478),('tcp',5349,5349),
                                ('udp',3478,3478),('udp',49160,50159),('udp',51820,51820)]:
        if first==22 and admin is None:
            continue
        rules.append({'direction':'INGRESS','source':admin+'/32' if first==22 else '0.0.0.0/0',
                      'protocol':'6' if protocol=='tcp' else '17','sourceType':'CIDR_BLOCK',
                      protocol+'Options':{'destinationPortRange':{'min':first,'max':last}}})
    return rules

def run(a):
    rules=ingress(a.admin)
    key=a.ssh_public_key.read_text().strip()
    if not key.startswith(('ssh-ed25519 ','ssh-rsa ')) or '\n' in key:
        raise ValueError('Supply one SSH public key')
    regions=oci('iam','region-subscription','list','--tenancy-id',a.tenancy)
    if not any(r['is-home-region'] and r['region-name']==a.region for r in regions):
        raise ValueError('Select the tenancy home region')
    def api(*args):
        return oci(*args,'--region',a.region)
    subnet=api('network','subnet','get','--subnet-id',a.subnet)
    vcn=api('network','vcn','get','--vcn-id',subnet['vcn-id'])
    if subnet['prohibit-public-ip-on-vnic'] or any(ipaddress.ip_network(block).overlaps(
        ipaddress.ip_network('10.84.19.0/24')) for block in vcn['cidr-blocks']):
        raise ValueError('Use a public VCN with no DU subnet overlap')
    base=['--compartment-id',a.compartment]
    existing=api('compute','instance','list',*base,'--all')
    if any(i['display-name']==NAME and i['lifecycle-state']!='TERMINATED' for i in existing):
        raise ValueError('A DU instance already exists. Reuse it.')
    images=api('compute','image','list',*base,'--operating-system','Canonical Ubuntu',
        '--shape',SHAPE,'--sort-by','TIMECREATED','--sort-order','DESC','--all')
    image=next((i for i in images if i['display-name'].startswith('Canonical-Ubuntu-24.04-')
        and 'aarch64' in i['display-name'] and i['lifecycle-state']=='AVAILABLE'
        and i.get('compartment-id') is None),None)
    if not image:
        raise ValueError('No compatible Ubuntu 24.04 ARM platform image. No paid fallback.')
    print(a.region,a.ad,SHAPE,'1 OCPU, 6 GB RAM, 50 GB boot, public IPv4',image['display-name'])
    print('Active A1 instances in this compartment:',sum(i['shape']==SHAPE and
          i['lifecycle-state']!='TERMINATED' for i in existing))
    if not a.confirm_free:
        print('Plan only. Verify Always Free eligibility, tenancy usage, networking and zero estimate in OCI.')
        return
    group=api('network','nsg','create',*base,'--vcn-id',subnet['vcn-id'],'--display-name',NAME)
    print('New network security group',group['id'],flush=True)
    api('network','nsg','rules','add','--nsg-id',group['id'],'--security-rules',json.dumps(rules[:1]))
    created=api('compute','instance','launch',*base,'--display-name',NAME,
        '--availability-domain',a.ad,'--shape',SHAPE,'--shape-config','{"ocpus":1,"memoryInGBs":6}',
        '--image-id',image['id'],'--boot-volume-size-in-gbs','50','--subnet-id',a.subnet,
        '--assign-public-ip','true','--nsg-ids',json.dumps([group['id']]),
        '--ssh-authorized-keys-file',str(a.ssh_public_key),'--instance-options',
        '{"areLegacyImdsEndpointsDisabled":true}','--wait-for-state','RUNNING')
    print('Instance',created['id'])
    for nic in api('compute','instance','list-vnics','--instance-id',created['id']):
        print('IPv4',nic['public-ip'],'VNIC',nic['private-ip'])

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('tenancy','region','compartment','subnet','ad','admin'):
        p.add_argument('--'+name,required=True)
    p.add_argument('--ssh-public-key',required=True,type=Path)
    p.add_argument('--confirm-free',action='store_true',help='Only after verifying Always Free and zero cost in this tenancy')
    try:
        run(p.parse_args())
    except (OSError,ValueError,RuntimeError) as error:
        sys.exit(str(error))
