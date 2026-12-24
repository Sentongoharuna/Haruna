import subprocess,numpy as np,os
rng=np.random.default_rng(44)
base=np.full((24,192,320),108,dtype=float)
for i,f in enumerate(base):f[:,30+i*7:60+i*7]=196
noisy=np.rint(base+rng.normal(0,3,base.shape)).astype(np.uint8)
def apply(inp,*args):
 g=subprocess.check_output(['java','-cp',os.environ['CP'],'Metric15',*map(str,args)]).decode()
 raw=np.empty((len(inp),288,320),dtype=np.uint8)
 raw[:,:192]=inp
 raw[:,192:]=128
 out=subprocess.check_output(['ffmpeg','-v','error','-filter_complex_threads','2','-f','rawvideo','-s','320x192','-pix_fmt','yuv420p','-r','24','-i','-','-filter_complex',g,'-map','[graded]','-pix_fmt','yuv420p','-f','rawvideo','-'],input=raw.tobytes())
 a=np.frombuffer(out,dtype=np.uint8).reshape((-1,288,320))[:,:192].astype(float)
 assert len(a)==len(inp)
 return a
stats=[]
for opt in [[],['Noise',28,'Motion guard',80]]:
 a=apply(noisy,*opt)
 err=a-base
 stats.append(np.sqrt(np.mean(err[:,:,260:]**2)))
 print('Temporal',opt,'static RMSE',np.sqrt(np.mean(err[:,:,260:]**2)),'trailing RMSE',np.sqrt(np.mean([e[:,30+i*7-3:30+i*7]**2 for i,e in enumerate(err)])))
assert stats[1]<stats[0]
overshoot=[]
for k in [0,60,100]:
 out=apply(base,'Sharp',90,'Guard',k)
 overshoot.append(float(np.max(out-196)))
 print('Edge guard',k,'peak overshoot',np.max(out-196),'undershoot',np.max(108-out))
assert overshoot[0]>overshoot[1]>=overshoot[2]
b=np.zeros_like(noisy)
b[:,:,:100]=22;b[:,:,100:220]=126;b[:,:,220:]=228
for size in [1,3]:
 for tone in [0,100]:
  a=apply(b,'Grain',22,'Grain size',size,'Grain tone',tone)
  print('Grain',size,tone,'sigma', *(round(a[:,:,x:x+80].std(),2) for x in [5,120,230]),'spatial difference',round(np.diff(a[:,:,120:200],axis=2).std(),2),'temporal difference',round(np.diff(a[:,:,120:200],axis=0).std(),2))

  if tone==100: assert a[:,:,5:85].std()<a[:,:,120:200].std() and a[:,:,230:310].std()<a[:,:,120:200].std()
