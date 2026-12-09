// Instrumentation-only optical bench fixture. The board status stays labelled.
globalThis.cornerBench=(()=>{
 const span=Array.from({length:16},(_,i)=>i);
 const angles=i=>[(i%4-1.5)*Math.PI/16,(Math.floor(i/4)-1.5)*Math.PI/16];
 const dist=span.map(i=>{const [x,y]=angles(i);return Math.round(820*Math.hypot(1,Math.tan(x),Math.tan(y)))});
 const first=dist.map(mm=>Math.round(mm/37.475)-1);
 const patch=span.map(i=>{const [x,y]=angles(i);return [-.82*Math.tan(x),.82*Math.tan(y),0]});
 function frame(kind,x=.48,z=.91){
   const h=span.map(i=>Array.from({length:48},(_,k)=>{
      if(kind==='wall')return Math.round(20+900*Math.exp(-.5*((k-first[i])/1.4)**2));
      if(kind==='background'||kind==='weak')return 20;
      const delay=Math.hypot(x-patch[i][0],patch[i][1],z)/.03747405725;
      return Math.round(20+360*Math.exp(-.5*((k+29-first[i]-delay)/1.1)**2));
   }));
   return {d:dist,h};
 }
 function feed(kind,n=1,x=.48){const f=frame(kind,x);for(let i=0;i<n;i++)CornerUI.frame(kind==='wall'?1:30,f.d,f.h)}
 function label(){document.getElementById('source').textContent='BENCH TEST'}
 function start(){CornerUI.mappedStart();label()}
 return {frame,feed,start,label};
})();
