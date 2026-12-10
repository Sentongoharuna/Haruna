import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
const profile = mkdtempSync(join(tmpdir(), 'du-reframe-'));
const chrome = spawn('google-chrome', [
 '--headless', '--no-sandbox', '--disable-dev-shm-usage', '--no-first-run',
 '--enable-unsafe-swiftshader', '--use-angle=swiftshader', '--autoplay-policy=no-user-gesture-required',
 '--remote-debugging-port=0', '--user-data-dir=' + profile, 'about:blank',
], { stdio: ['ignore', 'ignore', 'pipe'] });
let launchError = '';
chrome.stderr.on('data', chunk => { launchError = (launchError + chunk).slice(-4000); });
chrome.on('error', error => { launchError = error.message; });
try {
 let tab;
 for (let attempt = 0; attempt < 120 && !tab && chrome.exitCode === null; attempt++) {
   try {
     const port = Number.parseInt(readFileSync(join(profile, 'DevToolsActivePort'), 'utf8'), 10);
     assert(Number.isInteger(port) && port > 0 && port <= 65535);
     const response = await fetch('http://127.0.0.1:' + port + '/json/list');
     tab = (await response.json()).find(target => target.type === 'page');
   } catch { /* Chrome publishes the port and page target asynchronously. */ }
   if (!tab) await new Promise(resolve => setTimeout(resolve, 250));
 }
 assert(tab, 'Chrome did not start: ' + launchError);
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
} finally {
 chrome.once('close', () => rmSync(profile, { recursive: true, force: true, maxRetries: 3 }));
 chrome.kill();
}
