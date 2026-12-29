"""Add public ingress to a dedicated DU NSG only after local service checks."""
from provision import ingress,oci,NAME
import argparse,json

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--region',required=True)
    p.add_argument('--nsg',required=True)
    p.add_argument('--confirm-authenticated',action='store_true')
    a=p.parse_args()
    group=oci('network','nsg','get','--nsg-id',a.nsg,'--region',a.region)
    if group['display-name']!=NAME:
        raise SystemExit('Expected a dedicated DU security group')
    rules=ingress()
    if not a.confirm_authenticated:
        print('Plan only',rules)
    else:
        oci('network','nsg','rules','add','--nsg-id',a.nsg,'--security-rules',json.dumps(rules),'--region',a.region)
