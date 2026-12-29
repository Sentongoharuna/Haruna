package com.sentongoharuna.pulse

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import java.io.File
import java.io.InterruptedIOException
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Only an audited output becomes a private reel. Never open the input for writing. */
@androidx.annotation.OptIn(UnstableApi::class)
internal object InterviewReel123{
    private fun root(c:Context)=File(c.filesDir,"interview-reels")
    fun list(c:Context)=root(c).listFiles().orEmpty().filter{it.extension=="mp4"}.sortedByDescending{it.lastModified()}
    fun render(c:Context,b:Book121,hd:Boolean,cues:List<Subtitle124>,progress:(String)->Unit):File{
        InterviewSafety122.checkpoint()
        val rows=b.ordered()
        require(rows.isNotEmpty())
        val duration=rows.sumOf{it.length}
        require(rows.all{it.length>=250}){"Trim each reel clip to at least 0.25 seconds."}
        val folder=root(c)
        check(folder.isDirectory || folder.mkdirs())
        folder.listFiles()?.filter{it.extension=="partial"}?.forEach{it.delete()}
        check(folder.usableSpace>256_000_000L+duration*(if(hd)1100L else 650L)){"Free more space for the reel or shorten it."}
        val source=Uri.parse(b.source)
        val m=MediaMetadataRetriever()
        val portrait:Boolean
        val audio:Boolean
        try{
            m.setDataSource(c,source)
            fun value(key:Int)=m.extractMetadata(key)?.toIntOrNull()?:0
            val w=value(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h=value(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            require(w>0 && h>0)
            portrait=if(value(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)%180==0)h>w else w>h
            audio=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes"
        }finally{m.release()}
        val x=if(hd)1920 else 1280
        val y=if(hd)1080 else 720
        val items=rows.map{cut->
            val clip=MediaItem.ClippingConfiguration.Builder().setStartPositionMs(cut.start).setEndPositionMs(cut.end).build()
            val media=MediaItem.Builder().setUri(source).setClippingConfiguration(clip).build()
            val fit=Presentation.createForWidthAndHeight(if(portrait)y else x,if(portrait)x else y,Presentation.LAYOUT_SCALE_TO_FIT)
            EditedMediaItem.Builder(media).setEffects(Effects(emptyList(),listOf(fit))).build()
        }
        val sequence=if(audio)EditedMediaItemSequence.withAudioAndVideoFrom(items) else EditedMediaItemSequence.withVideoFrom(items)
        val composition=Composition.Builder(sequence)
            .apply{
                if(cues.isNotEmpty())setEffects(Effects(emptyList(),listOf(
                    androidx.media3.effect.OverlayEffect(listOf(InterviewOverlay124(cues))))))
            }
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
        val name="DU-Highlights-"+System.currentTimeMillis()+"-"+UUID.randomUUID().toString().take(6)
        val tmp=File(folder,"$name.partial")
        val out=File(folder,"$name.mp4")
        try{
            encode(c,composition,tmp,progress)
            InterviewSafety122.checkpoint()
            progress("Checking duration and tracks…")
            InterviewMaster116.audit(c,Uri.fromFile(tmp),duration,audio)
            InterviewSafety122.checkpoint()
            check(tmp.renameTo(out))
            return out
        }finally{tmp.delete()}
    }
    // Media3 must be built, queried and cancelled on its own application looper.
    private fun encode(c:Context,composition:Composition,tmp:File,progress:(String)->Unit){
        val thread=HandlerThread("Interview MP4",android.os.Process.THREAD_PRIORITY_BACKGROUND).apply{start()}
        val handler=Handler(thread.looper)
        val finished=CountDownLatch(1)
        var error:Throwable?=null
        var worker:Transformer?=null
        fun finish(e:Throwable?){
            error=e
            finished.countDown()
        }
        try{
            handler.post{
                runCatching{
                    InterviewSafety122.checkpoint()
                    val engine=Transformer.Builder(c).setLooper(thread.looper)
                        .setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC)
                        .setMaxDelayBetweenMuxerSamplesMs(45000)
                        .addListener(object:Transformer.Listener{
                            override fun onCompleted(composition:Composition,exportResult:ExportResult){finish(null)}
                            override fun onError(composition:Composition,exportResult:ExportResult,exportException:ExportException){finish(exportException)}
                        }).build()
                    worker=engine
                    engine.start(composition,tmp.absolutePath)
                }.onFailure{finish(it)}
            }
            var tick=0
            while(!finished.await(200,TimeUnit.MILLISECONDS)){
                InterviewSafety122.checkpoint()
                if(++tick%5==0)handler.post{
                    val h=ProgressHolder()
                    if(finished.count>0 && worker?.getProgress(h)==Transformer.PROGRESS_STATE_AVAILABLE)
                        progress("Rendering MP4   /   "+h.progress+"%")
                }
            }
            error?.let{throw it}
        }finally{
            val closed=CountDownLatch(1)
            handler.post{
                try{if(finished.count>0)runCatching{worker?.cancel()}}
                finally{thread.quitSafely();closed.countDown()}
            }
            try{closed.await(15,TimeUnit.SECONDS)}catch(_:InterruptedException){throw InterruptedIOException()}
        }
    }
    @androidx.annotation.RequiresApi(29)
    fun gallery(c:Context,file:File):Uri{
        val resolver=c.contentResolver
        val values=ContentValues().apply{
            put(MediaStore.Video.Media.MIME_TYPE,"video/mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME,file.name)
            put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/DU Interviews")
            put(MediaStore.Video.Media.IS_PENDING,1)
        }
        val uri=requireNotNull(resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values))
        try{
            requireNotNull(resolver.openOutputStream(uri)).use{out->file.inputStream().use{input->
                val buf=ByteArray(131072)
                while(true){
                    InterviewSafety122.checkpoint()
                    val n=input.read(buf)
                    if(n<0)break
                    out.write(buf,0,n)
                }
            }}
            InterviewSafety122.checkpoint()
            check(resolver.update(uri,ContentValues().apply{put(MediaStore.Video.Media.IS_PENDING,0)},null,null)==1)
            return uri
        }catch(t:Throwable){resolver.delete(uri,null,null);throw t}
    }
}
