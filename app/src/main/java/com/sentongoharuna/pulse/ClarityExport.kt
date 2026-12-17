package com.sentongoharuna.pulse

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.*
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

@androidx.annotation.OptIn(UnstableApi::class)
internal object ClarityExport {
    private val io=Executors.newSingleThreadExecutor()
    data class Info(val w:Int,val h:Int,val rate:Int,val fps:Float,val audio:Boolean,val duration:Long,val room29:Float=0f,val plan31:Detail28?=null) {
        val summary:String get()=listOfNotNull("$w × $h",
            if(rate>0) String.format(Locale.US,"%.1f Mbps file",rate/1e6) else null,
            if(fps>0) String.format(Locale.US,"%.1f fps",fps) else null).joinToString(" · ")
    }
    fun info(c:Context,u:Uri):Info {
        val r=MediaMetadataRetriever()
        try {
            r.setDataSource(c,u)
            fun n(key:Int)=r.extractMetadata(key)?.toIntOrNull() ?: 0
            val a=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val b=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val rotate=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)%180!=0
            require(a>0 && b>0) { "Cannot read source dimensions" }
            val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val frames=if(Build.VERSION.SDK_INT>=28) n(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT) else 0
            return Info(if(rotate) b else a,if(rotate) a else b,n(MediaMetadataRetriever.METADATA_KEY_BITRATE),
                if(duration>0) frames*1000f/duration else 0f,
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes",duration)
        } finally { r.release() }
    }
    fun read(c:Activity,u:Uri,done:(Info?)->Unit) = read29(c,u,null,done)
    private fun read29(c:Activity,u:Uri,detail:Detail28?,done:(Info?)->Unit) {
        io.execute {
            val meta=runCatching {
                val info=info(c.applicationContext,u)
                if(detail!=null)info.copy(room29=Room29.amount(c.applicationContext,u,detail),plan31=Scene31.resolveFile(c.applicationContext,u,detail)) else info
            }.getOrNull()
            c.runOnUiThread { if(!c.isDestroyed && !c.isFinishing) done(meta) }
        }
    }
    fun publish(c:Context,file:File,prefix:String="DU_Clarity"):Uri {
        val name="${prefix}_${System.currentTimeMillis()}.mp4"
        if(Build.VERSION.SDK_INT<29) {
            val target=File(c.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: c.filesDir,name)
            try { file.copyTo(target); return Uri.fromFile(target) }
            catch(e:Exception) { target.delete(); throw e }
        }
        val r=c.contentResolver
        val fields=ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME,name)
            put(MediaStore.Video.Media.MIME_TYPE,"video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/develop.uganda")
            put(MediaStore.Video.Media.IS_PENDING,1)
        }
        val uri=requireNotNull(r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,fields))
        try {
            requireNotNull(r.openOutputStream(uri,"w")).use { out -> file.inputStream().use { it.copyTo(out) } }
            check(r.update(uri,ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING,0) },null,null)==1)
            return uri
        } catch(e:Exception) {
            runCatching { r.delete(uri,null,null) }
            throw e
        }
    }

    class Task(val host:Activity,val uri:Uri,val settings:ClarityStyle,val light:MixedLook?=null,val detail:Detail28?=null,val done:(Result<Uri>)->Unit) {
        private var transformer:Transformer?=null
        private var job=0L
        private var file:File?=null
        @Volatile private var cancelled=false
        @Volatile var publishing=false
            private set
        fun progress():Int? {
            val t=transformer ?: return null
            val h=ProgressHolder()
            return if(t.getProgress(h)==Transformer.PROGRESS_STATE_AVAILABLE) h.progress else null
        }
        fun cancel() {
            if(publishing) return
            cancelled=true
            IslandActivityCentre.end(job,"Export cancelled")
            transformer?.cancel()
            transformer=null
            file?.delete()
        }
        fun start() {
            read29(host,uri,detail) { meta ->
                if(cancelled) return@read29
                try {
                    require(settings.applies || light?.graded==true || detail?.active==true) { "Enable a filter before saving" }
                    requireNotNull(meta) { "Video details unavailable" }
                    val tmp=File.createTempFile("clarity-", ".mp4",host.cacheDir)
                    file=tmp
                    val effects=mutableListOf<androidx.media3.common.Effect>()
                    if(detail!=null)effects.add(DetailEffect28(meta.plan31 ?: detail,meta.room29)) else effects.add(ClarityEffect(settings))
                    if(light?.graded==true)effects.add(MixedEffect(light))
                    val item=EditedMediaItem.Builder(MediaItem.fromUri(uri)).setEffects(
                        Effects(Sound44.list(detail),effects)).build()
                    val sequence=if(meta.audio) EditedMediaItemSequence.withAudioAndVideoFrom(listOf(item))
                        else EditedMediaItemSequence.withVideoFrom(listOf(item))
                    val composition=Composition.Builder(sequence)
                        .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
                    val bits=maxOf(meta.rate,(meta.w.toLong()*meta.h*maxOf(30f,meta.fps)*.42f).toInt())
                        .coerceIn(4_000_000,150_000_000)
                    val codec=DefaultEncoderFactory.Builder(host).setEnableFallback(detail?.flags41?.contains(65)==true)
                        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bits).build()).build()
                    transformer=Transformer.Builder(host).setEncoderFactory(codec)
                        .setVideoMimeType(if(detail?.flags41?.contains(65)==true)MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264)
                        .addListener(object:Transformer.Listener {
                            override fun onCompleted(composition:Composition,result:ExportResult) {
                                transformer=null
                                if(cancelled) { tmp.delete(); return }
                                publishing=true
                                IslandActivityCentre.update(job,"Saving export")
                                io.execute {
                                    val outcome=runCatching {
                                        val saved=info(host.applicationContext,Uri.fromFile(tmp))
                                        check(saved.w==meta.w && saved.h==meta.h) { "Encoder changed the dimensions" }
                                        check(!meta.audio || saved.audio) { "Audio track missing" }
                                        check(saved.duration>0) { "Empty output" }
                                        if((detail!=null || light!=null) && meta.duration>0){
                                            check(kotlin.math.abs(saved.duration-meta.duration)<=maxOf(300L,meta.duration/100)){ "Copy duration changed" }
                                        }
                                        if(detail!=null){
                                            val original=TakeCheck28.inspect(host.applicationContext,uri)
                                            val checked=TakeCheck28.inspect(host.applicationContext,Uri.fromFile(tmp))
                                            check(checked.count==original.count && kotlin.math.abs(checked.span-original.span)<50000L){"Frame timing changed"}
                                            check(!checked.early || original.early){"Audio ended early"}
                                        }
                                        publish(host.applicationContext,tmp,when{
                                            detail!=null->"DU_Detail"
                                            light!=null->"DU_MixedLight"
                                            else->"DU_Clarity"
                                        })
                                    }
                                    tmp.delete()
                                    host.runOnUiThread {
                                        publishing=false
                                        IslandActivityCentre.end(job,if(outcome.isSuccess)"Export complete" else "Export failed")
                                        if(!host.isDestroyed && !host.isFinishing) done(outcome)
                                    }
                                }
                            }
                            override fun onError(composition:Composition,result:ExportResult,exception:ExportException) {
                                fail(exception)
                            }
                        }).build().also { it.start(composition,tmp.absolutePath);job=IslandActivityCentre.begin(if(detail!=null)"Vivid Detail" else if(light==null)"Clarity export" else "Light export",engine=it) }
                } catch(e:Exception) { fail(e) }
            }
        }
        private fun fail(e:Exception) {
            IslandActivityCentre.end(job,"Export failed")
            transformer=null
            file?.delete()
            if(!cancelled && !host.isDestroyed && !host.isFinishing) done(Result.failure(e))
        }
    }
}
