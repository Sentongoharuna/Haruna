"""Fetch the published Content Authenticity Initiative Android SDK for optional credentials."""
import json,hashlib,os,zipfile,urllib.request,io,pathlib
version='0.1.2'
origin='https://api.github.com/repos/contentauth/c2pa-android/releases/tags/'
def get(url):
    headers={'User-Agent':'DU-Field-Studio'}
    if url.startswith(origin) and os.environ.get('GH_TOKEN'):
        headers['Authorization']='Bearer '+os.environ['GH_TOKEN']
    req=urllib.request.Request(url,headers=headers)
    return urllib.request.urlopen(req,timeout=50).read()
for tag in [version,'v'+version]:
    try:
        info=json.loads(get(origin+tag))
        break
    except urllib.error.HTTPError as e:
        if e.code!=404:raise
else:raise RuntimeError('C2PA SDK release unavailable')
asset=next(a for a in info['assets'] if a['name'].endswith('.aar') and 'debug' not in a['name'].lower())
data=get(asset['browser_download_url'])
digest='sha256:'+hashlib.sha256(data).hexdigest()
assert digest==asset["digest"]=="sha256:9474a58da90aed668ff4ddc5f710832a42b23924d414c2d78003767be3f01d47", 'Published SDK checksum mismatch'
z=zipfile.ZipFile(io.BytesIO(data))
assert 'classes.jar' in z.namelist() and z.testzip() is None
import xml.etree.ElementTree as ET
manifest=ET.fromstring(z.read("AndroidManifest.xml"))
assert manifest.attrib["package"]=="org.contentauth.c2pa" and not manifest.findall("application/provider")
print(asset['name'],digest,[k for k in z.namelist() if k.endswith('.so')])
pathlib.Path('app/libs/contentauth.aar').write_bytes(data)
