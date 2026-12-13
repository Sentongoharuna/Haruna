function updateReport(){
  $('report').disabled=!clips.some(c=>c.result)||clips.some(c=>c.working);
}
function resetCheck(o){
  o.result=null;o.working=false;
  $('stats'+o.key).replaceChildren();updateReport();
}
async function readTrack(o,file){
  const target=$('stats'+o.key);
  target.textContent='Reading the video index…';o.working=true;updateReport();
  try{
    const r=await videoTiming(file);
    if(o.file!==file)return;
    o.result=r;
    const summary=document.createElement('strong');
    summary.textContent=r.fps.toFixed(2)+' fps';
    const line=document.createElement('div');
    line.textContent=r.videoMbps.toFixed(2)+' Mbps video · '+r.frames+' frames · '+r.codec;
    const timing=document.createElement('div');
    timing.textContent=r.long+' long intervals · '+r.maxMs.toFixed(1)+' ms longest';
    target.replaceChildren(summary,line,timing);
    if(r.long){
      const jump=document.createElement('button');jump.textContent='Inspect near '+stamp(r.worstSeconds);
      jump.onclick=()=>{if(!available().includes(o))return;halt();o.video.currentTime=Math.min(o.video.duration,r.worstSeconds);sync()};
      target.append(jump);
    }
  }catch(e){
    if(o.file===file)target.textContent='Timing unavailable. '+(e instanceof RangeError?'Incomplete video index.':e.message);
  }finally{if(o.file===file){o.working=false;updateReport()}}
}
$('report').onclick=()=>{
 const rows=['Develop Uganda • Recording comparison','First video track, before edits. No media is attached.',''];
 for(const o of clips)if(o.file){
  const v=o.video,r=o.result;
  rows.push('Clip '+o.key.toUpperCase());
  if(v.videoWidth)rows.push('Displayed size   '+v.videoWidth+' × '+v.videoHeight);
  if(r)rows.push('Codec   '+r.codec,'Frames   '+r.frames,'Duration   '+r.trackSeconds.toFixed(3)+' s',
    'Average frame rate   '+r.fps.toFixed(3)+' fps','Video data   '+r.videoMbps.toFixed(3)+' Mbps',
    'Typical frame interval   '+r.medianMs.toFixed(2)+' ms','Longest interval   '+r.maxMs.toFixed(2)+' ms at '+r.worstSeconds.toFixed(3)+' s',
    'Intervals longer than 1.5 times the median   '+r.long);
  else rows.push('Video index unavailable');
  rows.push('');
 }
 rows.push('Spacing can vary with exposure and scene motion. Long intervals can indicate a visible pause. They do not prove frames were dropped. Measurements refer to saved files and do not measure optical sharpness.');
 const link=document.createElement('a');link.href=URL.createObjectURL(new Blob([rows.join('\n')],{type:'text/plain'}));
 link.download='Develop-Uganda-recording-check.txt';document.body.append(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(link.href),30000);
};
