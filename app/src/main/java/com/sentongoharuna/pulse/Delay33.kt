package com.sentongoharuna.pulse

import android.media.*
import kotlin.math.*

/** Optional acoustic check. Measure play request to captured input read, including queues. */
internal class Delay33 {
    private var track:AudioTrack?=null
    private var start=0L
    private var next=0L
    private var tried=0
    private val hits=mutableListOf<Int>()
    private val tail=ShortArray(240)
    private val block=ShortArray(240+600)
    private var signal=0.0
    private var delay=0

    private val pulse=chirp()
    fun input(data:ShortArray,n:Int,now:Long){
        if(start==0L){
            if(now<next||tried>=3)return
            val tone=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(pulse.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
            track=tone
            check(tone.write(pulse,0,pulse.size)==pulse.size)
            tried++;signal=0.0;tail.fill(0)
            start=android.os.SystemClock.elapsedRealtime()
            tone.play()
            return
        }
        val count=n/8
        tail.copyInto(block)
        for(i in 0 until count)block[i+240]=data[i*8]
        val (pos,score)=match(block,count,pulse)
        val ms=(now-start).toInt()-(count-pos)/12
        if(score>signal && ms in 1..1400){signal=score;delay=ms}
        block.copyInto(tail,0,count,count+240)
        if(now-start>1500){

            if(signal>.52)hits.add(delay)
            close()
            start=0;next=now+500
        }
    }
    fun close(){track?.release();track=null}
    fun result(changes:Int):String{
        val v=hits.sorted()
        if(changes>0 || v.size<2 || v.last()-v.first()>120)return "No repeatable echo. Check volume, distance and route."
        return "Playback to mic read ≈ ${v[v.size/2]} ms (${v.first()}–${v.last()} ms, ${v.size} matches). Includes output, air and input buffers."
    }
    companion object{
        fun chirp()=ShortArray(960){i->
            val t=i/48000.0
            (3400*sin(Math.PI*i/960)*sin(2*Math.PI*t*(700+48000*t))).toInt().toShort()
        }
        fun match(x:ShortArray,count:Int,p:ShortArray):Pair<Int,Double>{
            var power=0.0
            for(j in 0..239)power+=p[4*j].toDouble()*p[4*j]
            var best=0.0;var at=0
            for(i in 0..count){
                var dot=0.0;var sum=0.0
                for(j in 0..239){
                    val v=x[i+j].toDouble()
                    dot+=p[4*j]*v;sum+=v*v
                }
                if(sum<240*25.0)continue
                val confidence=abs(dot)/sqrt(sum*power)
                if(confidence>best){best=confidence;at=i}
            }
            return at to best
        }
    }
}
