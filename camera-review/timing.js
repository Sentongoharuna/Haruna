// Read only the ISO BMFF index, even for multi-gigabyte original recordings.
// No transcoding, upload, playback permission or hardware decoder is required.
async function videoTiming(file) {
  const requireValue=(ok,reason='Missing or incomplete video index.')=>{if(!ok)throw new Error(reason)};
  function header(view,offset,limit){
    requireValue(offset+8<=limit && offset+8<=view.byteLength);
    let size=view.getUint32(offset),skip=8;
    const kind=String.fromCharCode(...new Uint8Array(view.buffer,view.byteOffset+offset+4,4));
    if(size===1){size=view.getUint32(offset+8)*4294967296+view.getUint32(offset+12);skip=16}
    if(size===0)size=limit-offset;
    requireValue(Number.isSafeInteger(size)&&size>=skip&&offset+size<=limit);
    return {kind,body:offset+skip,end:offset+size};
  }
  let index;
  for(let pos=0,i=0;pos<file.size&&i<256;i++){
    const h=header(new DataView(await file.slice(pos,pos+16).arrayBuffer()),0,file.size-pos);
    if(h.kind==='moov'){
      requireValue(h.end<=32*1024*1024,'The movie index exceeds 32 MB. Try a shorter clip.');
      index=new DataView(await file.slice(pos+h.body,pos+h.end).arrayBuffer());break;
    }
    pos+=h.end;
  }
  requireValue(index,'Choose an original MP4 or MOV with a movie index.');
  function children(box){
    const boxes=[];
    for(let off=box.body;off<box.end;){
      requireValue(boxes.length<8192);
      const h=header(index,off,box.end);boxes.push(h);off=h.end;
    }
    return boxes;
  }
  const box=(parent,kind)=>{const b=children(parent).find(x=>x.kind===kind);requireValue(b);return b};
  const u32=(b,offset)=>{requireValue(b.body+offset+4<=b.end);return index.getUint32(b.body+offset)};
  const version=b=>u32(b,0)>>>24;
  const movie=children({body:0,end:index.byteLength});
  requireValue(!movie.some(x=>x.kind==='mvex'),'Fragmented MP4. Use a continuous camera original.');
  let media;
  for(const tr of movie.filter(b=>b.kind==='trak')){
    const m=box(tr,'mdia');
    if(u32(box(m,'hdlr'),8)===0x76696465){media=m;break}
  }
  requireValue(media,'No video track.');
  const md=box(media,'mdhd'),scale=u32(md,version(md)===1?20:12);
  const table=box(box(media,'minf'),'stbl'),sizes=box(table,'stsz'),n=u32(sizes,8);
  requireValue(n>=3&&n<=1000000&&scale>0,'Use a clip with 3 to 1,000,000 video frames.');
  const samples=new Float64Array(n),unit=u32(sizes,4);
  let bytes=unit*n;
  if(!unit)for(let i=0;i<n;i++)bytes+=u32(sizes,12+4*i);
  requireValue(bytes>0&&bytes<=file.size);
  let ticks=0;
  function expand(b,composition){
    const entries=u32(b,4);let at=0;
    requireValue(entries<=n && version(b)<=1);
    for(let i=0;i<entries;i++){
      const count=u32(b,8+i*8),v=u32(b,12+i*8);
      requireValue(count>0&&count<=n-at);
      const offset=composition&&version(b)===1?(v|0):v;
      for(let j=0;j<count;j++,at++){
        if(composition)samples[at]+=offset;
        else{samples[at]=ticks;ticks+=v}
      }
    }
    requireValue(at===n);
  }
  expand(box(table,'stts'),false);
  const ctts=children(table).find(x=>x.kind==='ctts');
  if(ctts){expand(ctts,true);samples.sort()}
  requireValue(ticks>0&&samples[n-1]>samples[0]);
  const gaps=new Float64Array(n-1);
  for(let i=1;i<n;i++)gaps[i-1]=samples[i]-samples[i-1];
  const sorted=gaps.slice().sort(),mid=Math.floor(sorted.length/2);
  const median=(sorted[mid]+sorted[Math.floor((sorted.length-1)/2)])/2;
  requireValue(median>0);
  let long=0,worst=0;
  gaps.forEach((v,i)=>{if(v>1.5*median)long++;if(v>gaps[worst])worst=i});
  const codec=String.fromCharCode(...[24,16,8,0].map(shift=>(u32(box(table,'stsd'),12)>>>shift)&255));
  return {codec,frames:n,fps:n*scale/ticks,videoMbps:bytes*8*scale/ticks/1e6,
    medianMs:1000*median/scale,maxMs:1000*gaps[worst]/scale,long,
    worstSeconds:(samples[worst]-samples[0])/scale,trackSeconds:ticks/scale};
}
