package com.sentongoharuna.pulse

import android.media.AudioFormat
import androidx.camera.video.AudioProcessor
import androidx.camera.video.PassthroughAudioProcessor
import androidx.camera.video.Recorder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import org.json.JSONObject

/** One observer per recorder, no second mic, no samples retained or changed. */
internal class Meter33 : PassthroughAudioProcessor() {
    val receipt=Receipt34()
    val timing98=androidx.camera.video.AudioDrain98(receipt.flow::input)
    private var peaks=Plateau34()
    @Volatile var watch105:Watch105?=null;private set
    private var channels=0
    private var rate=0
    private var active=false
    private var total=0L
    private var limits=0L
    private var first=-1L
    private val peak=IntArray(2)
    private var different=false
    private var last=0L
    @Volatile var left=-100;private set
    @Volatile var right=-100;private set
    @Volatile var stereo=false;private set
    @Volatile var at=0L;private set

    @Synchronized override fun configure(inputAudioFormat:AudioProcessor.AudioFormat):AudioProcessor.AudioFormat {
        channels=if(inputAudioFormat.encoding==AudioFormat.ENCODING_PCM_16BIT)inputAudioFormat.channelCount else 0
        rate=inputAudioFormat.sampleRate
        return inputAudioFormat
    }
    val session get()=receipt.session
    fun prepare98(app:android.content.Context,name:String,pre:Int=0){
        receipt.session?.end()
        timing98.reset()
        receipt.session=Session98(app.applicationContext,name,receipt.flow,pre)
        begin()
    }
    @Synchronized fun begin(){
        watch105=session?.prefs?.takeIf{it.getInt("watch105",1)==1}?.let{
            Watch105(it.getInt("floor105",-48),it.getInt("ceiling105",-3))
        }
        peaks=Plateau34()
        receipt.flow.begin()
        total=0;limits=0;first=-1;different=false;peak.fill(0)
        left=-100;right=-100;at=0;last=0;stereo=false;active=true
    }
    override fun onAudioBuffer(buffer:ByteBuffer){observe(buffer,System.nanoTime())}
    @Synchronized fun observe(buffer:ByteBuffer,now:Long){
        if(!active||timing98.cutoff!=Long.MAX_VALUE||channels !in 1..2||rate<=0)return
        session?.offer(buffer,rate,channels)
        buffer.order(ByteOrder.nativeOrder())
        var pos=buffer.position()
        val end=buffer.limit()-2*channels
        val watch=watch105
        while(pos<=end){
            val x=buffer.getShort(pos)
            if(watch!=null)watch.frame(x.toInt(),if(channels==2)buffer.getShort(pos+2).toInt() else x.toInt(),channels==2,rate)
            for(c in 0 until channels){
                val value=if(c==0)x else buffer.getShort(pos+2)
                peaks.add(c,value.toInt(),total)
                if(value!=x)different=true
                if(value==Short.MAX_VALUE||value==Short.MIN_VALUE){
                    if(first<0)first=total*1000/rate
                    limits++
                }
                peak[c]=max(peak[c],abs(value.toInt()))
            }
            pos+=2*channels
            total++
        }
        if(total>0 && (last==0L||now-last>=80_000_000L)){
            fun db(v:Int)=if(v==0)-100 else (20*log10(v/32768.0)).roundToInt()
            left=db(peak[0]);right=db(peak[1]);stereo=channels==2
            peak.fill(0);last=now;at=now
        }
    }
    fun fresh()=at!=0L && System.nanoTime()-at in 0..800_000_000L
    fun label()=if(!fresh())"" else if(stereo)"L $left   R $right dBFS" else "Mono $left dBFS"
    @Synchronized fun end():String{
        active=false
        receipt.flow.drain98=timing98.summary()
        receipt.session?.end()
        receipt.session=null
        if(total==0L)return ""
        val kind=when{channels==1->"Mono";different->"Stereo";else->"Two identical channels"}
        return "$kind   ·   $total PCM frames observed\n$limits full-scale samples"+
            (if(first>=0)"   ·   First at $first ms. Check for audible clipping." else "")+"\n"+peaks.summary(rate)+"\n"+watch105?.report().orEmpty()
    }
    companion object {
        fun attach(b:Recorder.Builder)=Meter33().also{
            androidx.camera.video.DuEncoderProbe35.install(b,it.receipt.flow::encoded,it.timing98)
            b.setAudioProcessors(listOf(it)).setMuxerFactory(it.receipt)}
        fun write(t:JSONObject?,line:String,failures:Int,lost:Int){
            t?.put("pcm33",line)?.put("issues33","Camera failures  $failures   ·   Lost buffers  $lost")
        }
    }
}
