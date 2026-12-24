from pathlib import Path
import numpy as np
import subprocess as sp,json
def frames(i,source):
 g=Path(f"Probe{i}/graph").read_text()
 b=sp.check_output(["ffmpeg","-v","error","-filter_complex_threads","2","-f","lavfi","-i",source,"-filter_complex",g,"-map","[graded]","-threads","2","-frames:v","3","-pix_fmt","gbrp16le","-f","rawvideo","-"])
 return np.frombuffer(b,dtype='<u2').reshape(3,3,180,320).astype(float)
grey="color=gray:s=320x180:r=24,format=yuv420p10le"
plate=frames(11,grey)
for i in range(8):
 a=frames(i,grey)
 diff=np.abs(a[1]-a[0]).mean()
 print(i, "change",diff, "average offset",a.mean()-plate.mean(),"std",a.std(),flush=True)
 assert (diff>0)==(i<4) and abs(a.mean()-plate.mean())<500 and a.std()>100
v=frames(8,grey)[0,0]
print("vignette centre and edge",v[90,160],v[1,1])
assert v[90,160]==plate[0,0,90,160] and v[1,1]<v[90,160]*0.8
s="testsrc2=s=320x180:r=24,format=yuv420p10le"
base=frames(11,s)
blur=np.abs(frames(9,s)-base)
print("blur centre and edge",blur[:,:,80:100,150:170].mean(),blur[:,:,:40,:].mean())
assert blur[:,:,80:100,150:170].mean()<10 and blur[:,:,:40,:].mean()>100
black=grey.replace("gray","black")
assert np.array_equal(frames(10,black),frames(11,black))
glow=frames(10,s)-base
print("halo mean change G B R",glow.mean(axis=(0,2,3)))
assert glow[:,2].mean()>glow[:,1].mean()
for i,r in enumerate(["24000/1001","24","25","30000/1001","30","50","60000/1001","60"],12):
 g=Path(f"Probe{i}/graph").read_text()
 sp.run(["ffmpeg","-y","-v","error","-filter_complex_threads","2","-f","lavfi","-i",s.replace("r=24,","r=24:d=1,"),"-filter_complex",g,"-map","[graded]","-threads","2","-fps_mode:v","passthrough","-enc_time_base:v","1:"+r.split('/')[0],"-c:v","prores_ks","-profile:v","3","-pix_fmt","yuv422p10le","probe.mov"],check=True)
 j=json.loads(sp.check_output(["ffprobe","-v","error","-show_streams","-of","json","probe.mov"]))["streams"][0]
 print(r,j['avg_frame_rate'],j['color_space'],j['color_transfer'],j['color_primaries'])
 assert j['avg_frame_rate']==(r if '/' in r else r+'/1')
