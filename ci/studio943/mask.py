import numpy as np,subprocess
g=open("graph15").read().split(",split=2[aBloom]")[0].replace("split=4[o0]","split=4[i0]").replace(";[e0]lut3d=file=./l0.cube:interp=tetrahedral,format=gbrp[c0]",";[i0]lutrgb=r=0:g=0:b=0[o0];[e0]lutrgb=r=255:g=255:b=255[c0]")+",extractplanes=g[graded]"
x=subprocess.check_output(['ffmpeg','-v','error','-filter_complex_threads','2','-f','lavfi','-i','testsrc2=size=640x360:rate=20:duration=1','-filter_complex',g,'-map','[graded]','-pix_fmt','gray','-f','rawvideo','-'])
data=np.frombuffer(x,dtype='uint8').reshape((-1,360,640))
assert len(data)==20
for a in [0,7,19]:
 y,w=np.indices((360,640))
 m=data[a]
 print(a,m[15,15],m[180,320],m.min(),m.max(),round((w*m).sum()/m.sum()/640,3),round((y*m).sum()/m.sum()/360,3))
 assert m[15,15]==0
 assert abs(float(m.max())-{0:255,7:153,19:78}[a])<=3
