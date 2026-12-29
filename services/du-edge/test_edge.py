import argparse
import base64
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch, call
import firewall
import peers
import provision

def key(n):
    return base64.b64encode(bytes([n])*32).decode()

class Agent(unittest.TestCase):
    def result(self,rows):
        return peers.parse({'server':key(1),'peers':rows},key(1))
    def test_keys(self):
        self.assertEqual(self.result([{'slot':2,'key':key(2)}]),{key(2):'10.84.19.2/32'})
        for bad in [key(0),key(1),' ',key(2)+'\n','invalid']:
            with self.assertRaises(ValueError):
                self.result([{'slot':2,'key':bad}])
        for slot in [0,1,255,2.1,True,'3']:
            with self.assertRaises(ValueError):
                self.result([{'slot':slot,'key':key(3)}])
        for slot,n in [(2,4),(4,2)]:
            with self.assertRaises(ValueError):
                self.result([{'slot':2,'key':key(2)},{'slot':slot,'key':key(n)}])
        with self.assertRaises(ValueError):
            peers.parse({'server':key(2),'peers':[]},key(1))
    def test_rotation(self):
        with patch('peers.wg',return_value=key(2)+'\t10.84.19.2/32') as wg:
            peers.reconcile({key(2):'10.84.19.2/32'})
            self.assertEqual(wg.call_count,1)
            peers.reconcile({key(3):'10.84.19.2/32'})
            wg.assert_called_with('set','du0','peer',key(2),'remove','peer',key(3),'allowed-ips','10.84.19.2/32')
            peers.reconcile({})
            wg.assert_called_with('set','du0','peer',key(2),'remove')
    def test_expired(self):
        with tempfile.TemporaryDirectory() as d:
            (Path(d)/'sync').write_text('0'*64)
            with patch.dict('os.environ',CREDENTIALS_DIRECTORY=d),patch('peers.wg',return_value=key(1)), \
                patch('peers.pull',side_effect=[{key(2):'10.84.19.2/32'},TimeoutError(),TimeoutError()]), \
                patch('peers.time.monotonic',side_effect=[0,40,130]),patch('peers.time.sleep',side_effect=[None,None,SystemExit]), \
                patch('peers.reconcile') as apply,patch('sys.stderr'):
                with self.assertRaises(SystemExit):
                    peers.main()
                self.assertEqual(apply.call_args_list,[call({key(2):'10.84.19.2/32'}),call({})])

class Edge(unittest.TestCase):
    def test_firewall(self):
        rules=firewall.policy('ens3','9.9.9.9','10.0.1.4')
        for table,chain,rule in rules:
            self.assertIn('du-edge',rule)
            if chain=='FORWARD':
                self.assertIn('du0',rule)
            if table=='nat':
                self.assertIn(firewall.NET,rule)
        fwd=[rule for _,chain,rule in rules if chain=='FORWARD']
        accept=next(i for i,v in enumerate(fwd) if v[-1]=='ACCEPT')
        for net in firewall.DENY:
            self.assertTrue(any(net in v and v[-1]=='DROP' for v in fwd[:accept]))
        self.assertEqual(sum('DNAT' in v and t=='nat' for t,_,v in rules),2)
        for bad in [('lo','9.9.9.9','10.0.1.4'),('ens3','127.0.0.1','10.0.1.4'),('ens3','9.9.9.9','10.84.19.3')]:
            with self.assertRaises(ValueError):
                firewall.policy(*bad)

    def test_network(self):
        rules=provision.ingress('9.9.9.9')
        self.assertEqual(rules[1:],provision.ingress())
        self.assertEqual(rules[0]['source'],'9.9.9.9/32')
        self.assertEqual(rules[0]['tcpOptions']['destinationPortRange']['min'],22)
        self.assertEqual([rule['udpOptions']['destinationPortRange']['min'] for rule in rules if 'udpOptions' in rule],
                         [3478,49160,51820])
        with self.assertRaises(ValueError):
            provision.ingress('0.0.0.0')

    def test_oci_plan(self):
        with tempfile.TemporaryDirectory() as folder:
            k=Path(folder)/'test.pub'
            k.write_text('ssh-ed25519 test-only')
            args=argparse.Namespace(region='home',ad='zone',admin='9.9.9.9',tenancy='t',
                compartment='c',subnet='s',ssh_public_key=k,confirm_free=False)
            returned=[[{'is-home-region':True,'region-name':'home'}],
                {'vcn-id':'v','prohibit-public-ip-on-vnic':False},{'cidr-blocks':['10.0.0.0/16']},[],
                [{'id':'i','display-name':'Canonical-Ubuntu-24.04-aarch64-1','lifecycle-state':'AVAILABLE'}]]
            with patch('provision.oci',side_effect=returned) as cli:
                provision.run(args)
                self.assertEqual(cli.call_count,5)
                self.assertFalse(any('launch' in c.args or 'create' in c.args for c in cli.call_args_list))
            args.confirm_free=True
            with patch('provision.oci',side_effect=returned+[{'id':'nsg'},None,{'id':'vm'},[]]) as cli:
                provision.run(args)
                launch=cli.call_args_list[-2].args
                self.assertIn('VM.Standard.A1.Flex',launch)
                self.assertIn('50',launch)
                rules=cli.call_args_list[-3].args
                self.assertEqual(json.loads(rules[rules.index('--security-rules')+1]),provision.ingress(args.admin)[:1])
            with patch('provision.oci',side_effect=returned[:4]+[[]]):
                with self.assertRaises(ValueError):
                    provision.run(args)
            args.region='other'
            with patch('provision.oci',side_effect=returned):
                with self.assertRaises(ValueError):
                    provision.run(args)

if __name__=='__main__':
    unittest.main()
