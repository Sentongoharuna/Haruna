'use strict';
const CornerUI=(()=>{
 const el=id=>document.getElementById(id);
 const setup='Connect the flashed VL53L8CH board by USB. Keep it fixed and aim it at a flat, matte wall beside the corner.';
 let mode='off',source='USB · offline',cal=null,bg=null,grid=null,buffer=[],last=null,held=false,count=0,lastAt=0;
 const stage={off:0,opening:0,wall:1,background:2,live:3,review:3};
 function state(label,detail){
   el('status').textContent=label;el('detail').textContent=detail;el('source').textContent=source;
   document.querySelectorAll('.stage span').forEach((s,i)=>s.classList.toggle('on',i<=stage[mode]&&mode!=='off'));
   el('connect').textContent=mode==='off'?'Connect sensor':'Disconnect';
   el('hold').disabled=!(last&&['live','review'].includes(mode));
   el('reset').disabled=!['wall','background','live'].includes(mode);
 }
 function clear(){buffer=[];last=null;held=false;count=0;lastAt=0;cal=null;bg=null;grid=null;el('hold').textContent='Hold frame';render()}
 function disconnected(reason){mode='off';source='USB · offline';clear();state('Sensor disconnected',reason||setup)}
 function waiting(){mode='opening';clear();source='USB · connecting';state('Opening USB sensor','Approve USB access on the phone. Waiting for the sensor firmware.')}
 function mappedStart(){mode='wall';clear();source='USB · connected';state('Mapping the relay wall','Keep the board still. Leave the hidden region empty. Collecting 32 wall measurements.')}
 function failed(msg){if(window.Sensor)Sensor.stop();disconnected(msg)}
 function frame(start,d,h){
   if((mode==='wall'&&start!==1)||(['background','live'].includes(mode)&&start!==30)||!['wall','background','live'].includes(mode))return;
   if(d.length!==16||h.length!==16||h.some(r=>r.length!==48))return;
   lastAt=performance.now();
   if(mode==='wall'||mode==='background'){
     buffer.push({d,h});const target=mode==='wall'?32:48;
     render();
     if(buffer.length<target)return;
     try{
       if(mode==='wall'){
         cal=CornerModel.calibrate(buffer);buffer=[];grid=new CornerModel.Grid(cal.wall);
         mode='background';state('Measuring empty background','Leave the hidden region empty for 48 frames. Timing now covers the indirect return.');Sensor.trackingWindow();render();
       }else{
         bg=CornerModel.background(buffer);buffer=[];mode='live';
         state('Waiting for a return','Move the test object into the hidden region.');render();
       }
     }catch(e){failed(e.message+'. Check the wall and reconnect.')}
     return;
   }
   const changed=d.filter((v,i)=>v>0&&Math.abs(v-cal.distances[i])>Math.max(90,cal.distances[i]*.12)).length;
   if(changed>=8){failed('The wall range changed. Secure the board, clear the scene and recalibrate.');return}
   const p=CornerModel.preprocess({d,h},cal,bg);
   accept(grid.locate(p.h,p.sn));
 }
 function accept(result){lastAt=performance.now();count++;if(held)return;last={...result,id:count};displayResult()}
 function displayResult(){
   if(!last)return;
   state(held?'Held measurement':last.estimate?'Position estimated':'Insufficient signal',
     held?'Both plots show the same held frame. Resume to see the next measurement.':
     last.estimate?'The return across multiple wall zones supports the position shown below.':'The measured return does not resolve one position. Check the target, wall and ambient light.');
   render();
 }
 function canvas(id){
   const c=el(id),r=c.getBoundingClientRect(),d=Math.min(devicePixelRatio||1,2);
   c.width=Math.round(r.width*d);c.height=Math.round(r.height*d);const g=c.getContext('2d');g.scale(d,d);
   g.font='10px monospace';return {g,w:r.width,h:r.height};
 }
 function plot(id,xt,yt,xMax,yMax,xMin=0){
   const {g,w,h}=canvas(id),left=id==='trace'?41:29,top=12,bottom=h-22,right=w-11;
   const X=x=>left+(x-xMin)/(xMax-xMin)*(right-left),Y=y=>bottom-y/yMax*(bottom-top);
   g.strokeStyle='#29394d';g.fillStyle='#b8c7d9';g.lineWidth=1;
   for(const x of xt){g.beginPath();g.moveTo(X(x),top);g.lineTo(X(x),bottom);g.stroke();g.textAlign='center';g.fillText(String(x),X(x),bottom+15)}
   for(const y of yt){g.beginPath();g.moveTo(left,Y(y));g.lineTo(right,Y(y));g.stroke();g.textAlign='right';g.fillText(y>=1000?(y/1000).toFixed(1)+'k':String(y),left-4,Y(y)+3)}
   return {g,X,Y,left,top,right,bottom};
 }
 function render(){
   const calibrating=(mode==='wall'||mode==='background')&&buffer.length>0;
   if(calibrating){
     const {h}=buffer[buffer.length-1],signal=Array(128).fill(0),offset=mode==='wall'?1:30;
     for(const row of h)row.forEach((v,b)=>signal[b+offset]+=Math.max(0,v));
     draw(cal?.wall,{signal,points:[],estimate:null,used:16,id:buffer.length});
     el('traceTitle').textContent='Raw calibration return';
     el('zone').textContent='Receiving 16 / 16 zones';
     el('position').textContent=buffer.length+' / '+(mode==='wall'?32:48)+' complete frames';
   }else{
     draw(cal?.wall,last);
     el('traceTitle').textContent='Reflected-light signal';
   }
 }
 function draw(wall,sample){
   const m=plot('map',[-2,-1,0,1,2],[0,1,2],2.25,2.7,-2.25), a=m.g;
   if(wall)for(const p of wall){a.fillStyle='#c0c6d1';a.fillRect(m.X(p[0])-1.6,m.Y(0)-2,3.2,3.2)}
   if(sample){for(const [x,z,weight] of sample.points){a.fillStyle='rgba(88,212,230,'+(.25+.45*weight)+')';a.beginPath();a.arc(m.X(x),m.Y(z),2,0,7);a.fill()}
     if(sample.estimate){const [x,z]=sample.estimate; a.strokeStyle='#f6cb80';a.fillStyle='#ffd17f';a.beginPath();a.arc(m.X(x),m.Y(z),8,0,7);a.stroke();a.beginPath();a.arc(m.X(x),m.Y(z),3.5,0,7);a.fill()}}
   const peak=Math.max(1,...(sample?.signal||[])),scale=10**Math.floor(Math.log10(peak)),ceil=Math.ceil(peak/scale)*scale;
   const t=plot('trace',[0,32,64,96,127],[0,ceil/2,ceil],127,ceil),b=t.g;
   if(sample){b.beginPath();sample.signal.forEach((v,i)=>i?b.lineTo(t.X(i),t.Y(v)):b.moveTo(t.X(i),t.Y(v)));
     b.strokeStyle='#70e0dd';b.lineWidth=1.6;b.stroke();b.lineTo(t.right,t.bottom);b.lineTo(t.left,t.bottom);b.closePath();b.fillStyle='rgba(77,194,197,.13)';b.fill()}
   el('frame').textContent='Frame '+(sample?sample.id:'—');el('zone').textContent='Contributing zones '+(sample?sample.used+' / 16':'—');
   el('position').textContent=sample?.estimate?'Lateral '+sample.estimate[0].toFixed(2)+' m   ·   From wall '+sample.estimate[1].toFixed(2)+' m':sample?'Position unresolved':'Waiting for measurements';
 }
 el('connect').onclick=()=>{if(mode==='off'){waiting();Sensor.connect()}else{Sensor.stop();disconnected()}};
 el('reset').onclick=()=>{waiting();Sensor.connect()};
 el('close').onclick=()=>Sensor.closeTool();
 el('hold').onclick=()=>{if(!last)return;held=!held;el('hold').textContent=held?'Resume':'Hold frame';if(held)displayResult();else{last=null;render();state('Waiting for next frame','The next measurement will update both plots.')}};
 window.addEventListener('resize',render);
 setInterval(()=>{if(mode==='live'&&lastAt&&performance.now()-lastAt>2200){last=null;held=false;el('hold').textContent='Hold frame';render();state('Signal interrupted','Waiting for another complete sensor frame.');lastAt=0}},350);
 disconnected();return {waiting,mappedStart,disconnected,frame,draw};
})();
window.CornerUIReady=true;
