"""Prepare a private coturn config on the relay. Never commit generated files."""
import ipaddress,os,pathlib,sys,re
host,addr,cert,key,output=sys.argv[1:]
assert re.fullmatch(r'[A-Za-z0-9.-]{3,170}',host) and '.' in host
ip=ipaddress.IPv4Address(addr)
assert ip.is_global and not ip.is_multicast
secret=os.environ["DU_RELAY_SECRET"]
assert re.fullmatch('[0-9a-fA-F]{64,128}',secret)
for f in (cert,key):
    assert pathlib.Path(f).is_absolute() and pathlib.Path(f).is_file() and re.fullmatch(r'/[a-zA-Z0-9._/-]+',f)
s=pathlib.Path(__file__).with_name("turnserver.conf.in").read_text()
for name,v in dict(HOST=host,PUBLIC_IPV4=addr,CERT=cert,KEY=key,SECRET=secret).items():
    s=s.replace('@'+name+'@',v)
os.umask(0o077)
with open(output,'x') as f:f.write(s)
