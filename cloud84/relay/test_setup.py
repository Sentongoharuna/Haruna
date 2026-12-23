import tempfile,unittest
from pathlib import Path
from configure import render,write_new

class RelayConfig(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root=Path(tmp.name)
        for name in ['cert','key']:
            (self.root/name).touch()
    def config(self,private='10.0.1.5',public='8.8.8.8',secret='a'*64):
        return render('relay.example.org',public,private,str(self.root/'cert'),str(self.root/'key'),secret)
    def test_nat(self):
        text=self.config()
        for line in ['listening-ip=10.0.1.5','relay-ip=10.0.1.5','external-ip=8.8.8.8/10.0.1.5','use-auth-secret','no-cli','tls-listening-port=5349']:
            self.assertIn(line,text.splitlines())
        self.assertNotIn('@',text)
    def test_direct(self):
        text=self.config(None)
        self.assertNotIn('external-ip=',text)
        self.assertIn('relay-ip=8.8.8.8',text)
    def test_rejections(self):
        for option in [dict(private='127.0.0.1'),dict(public='10.0.0.1'),dict(private='8.8.4.4'),dict(secret='short'),dict(public='224.0.0.1')]:
            with self.assertRaises(ValueError):
                self.config(**option)
    def test_no_overwrite(self):
        path=self.root/'config'
        write_new(path,self.config())
        self.assertEqual(path.stat().st_mode & 0o777,0o600)
        with self.assertRaises(FileExistsError):
            write_new(path,'test')

if __name__=='__main__':
    unittest.main()
