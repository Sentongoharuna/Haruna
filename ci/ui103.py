"""Audit the source inventory and check fixed tags, routes and geometry hazards."""
from collections import Counter
import json
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

base = Path('app/src/main')
ns = '{http://schemas.android.com/apk/res/android}'
manifest = ET.parse(base/'AndroidManifest.xml')
files = sorted((base/'java').rglob('*.kt'))
pages = sorted(a.get(ns+'name').split('.')[-1] for a in manifest.iter('activity'))
owners = {}
flags = []
for path in files:
    src = path.read_text()
    for klass in re.findall(r'\bclass\s+(\w+Activity)\b', src):
        if klass in pages:
            owners[klass] = path.name
    for label, pattern in [
        ('window brightness', r'\.screenBrightness\s*=(?!=)'),
        ('window dim', r'\.setDimAmount\('),
        ('custom pointer handler', r'\.setOnTouchListener\s*[({]'),
        ('delayed UI work', r'\.postDelayed\('),
        ('manual hit rectangle', r'getGlobalVisibleRect\(')
    ]:
        for m in re.finditer(pattern, src):
            flags.append((path.name, src.count('\n',0,m.start())+1, label))
layouts = sorted((base/'res').glob('layout*/*.xml'))
small = []
for path in layouts:
    for el in ET.parse(path).iter():
        if not el.tag.endswith(('Button','Switch','SeekBar')): continue
        for axis in ('layout_width','layout_height'):
            value = el.get(ns+axis,'')
            if re.fullmatch(r'\d+dp',value) and 0<int(value[:-2])<48:
                small.append([path.name,el.get(ns+'id',''),axis,value])
art = base/'java/com/sentongoharuna/pulse'
for name, markers in {
    'Quick14':['a.closeCameraTools()', 'layer.setBackgroundColor', 'remove(layer)', 'a.pressStudioRecord()', 'a.tools103()', 'all103()', 'v.quality.stop()', 'density103_'],
    'LiveIsland':['fullMenu103()'],
    'DevelopUgandaCameraActivity':['recordButton.flash103()', 'intent101.cancel()', 'recordButton.queue103(true)'],
    'CameraToolsMenu':['tools_main103','quick?.open()', 'quick?.covers103'],
    'ViewfinderControls':['numberedTools?.reveal()'],
    'Surface1031':['ShutterHead.State.STOP', 'ShutterHead.State.SAVING', '"KEEP"'],
}.items():
    source=(art/(name+'.kt')).read_text()
    if name=='Quick14' and ('DU  ✦' in source or 'private val pin=key' in source):
        sys.exit('Floating shortcut returned')
    for marker in markers:
        if marker not in source: sys.exit('Missing integration in '+name+' / '+marker)
    if name in ('Quick14','Surface1031') and any(x in source for x in ('.screenBrightness=', '.setDimAmount(', 'FLAG_DIM_BEHIND')):
        sys.exit('Camera settings changed the host window')
stats = dict(activities=len(pages), kotlinFiles=len(files), xmlLayouts=len(layouts), smallXmlDimensions=len(small), reviewSites=dict(Counter(f[2] for f in flags)))
print(json.dumps(stats))
if len(sys.argv)>1:
    Path(sys.argv[1]).write_text(json.dumps(dict(summary=stats,activities={p:owners.get(p,'Check generated or inherited activity') for p in pages},reviewSites=flags,smallXmlDimensions=small),indent=2)+'\n')
