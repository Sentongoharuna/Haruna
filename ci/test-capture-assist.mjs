import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {mkdtempSync, readFileSync, writeFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
const dir=mkdtempSync(join(tmpdir(),'du-pair-'));
const chrome=spawn('google-chrome',['--headless','--no-sandbox','--disable-dev-shm-usage','--remote-debugging-port=0','--user-data-dir='+dir,'about:blank'],{stdio:'ignore'});
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
let ws;
try {
 let tab;
 for(let i=0;i<110&&!tab;i++){
  try{const port=readFileSync(join(dir,'DevToolsActivePort'),'utf8').split('\n')[0];
   tab=(await(await fetch('http://127.0.0.1:'+port+'/json/list')).json()).find(t=>t.type==='page')}catch{}
  if(!tab)await sleep(200);
 }
 assert(tab,'Chrome did not open the capture test');ws=new WebSocket(tab.webSocketDebuggerUrl);
 await new Promise((resolve,reject)=>{ws.onopen=resolve;ws.onerror=reject});
 const replies=new Map();let serial=0;
 ws.onmessage=e=>{const msg=JSON.parse(e.data);replies.get(msg.id)?.(msg);replies.delete(msg.id)};
 async function call(method,params={}){
  const id=++serial;const done=new Promise(r=>replies.set(id,r));ws.send(JSON.stringify({method,params,id}));const m=await done;assert(!m.error,JSON.stringify(m.error));return m.result;
 }
 async function js(expression){
  const v=await call('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});
  assert(!v.exceptionDetails,JSON.stringify(v.exceptionDetails));return v.result.value;
 }
 async function until(expression){for(let i=0;i<90;i++){if(await js(expression))return;await sleep(65)}throw Error('Timed out: '+expression+'; '+await js("el('pairState').textContent"))}
 async function shot(name){await js("el('pairCheck').scrollIntoView({block:'center'});el('pairSource').textContent='CONTROLLED PHOTO TEST'");await sleep(80);
  writeFileSync('Tool-01-Assist-'+name+'.png',Buffer.from((await call('Page.captureScreenshot',{format:'png'})).data,'base64'))}
 await call('Emulation.setDeviceMetricsOverride',{width:412,height:880,deviceScaleFactor:1.5,mobile:true});
 const page=readFileSync('app/src/main/assets/spatial_scene.html','utf8').replace('<body>','<body data-corner>');
 await js('window.Output={previewFrame(id){window.nextTicket=id}};document.open();document.write('+JSON.stringify(page)+');document.close()');
 await until("Number(el('capturePresentation').dataset.points)>=24");
 await js(`(async()=>{
  const im=new Image();im.src=el('examplePhotoA').dataset.image;await im.decode();
  const c=document.createElement('canvas');c.width=240;c.height=140;const g=c.getContext('2d');
  window.photoAt=offset=>{g.drawImage(im,0,0,240,140);g.drawImage(im,offset,0,240,140);return c.toDataURL()};
  window.photos=[photoAt(0),photoAt(7),photoAt(-7)];g.fillStyle='#888';g.fillRect(0,0,240,140);photos.push(c.toDataURL());
  window.feed=(index,at)=>{const id=window.nextTicket;window.nextTicket=null;receivePreview(photos[index],at,id)};
  el('live').click()
 })()`);
 async function frame(index,at){await until('Boolean(window.nextTicket)');await js('feed('+index+','+at+')');await until('liveTime==='+at);await until("el('pairCheck').dataset.frameTime==='"+at+"'")}
 await frame(0,1);await js("left.click()");await until("!el('autoB').disabled");await js("el('autoB').click()");assert.equal(await js('autoBEnabled'),true);
 await frame(0,1.6);assert.equal(await js('steadyB.length'),0);
 await frame(3,2.2);assert.match(await js("el('pairState').textContent"),/texture/);assert.equal(await js('steadyB.length'),0);
 await frame(1,2.8);await until("!el('pairReverse').hidden");assert.equal(await js('live&&!capturedB'),true);
 await shot('Direction');await js("el('pairReverse').click()");assert.equal(await js("el('direction').value"),'-1');
 await frame(1,3.4);assert.equal(await js('steadyB.length'),2,await js("JSON.stringify([autoBEnabled,document.hidden,el('pairState').textContent,el('pairShift').textContent,steadyB])"));await shot('Steady');
 await frame(3,4);assert.equal(await js('steadyB.length'),0);
 await frame(1,4.6);await frame(1,5.2);assert.equal(await js('live&&!capturedB'),true);
 await until('Boolean(window.nextTicket)');await js('receivePreview(photos[1],500,window.nextTicket-1)');assert.equal(await js('liveTime'),5.2);
 await frame(1,5.8);await until('!live&&Boolean(capturedB)');assert.equal(await js("el('pairState').textContent"),'B captured after 3 steady readings');
 await shot('Captured');await js("el('capturePresentation').scrollIntoView({block:'center'})");await until("el('deskNext').textContent==='Build 3D' && !el('deskNext').disabled");await js("el('deskNext').click()");
 await until('Boolean(report&&points.length>=24&&!save.disabled)');
 assert.equal(await js('report.direction'),'left');
 console.log(await js("points.length+' exportable points; tested weak texture, reverse travel, stale response, interrupted stability, auto B and build'"));
} finally {ws?.close();chrome.kill()}
