package com.sentongoharuna.pulse

import android.media.*
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import androidx.camera.video.internal.muxer.*
import java.io.File
import java.nio.ByteBuffer
import java.util.ArrayDeque
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger

internal data class Packet98(val track:Int,val time:Long,val flags:Int,val bytes:ByteArray,val key:Boolean){
    fun meta(base:Long)=MediaCodec.BufferInfo().also{it.set(0,bytes.size,time-base,flags)}
    companion object{
        fun copy(track:Int,b:ByteBuffer,info:MediaCodec.BufferInfo,video:Boolean):Packet98{
            val data=ByteArray(info.size)
            b.duplicate().apply{clear();position(info.offset);get(data)}
            return Packet98(track,info.presentationTimeUs,info.flags,data,video && info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME!=0)
        }
    }
}

/** Only complete groups beginning with a sync frame are retained. */
internal class Roll98(val seconds:Int,private val cap:Long,private val sync:Boolean=true){
    @Volatile var armed=seconds>0;private set
    private val pending=ArrayDeque<Packet98>()
    // Audio can be delivered before its corresponding GOP. Retain a bounded
    // lead until the first sync sample establishes the video time origin.
    private val lead=ArrayDeque<Packet98>()
    private var leadBytes=0L
    var videoTrack=-1
    private fun restoreEarly(key:Packet98,items:Collection<Packet98>){
        for(p in items.toList().asReversed()){
            if(p.time>=key.time&&p.track!=key.track){
                pending.addFirst(p);size+=p.bytes.size
            }
        }
        pending.addFirst(key)
    }
    private var size=0L
    private var keys=0
    @Volatile var span=0L;private set
    @Volatile var cancelled=false;private set
    @Volatile var startReport="";private set
    // Only the armed interval can be shortened. Never discard a sample captured
    // after Keep. Use a shared epoch for both tracks, including early audio
    // that arrived before the corresponding video keyframe.
    @Synchronized fun keep(){
        if(!armed)return
        if(sync && pending.isNotEmpty()){
            val first=pending.first
            val audio=pending.filter{it.track!=first.track && it.bytes.isNotEmpty() && it.flags and 2==0}
            val gap=audio.firstOrNull{it.time>=first.time}?.time?.minus(first.time)
            if(gap!=null && gap>80000){
                val key=pending.firstOrNull{v->v.key && audio.any{it.time-v.time in 0L..80000L}}
                if(key!=null){
                    val before=pending.takeWhile{it!==key}.filter{it.track!=key.track&&it.time>=key.time}
                    while(pending.first!==key)pending.removeFirst()
                    pending.removeFirst()
                    before.asReversed().forEach{pending.addFirst(it)}
                    pending.addFirst(key)
                    startReport="Pre-roll aligned at keyframe · ${(key.time-first.time)/1000} ms of lead-in omitted · first gap ${gap/1000} ms"
                }else startReport="Check start · ${gap/1000} ms lead · no aligned keyframe before Keep"
            }
        }
        // No keyframe yet when Keep was tapped. The next sync frame owns
        // any overlapping microphone packets already received.
        armed=false
    }
    @Synchronized fun flush(emit:(Packet98)->Unit){
        if(!armed&&!cancelled)while(pending.isNotEmpty())emit(pending.removeFirst())
    }
    @Synchronized fun discard(){if(armed)cancelled=true;pending.clear();lead.clear();leadBytes=0;size=0;keys=0;span=0}
    @Synchronized fun push(p:Packet98,emit:(Packet98)->Unit){
        if(cancelled)return
        if(seconds>0 && keys==0 && sync && videoTrack>=0 && p.track!=videoTrack && !p.key && p.bytes.isNotEmpty()){
            lead.add(p);leadBytes+=p.bytes.size
            while(lead.size>128||leadBytes>minOf(512000L,cap/4))leadBytes-=lead.removeFirst().bytes.size
            return
        }
        if(p.key){
            keys++
            if(keys==1&&lead.isNotEmpty()){
                size+=p.bytes.size;restoreEarly(p,lead);lead.clear();leadBytes=0
            }
        }
        if(!armed){
            val included=pending.peekFirst()===p
            flush(emit)
            if(!included)emit(p)
            return
        }
        if(keys==0)return
        if(pending.peekFirst()!==p){pending.add(p);size+=p.bytes.size}
        while(pending.isNotEmpty() && (size>cap || pending.size>5000 ||
                    (keys>1 && p.time-pending.first.time>seconds*1000000L))){
            val early=ArrayList<Packet98>()
            val video=pending.first.track
            do{
                val old=pending.removeFirst();size-=old.bytes.size
                if(old.key)keys--
                if(sync&&old.track!=video)early.add(old)
            }while(pending.isNotEmpty()&&!pending.first.key)
            if(pending.isNotEmpty()&&early.isNotEmpty())restoreEarly(pending.removeFirst(),early)
        }
        span=if(pending.isEmpty())0 else maxOf(0,p.time-pending.first.time)
    }
}

/** The writer owns copied bytes until the sink returns. Never drop a master
 * sample when the queue is full. Drain in FIFO order before stop/release. */
@Suppress("RestrictedApi")
internal class Buffer98(private val sink:Muxer,private val session:Session98,private val receipt:Receipt34):Muxer by sink{
    private val tracks=linkedMapOf<Int,MediaFormat>()
    private var video=-1
    private var rotate=0
    private val async=session.prefs.getInt("buffer",0)==1 || session.armed
    private val thread=if(async)Vault98.worker("writer") else null
    private val backlog=ArrayDeque<Pair<Int,Future<*>>>()
    private var capacity=2_000_000
    private var scratch=ByteBuffer.allocateDirect(0)
    private var base=if(session.armed)-1L else 0L
    private var shadow:Segments98?=null
    @Volatile private var failure:Exception?=null
    override fun setOrientationDegrees(degrees:Int){rotate=degrees;sink.setOrientationDegrees(degrees)}
    override fun addTrack(format:MediaFormat):Int{
        // A muxer may advance the codec configuration buffers on addTrack.
        val companion=if((session.protect>0 || session.directory!=null) && Build.VERSION.SDK_INT>=29)
            MediaFormat(format).also{copy->
                for(i in 0..3)format.getByteBuffer("csd-$i")?.let{copy.setByteBuffer("csd-$i",it.duplicate())}
            } else format
        val idx=sink.addTrack(format)
        tracks[idx]=companion
        if(format.getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true){
            video=idx
            if(session.name=="MAIN")runCatching{
                val codec=format.getString(MediaFormat.KEY_MIME)?.substringAfter("/")?.uppercase()
                session.cadence.format="${format.getInteger(MediaFormat.KEY_WIDTH)}×${format.getInteger(MediaFormat.KEY_HEIGHT)} $codec"
            }
        }
        return idx
    }
    override fun start(){
        session.pre.videoTrack=video
        sink.start()
        if(session.protect>0||session.directory!=null)shadow=Segments98(session,tracks.toMap(),rotate)
    }
    private fun write(index:Int,b:ByteBuffer,info:MediaCodec.BufferInfo){
        val real=info.size>0&&info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0
        sink.writeSampleData(index,b,info)
        if(real){
            if(index==video)receipt.count++
            if(session.pre.seconds>0){
                session.bytes13+=info.size
                if(index==video)session.writtenUs13=maxOf(session.writtenUs13,info.presentationTimeUs)
            }
            receipt.flow.write(index==video,info.presentationTimeUs)
        }
    }
    private fun reap(all:Boolean){
        while(backlog.isNotEmpty()){
            val (n,f)=backlog.first
            if(!all&&!f.isDone && session.queued<capacity && backlog.size<240)break
            try{f.get()}catch(e:Exception){throw MuxerException("Writer failed",e)}
            session.queued-=n;backlog.removeFirst()
        }
    }
    private fun checkError(){failure?.let{throw MuxerException("Storage write failed",it)}}
    private fun send(p:Packet98){
        if(base<0){if(!p.key)return;base=p.time}
        if(p.time<base)return
        shadow?.offer(p)
        if(thread==null){write(p.track,ByteBuffer.wrap(p.bytes),p.meta(base));return}
        if(session.queued>capacity*3/4)capacity=minOf(capacity+512000,8_000_000)
        else if(session.queued<250000)capacity=maxOf(2_000_000,capacity-65536)
        reap(false);checkError()
        session.queued+=p.bytes.size
        backlog.add(p.bytes.size to thread.submit{
            if(failure==null)try{
                if(scratch.capacity()<p.bytes.size)scratch=ByteBuffer.allocateDirect(p.bytes.size)
                scratch.clear();scratch.put(p.bytes);scratch.flip()
                write(p.track,scratch,p.meta(base))
            }
            catch(e:Exception){failure=e;android.util.Log.e("DU98","MP4 write failed",e)}
        })
    }
    override fun writeSampleData(trackIndex:Int,byteBuffer:ByteBuffer,bufferInfo:MediaCodec.BufferInfo){
        if(trackIndex==video && session.name=="MAIN" && bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0)
            session.cadence.sample(bufferInfo.presentationTimeUs,bufferInfo.size)
        if(thread==null){
            shadow?.let{it.offer(Packet98.copy(trackIndex,byteBuffer,bufferInfo,trackIndex==video))}
            write(trackIndex,byteBuffer,bufferInfo)
        }else{
            val packet=Packet98.copy(trackIndex,byteBuffer,bufferInfo,trackIndex==video)
            session.pre.push(packet,::send)
        }
    }
    override fun stop(){
        session.pre.flush(::send)
        reap(true)
        try{sink.stop()}finally{shadow?.end();thread?.shutdown()}
        checkError()
    }
    override fun release(){
        try{reap(true)}finally{shadow?.end();thread?.shutdown();sink.release()}
    }
}

/** Wait for both tracks at part boundaries so late audio for a departing
 * part is written before the keyframe that opens the next part. Keep each
 * track's codec order, including devices with reordered video. */
internal class Interleave98(private val ids:Set<Int>){
    private val queues=ids.associateWith{ArrayDeque<Packet98>()}
    private var size=0L
    private var count=0
    fun put(p:Packet98,emit:(Packet98)->Unit){
        queues.getValue(p.track).add(p)
        size+=p.bytes.size;count++
        drain(false,emit)
    }
    fun drain(final:Boolean,emit:(Packet98)->Unit){
        while(count>0 && (final || count>=256 || size>=4_000_000L || queues.values.all{it.isNotEmpty()})){
            val q=queues.values.filter{it.isNotEmpty()}.minWithOrNull(compareBy<ArrayDeque<Packet98>>{it.first.time}.thenBy{!it.first.key})!!
            val p=q.removeFirst()
            size-=p.bytes.size;count--
            emit(p)
        }
    }
}

/** A slow companion device never blocks the primary muxer. */
private class Segments98(val session:Session98,val formats:Map<Int,MediaFormat>,val degrees:Int){
    private val app=session.app
    private val dir=Vault98.dir(app)
    private val duration=(session.protect.takeIf{it>0}?:30)*1_000_000L
    private val jobs=Vault98.worker("segments")
    private val order=Interleave98(formats.keys)
    private val pending=AtomicInteger()
    private val tracks=mutableMapOf<Int,Int>()
    private var mux:MediaMuxer?=null
    private var file:File?=null
    private var fd:ParcelFileDescriptor?=null
    private var first=0L
    private var origin:Long?=null
    private var part=0
    private var external=session.directory
    private var ended=false
    @Volatile private var stopped=false
    private var written=0
    private var journal:Journal9811.Writer?=null
    fun offer(p:Packet98){
        if(stopped||ended||p.bytes.isEmpty())return
        if(pending.addAndGet(p.bytes.size)>8_000_000){
            stopped=true;session.mirror="Copy queue full · original continues";return
        }
        jobs.execute{
            try{order.put(p,::writePart)}finally{pending.addAndGet(-p.bytes.size)}
        }
    }
    private fun writePart(p:Packet98){
            try{
                if(p.key && (mux==null||p.time-first>=duration)){
                    finish()
                    first=p.time
                    if(origin==null)origin=first
                    open(++part)
                }
                if(p.time>=first)journal?.let{j->
                    try{j.add(p)}catch(e:Exception){
                        runCatching{j.close(false)};journal=null;session.alert="Rescue journal paused · check space"
                    }
                }
                if(p.time>=first)mux?.writeSampleData(tracks.getValue(p.track),ByteBuffer.wrap(p.bytes),p.meta(first))
            }catch(e:Exception){
                runCatching{finish(false)}
                if(external!=null){
                    external=null
                    session.mirror="Drive unavailable · internal from next keyframe"
                }else{
                    stopped=true;session.mirror="Copy interrupted · check storage"
                }
            }
    }
    private fun open(i:Int){
        val filename="${session.id}_part${i.toString().padStart(5,'0')}_t${first-checkNotNull(origin)}.mp4"
        val tree=external
        if(tree!=null && Build.VERSION.SDK_INT>=26){
            try{
                val root=Uri.parse(tree)
                val parent=DocumentsContract.buildDocumentUriUsingTree(root,DocumentsContract.getTreeDocumentId(root))
                val uri=checkNotNull(DocumentsContract.createDocument(app.contentResolver,parent,"video/mp4",filename))
                fd=checkNotNull(app.contentResolver.openFileDescriptor(uri,"rw"))
                mux=MediaMuxer(fd!!.fileDescriptor,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            }catch(e:Exception){runCatching{fd?.close()};fd=null;external=null}
        }
        if(mux==null){
            external=null
            check(dir.usableSpace>512_000_000L)
            file=File(dir,"$filename.part")
            if(session.journal)journal=runCatching{Journal9811.Writer(File(dir,"$filename.duj"),formats,degrees)}
                .onFailure{session.alert="Rescue journal unavailable"}.getOrNull()
            mux=MediaMuxer(file!!.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }
        val writer=checkNotNull(mux)
        writer.setOrientationHint(degrees)
        formats.forEach{(id,f)->
            for(j in 0..3)f.getByteBuffer("csd-$j")?.rewind()
            tracks[id]=writer.addTrack(f)
        }
        writer.start()
        session.mirror=(if(external!=null)"Selected folder" else "Internal")+"  ·  Part $i"
    }
    private fun finish(valid:Boolean=true){
        val m=mux
        val f=file
        mux=null;file=null
        val j=journal;journal=null
        var sealed=false
        try{
            try{m?.stop()}finally{runCatching{m?.release()};runCatching{fd?.close()};fd=null}
            if(m!=null&&valid){
                if(f!=null){
                    val part=File(dir,f.name.removeSuffix(".part"))
                    check(f.renameTo(part))
                    if(session.name=="MAIN")Review13.sealed(session.app,part)
                }
                written++;sealed=true
            }
        }finally{runCatching{j?.close(sealed)}}
    }
    fun end(){
        if(ended)return
        ended=true
        jobs.execute{
            runCatching{order.drain(true,::writePart);finish()}.onFailure{session.mirror="Incomplete last part · check original"}
            Vault98.note(app,"parts98","${session.id}   ·   $written sealed\n${session.mirror}")
        }
        jobs.shutdown()
    }
}
