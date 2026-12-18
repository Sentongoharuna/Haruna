package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.*
import android.net.Uri
import android.os.SystemClock
import java.io.*
import java.nio.ByteBuffer
import kotlin.math.*

internal object Planes50 {
    init { System.loadLibrary("du_photo") }
    external fun transfer(bitmap:Bitmap,y:ByteBuffer,u:ByteBuffer,v:ByteBuffer,ly:Int,lu:Int,lv:Int,su:Int,sv:Int,pack:Boolean):Boolean
    fun copy(bitmap:Bitmap,image:Image,toVideo:Boolean) {
        val p=image.planes
        require(image.format==ImageFormat.YUV_420_888 && p.size==3 && p[0].pixelStride==1)
        require(image.cropRect.left==0 && image.cropRect.top==0 && image.cropRect.width()==bitmap.width && image.cropRect.height()==bitmap.height)
        check(transfer(bitmap,p[0].buffer.slice(),p[1].buffer.slice(),p[2].buffer.slice(),p[0].rowStride,p[1].rowStride,p[2].rowStride,p[1].pixelStride,p[2].pixelStride,toVideo))
    }
}

/** Prefer advertised flexible-YUV hardware codecs for this size and rate.
 * Failed configuration falls back to the platform choice and, downstream, Media3. */
internal object Codec51{
    fun open(format:MediaFormat,encode:Boolean):MediaCodec{
        val mime=requireNotNull(format.getString(MediaFormat.KEY_MIME))
        val candidates=if(android.os.Build.VERSION.SDK_INT>=29)runCatching{
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter{info->
                info.isEncoder==encode && !info.isAlias && info.isHardwareAccelerated &&
                info.supportedTypes.any{it.equals(mime,true)} && runCatching{
                    val cap=info.getCapabilitiesForType(mime)
                    cap.colorFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible) &&
                        cap.isFormatSupported(format)
                }.getOrDefault(false)
            }.sortedByDescending{it.name.contains("exynos",true) || it.name.contains("samsung",true)}
        }.getOrNull().orEmpty() else emptyList()
        fun begin(codec:MediaCodec):MediaCodec{
            try{
                codec.configure(format,null,null,if(encode)MediaCodec.CONFIGURE_FLAG_ENCODE else 0)
                codec.start()
                android.util.Log.i("DU52","Selected "+codec.name+"  "+(if(encode)"encoder" else "decoder")+"  "+if(android.os.Build.VERSION.SDK_INT>=29 && codec.codecInfo.isHardwareAccelerated)"hardware" else "platform")
                return codec
            }catch(e:Exception){runCatching{codec.release()};throw e}
        }
        for(info in candidates)try{
            return begin(MediaCodec.createByCodecName(info.name))
        }catch(e:Exception){android.util.Log.w("DU51","Codec unavailable "+info.name,e)}
        return begin(if(encode)MediaCodec.createEncoderByType(mime)else MediaCodec.createDecoderByType(mime))
    }
}

/** A bounded, timestamp-driven AVC writer. The platform chooses its preferred codec. */
internal class Writer50(val target:File,val w:Int,val h:Int,private val rate:Int):Closeable {
    private var codec:MediaCodec?=null
    private var mux:MediaMuxer?=null
    private val info=MediaCodec.BufferInfo()
    private var track=-1
    var count=0
        private set
    var end=-1L
        private set
    var codecName=""
        private set
    fun start(){
        val fmt=MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,w,h)
        fmt.setInteger(MediaFormat.KEY_FRAME_RATE,rate.coerceIn(1,60))
        fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1)
        fmt.setInteger(MediaFormat.KEY_BIT_RATE,(w*h*6).coerceIn(2_000_000,26_000_000))
        mux=MediaMuxer(target.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val c=Codec51.open(fmt,true)
        codec=c;codecName=c.name
    }
    private fun drain(finish:Boolean){
        val c=requireNotNull(codec)
        val m=requireNotNull(mux)
        var deadline=SystemClock.elapsedRealtime()+8000
        while(true){
            when(val idx=c.dequeueOutputBuffer(info,if(finish)12000L else 0L)){
                MediaCodec.INFO_TRY_AGAIN_LATER->{if(!finish)return;check(SystemClock.elapsedRealtime()<deadline){"Video codec stopped responding"}}
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED->{track=m.addTrack(c.outputFormat);m.start()}
                else->if(idx>=0){
                    val done=info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0
                    if(info.size>0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                        m.writeSampleData(track,requireNotNull(c.getOutputBuffer(idx)),info)
                        count++
                    }
                    c.releaseOutputBuffer(idx,false)
                    deadline=SystemClock.elapsedRealtime()+8000
                    if(done)return
                }
            }
        }
    }
    fun write(b:Bitmap?,us:Long){
        val c=requireNotNull(codec)
        require(us>end)
        val limit=SystemClock.elapsedRealtime()+8000
        var slot:Int
        do{
            drain(false)
            slot=c.dequeueInputBuffer(12000L)
            check(SystemClock.elapsedRealtime()<limit){"AVC input busy"}
        }while(slot<0)
        if(b!=null){
            requireNotNull(c.getInputImage(slot)).use{Planes50.copy(b,it,true)}
            c.queueInputBuffer(slot,0,w*h*3/2,us,0)
            end=us
        }else{
            c.queueInputBuffer(slot,0,0,us,MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            drain(true)
            check(count>0)
            val eof=MediaCodec.BufferInfo().apply{set(0,0,us,MediaCodec.BUFFER_FLAG_END_OF_STREAM)}
            mux!!.writeSampleData(track,ByteBuffer.allocateDirect(1),eof)
            mux!!.stop()
            track=-1
        }
    }
    override fun close(){
        runCatching{codec?.stop()};runCatching{codec?.release()}
        if(track>=0)runCatching{mux?.stop()}
        runCatching{mux?.release()}
        codec=null;mux=null
    }
}

/** Decode each clean sample once in presentation order. Fall back on the stock
 * Media3 path for HDR, non-standard plane layouts, codec limits or timing drift. */
internal object Stream50 {
    fun render(c:Context,source:Uri,out:File,times:LongArray,ms:Long,
               progress:(Int)->Unit,cancelled:()->Boolean,draw:(Bitmap,Canvas,Long)->Unit):String{
        val ex=MediaExtractor()
        var decoder:MediaCodec?=null
        var raw:Bitmap?=null
        var upright:Bitmap?=null
        var output:Bitmap?=null
        try{
            ex.setDataSource(c,source,null)
            val n=(0 until ex.trackCount).first{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
            ex.selectTrack(n)
            val fmt=ex.getTrackFormat(n)
            val mime=requireNotNull(fmt.getString(MediaFormat.KEY_MIME))
            val rot=if(fmt.containsKey(MediaFormat.KEY_ROTATION))fmt.getInteger(MediaFormat.KEY_ROTATION) else 0
            val sw=fmt.getInteger(MediaFormat.KEY_WIDTH)
            val sh=fmt.getInteger(MediaFormat.KEY_HEIGHT)
            val horiz=if(rot%180==0)sw>sh else sh>sw
            val long=(1080.0*max(sw,sh)/min(sw,sh)/2).roundToInt()*2
            require(long<=2560 && long>=1380)
            val w=if(horiz)long else 1080
            val h=if(horiz)1080 else long
            val orig=Bitmap.createBitmap(sw,sh,Bitmap.Config.ARGB_8888).also{raw=it}
            val b=if(rot%360==0)orig else Bitmap.createBitmap(if(horiz)max(sw,sh) else min(sw,sh),if(horiz)min(sw,sh) else max(sw,sh),Bitmap.Config.ARGB_8888).also{upright=it}
            val result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888).also{output=it}
            val canvas=Canvas(result)
            val resize=Canvas(b)
            val paint=Paint(Paint.FILTER_BITMAP_FLAG)
            val matrix=Matrix().apply{
                postTranslate(-sw*.5f,-sh*.5f);postRotate(rot.toFloat())
                postTranslate(b.width*.5f,b.height*.5f)
            }
            fmt.setInteger(MediaFormat.KEY_ROTATION,0)
            fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            val d=Codec51.open(fmt,false)
            decoder=d
            val info=MediaCodec.BufferInfo()
            var fed=false
            var i=0
            var last=-1
            Writer50(out,w,h,(times.size*1000L/max(1L,ms)).toInt()).use{enc->
                enc.start()
                var deadline=SystemClock.elapsedRealtime()+15000
                while(true){
                    if(cancelled())throw InterruptedIOException()
                    check(SystemClock.elapsedRealtime()<deadline){"Decoder stalled"}
                    if(!fed){
                        val k=d.dequeueInputBuffer(5000)
                        if(k>=0){
                            val length=ex.readSampleData(requireNotNull(d.getInputBuffer(k)),0)
                            if(length<0){d.queueInputBuffer(k,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);fed=true}
                            else { d.queueInputBuffer(k,0,length,ex.sampleTime,0);ex.advance() }
                        }
                    }
                    val k=d.dequeueOutputBuffer(info,5000)
                    if(k<0)continue
                    val done=info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0
                    val time=info.presentationTimeUs
                    try{
                        if(info.size>0){
                            check(i<times.size && abs(times[i]-time)<1001L){"Frame sequence changed"}
                            requireNotNull(d.getOutputImage(k)).use{Planes50.copy(orig,it,false)}
                            if(orig!==b)resize.drawBitmap(orig,matrix,paint)
                            canvas.drawColor(Color.BLACK)
                            draw(b,canvas,time)
                            enc.write(result,time)
                            i++
                            val pct=i*99/times.size
                            if(pct!=last){progress(pct);last=pct}
                            deadline=SystemClock.elapsedRealtime()+15000
                        }
                    }finally{d.releaseOutputBuffer(k,false)}
                    if(done)break
                }
                check(i==times.size)
                enc.write(null,max(enc.end+1,ms*1000L))
                check(enc.count==i)
                return d.name+" / "+enc.codecName
            }
        } finally{
            runCatching{decoder?.stop()};runCatching{decoder?.release()}
            ex.release();raw?.recycle();upright?.recycle();output?.recycle()
        }
    }
}
