"""Validate widget metadata, unique previews and fallbacks without launcher access."""
from pathlib import Path
from xml.etree import ElementTree as ET
import hashlib
import struct

main = Path(__file__).resolve().parents[1] / 'app/src/main'
key = '{http://schemas.android.com/apk/res/android}'
seen = set()
providers = set()
for receiver in ET.parse(main/'AndroidManifest.xml').iter('receiver'):
    for meta in receiver.iter('meta-data'):
        if meta.get(key+'name') != 'android.appwidget.provider':
            continue
        name = receiver.attrib[key+'name']
        stem = 'preview_' + name[1:].lower()
        info = ET.parse(main/'res'/(meta.attrib[key+'resource'][1:] + '.xml')).getroot()
        assert info.attrib[key+'previewLayout'] == '@layout/' + stem, name
        assert info.attrib[key+'previewImage'] == '@drawable/' + stem, name
        layout = ET.parse(main/'res/layout'/(stem+'.xml')).getroot()
        assert layout[0].attrib[key+'src'] == info.attrib[key+'previewImage'], name
        data = (main/'res/drawable-nodpi'/(stem+'.png')).read_bytes()
        w,h = struct.unpack('>II',data[16:24])
        assert data.startswith(b'\x89PNG') and w >= 600 and h >= 300 and len(data)>12000, name
        signature = hashlib.sha256(data).digest()
        assert signature not in seen, name
        seen.add(signature)
        providers.add(name)
assert len(providers) == 39
print(len(providers),'widget previews with distinct layouts and fallback images')
