package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.Toast
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.*
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs

/** Run only on a finalized clean file. Timed copies never replace or edit the master. */
@androidx.annotation.OptIn(UnstableApi::class)
internal object TimeCopy {
    private val io=Executors.newSingleThreadExecutor()
    private val ui=Handler(Looper.getMainLooper())
    private val queue=java.util.ArrayDeque<()->Unit>()
    private var busy=false
    private var active:Transformer?=null
    private fun advance(){
        if(!busy && queue.isNotEmpty()){busy=true;queue.removeFirst().invoke()}
    }
    fun enqueue(context:Context,uri:Uri,speed:Float,done:((Result<Uri>)->Unit)?=null) {
        val app=context.applicationContext
        ui.post {
            if(done==null) Toast.makeText(app,"Original saved · making $speed× copy",Toast.LENGTH_SHORT).show()
            queue.addLast {
                fun complete(r:Result<Uri>){
                    active=null
                    if(done!=null)done(r)
                    else {
                        r.getOrNull()?.let{WorkflowSetup.prefs(app).edit().putString("time.last",it.toString()).apply()}
                        Toast.makeText(app,if(r.isSuccess)"$speed× copy saved · Movies/develop.uganda" else "Copy failed. Original retained. "+(r.exceptionOrNull()?.message?:"").take(70),Toast.LENGTH_LONG).show()
                    }
                    busy=false;advance()
                }
                io.execute {
                    val info=runCatching { ClarityExport.info(app,uri) }
                    ui.post start@{
                        val source=info.getOrNull()
                        if(source==null || source.duration<=0 || speed<=0f || speed==1f){
                            complete(Result.failure(IllegalArgumentException("Cannot read take")));return@start
                        }
                        var path:File?=null
                        try {
                            val tmp=File.createTempFile("time-copy-",".mp4",app.cacheDir)
                            path=tmp
                            val rate=object:SpeedProvider {
                                override fun getSpeed(timeUs:Long)=speed
                                override fun getNextSpeedChangeTimeUs(timeUs:Long)=C.TIME_UNSET
                            }
                            val builder=EditedMediaItem.Builder(MediaItem.fromUri(uri)).setRemoveAudio(true).setSpeed(rate)
                            if(speed>1f)builder.setFrameRate(30)
                            val video=EditedMediaItemSequence.withVideoFrom(listOf(builder.build()))
                            val composition=Composition.Builder(video).setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
                            val bits=maxOf(source.rate,(source.w.toLong()*source.h*13L).coerceAtMost(120_000_000).toInt()).coerceIn(3_000_000,120_000_000)
                            val codec=DefaultEncoderFactory.Builder(app).setEnableFallback(false)
                                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bits).build()).build()
                            active=Transformer.Builder(app).setEncoderFactory(codec).setVideoMimeType(MimeTypes.VIDEO_H264)
                                .addListener(object:Transformer.Listener{
                                    override fun onCompleted(composition:Composition,result:ExportResult) {
                                        io.execute {
                                            val r=runCatching{
                                                val out=ClarityExport.info(app,Uri.fromFile(tmp))
                                                check(out.w==source.w && out.h==source.h && !out.audio && out.duration>0){"Video dimensions or streams changed"}
                                                val expected=source.duration/speed
                                                check(abs(out.duration-expected)<=maxOf(240f,expected*.08f)){"Playback speed was not applied"}
                                                ClarityExport.publish(app,tmp,if(speed<1)"DU_Slow" else "DU_Hyperlapse")
                                            }
                                            tmp.delete();ui.post{complete(r)}
                                        }
                                    }
                                    override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
                                        tmp.delete();complete(Result.failure(exception))
                                    }
                                }).build()
                            active!!.start(composition,tmp.absolutePath)
                        }catch(e:Exception){path?.delete();complete(Result.failure(e))}
                    }
                }
            }
            advance()
        }
    }
    fun reviewButton(a:Activity,box:LinearLayout) {
        val uri=WorkflowSetup.prefs(a).getString("time.last",null)?.let(Uri::parse)?:return
        box.addView(WorkflowSetup.button(a,"Review last speed copy","du_time_review"){
            if(uri.scheme=="content")runCatching{
                a.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri,"video/mp4")
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION))
            }.onFailure{Toast.makeText(a,"Open Movies in the gallery to review the copy",Toast.LENGTH_SHORT).show()}
            else Toast.makeText(a,"Saved in app Movies",Toast.LENGTH_LONG).show()
        })
    }
}
