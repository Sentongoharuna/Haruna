package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.media.*
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.media3.common.*
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.*

internal object Review32 {
    private class InvalidDelivery(reason:String):Exception(reason)
    val names=listOf("Natural sound","Interview","Outdoor","Studio","Concert","Documentary")
    val profiles=listOf(listOf(0,0,0),listOf(90,55,32),listOf(155,28,46),listOf(55,20,8),listOf(38,0,0),listOf(85,35,20))
    val io=Executors.newSingleThreadExecutor()
    fun route(c:Context):String=runCatching{
        val config=c.getSystemService(AudioManager::class.java)?.activeRecordingConfigurations?.singleOrNull()
        type(config?.audioDevice?.type)
    }.getOrDefault("Route unknown")
    fun type(id:Int?)=when(id){
            AudioDeviceInfo.TYPE_BUILTIN_MIC->"Built-in"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,AudioDeviceInfo.TYPE_BLE_HEADSET->"Bluetooth"
            AudioDeviceInfo.TYPE_WIRED_HEADSET->"Headset"
            AudioDeviceInfo.TYPE_USB_DEVICE,AudioDeviceInfo.TYPE_USB_HEADSET->"USB"
            null->"Route unknown"
            else->"External"
        }
    fun advice(db:Int,high:Int,quiet:Int,count:Int)=when{
        count==0->"Waiting for authorised microphone samples"
        high>0||db>=-2->"Peaks near full scale. Lower input gain by ${max(3,db+9)} dB or move the mic back."
        db< -24&&quiet*2>count->"Low signal. Move closer, then test +3 dB if the input supports gain."
        else->"Leave headroom for louder words."
    }
    fun sync(start:Long?,end:Long?,span:Long):String{
        if(start==null||end==null)return "No audio offset available"
        val tail=end-span
        return "Audio minus video   ·   Start ${start/1000} ms   ·   End ${tail/1000} ms\n"+
            (if(max(abs(start),abs(tail))>100000)"Review sync near both ends." else "Track timestamps within 100 ms.")+" Listen to confirm lip sync."
    }
    fun syncCheck(s:TakeCheck28.Summary):String{
        val start=s.audioStart ?: return "No audio timestamps"
        val end=s.audioEnd ?: return "No audio timestamps"
        if(s.span<=0 || s.count<2 || end<=start)return "Insufficient track samples"
        val tail=end-s.span
        val reason=when{
            tail < -100000L -> "Audio ends early"
            abs(start)>100000L -> "Check the start"
            s.audioGap>150000L -> "Check audio continuity"
            tail>100000L -> "Check the last frame"
            else -> "Track timing within 100 ms"
        }
        return "$reason\nStart  ${start/1000} ms    ·    End  ${tail/1000} ms\nLongest audio interval  ${s.audioGap/1000} ms"
    }
    fun report(c:Context,u:Uri,written:Int=0):String{
        val s=TakeCheck28.inspect(c,u)
        val declared=ClarityExport.info(c,u)
        val integrity=when{
            s.count<=1||declared.duration<=0->"Very short or incomplete video"
            abs(s.span/1000-declared.duration)>max(450L,declared.duration/50)->"Container duration differs from the video span"
            s.audioEnd==null&&declared.audio->"No readable audio timestamps"
            else->"Readable video track and consistent duration"
        }
        return syncCheck(s)+"\n"+integrity+"\n"+Receipt34.compare(written,s.count)+"\n"+s.display()+"\nOffsets compare first and last sample timestamps. Listen to confirm lip sync."
    }
    fun reference(c:Context,u:Uri):android.graphics.Bitmap?{
        val r=MediaMetadataRetriever()
        try{
            r.setDataSource(c,u)
            val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L
            return if(Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(duration*500,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,480,480)
            else r.getFrameAtTime(duration*500,MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let{b->
                val k=min(1f,480f/max(b.width,b.height))
                android.graphics.Bitmap.createScaledBitmap(b,max(1,(k*b.width).toInt()),max(1,(k*b.height).toInt()),true).also{if(it!==b)b.recycle()}
            }
        }finally{r.release()}
    }
    fun highlights(c:Context,u:Uri,t:JSONObject):List<Pair<Long,String>>{
        require(Build.VERSION.SDK_INT>=27)
        val r=MediaMetadataRetriever()
        try{
            r.setDataSource(c,u)
            val ms=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
            val levels=t.optJSONObject("levels")
            fun read(time:Long):Vision32.Reading?{
                val frame=r.getScaledFrameAtTime(time*1000,MediaMetadataRetriever.OPTION_CLOSEST,160,100)?:return null
                return try{Vision32.read(frame)}finally{frame.recycle()}
            }
            val n=(ms/800).toInt().coerceIn(1,24)
            val times=(0 until n).map{i->ms*(2*i+1)/(2*n)}.toMutableSet()
            if(levels!=null){
                val peaks=levels.keys().asSequence().mapNotNull{it.toLongOrNull()}
                    .filter{levels.optInt(it.toString(),-100) in -28..-5}
                    .sortedBy{abs(levels.optInt(it.toString())+12)}.take(6)
                for(second in peaks)times.add(min(ms-1,second*1000+500))
            }
            t.optJSONArray("marks")?.let{marks->for(i in 0 until min(marks.length(),6)){
                val mark=marks.optLong(i,-1)
                if(mark in 0 until ms)times.add(mark)
            }}
            val chosen=mutableListOf<Pair<Long,String>>()
            val candidates=times.mapNotNull{time->
                if(Thread.currentThread().isInterrupted)return emptyList()
                val v=read(time)?:return@mapNotNull null
                val other=read(max(0L,time-160))?:return@mapNotNull null
                val diff=v.change(other)
                val audio=levels?.optInt((time/1000).toString(),-101)?:-101
                val score=v.score(diff)+when(audio){in -30..-5->8;in -3..0->-9;else->0}
                Triple(score,time,"Edge detail ${v.sharp}   ·   Change $diff   ·   Luma ${v.mean}   ·   "+if(audio>=-100)FieldMath9732.db(audio) else "No level sample")
            }.sortedByDescending{it.first}
            for((_,time,line) in candidates){
                if(chosen.none{abs(it.first-time)<1200})chosen.add(time to line)
                if(chosen.size==3)break
            }
            return chosen
        }finally{r.release()}
    }
    fun estimate(ms:Long,mbps:Int,audio:Boolean)=ceil(ms*(mbps+if(audio).192 else .0)/8000.0).toLong()
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun export(a:Activity,u:Uri,s:FieldStore9732,info:ClarityExport.Info,done:(Uri)->Unit){
        s.put("exportError34","")
        val mbps=s.read("mb",12)
        val height=s.read("height",0).takeIf{it<info.h}?:0
        val cap=s.read("cap",0).takeIf{it<info.fps}?:0
        val hevc=s.on("hevc")
        val hdr=s.on("keep")
        val send=s.on("share")
        // Force the encoder even when no downscale is requested so the selected rate takes effect.
        val fx=mutableListOf<Effect>(object:androidx.media3.effect.GlEffect{
            override fun toGlShaderProgram(context:Context,useHdr:Boolean)=
                androidx.media3.effect.ScaleAndRotateTransformation.Builder().build().toGlShaderProgram(context,useHdr)
            override fun isNoOp(inputWidth:Int,inputHeight:Int)=false
        })
        if(height>0&&height<info.h)fx.add(Presentation.createForHeight(height))
        if(cap>0 && info.fps>cap)fx.add(FrameDropEffect.createDefaultFrameDropEffect(cap.toFloat()))
        val depth=s.read("track33").coerceIn(0,3)
        val track=if(!hdr&&depth>0&&Build.VERSION.SDK_INT>=29)Track33(depth) else null
        if(track!=null)fx.add(androidx.media3.effect.ByteBufferGlEffect(track))
        val cut=s.read("cut");val dialogue=s.read("speech");val noise=s.read("gate")
        val filters=if(info.audio&&!s.on("dry")&&cut+dialogue+noise>0)listOf(Sound44(0,cut,dialogue,noise)) else emptyList()
        val item=EditedMediaItem.Builder(MediaItem.fromUri(u)).setEffects(Effects(filters,fx)).build()
        val seq=if(info.audio)EditedMediaItemSequence.withAudioAndVideoFrom(listOf(item)) else EditedMediaItemSequence.withVideoFrom(listOf(item))
        val composition=Composition.Builder(seq).setHdrMode(if(hdr)Composition.HDR_MODE_KEEP_HDR else Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
        val path=File.createTempFile("delivery32",".mp4",a.cacheDir)
        val window=AlertDialog.Builder(a).setTitle("Exporting a new copy").setMessage("The original stays in your library.").setCancelable(false)
            .setNegativeButton("Cancel",null).show()
        fun fail(reason:String){
            path.delete()
            s.put("exportError34",reason)
            if(!a.isDestroyed && !a.isFinishing){
                window.dismiss()
                AlertDialog.Builder(a).setTitle("Export stopped").setMessage(reason+"\nYour original is still in the library.")
                    .setPositiveButton("Close",null).show()
            }
        }
        runCatching{
            val encoder=DefaultEncoderFactory.Builder(a).setEnableFallback(false)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(mbps*1000000).build()).build()
            // First-time model startup and GPU readback can delay the first video
            // samples on slower devices. Keep the normal timeout for ordinary copies.
            val transformer=Transformer.Builder(a).apply{
                if(track!=null)setMaxDelayBetweenMuxerSamplesMs(45_000L)
            }.setEncoderFactory(encoder)
                .setVideoMimeType(if(hevc)MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264)
                .addListener(object:Transformer.Listener{
                    override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
                        fail("Encoder or processing error (${exception.errorCodeName}). "+
                            if(track!=null)"Try disabling people tracking or lowering the export height."
                            else "Try AVC at a lower resolution and check available storage.")
                    }
                    override fun onCompleted(composition:Composition,result:ExportResult){
                        if(!a.isDestroyed)window.getButton(-2).isEnabled=false
                        io.execute{
                            val saved=runCatching{
                                val meta=ClarityExport.info(a,Uri.fromFile(path))
                                if(meta.duration<=0 || abs(meta.duration-info.duration)>=max(500L,info.duration/100))
                                    throw InvalidDelivery("Export duration differs from the source. Check the source timing before retrying.")
                                if(info.audio&&!meta.audio)
                                    throw InvalidDelivery("Missing audio track. Try exporting with audio processing bypassed.")
                                ClarityExport.publish(a,path,"DU_Delivery")
                            }
                            path.delete()
                            a.runOnUiThread{
                                if(!a.isDestroyed&&!a.isFinishing){
                                    window.dismiss()
                                    saved.fold({uri->
                                        s.put("trackingReceipt33",track?.let{"Tracking ${it.subjects}/${it.processed} frames"}?:"Tracking off")
                                        done(uri)
                                        if(track!=null)Toast.makeText(a,"People in ${track.subjects} of ${track.processed} frames. Other frames kept sharp.",Toast.LENGTH_LONG).show()
                                        if(send)runCatching{a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
                                            type="video/mp4";putExtra(Intent.EXTRA_STREAM,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        },"Share delivery"))}
                                    },{e->
                                        val problem=(e as? InvalidDelivery)?.message
                                        fail(problem?:"Could not verify or save this copy. Check available space and source access.")
                                    })
                                }
                            }
                        }
                    }
                }).build()
            window.getButton(-2).setOnClickListener{transformer.cancel();path.delete();window.dismiss()}
            transformer.start(composition,path.absolutePath)
        }.onFailure{fail("Could not start the export. Check source access, storage and the chosen output format.")}
    }
}
