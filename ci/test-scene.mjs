import { readFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
const chrome = spawn('google-chrome', ['--headless','--no-sandbox','--enable-unsafe-swiftshader','--use-angle=swiftshader','--autoplay-policy=no-user-gesture-required','--remote-debugging-port=9222','--user-data-dir=/tmp/du-scene-browser','about:blank'],{stdio:'ignore'});
try {
 let tab;
 for(let i=0;i<60&&!tab;i++){try{tab=(await (await fetch('http://localhost:9222/json/list')).json()).find(t=>t.type==='page')}catch{} if(!tab)await new Promise(r=>setTimeout(r,250))}
 assert(tab,'Chrome did not start');
 const ws=new WebSocket(tab.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
 let seq=0;const pending=new Map();ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)pending.get(m.id)?.(m)};
 async function evalJS(expression){const id=++seq;const result=new Promise(r=>pending.set(id,r));ws.send(JSON.stringify({id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true,timeout:35000}}));const m=await result;assert(!m.error&&!m.result.exceptionDetails,JSON.stringify(m));return m.result.result.value}
 const html=readFileSync('app/src/main/assets/spatial_scene.html','utf8').replace('<body>','<body data-corner>');
 await evalJS('document.open();document.write('+JSON.stringify(html)+');document.close()');
 const fixture=readFileSync('ci/spatial-test.mp4').toString('base64');
 const result=await evalJS(`(async()=>{
 const until=async f=>{for(let i=0;i<150&&!f();i++)await new Promise(r=>setTimeout(r,40));if(!f())throw Error(msg.textContent)};
 const dt=new DataTransfer();dt.items.add(new File([Uint8Array.from(atob('${fixture}'),ch=>ch.charCodeAt(0))],'scene.mp4',{type:'video/mp4'}));
 el('file').files=dt.files;el('file').dispatchEvent(new Event('change'));await until(()=>!left.disabled);left.click();seek.value=400;seek.dispatchEvent(new Event('input'));await until(()=>!right.disabled);await buildScene();
 if(save.disabled)throw Error(JSON.stringify([msg.textContent,v.videoWidth,v.videoHeight,frame.width,frame.height,firstTime,v.currentTime,Array.from(first.slice(0,12)),Array.from(presented.slice(0,12))]));let data='';window.Output={begin:()=>true,append:s=>{data+=atob(s);return true},finish:()=>done('saved')};save.click();
 const referenceZ=points[0][2],initialCount=points.length;
 el('baseline').value='20';await buildScene();if(Math.abs(points[0][2]-referenceZ*.2)>1e-5)throw Error('Metric scaling failed');
 el('step').value='3';await buildScene();if(points.length<=initialCount)throw Error('Dense sampling failed');
 el('view').value='Side';el('view').onchange();if(yaw===0)throw Error('Side view failed');
 el('home').click();if(yaw!==0)throw Error('View reset failed');
 data='';save.click();if(!data.includes('comment units meters')||!data.includes('comment travel_cm 20'))throw Error('Export calibration missing');
 el('baseline').value='';el('step').value='5';await buildScene();data='';save.click();
 const near=points.filter(p=>p[2]>-23).length,far=points.filter(p=>p[2]<-27).length;
 return [points.length,near,far,data.startsWith('ply'),data.includes('element vertex '+points.length),msg.textContent];
 })()`);
 assert(result[0]>50&&result[1]>15&&result[2]>15&&result[3]&&result[4]&&result[5]==='saved',JSON.stringify(result));console.log('Two-depth filmed location and PLY export passed:',result);
 const upgraded=await evalJS(`(async()=>{
  const until=async f=>{for(let i=0;i<200&&!f();i++)await new Promise(r=>setTimeout(r,35));if(!f())throw Error(msg.textContent+' · '+el('guide').textContent)};
  const dt=new DataTransfer();
  dt.items.add(new File([Uint8Array.from(atob('${fixture}'),ch=>ch.charCodeAt(0))],'corner.mp4',{type:'video/mp4',lastModified:1234}));
  el('file').files=dt.files;el('file').dispatchEvent(new Event('change'));
  await until(()=>!left.disabled);left.click();seek.value=400;seek.dispatchEvent(new Event('input'));
  await until(()=>!right.disabled);
  await until(()=>el('guide').textContent.includes('quick matches'));
  const waiting=Object.fromEntries(stageTiles.map(({stage,canvas})=>[stage,canvas.toDataURL()]));
  const built=buildScene();
  await until(()=>building&&process.counts&&el('processProgress').value>0);
  if(el('processProgress').hidden||process.points.length)throw Error('Matching progress appeared out of order');
  if(el('buildMeter').hidden||el('toolReady').hidden!==true||el('buildPercent').textContent!==Math.round(100*el('processProgress').value/el('processProgress').max)+'%')throw Error('Live percent lost the measured row progress');
  if(Number(el('samplesRead').textContent)!==process.counts.checked)throw Error('Live sample counter does not match the processing pass');
  if(el('scanTelemetry').hidden||!process.scanHistory.length||!el('scanVerifiedRate').textContent.endsWith('%'))throw Error('Live scan telemetry missing');
  if(!el('batchActivity').textContent.includes('verified'))throw Error('Batch activity was not visible during matching');
  await until(()=>stageTiles.find(t=>t.stage==='depth').status.textContent.includes('provisional'));
  if(stageTiles.find(t=>t.stage==='matches').canvas.toDataURL()===waiting.matches||
     stageTiles.find(t=>t.stage==='depth').canvas.toDataURL()===waiting.depth)
   throw Error('Concurrent previews did not render verified matches and provisional depth');
  if(!stageTiles.find(t=>t.stage==='final').status.textContent.includes('Building'))
   throw Error('Final preview did not show that it is still processing');
  await built;
  if(!process.scanHistory.some(b=>b.medianDepth>0)||!el('batchActivity').textContent.includes('Median depth'))throw Error('Live estimated depth never appeared');
  assemblyUpdate('working','Assembling two clips',42);
  if(el('assemblyProgress').hidden||el('assemblyProgress').value!==42||el('assemblyCancel').hidden)throw Error('Assembly progress controls did not respond');
  assemblyUpdate('ready','Saved locally',null);
  if(!el('assemblyProgress').hidden||el('assemblySave').hidden)throw Error('Assembly save control did not unlock');
  if(process.scanHistory.length<2||process.scanHistory.reduce((n,b)=>n+b.samples,0)!==process.counts.checked)throw Error('Scan batches do not account for all checked samples');
  if(!el('buildMeter').hidden)throw Error('Completed build still shows the live progress meter');
  if(stageTiles.length!==4||stageTiles.some(t=>t.button.disabled||(t.stage!=='sources'&&t.canvas.toDataURL()===waiting[t.stage])))
   throw Error('All four completed stage previews must coexist with live imagery');
  const beforeSelection=stageTiles.map(t=>t.canvas.toDataURL());
  showStage('sources');
  if(stageTiles.some((t,i)=>t.canvas.toDataURL()!==beforeSelection[i]))
   throw Error('Changing the detail view cleared or replaced another stage preview');
  showStage('depth');
  if(el('workspace').hidden||comparison.hidden||points.length<24)throw Error('Comparison did not open');
  if(process.counts.checked!==process.matches.length+process.counts.unmatched+process.counts.inconsistent)throw Error('Match totals do not reconcile');
  if(process.stage!=='depth'||process.points.length!==points.length)throw Error('Depth stage did not retain the actual output');
  showStage('sources');
  if(!process.frames[1]||process.stage!=='sources')throw Error('Source pair was lost');
  showStage('matches');
  if(!el('processDescription').textContent.includes(process.matches.length+' matched'))throw Error('Missing verified match count');
  if(Number(el('samplesRead').textContent)!==process.counts.checked || el('processMetrics').hidden)throw Error('Instrument counters lost the actual sample count');
  const match=process.matches.find(p=>p[0]>20&&p[1]>20);
  const pane=processCanvas.getBoundingClientRect(),w=process.width,h=process.height;
  const unit=Math.min(processCanvas.clientWidth/(2*w),processCanvas.clientHeight/h);
  selectProcessMatch({clientX:pane.left+(pane.width-2*w*unit)/2+match[0]*unit,
   clientY:pane.top+(pane.height-h*unit)/2+match[1]*unit});
  if(process.selectedMatch!==match||el('processPick').hidden)throw Error('Match inspection did not highlight the sampled point');
  const selectedTrace=process.selectedMatch;
  const tracedIndex=process.matches.indexOf(selectedTrace);
  if(el('pointTrace').hidden||el('traceShift').textContent!==selectedTrace[4]+' px')throw Error('Point trace did not use the real disparity');
  const evidence=selectedTrace[5];
  if(el('traceMargin').textContent!==evidence.margin.toFixed(3)||
     el('traceReturn').textContent!==evidence.returnX+' x / '+evidence.returnY+' y px'||
     !el('traceSimilarity').textContent.endsWith(evidence.similarity.toFixed(3)))throw Error('Selected point lost its measured match evidence');
  showStage('sources');
  if(process.selectedMatch!==selectedTrace||el('pointTrace').hidden)throw Error('Point trace lost its source pair');
  showStage('depth');
  if(process.selectedMatch!==selectedTrace||el('traceDepth').textContent!==(-process.points[tracedIndex][2]).toFixed(2)+' '+process.unit)throw Error('Trace did not explain the corresponding reconstructed depth');
  if(el('processScale').hidden||!el('processMetrics').hidden)throw Error('Depth scale or stage counters ignore the active view');
  const tiles=process.analysis.coverage.source_a_tiles;
  if(tiles.reduce((n,t)=>n+t.checked,0)!==process.counts.checked||
     tiles.reduce((n,t)=>n+t.verified,0)!==process.matches.length||
     Object.values(process.analysis.match_quality).reduce((a,b)=>a+b,0)!==points.length)throw Error('Reported coverage or match bands do not reconcile');
  el('coverageOverlay').click();
  const bounds=processCanvas.getBoundingClientRect(), fit=Math.min(processCanvas.clientWidth/w,processCanvas.clientHeight/h);
  selectProcessMatch({clientX:bounds.left+(bounds.width-w*fit)/2+selectedTrace[0]*fit,
   clientY:bounds.top+(bounds.height-h*fit)/2+selectedTrace[1]*fit});
  const selectedCell=coverageCell(selectedTrace[0],selectedTrace[1],w,h);
  if(process.selectedCell!==selectedCell||coverageCell(process.selectedMatch[0],process.selectedMatch[1],w,h)!==selectedCell||
     !el('diagnosticLegend').textContent.includes(tiles[selectedCell].verified+' of '+tiles[selectedCell].checked))throw Error('Coverage interaction lost the selected cell evidence');
  el('coverageOverlay').click();
  process.selectedMatch=selectedTrace;
  showStage('final');
  const originalOrbit=processCanvas.toDataURL();
  el('orbitEvidence').click();
  if(el('orbitEvidence').getAttribute('aria-pressed')!=='true'||originalOrbit===processCanvas.toDataURL())throw Error('Quality shading did not change the orbit');
  el('orbitEvidence').click();
  if(originalOrbit!==processCanvas.toDataURL())throw Error('Original color mode did not recover');
  if(processPoint()!==process.points[tracedIndex]||processCanvas.dataset.orbit!=='true')throw Error('Final stage lost the linked orbit point');
  el('nextPoint').click();
  if(processPoint()!==process.points[tracedIndex+1])throw Error('Point navigation does not follow the verified samples');

  if(el('processOpenOrbit').hidden||process.stage!=='final')throw Error('Final stage did not expose the orbit');

  if(comparison.width<compareWidth*2||comparison.height<compareHeight*2)throw Error('Comparison raster is not high resolution');
  if(el('guide').dataset.quality!=='good')throw Error('Guide did not mark the verified overlap');
  const rect=comparison.getBoundingClientRect();
  const zoom=Math.min((rect.width-2*comparison.clientLeft)/compareWidth,(rect.height-2*comparison.clientTop)/compareHeight);
  const p=points.find(row=>row[6]>frame.width*.2&&row[7]>frame.height*.2);
  if(!p)throw Error('No match for inspector test');
  inspectMatch({clientX:rect.left+(rect.width-compareWidth*zoom)/2+p[6]*zoom,clientY:rect.top+(rect.height-compareHeight*zoom)/2+p[7]*zoom});
  if(mode!=='coverage'||el('coverageKey').hidden||!el('inspector').textContent.includes('Matched in both views'))throw Error('Coverage or point inspector failed');
  const initialWidth=window.innerWidth;
  Object.defineProperty(window,'innerWidth',{configurable:true,value:399});
  el('comparison').click();
  if(el('splitLabel').hidden)throw Error('Compact divider is unavailable');
  const splitRect=comparison.getBoundingClientRect();
  const splitScale=Math.min((splitRect.width-2*comparison.clientLeft)/compareWidth,(splitRect.height-2*comparison.clientTop)/compareHeight);
  splitDrag=7;
  moveSplit({pointerId:7,clientX:splitRect.left+(splitRect.width-compareWidth*splitScale)/2+compareWidth*splitScale*.7,
   clientY:splitRect.top+splitRect.height/2});
  splitDrag=null;
  if(el('split').value!=='70')throw Error('Dragging the divider does not update the slider');
  Object.defineProperty(window,'innerWidth',{configurable:true,value:initialWidth});
  el('orbit').click();yaw=.65;draw();el('bookmark').click();yaw=0;el('restoreView').click();
  if(yaw!==.65||mode!=='orbit')throw Error('Bookmark did not restore the angle');
  const images=[upperImage.toDataURL('image/png'),lowerImage.toDataURL('image/png')];
  const files={};let type,count=0;
  window.Output={
   beginView:kind=>{type=kind;files[kind]='';return true},
   append:chunk=>{files[type]+=atob(chunk);return true},
   finish:()=>done('saved'),
   preview:()=>{const at=++count;setTimeout(()=>receivePreview(images[Math.min(1,at-1)],at),10)}
  };
  if(el('sceneAnalysis').hidden||!process.analysis)throw Error('Completed reconstruction has no analysis');
  await saveAnalysisReport();
  const analysis=JSON.parse(files.json);
  if(!analysis.scan.batches.some(b=>b.estimated_median_depth>0))throw Error('Exported analysis lost estimated batch depth');
  if(!analysis.scan||analysis.scan.elapsed_ms<=0||analysis.scan.batches.reduce((n,b)=>n+b.verified,0)!==points.length)throw Error('Analysis report lost the real scan timeline');
  if(analysis.matching.verified!==points.length || analysis.depth.histogram_counts.reduce((a,b)=>a+b,0)!==points.length ||
     analysis.coverage.source_a_cells<1 || analysis.coverage.source_a_cells>96 || analysis.scale.travel_cm!==null)throw Error('Analysis report disagrees with reconstructed data');
  if(analysis.matching.checked!==analysis.matching.verified+analysis.matching.no_clear_match+analysis.matching.failed_return_match ||
     analysis.depth.p10>analysis.depth.median || analysis.depth.p90<analysis.depth.median)throw Error('Analysis statistics do not reconcile');
  await saveStill();
  if(!files.png?.startsWith(String.fromCharCode(137)+'PNG'))throw Error('Still does not contain PNG bytes');
  await saveOrbit();
  if(!files.webm?.startsWith(String.fromCharCode(26,69,223,163)))throw Error('Orbit does not contain WebM bytes');
  el('live').click();await until(()=>!left.disabled);left.click();await until(()=>!el('captureB').disabled);
  if(el('liveTelemetry').hidden||Number(el('previewCount').textContent)<2||el('previewInterval').textContent==='—')throw Error('Camera readings did not move with received frames');
  if(!right.disabled||el('captureB').hidden)throw Error('Build was offered before photo B was captured');
  el('captureB').click();
  if(right.disabled||live||!photoPair)throw Error('Explicit photo B did not freeze the pair');
  const cancelled=buildScene();
  el('processCancel').click();
  await cancelled;
  if(building||report||points.length||!el('reconstructionProcess').hidden)throw Error('Cancelled build published stale results');
  await buildScene();
  if(!report?.live||report.source!=='still photos'||el('workspace').hidden||live)throw Error('Live capture bridge did not build the pair');
  const photoFiles=images.map((url,i)=>new File(
   [Uint8Array.from(atob(url.split(',')[1]),ch=>ch.charCodeAt(0))],'photo-'+i+'.png',{type:'image/png'}));
  await loadPhotoPair([photoFiles[0],photoFiles[0]]);
  if(!right.disabled||!el('photoStatus').textContent.includes('identical'))throw Error('Duplicate photos were accepted');
  const picked=new DataTransfer();
  for(const file of photoFiles)picked.items.add(file);
  el('photoFiles').files=picked.files;el('photoFiles').dispatchEvent(new Event('change'));
  await until(()=>!right.disabled);
  await buildScene();
  if(report?.live||report?.source!=='still photos'||points.length<24)throw Error('Imported still photos did not reconstruct');
  return [points.length,files.png.length,files.webm.length];
 })()`);
 assert(upgraded[0]>24&&upgraded[1]>100&&upgraded[2]>100,JSON.stringify(upgraded));
 console.log('Around Corners Studio comparison, coverage, live capture, bookmark and exports passed:',upgraded);
 const v65=await evalJS(`(async()=>{
  const until=async f=>{for(let i=0;i<200&&!f();i++)await new Promise(r=>setTimeout(r,30));if(!f())throw Error(msg.textContent+' / '+el('filmStatus').textContent)};
  const dt=new DataTransfer();
  dt.items.add(new File([Uint8Array.from(atob('${fixture}'),ch=>ch.charCodeAt(0))],'fusion.mp4',{type:'video/mp4'}));
  el('file').files=dt.files;el('file').dispatchEvent(new Event('change'));
  await until(()=>!left.disabled&&!el('filmstrip').hidden);
  await findVideoPairs();
  const pair=el('candidateList').querySelector('button');
  if(!pair)throw Error('No verified pair suggested');
  if(differentFrames(first??presented,first??presented))throw Error('A duplicate frame was accepted as new evidence');
  pair.click();
  await until(()=>!right.disabled);
  if(pair.getAttribute('aria-pressed')!=='true'||!process.frames[1])throw Error('Suggestion did not load both source views');

  seek.value=0;seek.oninput();await until(()=>!left.disabled);
  left.click();seek.value=400;seek.oninput();await until(()=>!right.disabled);
  el('baseline').value='20';await buildScene();
  const original=points.length;
  seek.value=160;seek.oninput();await until(()=>!left.disabled&&!el('mergeThird').disabled);
  await addThirdView();
  if(process.pairData.length!==2||process.pair!==1||points.length<=original||process.analysis.fusion.added_points!==points.length-original)
   throw Error('Source C did not add supported points: '+el('fusionStatus').textContent);
  if(!(report.third_s>report.first_s)||process.analysis.fusion.shared_anchors<18)throw Error('Missing fusion evidence');
  showStage('sources');
  if(el('fusionAC').getAttribute('aria-pressed')!=='true'||(expandedStudio.matches&&el('wideBLabel').textContent!=='Source C'))throw Error('Source C did not reach Sources');
  showStage('matches');
  if(Number(el('matchesRead').textContent)!==process.pairData[1].counts.matches.length)throw Error('Source C did not reach Matches');
  showStage('depth');
  if(!el('processDescription').textContent.includes('Combined depth'))throw Error('Source C did not reach Depth');
  showStage('final');
  const projected=point=>{
   const w=process.width,h=process.height,f=Math.min(w/c.width,h/c.height);
   const pos=projectOrbitPoint(point);
   return [(w-c.width*f)/2+pos[0]*f,(h-c.height*f)/2+pos[1]*f];
  };
  const tap=point=>{
   const rect=processCanvas.getBoundingClientRect(),w=process.width,h=process.height;
   const fit=Math.min(processCanvas.clientWidth/w,processCanvas.clientHeight/h);
   const [x,y]=projected(point);
   selectProcessMatch({clientX:rect.left+(rect.width-w*fit)/2+x*fit,clientY:rect.top+(rect.height-h*fit)/2+y*fit});
  };
  const inside=point=>{const [x,y]=projected(point);return x>5&&x<process.width-5&&y>5&&y<process.height-5};
  const registered=[...process.pairData[1].additions].find(inside);
  if(!registered)throw Error('No new point is visible in Final 3D');
  tap(registered);
  if(processPoint()!==registered||process.pair!==1)throw Error('A registered point could not trace from 3D back to Source C');
  showStage('sources');
  if(processPoint()!==registered||!el('tracePartner').textContent.includes('C'))throw Error('Source C point trace was not retained');
  showStage('final');
  const zoom=el('zoom').valueAsNumber;
  el('orbitNear').click();
  if(el('zoom').valueAsNumber<=zoom)throw Error('Orbit zoom control failed');
  el('orbitFit').click();
  const unclipped=processCanvas.toDataURL();
  el('orbitSlice').value=0;el('orbitSlice').oninput();
  if(!el('sliceLabel').textContent.includes(' m')||processCanvas.toDataURL()===unclipped)throw Error('Depth slice did not change the visible points');
  el('orbitFit').click();
  const a=points.find(inside),b=points.find(candidate=>{
   if(!inside(candidate))return false;
   const [x,y]=projected(a),[bx,by]=projected(candidate);return Math.hypot(x-bx,y-by)>16;
  });
  el('measureOrbit').click();tap(a);tap(b);
  const [ma,mb]=process.measurePoints;
  if(!mb||!el('orbitDistance').textContent.includes(Math.hypot(ma[0]-mb[0],ma[1]-mb[1],ma[2]-mb[2]).toFixed(2)+' m'))
   throw Error('Metric point distance is incorrect');
  return [original,points.length,process.analysis.fusion.shared_anchors,el('orbitDistance').textContent];
 })()`);
 assert(v65[1]>v65[0]&&v65[2]>=18,JSON.stringify(v65));
 console.log('Pair suggestions, Source C connection through all four stages, depth slice, zoom and metric distance passed:',v65);
 ws.close();
}finally{chrome.kill()}
