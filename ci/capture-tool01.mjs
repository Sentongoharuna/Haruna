import { readFileSync, writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
const chrome = spawn('google-chrome', ['--headless','--no-sandbox','--enable-unsafe-swiftshader','--use-angle=swiftshader','--autoplay-policy=no-user-gesture-required','--remote-debugging-port=9227','--user-data-dir=/tmp/du-corner-capture','about:blank'],{stdio:'ignore'});
try {
 let tab;
 for(let i=0;i<60&&!tab;i++){try{tab=(await (await fetch('http://localhost:9227/json/list')).json()).find(t=>t.type==='page')}catch{} if(!tab)await new Promise(r=>setTimeout(r,250))}
 assert(tab,'Chrome did not start');
 const ws=new WebSocket(tab.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
 let seq=0;const pending=new Map();ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)pending.get(m.id)?.(m)};
 async function cdp(method,params={}){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method,params}));const response=await result;assert(!response.error,JSON.stringify(response));return response.result}
 await cdp('Emulation.setDeviceMetricsOverride',{width:832,height:1230,deviceScaleFactor:1.5,mobile:false});
 async function evalJS(expression){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true,timeout:35000}}));const m=await result;assert(!m.error&&!m.result.exceptionDetails,JSON.stringify(m));return m.result.result.value}
 const palette=':root{--page:#0F1B3D;--card:#19294F;--ink:#FFFFFF;--muted:#FFFFFF;--line:#53698E;--accent:#D0B06F;--gap:8px;--radius:18px;--target:48px;--type:13px}';
 const css=readFileSync('app/src/main/assets/workflow_camera_tools.css','utf8');
 const html=readFileSync('app/src/main/assets/spatial_scene.html','utf8').replace('<body>','<body data-corner>').replace('</style>','</style><style>'+palette+css+'</style>');
 await evalJS("window.Output={pickAssembly(){},cancelAssembly(){},saveAssembly(){}}");
 await evalJS('document.open();document.write('+JSON.stringify(html)+');document.close()');
 // Generated from the checked-in pipe-paving test photo using a horizontal crop.
 await evalJS(`(() => {
  if(stageTiles.length!==4||stageTiles.some(({button,canvas,status})=>
    !button.getBoundingClientRect().height||!canvas.getBoundingClientRect().height||!(status.textContent.includes('Waiting')||status.textContent.includes('Example'))))
   throw Error('The four waiting screens must be visible before loading a clip');
 })()`);
 await evalJS("if(getComputedStyle(el('video')).display!=='none'||el('emptySource').hidden)throw Error('Empty video drew a stretched player');if(getComputedStyle(document.querySelector('.tool-layout')).gridTemplateColumns.split(' ').length!==2)throw Error('Expanded tool did not make two columns')");
 await evalJS(`(async()=>{for(let i=0;i<100&&!Number(el('capturePresentation').dataset.points);i++) await new Promise(r=>setTimeout(r,50));
  if(Number(el('capturePresentation').dataset.points)<24)throw Error('Example did not reconstruct');
  el('capturePresentation').scrollIntoView({block:'center'})})()`);
 const panels=[];
 for(const [index,part] of ['Photo-A','Photo-B','Feature-Matches','Point-Cloud'].entries()){
  await evalJS("document.querySelectorAll('[data-lesson]')["+index+"].click();new Promise(r=>setTimeout(r,160))");
  panels.push(await evalJS("el('presentationCanvas').toDataURL()"));
  const shot=await cdp('Page.captureScreenshot',{format:'png'});
  writeFileSync('Tool-01-Lesson-'+part+'.png',Buffer.from(shot.data,'base64'));
 }
 assert.equal(new Set(panels).size,4);
 await evalJS(`(async()=>{el('usePresentation').click();for(let i=0;i<160&&!report;i++)await new Promise(r=>setTimeout(r,50));
  if(!report||!el('save')||el('save').disabled||points.length<24)throw Error('Build example did not produce exportable points');
  el('capturePresentation').scrollIntoView({block:'center'});await new Promise(r=>setTimeout(r,180));
  if(el('presentationKind').textContent!=='Example reconstruction')throw Error('Panel did not follow the build');})()`);
 const built=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Lesson-Built.png',Buffer.from(built.data,'base64'));
 const fixture=readFileSync('ci/tool01-paving-sample.mp4').toString('base64');
 await evalJS(`(async()=>{
  const until=async f=>{for(let i=0;i<160&&!f();i++)await new Promise(r=>setTimeout(r,40));if(!f())throw Error(msg.textContent)};
  const dt=new DataTransfer();
  dt.items.add(new File([Uint8Array.from(atob('${fixture}'),ch=>ch.charCodeAt(0))],'paving-demo.mp4',{type:'video/mp4'}));
  el('file').files=dt.files;
  el('file').dispatchEvent(new Event('change'));
  await until(()=>!left.disabled);
  left.click();
  seek.value=400;
  seek.dispatchEvent(new Event('input'));
  await until(()=>!right.disabled);
  await until(()=>el('guide').textContent.includes('quick matches'));
  await buildScene();
  if(el('workspace').hidden||comparison.hidden||points.length<24)throw Error('Comparison did not open');
  await new Promise(requestAnimationFrame);
  return points.length;
 })()`);
 await evalJS(`(() => {
  const buttons=[...el('processSteps').querySelectorAll('button')];
  const colors=['rgb(89, 216, 255)','rgb(195, 150, 255)','rgb(255, 191, 87)','rgb(89, 246, 174)'];
  buttons.forEach((button,i)=>{
   button.click();
   if(el('reconstructionProcess').dataset.stage!==button.dataset.stage||
      button.getAttribute('aria-pressed')!=='true'||
      getComputedStyle(button).borderTopColor!==colors[i]||
      getComputedStyle(button).color!=='rgb(255, 255, 255)')throw Error('Stage palette or selection is incorrect');
  });
  showStage('depth');
 })()`);
 await evalJS("if(el('sceneAnalysis').parentElement.id!=='analysisWide'||!el('sceneAnalysis').open)throw Error('Expanded analysis did not use the capture column')");
 await evalJS("showStage('final');el('choosePoint').click();yaw=.25;pitch=.12;paintStage();window.foldTrace=process.selectedMatch");
 await cdp('Emulation.setDeviceMetricsOverride',{width:399,height:931,deviceScaleFactor:2,mobile:true});
 await evalJS("(async()=>{await new Promise(requestAnimationFrame);syncWideSources();if(process.stage!=='final'||process.selectedMatch!==window.foldTrace||yaw!==.25||pitch!==.12||!el('wideSources').hidden)throw Error('Fold discarded the active reconstruction view')})()");
 await cdp('Emulation.setDeviceMetricsOverride',{width:832,height:1230,deviceScaleFactor:1.5,mobile:false});
 await evalJS("(async()=>{await new Promise(requestAnimationFrame);syncWideSources();if(process.stage!=='final'||process.selectedMatch!==window.foldTrace||yaw!==.25||el('wideSources').hidden)throw Error('Unfold discarded the active reconstruction view')})()");
 await evalJS("showStage('depth')");
 const size=(await cdp('Page.getLayoutMetrics')).cssContentSize;
 const screen=await cdp('Page.captureScreenshot',{format:'png',captureBeyondViewport:true,
  clip:{x:0,y:0,width:832,height:Math.ceil(size.height),scale:1}});
 writeFileSync('Tool-01-Comparison.png',Buffer.from(screen.data,'base64'));
 await evalJS("showStage('matches');if(!process.selectedMatch)el('choosePoint').click();window.beforeFold=points.length;window.scrollTo(0,0)");
 await evalJS("el('reconstructionProcess').scrollIntoView({block:'start'})");
 const wide=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Unfolded.png',Buffer.from(wide.data,'base64'));
 await cdp('Emulation.setDeviceMetricsOverride',{width:399,height:931,deviceScaleFactor:2,mobile:true});
 await evalJS("if(getComputedStyle(document.querySelector('.tool-layout')).gridTemplateColumns.split(' ').length!==1||points.length!==window.beforeFold)throw Error('Folded layout lost the compact column or result');showStage('matches');el('reconstructionProcess').scrollIntoView({block:'start'})");
 await evalJS(`(() => {
  const boxes=stageTiles.map(({canvas})=>canvas.getBoundingClientRect());
  if(Math.abs(el('stageMonitor').getBoundingClientRect().top)>2||
     boxes.some(box=>box.top<0||box.bottom>innerHeight||box.width<85||box.height<28)||
     boxes[0].top!==boxes[1].top||boxes[0].top>=boxes[2].top)throw Error('Folded previews must stay above scrolled content in a 2 by 2 grid');
 })()`);
 const folded=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Folded.png',Buffer.from(folded.data,'base64'));
 await evalJS("if(el('sceneAnalysis').parentElement.id!=='analysisInline')throw Error('Compact analysis did not return below the stages');setMode('coverage');document.getElementById('workspace').scrollIntoView({block:'start'})");
 const compact=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Coverage.png',Buffer.from(compact.data,'base64'));
 for(const [stage,name] of [['sources','Sources'],['matches','Matches'],['depth','Depth'],['final','Final-3D']]){
  await evalJS("showStage("+JSON.stringify(stage)+");document.getElementById('reconstructionProcess').scrollIntoView({block:'start'})");
  if(stage==='final'){
   const spot=await evalJS("processCanvas.scrollIntoView({block:'center'});JSON.stringify({x:processCanvas.getBoundingClientRect().x+40,y:processCanvas.getBoundingClientRect().y+35,yaw})");
   const position=JSON.parse(spot);
   await cdp('Input.dispatchMouseEvent',{type:'mousePressed',button:'left',buttons:1,clickCount:1,x:position.x,y:position.y});
   await cdp('Input.dispatchMouseEvent',{type:'mouseMoved',button:'left',buttons:1,x:position.x+36,y:position.y+5});
   await cdp('Input.dispatchMouseEvent',{type:'mouseReleased',button:'left',buttons:0,clickCount:1,x:position.x+36,y:position.y+5});
   if(await evalJS('yaw')===position.yaw)throw Error('The final-stage canvas did not rotate');
   const pinchX=position.x+70, pinchY=position.y+8;
   const beforeZoom=await evalJS("el('zoom').valueAsNumber");
   await cdp('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:pinchX-16,y:pinchY,id:1},{x:pinchX+16,y:pinchY,id:2}]});
   await cdp('Input.dispatchTouchEvent',{type:'touchMove',touchPoints:[{x:pinchX-29,y:pinchY,id:1},{x:pinchX+29,y:pinchY,id:2}]});
   await cdp('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]});
   if(await evalJS("el('zoom').valueAsNumber")<=beforeZoom)throw Error('Pinch did not zoom the orbit');
   await evalJS("el('reconstructionProcess').scrollIntoView({block:'start'})");
  }
  const image=await cdp('Page.captureScreenshot',{format:'png'});
  writeFileSync('Tool-01-'+name+'.png',Buffer.from(image.data,'base64'));
 }
 for(const [stage,toggle,name] of [['depth','coverageOverlay','Sample-Coverage'],['final','orbitEvidence','Match-Quality']]){
  await evalJS('showStage('+JSON.stringify(stage)+');el('+JSON.stringify(toggle)+').click();el("reconstructionProcess").scrollIntoView({block:"start"})');
  const image=await cdp('Page.captureScreenshot',{format:'png'});
  writeFileSync('Tool-01-'+name+'.png',Buffer.from(image.data,'base64'));
 }
 await evalJS("showStage('matches');el('sceneAnalysis').open=true;el('sceneAnalysis').scrollIntoView({block:'start'})");
 const analysis=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Analysis.png',Buffer.from(analysis.data,'base64'));
 await evalJS("el('clipAssembly').open=true;el('clipAssembly').scrollIntoView({block:'start'});if(el('clipAssembly').hidden)throw Error('Missing assembly panel')");
 const assembly=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Assembly.png',Buffer.from(assembly.data,'base64'));
 await evalJS("findVideoPairs()");
 await evalJS("el('filmstrip').scrollIntoView({block:'start'})");
 const suggestions=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Frame-Pairs.png',Buffer.from(suggestions.data,'base64'));
 await evalJS(`(async()=>{
  const until=async predicate=>{for(let i=0;i<160&&!predicate();i++)await new Promise(r=>setTimeout(r,30));if(!predicate())throw Error(el('guide').textContent)};
  const images=process.pairData[0].frames.map(frame=>frame.toDataURL());
  let at=0;
  window.Output.preview=()=>{const index=at++;setTimeout(()=>receivePreview(images[Math.min(index,1)],index+1),10)};
  el('live').click();
  await until(()=>!left.disabled);
  left.click();
  await until(()=>Number(el('previewCount').textContent)>=2&&!el('captureAdvice').hidden&&el('captureEvidence').textContent.endsWith('vertical shift'));
  el('liveControls').scrollIntoView({block:'start'});
 })()`);
 const guidance=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Live-Guide.png',Buffer.from(guidance.data,'base64'));
 await evalJS(`(async()=>{
  await new Promise(resolve=>setTimeout(resolve,600));
  if(el('captureB').disabled)throw Error('Photo B did not become available');
  el('captureB').click();
  el('sourceActions').scrollIntoView({block:'center'});
 })()`);
 const photoPair=await cdp('Page.captureScreenshot',{format:'png'});
 writeFileSync('Tool-01-Photo-Pair.png',Buffer.from(photoPair.data,'base64'));

 await evalJS(`(async()=>{
  const until=async f=>{for(let i=0;i<180&&!f();i++)await new Promise(r=>setTimeout(r,30));if(!f())throw Error('Capture desk: '+el('photoStatus').textContent)};
  el('capturePresentation').scrollIntoView({block:'center'});
  await until(()=>el('deskNext').textContent==='Build 3D'&&!el('deskRetake').hidden);
  window.heldFirst=first;el('deskRetake').click();
  await until(()=>live&&el('deskNext').textContent==='Capture B'&&!el('deskNext').disabled);
  if(first!==window.heldFirst||capturedB||points.length)throw Error('Retake changed A or retained stale depth');
  el('deskNext').click();await until(()=>!live&&capturedB&&el('deskNext').textContent==='Build 3D');
  el('deskNext').click();await until(()=>points.length>=24&&el('deskNext').textContent==='Inspect full 3D');
  for(const [i,label,value] of [[1,'Photo split',33],[2,'Feature pair',7],[3,'Orbit angle',50]]){
   document.querySelectorAll('[data-lesson]')[i].click();await until(()=>el('deskLabel').textContent===label);
   el('deskSlider').value=String(value);el('deskSlider').dispatchEvent(new Event('input'));
   await until(()=>el('deskValue').textContent.startsWith(String(value)));
  }
  el('deskNext').click();if(process.stage!=='final'||save.disabled)throw Error('3D inspection or export unavailable');
 })()`);
 ws.close();
}finally{chrome.kill()}
