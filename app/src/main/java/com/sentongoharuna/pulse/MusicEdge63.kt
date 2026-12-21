package com.sentongoharuna.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import android.view.View
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Bottom edge spectrum from actual playback FFT. No synthetic playback animation. */
internal class MusicEdge63(context:Context):View(context) {
    private val audio=context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    private val bands=FloatArray(48)
    private var visualizer:Visualizer?=null
    private var lastSample=0L
    private var active=false
    private val colours=intArrayOf(0xffff965f.toInt(),0xffff529a.toInt(),0xffae63f8.toInt(),
        0xff6f8bff.toInt(),0xff34c4fa.toInt(),0xff5ce6cf.toInt())
    private val poll=object:Runnable {
        override fun run(){
            if(!isAttachedToWindow)return
            val enabled=WorkflowSetup.prefs(context).getBoolean("music63.edge",true)
            val playing=audio.isMusicActive
            val permitted=context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            if(enabled && playing && permitted && visualizer==null)start()
            if(!enabled || !playing || !permitted)stop()
            val fresh=enabled && playing && visualizer!=null && SystemClock.elapsedRealtime()-lastSample<1800L
            if(active!=fresh){active=fresh;visibility=if(fresh)VISIBLE else GONE}
            postDelayed(this,650L)
        }
    }
    init { tag="music63_bottom";visibility=GONE;isClickable=false;isFocusable=false
        contentDescription="Live music spectrum" }
    override fun onAttachedToWindow(){super.onAttachedToWindow();post(poll)}
    override fun onDetachedFromWindow(){removeCallbacks(poll);stop();super.onDetachedFromWindow()}
    private fun start(){
        runCatching {
            val v=Visualizer(0)
            check(v.setCaptureSize(Visualizer.getCaptureSizeRange().last())==Visualizer.SUCCESS)
            check(v.setDataCaptureListener(object:Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v:Visualizer,data:ByteArray,rate:Int){}
                override fun onFftDataCapture(v:Visualizer,data:ByteArray,rate:Int){
                    val copy=data.copyOf();post { if(v===visualizer)sample(copy) }
                }
            },min(20000,Visualizer.getMaxCaptureRate()),false,true)==Visualizer.SUCCESS)
            check(v.setEnabled(true)==Visualizer.SUCCESS)
            visualizer=v
        }.onFailure{stop()}
    }
    private fun stop(){runCatching{visualizer?.release()};visualizer=null;bands.fill(0f)
        active=false;visibility=GONE}
    private fun sample(fft:ByteArray){
        val n=fft.size/2-1
        if(n<=1)return
        for(i in bands.indices){
            val from=max(1,n.toDouble().pow(i.toDouble()/bands.size).toInt())
            val to=max(from+1,n.toDouble().pow((i+1.0)/bands.size).toInt())
            var peak=0f
            for(j in from until min(to,n))peak=max(peak,hypot(fft[j*2].toFloat(),fft[j*2+1].toFloat()))
            bands[i]=max(bands[i]*.72f,(ln(1f+peak)/5.1f).coerceIn(0f,1f))
        }
        lastSample=SystemClock.elapsedRealtime();invalidate()
    }
    override fun onDraw(canvas:Canvas){
        val density=resources.displayMetrics.density
        val pad=3f*density
        ink.style=Paint.Style.FILL;ink.color=0xc911151e.toInt()
        canvas.drawRoundRect(pad,pad,width-pad,height-pad,8f*density,8f*density,ink)
        ink.style=Paint.Style.STROKE;ink.strokeWidth=density;ink.color=0xff71889a.toInt()
        canvas.drawRoundRect(pad,pad,width-pad,height-pad,8f*density,8f*density,ink)
        ink.style=Paint.Style.FILL
        val available=width-pad*3
        val step=available/bands.size
        for(i in bands.indices){
            val v=bands[i]
            ink.color=colours[min(colours.lastIndex,i*colours.size/bands.size)]
            val x=pad*1.5f+i*step
            canvas.drawRoundRect(x,height-pad*1.7f-v*(height-pad*3),x+step*.7f,
                height-pad*1.7f,step*.16f,step*.16f,ink)
        }
    }
}
