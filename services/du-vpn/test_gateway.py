import unittest
from unittest.mock import patch
import tempfile
from pathlib import Path
import du_vpn as du


class Gateway(unittest.TestCase):
    def test_settings(self):
        for ip, name in [('127.0.0.1','eth0'), ('10.1.1.1','eth0'), ('224.0.0.1','eth0'),
                         ('9.9.9.9','lo'),('9.9.9.9','eth0\nfoo'),('9.9.9.9','du0')]:
            with self.assertRaises(ValueError):
                du.validate(ip, name)

    def test_slots(self):
        with tempfile.TemporaryDirectory() as d, patch('du_vpn.wg',side_effect=['secret','public','one','one-pub','two','two-pub']):
            folder = Path(d)/'profiles'
            du.init(folder, '9.9.9.9', 'ens3')
            du.change(folder, 'add', 2)
            du.change(folder, 'add', 20)
            self.assertNotIn('secret', (folder/'DU-2.conf').read_text())
            for n in (1, 2, 255):
                with self.assertRaises(ValueError):
                    du.change(folder, 'add', n)
            du.change(folder, 'revoke', 2)
            self.assertFalse((folder/'DU-2.conf').exists())
            self.assertIn('two-pub', (folder/'du0.conf').read_text())
            self.assertNotIn('one-pub', (folder/'du0.conf').read_text())
            self.assertEqual((folder/'DU-20.conf').stat().st_mode & 0o777, 0o600)
