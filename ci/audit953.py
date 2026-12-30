"""Inventory every manifest activity and flag missing source and coaching routes."""
import re, sys, json, xml.etree.ElementTree as ET
from pathlib import Path
base=Path('app/src/main')
tree=ET.parse(base/'AndroidManifest.xml')
ns='{http://schemas.android.com/apk/res/android}'
src=base/'java/com/sentongoharuna/pulse'
pages={}
for el in tree.iter('activity'):
    key=el.get(ns+'name').split('.')[-1]
    label=re.sub(r'(?<=[a-z])(?=[A-Z])',' ',re.sub(r'V?\d+', '', key.replace('DevelopUganda','').replace('Activity','')))
    pages[key]=label
rules=[
("Scanner108","Frame the entire sheet on a dark surface and hold steady. Adjust corners, tap Preview and Enhance, then Save. Open Scans for text, handwriting and JPEG. Choose Documents for layout, insights, PDF editing, books and ID copies. Use Book turns for open spreads. Choose Expenses for receipts, Forms for responses or Review to annotate and sign."),
('Reference1074','Select the appointment date before sharing a draft. For AIS attribution, copy the licence link or open it in your browser. Done returns to the previous screen.'),
('WidgetControl1071','Check each home-screen copy. Refresh to request new readings. Repair returns to the first page and keeps saved settings.'),
('WidgetAccess107','Review access for your widgets. Android asks for each permission group separately. You can change access later in Widget Studio.'),
('Studio112Activity','Select a look and adjust Colour, Frame, Type or Signal. Apply updates this copy. Check new copies to set the picker theme. Reset returns to original styling. Save designs in Library.'),
('JournalEditor111','Set a personal widget name and appearance. Save to update that copy. Enable personal text only on a trusted screen.'),
('Unlock110','Use a biometric or screen lock to restore this widget. Cancelling keeps this copy hidden.'),
('Vpn107','Import your provider’s WireGuard profile once and approve the Android VPN prompt. Tap the widget to switch DU VPN on or off. Check for a recent peer handshake.'),
('TileStudio106','Select a pinned copy. Preview its sizes, adjust the text and surface, then choose Apply. Resize the widget on your home screen.'),
('Network104','The status light follows Android network checks. Compare the link estimates with current traffic across all interfaces.'),
('ReplyDesk104','Confirm the person and DU address before tapping Send. Messages can remain queued while offline.'),
('WidgetStudio104','Choose a widget to preview. Pin a copy, then tap Edit on the installed widget to personalise it.'),
('WorldMonitor103','Choose an area and update schedule. Tap a headline for the source. Saved reports may be out of date.'),
('Private103','Authenticate before capture. Hold a control for help. Keep the installation key and verify exported copies before deleting originals.'),
('Cinema94','Confirm the lens and frame rate, then check exposure and the meter before recording. Review the file in Takes.'),
('Studio943|ColorStudio|ImagingLab','Confirm the source colour profile. Compare a small adjustment with bypass and save a separate copy.'),
('GlassStudio|Settings','Change one setting, check its effect and use Apply to keep it. Review any restart prompt.'),
('GeneralHub|RunSheet|Console','Start in Prepare. Keep a project under Tasks to resume from the next unfinished step.'),
('Message|Chat|Inbox|VoiceNotes|Contacts|Centre','Choose your recipient and verify delivery. Coach uses status information only.'),
('Blocked','Review the blocked list before changing who can reach you.'),
('Backup','Keep the current backup until you have checked a restored copy.'),
('Conference|Meeting','Check access and the microphone before inviting participants. Confirm who can join.'),
('Call|Phone|Dial|DuRing|Incoming','Check voice or video, microphone route and notification access. Test both directions on a locked phone.'),
('Delivery|Proxy|Pair','Verify the destination and available space. Keep the source until you confirm the copy.'),
('Editor|Motion','Keep the original. Preview a short section before applying changes to the whole take.'),
('Monitor|Director|Cut','Verify the connected view and delay before switching sources. Check the active recording indicator.'),
('Stream|Live','Check the uplink, destination and sound with a private test before broadcasting.'),
('Seal|Verified','Keep the unedited original and check its verification report before sharing.'),
('Gallery|Vault|Recovery|Story|Player','Select an original and review picture and sound. Save edits to a new file.'),
('Audio|Interview','Run the microphone check. Listen for room noise and check eye focus before the interview.'),
('Light|Metering|Night','Meter the subject and check highlights. Add light before raising sensitivity.'),
('Health|Thermal|Report','Check temperature, storage and battery trend. Pause heavy effects if heat rises.'),
('Horizon|Steady','Level the horizon, brace your arms and compare a short moving take.'),
('Photo','Check the frame edges, focus on the subject and review sharpness at full size.'),
('Camera|Record|FieldStudio','Choose the lens and verify focus, exposure and sound before recording a short test.'),
('Brand|Newsroom','Verify attribution, usage rights and destination before sharing the finished story.')]
guide={}
for key,label in pages.items():
    guide[key]=next((label+' • '+v for r,v in rules if re.search(r,key)),None)
assert all(guide.values()),[k for k,v in guide.items() if not v]
asset=base/'assets/coach953.json'
if '--generate' in sys.argv:
    asset.write_text(json.dumps(guide,indent=2,ensure_ascii=False)+'\n')
assert json.loads(asset.read_text())==guide
sources={p.name:p.read_text() for p in src.glob('*.kt')}
allcode='\n'.join(sources.values())
classes=set(re.findall(r'\bclass\s+(\w+)',allcode))
assert not set(pages)-classes, sorted(set(pages)-classes)
assert 'LiveCoach.attach(activity)' in sources['DevelopUgandaFivemods8Theme.kt']
for key in ['Incoming91','DuRing76']: assert 'Call controls help' in sources[key+'.kt']
for name in ['icon','roundIcon']: assert tree.find('application').get(ns+name)=='@mipmap/du_camera'
print(len(guide),'activities mapped,',len(sources),'Kotlin files scanned')
for label,pattern in [('Availability assignments',r'\.isEnabled\s*=(?!=)'),('Window dimming',r'setDimAmount\(|\.dimAmount\s*='),('Brightness overrides',r'\.screenBrightness\s*='),('Custom touch handlers',r'override fun onTouchEvent'),('Blocking sleep candidates',r'Thread\.sleep\(')]:
    hits=[(p,i) for p,s in sources.items() for i,line in enumerate(s.splitlines(),1) if re.search(pattern,line)]
    print(label,len(hits))
    if '--detail' in sys.argv: print(' '.join('%s#L%d'%h for h in hits))
