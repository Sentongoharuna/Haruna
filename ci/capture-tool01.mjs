import { readFileSync, writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
const chrome = spawn(process.env.CHROME_BIN || 'google-chrome', ['--headless','--no-sandbox','--enable-unsafe-swiftshader','--use-angle=swiftshader','--autoplay-policy=no-user-gesture-required','--remote-debugging-port=9227','--user-data-dir=/tmp/du-corner-capture-'+process.pid,'about:blank'],{stdio:'ignore'});
try {
 let tab;
 for(let i=0;i<60&&!tab;i++){try{tab=(await (await fetch('http://127.0.0.1:9227/json/list')).json()).find(t=>t.type==='page')}catch{} if(!tab)await new Promise(r=>setTimeout(r,250))}
 assert(tab,'Chrome did not start');
 const ws=new WebSocket(tab.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
 let seq=0;const pending=new Map();ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)pending.get(m.id)?.(m)};
 async function cdp(method,params={}){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method,params}));const response=await result;assert(!response.error,JSON.stringify(response));return response.result}
 await cdp('Emulation.setDeviceMetricsOverride',{width:832,height:1230,deviceScaleFactor:1.5,mobile:false});
 async function evalJS(expression){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true,timeout:35000}}));const m=await result;assert(!m.error&&!m.result.exceptionDetails,JSON.stringify(m));return m.result.result.value}
 let html=readFileSync('app/src/main/assets/corner_sensor.html','utf8');
 for(const file of ['corner_solver.js','corner_display.js']){
   const script=readFileSync('app/src/main/assets/'+file,'utf8');
   html=html.replace('<script src="'+file+'"></script>',()=>'<script>'+script+'</script>');
 }
 await evalJS('document.open();document.write('+JSON.stringify(html)+');document.close()');
 for(let i=0;i<80&&!await evalJS('Boolean(window.CornerUIReady)');i++)await new Promise(r=>setTimeout(r,50));
 assert(await evalJS('Boolean(window.CornerUIReady)'),'Sensor display did not load');
 await evalJS('window.Sensor={connect(){CornerUI.disconnected("No compatible board found. Attach the flashed P-NUCLEO-53L8A1 through its ST-LINK USB port.")},stop(){},trackingWindow(){},closeTool(){}}');
 const input=readFileSync('app/src/androidTest/assets/corner/input.js','utf8');
 await evalJS(input);
 async function shot(name,state){
   assert.equal(await evalJS("document.getElementById('status').textContent"),state);
   const img=await cdp('Page.captureScreenshot',{format:'png'});
   writeFileSync('Tool-01-'+name+'.png',Buffer.from(img.data,'base64'));
 }
 await cdp('Emulation.setDeviceMetricsOverride',{width:790,height:635,deviceScaleFactor:1.5,mobile:false});
 await shot('Disconnected','Sensor disconnected');
 await evalJS("cornerBench.start();cornerBench.feed('wall',12);cornerBench.label()");
 await shot('Wall','Mapping the relay wall');
 await evalJS("cornerBench.feed('wall',20);cornerBench.feed('background',16);cornerBench.label()");
 await shot('Background','Measuring empty background');
 await evalJS("cornerBench.feed('background',32);cornerBench.feed('track');cornerBench.label()");
 await shot('Tracking','Position estimated');
 await evalJS("document.getElementById('hold').click();cornerBench.label()");
 await shot('Held','Held measurement');
 await evalJS("document.getElementById('hold').click();cornerBench.feed('weak');cornerBench.label()");
 await shot('Weak','Insufficient signal');
 const archive=JSON.parse(readFileSync('app/src/androidTest/assets/corner/183.json','utf8'));
 await evalJS("CornerUI.disconnected();document.getElementById('status').textContent='Recorded measurement';document.getElementById('source').textContent='ARCHIVED FRAME';document.getElementById('detail').textContent='Published VL53L8CH capture, frame 183. Both plots were calculated from the stored measurements.'");
 await evalJS('(()=>{const d='+JSON.stringify(archive)+';const result=new CornerModel.Grid(d.wall).locate(d.hist,d.hist.map(r=>r.map(v=>v/12)));CornerUI.draw(d.wall,{...result,id:d.id})})()');
 await shot('Recorded','Recorded measurement');
 console.log('Six operating states and one published frame captured');ws.close();
} finally { chrome.kill(); }
