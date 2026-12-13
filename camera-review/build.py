import base64,sys,hashlib
from pathlib import Path
root=Path(__file__).resolve().parent
src=Path(sys.argv[1])
out=Path(sys.argv[2])
html=(root/'compare.html').read_text()
for key,name,checksum in [('x','Photo-Original.jpg','ddb5b54d1c29dce7a880049c6ffecb2eede166af96e789a8c7a4b920f59b491f'),('y','Photo-Stack.jpg','d6d370f324739384a20f3c0c00f8c52f4bfe1bd53a38c7d066656f323ac132e9')]:
 data=(src/name).read_bytes()
 assert hashlib.sha256(data).hexdigest()==checksum, name
 html=html.replace('@@'+key+'@@',base64.b64encode(data).decode('ascii'))
for f in ['timing','review']:
 html=html.replace('@@'+f+'@@',(root/(f+'.js')).read_text())
assert '@@' not in html
out.parent.mkdir(exist_ok=True,parents=True)
out.write_text(html)
print('Checked both original JPEGs and built',out,hashlib.sha256(out.read_bytes()).hexdigest())
