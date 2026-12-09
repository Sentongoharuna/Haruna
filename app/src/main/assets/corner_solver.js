/* Calibrated confocal time-of-flight backprojection. Coordinates are in metres.
   Each zone observes a separate patch of relay wall. The extra round trip from
   that patch to a trial point predicts the time bin to inspect in that zone. */
'use strict';
const CornerModel = (() => {
  const zones = 16, bins = 48, delayBins = 128, step = 299792458 * 250e-12 / 2;
  const range = n => Array.from({length:n}, (_,i) => i);
  const median = a => {const s=[...a].sort((x,y)=>x-y); return (s[(s.length-1)>>1]+s[s.length>>1])/2};
  const dot=(a,b)=>a.reduce((v,k,i)=>v+k*b[i],0);
  const sub=(a,b)=>a.map((v,i)=>v-b[i]);
  const unit=a=>{const d=Math.hypot(...a); if(d<1e-6)throw Error('Wall geometry is too narrow');return a.map(v=>v/d)};
  const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
  function calibrate(frames) {
    const distances=[],first=[];
    const points=range(zones).map(i=>{
      const mm=frames.map(f=>f.d[i]).filter(d=>d>=120&&d<=2200);
      if(mm.length<frames.length*.85)throw Error('Aim all 16 zones at one matte wall');
      const d=median(mm)/1000;
      if(median(mm.map(v=>Math.abs(v-d*1000)))>30)throw Error('Keep the sensor stationary');
      distances.push(d*1000);
      const profile=range(bins).map(b=>median(frames.map(f=>f.h[i][b])));
      const peak=Math.max(...profile),k=profile.indexOf(peak);
      if(k<1||k>=bins-2||peak<Math.max(5,median(profile)*2))throw Error('Wall return is weak or outside the timing window');
      first.push(k);
      const rad=Math.PI/180*45/4;
      const ray=unit([-Math.tan((i%4-1.5)*rad), Math.tan((Math.floor(i/4)-1.5)*rad),1]);
      return ray.map(v=>v*d);
    });
    const centre=range(3).map(j=>points.reduce((v,p)=>v+p[j]/zones,0));
    const edge=(a,b)=>range(3).map(j=>a.reduce((v,k,i)=>v+points[k][j]-points[b[i]][j],0)/4);
    const side=edge([0,4,8,12],[3,7,11,15]),up=edge([12,13,14,15],[0,1,2,3]);
    if(Math.min(Math.hypot(...side),Math.hypot(...up))<.10)throw Error('Wall patch is too small');
    const ex=unit(side), normal=unit(cross(ex,up)), ey=unit(cross(normal,ex));
    const wall=points.map(p=>[dot(p,ex),dot(p,ey),0]);
    if(Math.max(...points.map(p=>Math.abs(dot(sub(p,centre),normal))))>.045)throw Error('Use one flat wall that fills the sensor view');
    return {wall,first,distances};
  }
  function background(frames) {
    const avg=[],noise=[];
    for(let i=0;i<zones;i++){
      const m=[],s=[];
      for(let b=0;b<bins;b++){
        const a=frames.map(f=>Math.max(0,f.h[i][b])),mean=a.reduce((x,y)=>x+y,0)/a.length;
        m.push(mean);s.push(Math.max(4,Math.sqrt(a.reduce((v,n)=>v+(n-mean)**2,0)/(a.length-1))));
      }
      avg.push(m);noise.push(s);
    }
    return {avg,noise};
  }
  function preprocess(frame,cal,bg) {
    const h=[],sn=[];
    for(let i=0;i<zones;i++){
      const v=new Float32Array(delayBins),s=new Float32Array(delayBins);
      for(let k=0;k<bins;k++){
        const bin=k+29-cal.first[i]; if(bin<15||bin>=delayBins)continue;
        const residual=Math.max(0,frame.h[i][k]-bg.avg[i][k]);
        v[bin]=residual;s[bin]=residual/bg.noise[i][k];
      }
      h.push(v);sn.push(s);
    }
    return {h,sn};
  }
  class Grid {
    constructor(wall) {
      this.wall=wall;
      this.nx=59;this.nz=40;this.ny=11;
      this.lookup=new Uint8Array(this.nx*this.nz*this.ny*zones);
      let n=0;
      for(let ix=0;ix<this.nx;ix++) for(let iz=0;iz<this.nz;iz++) for(let iy=0;iy<this.ny;iy++){
        const x=this.x(ix),z=this.z(iz),y=(iy-5)*.15;
        for(const [wx,wy,wz] of wall)this.lookup[n++]=Math.min(127,Math.round(Math.hypot(x-wx,y-wy,z-wz)/step));
      }
    }
    x(i){return (i-29)*.075}
    z(i){return .12+i*.065}
    locate(h,sn) {
      const signal=Array.from({length:delayBins},(_,b)=>h.reduce((s,row)=>s+row[b],0));
      const evidence=[],usable=[];
      for(let i=0;i<zones;i++){
        const vals=Array.from(sn[i]),peak=Math.max(...vals);
        const baseline=median(vals.slice(15,74)),profile=new Float32Array(delayBins);
        if(peak>=4.5 && peak-baseline>=3){
          for(let b=15;b<delayBins-1;b++){
            const local=(vals[b-1]+2*vals[b]+vals[b+1])/4;
            profile[b]=Math.min(1,Math.max(0,(local-baseline)/Math.max(5,peak*.72)));
          }
          usable.push(i);
        }
        evidence.push(profile);
      }
      const empty={signal,used:usable.length,points:[],estimate:null};
      if(usable.length<5)return empty;
      const scores=[];let best=0,n=0;
      for(let ix=0;ix<this.nx;ix++)for(let iz=0;iz<this.nz;iz++){
        let value=0;
        for(let iy=0;iy<this.ny;iy++){
          let sum=0,votes=0;
          for(const i of usable){const e=evidence[i][this.lookup[n+i]];sum+=e;if(e>.38)votes++}
          n+=zones;if(votes>=Math.max(5,usable.length*.45))value=Math.max(value,sum/usable.length);
        }
        scores.push(value);best=Math.max(best,value);
      }
      if(best<.48)return empty;
      const points=[];
      for(let i=0;i<scores.length;i++)if(scores[i]>=best*.89){
        points.push([this.x(Math.floor(i/this.nz)),this.z(i%this.nz),scores[i]/best]);
      }
      const x=median(points.map(p=>p[0])),z=median(points.map(p=>p[1]));
      // A wide or split solution cannot support a single position marker.
      if(points.length>95||points.some(p=>Math.hypot(p[0]-x,p[1]-z)>.59))return empty;
      return {signal,used:usable.length,points,estimate:[x,z]};
    }
  }
  return {calibrate,background,preprocess,Grid,step};
})();
if(typeof module!=='undefined')module.exports=CornerModel;
