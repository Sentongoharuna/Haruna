import { readFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
const chrome = spawn('google-chrome', ['--headless','--no-sandbox','--enable-unsafe-swiftshader','--use-angle=swiftshader','--autoplay-policy=no-user-gesture-required','--remote-debugging-port=9222','--user-data-dir=/tmp/du-reframe-browser','about:blank'],{stdio:'ignore'});
try {
 let tab;
 for(let i=0;i<60&&!tab;i++){try{tab=(await (await fetch('http://localhost:9222/json/list')).json()).find(t=>t.type==='page')}catch{} if(!tab)await new Promise(r=>setTimeout(r,250))}
 assert(tab,'Chrome did not start');
 const ws=new WebSocket(tab.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
 let seq=0;const pending=new Map();ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)pending.get(m.id)?.(m)};
 async function evalJS(expression){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true,timeout:35000}}));const m=await result;assert(!m.error&&!m.result.exceptionDetails,JSON.stringify(m));return m.result.result.value}
 const html=readFileSync('app/src/main/assets/spherical_reframe.html','utf8');
 await evalJS('document.open();document.write('+JSON.stringify(html)+');document.close()');
 const result=await evalJS(`(async()=>{
 const fixture=document.createElement('canvas');fixture.width=640;fixture.height=320;
 const g=fixture.getContext('2d'),input=fixture.captureStream(15),writer=new MediaRecorder(input,{mimeType:'video/webm'}),data=[];
 writer.ondataavailable=e=>data.push(e.data);const ready=new Promise(r=>writer.onstop=r);
 writer.start();for(let i=0;i<30;i++){g.fillStyle='rgb('+i*7+',80,120)';g.fillRect(0,0,640,320);await new Promise(r=>setTimeout(r,65))}writer.stop();await ready;input.getTracks().forEach(t=>t.stop());
 const dt=new DataTransfer();dt.items.add(new File(data,'fixture.webm',{type:'video/webm'}));file.files=dt.files;file.dispatchEvent(new Event('change'));
 const until=async(fn)=>{for(let i=0;i<150&&!fn();i++)await new Promise(r=>setTimeout(r,50));if(!fn())throw Error(msg.textContent||'Timed out')};await until(()=>!save.disabled);
 const chunks=[];let finished=false;window.Output={begin:()=>true,append:s=>{chunks.push(Uint8Array.from(atob(s),c=>c.charCodeAt(0)));return true},finish:()=>finished=true};
 save.click();await until(()=>rec?.state==='recording');await new Promise(r=>setTimeout(r,600));if(rec.state==='recording')save.click();await until(()=>finished);
 const out=document.createElement('video');out.muted=true;const blob=new Blob(chunks,{type:'video/webm'});out.src=URL.createObjectURL(blob);await until(()=>out.readyState>=1);return [out.videoWidth,out.videoHeight,blob.size]
 })()`);
 assert(result[0]===1280&&result[1]===720&&result[2]>1000,JSON.stringify(result));console.log('Spherical import and 720p WebM export passed:',result);ws.close();
}finally{chrome.kill()}
