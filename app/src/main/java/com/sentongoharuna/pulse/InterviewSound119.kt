package com.sentongoharuna.pulse

import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.*

internal fun db119(x:Double)=if(x<=0)-120.0 else 20*log10(x)
internal fun level119(x:Double)=if(x<=0)"−∞" else "%.1f".format(Locale.US,db119(x))
internal fun seconds119(ms:Long)="%.1fs".format(Locale.US,ms/1000.0)

/** Live readings are recorder status samples. No second microphone or decoder during capture. */
internal class Monitor119 {
    val trail=DoubleArray(48){-1.0}
    var count=0
    var peak=-1.0
    var current=-1.0
    var quiet=0L
    private var start=-1L
    private var last=-1L
    fun sample(ms:Long,value:Double?,floor:Int){
        current=value?.takeIf{it.isFinite() && it>=0}?:-1.0
        if(last<0 || ms-last !in 0..1000 || current<0 || db119(current)>=floor)start=-1
        if(current>=0 && db119(current)<floor && start<0)start=ms
        quiet=if(start<0)0 else ms-start
        last=ms
        peak=max(peak,current)
        trail[count++%trail.size]=current
    }
    fun message(warn:Int)=when{
        current<0->"Mic muted or unavailable"
        db119(current)>=warn->"High peak · lower input"
        quiet>=1500->"Low for "+seconds119(quiet)+" · check mic"
        else->"Peak "+level119(peak)+" dBFS"
    }
}

internal data class Window119(val ms:Long,val end:Long,val peak:Double,val energy:Double,val frames:Int,
    val left:Double,val right:Double,val hot:Int){
    val rms get()=sqrt(energy/frames)
}
internal data class Gap119(val start:Long,val end:Long)
internal class Sound119(val rate:Int,val channels:Int){
    val windows=ArrayList<Window119>()
    private var peak=0.0
    private var energy=0.0
    private var left=0.0
    private var right=0.0
    private var count=0
    private var hot=0
    private var startUs=0L
    private fun flush(){
        if(count==0)return
        windows.add(Window119(startUs/1000,(startUs+count*1000000L/rate)/1000,peak,energy/channels,count,left,right,hot))
        peak=0.0;energy=0.0;left=0.0;right=0.0;count=0;hot=0
    }
    fun read(data:ByteBuffer,bytes:Int,pts:Long){
        require(rate>=1000 && channels in 1..32 && bytes in listOf(2,4))
        val time=max(0L,pts)
        if(count!=0 && abs(time-startUs-count*1000000L/rate)>10000)flush()
        var offset=0
        while(data.remaining()>=channels*bytes){
            if(count==0)startUs=time+offset*1000000L/rate
            var high=false
            for(channel in 0 until channels){
                val x=if(bytes==2)data.short/32768.0 else data.float.toDouble()
                require(x.isFinite())
                peak=max(peak,abs(x));energy+=x*x
                if(channel==0)left+=x*x
                if(channel==1)right+=x*x
                if(abs(x)>=.999)high=true
            }
            if(high)hot++
            offset++;count++
            if(count>=rate/10)flush()
        }
        require(windows.size<=144000){"Review limited to four hours"}
    }
    fun finish():Sound119{flush();check(windows.isNotEmpty());return this}
    fun section(from:Long,to:Long,floor:Int,minimum:Int):Section119{
        // Use window midpoints so adjacent question and answer sections cannot double count.
        val selected=windows.filter{(it.ms+it.end)/2 in from until to}
        val gaps=mutableListOf<Gap119>()
        var start=-1L;var end=0L
        fun close(){
            if(start>=0 && end-start>=minimum)gaps.add(Gap119(start,end))
            start=-1L
        }
        for(w in selected){
            if(db119(w.rms)>=floor){close();continue}
            if(w.ms-end>10)close()
            if(start<0)start=max(from,w.ms)
            end=min(to,w.end)
        }
        close()
        return Section119(selected,gaps,channels)
    }
}
internal class Section119(val data:List<Window119>,val gaps:List<Gap119>,val channels:Int){
    val frames=data.sumOf{it.frames.toLong()}.coerceAtLeast(1)
    val peak=data.maxOfOrNull{it.peak}?:0.0
    val rms=sqrt(data.sumOf{it.energy}/frames)
    val hot=data.sumOf{it.hot.toLong()}
    val left=sqrt(data.sumOf{it.left}/frames)
    val right=sqrt(data.sumOf{it.right}/frames)
    val quiet=gaps.sumOf{it.end-it.start}
    val longest=gaps.maxByOrNull{it.end-it.start}
    fun advice(warn:Int)=when{
        data.isEmpty()->"No samples in this interval"
        peak==0.0->"Digital silence · verify the microphone"
        hot>0->"Near full scale · listen for distortion"
        db119(peak)>=warn->"Limited headroom · check loud passages"
        channels==2 && abs(db119(left)-db119(right))>9->"Uneven channels · check left and right"
        db119(rms)<-40->"Low average level · check mic placement"
        else->"Within peak limit"
    }
}
