package com.sentongoharuna.pulse

import android.app.Activity
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.SingleColorLut
import androidx.media3.transformer.*
import java.io.File

/** Full length SDR curve-only copy. The Studio render path owns layered finishing. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class ToneShare972(private val host:Activity, private val source:Uri,
    private val params:Map<String,Int>, private val hevc:Boolean, private val rate:Int,
    private val done:(String)->Unit) {
    var global99:Recipe943?=null
    private var engine:Transformer?=null
    private var tmp:File?=null
    @Volatile private var stopped=false
    private var saving=false
    fun cancel():Boolean {
        if(saving)return false
        stopped=true
        runCatching{engine?.cancel()}
        engine=null
        tmp?.delete()
        return true
    }
    private fun finish(message:String) {
        tmp?.delete()
        engine=null
        if(!stopped&&!host.isFinishing&&!host.isDestroyed)done(message)
    }
    fun start(){
        val app=host.applicationContext
        kotlin.concurrent.thread(name="DU-curve-copy"){
            val prepared=runCatching{
                val meta=ClarityExport.info(app,source)
                check(meta.duration>0){"Unreadable clip"}
                check(app.cacheDir.usableSpace>rate*250L*meta.duration+300000000L){"Free more storage before exporting"}
                meta to (global99?.let{Gpu99.cube(it)}?:MonitorCube942(0,100,0,Tone972.Engine(params)).mediaCube())
            }
            host.runOnUiThread{
                if(stopped||host.isDestroyed)return@runOnUiThread
                try{
                    val (meta,cube)=prepared.getOrThrow()
                    check(!Render943.hot(host)){"Render currently unavailable"}
                    val f=File.createTempFile("du-tone",".mp4",app.cacheDir)
                    tmp=f
                    val effect=SingleColorLut.createFromCube(cube)
                    val item=EditedMediaItem.Builder(MediaItem.fromUri(source))
                        .setEffects(Effects(emptyList(),listOf(effect))).build()
                    val sequence=if(meta.audio)EditedMediaItemSequence.withAudioAndVideoFrom(listOf(item))
                        else EditedMediaItemSequence.withVideoFrom(listOf(item))
                    val encoder=DefaultEncoderFactory.Builder(host).setEnableFallback(false)
                        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(rate*1000000).build()).build()
                    engine=Transformer.Builder(host).setEncoderFactory(encoder)
                        .setVideoMimeType(if(hevc)MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264)
                        .addListener(object:Transformer.Listener{
                            override fun onCompleted(composition:Composition,result:ExportResult){
                                if(stopped)return
                                saving=true
                                kotlin.concurrent.thread(name="DU-curve-save"){
                                    val outcome=runCatching{
                                        val checkMeta=ClarityExport.info(app,Uri.fromFile(f))
                                        check(checkMeta.w==meta.w&&checkMeta.h==meta.h){"Output dimensions changed"}
                                        check(!meta.audio||checkMeta.audio){"Missing audio"}
                                        check(checkMeta.duration>0&&kotlin.math.abs(meta.duration-checkMeta.duration)<=maxOf(300L,meta.duration/100)){"Check source timing"}
                                        ClarityExport.publish(app,f,"DU_Tone")
                                    }
                                    host.runOnUiThread{finish(outcome.fold({"DU Tone copy saved to Movies"},{it.message?:"Save failed"}))}
                                }
                            }
                            override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
                                finish("Encoder failed. Try AVC or a lower rate.")
                            }
                        }).build()
                    engine!!.start(Composition.Builder(sequence).build(),f.path)
                }catch(e:Exception){finish(e.message?:"Export failed")}
            }
        }
    }
}
