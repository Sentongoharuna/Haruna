import os
import subprocess
import tempfile
import unittest
from pathlib import Path

class Certificate(unittest.TestCase):
    def test_verify(self):
        with tempfile.TemporaryDirectory() as directory:
            work=Path(directory)
            def issue(name):
                subprocess.run(['openssl','req','-new','-x509','-newkey','ec','-pkeyopt','ec_paramgen_curve:P-256',
                    '-nodes','-days','3','-subj','/CN=du.test','-addext','subjectAltName=DNS:du.test',
                    '-keyout',name+'.key','-out',name+'.pem'],cwd=work,capture_output=True,check=True)
            issue('good')
            issue('other')
            def check(host='du.test',key='good.key',trusted=True):
                env=os.environ.copy()
                env['SSL_CERT_FILE']=str(work/('good.pem' if trusted else 'other.pem'))
                return subprocess.run(['bash',Path(__file__).resolve().with_name('certificate.sh'),'check',host,
                    work/'good.pem',work/key],capture_output=True,env=env).returncode
            self.assertEqual(check(),0)
            self.assertNotEqual(check(host='other.test'),0)
            self.assertNotEqual(check(key='other.key'),0)
            self.assertNotEqual(check(trusted=False),0)
