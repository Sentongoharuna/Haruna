package com.sentongoharuna.pulse

import kotlin.math.*

internal class FieldLevels9732 {
    val luma=IntArray(256)
    val rgb=Array(3){IntArray(256)}
    var count=0;private set
    var total=0L;private set
    fun add(pixel:Int){
        val r=pixel shr 16 and 255;val g=pixel shr 8 and 255;val b=pixel and 255
        val y=luma(pixel)
        rgb[0][r]++;rgb[1][g]++;rgb[2][b]++
        luma[y]++;count++;total+=y
    }
    fun percent(range:IntRange)=range.sumOf{luma[it]}*100.0/count.coerceAtLeast(1)
    fun percentile(fraction:Double):Int{
        val target=ceil(fraction.coerceIn(0.0,1.0)*count).toInt().coerceAtLeast(1)
        var n=0
        for(i in luma.indices){n+=luma[i];if(n>=target)return i}
        return 0
    }
    fun mean()=total.toDouble()/count.coerceAtLeast(1)
    companion object{
        fun luma(pixel:Int)=((pixel shr 16 and 255)*54+(pixel shr 8 and 255)*183+(pixel and 255)*19+128) shr 8
        fun mask(y:Int,mode:Int,low:Int,high:Int):Int=when{
            mode==0->0
            mode==3->when{
                y<=low->0xff4947b5.toInt()
                y<65->0xff3284c0.toInt()
                y<110->0xff428f79.toInt()
                y<145->0xffa3a7a5.toInt()
                y<190->0xffda9485.toInt()
                y<high->0xfff7c250.toInt()
                else->0xfffe5356.toInt()
            }
            y<=low && mode==2->0xb62ca1ff.toInt()
            y>=high && mode==1->0xc8fc5151.toInt()
            else->0
        }
    }
}

/** Summary of authorised CameraX peak samples only. Never opens a microphone. */
internal class SoundLog9732 {
    val seconds=mutableMapOf<Int,Int>()
    val trace=IntArray(72){-100}
    var samples=0;private set
    var ceiling=-100;private set
    var loud=0;private set
    var quiet=0;private set
    var longest=0L;private set
    var firstRisk=-1L;private set
    var latest=-100;private set
    private var quietStart=-1L
    private var previous=-1L
    var risk=-2
    var floor=-42
    fun add(value:Double?,at:Long) {
        if(value==null || !value.isFinite() || value<0 || at<0){
            quietStart=-1;latest=-100;return
        }
        if(at<previous || at-previous>1500)quietStart=-1
        previous=at
        latest=(20*log10(value.coerceIn(.0001,1.0))).roundToInt()
        val second=(at/1000).toInt()
        if(second in 0..3599)seconds[second]=max(seconds[second]?:-100,latest)
        ceiling=max(ceiling,latest)
        trace[samples%trace.size]=latest
        samples++
        if(latest>=risk){loud++;if(firstRisk<0)firstRisk=at}
        if(latest<=floor){
            quiet++
            if(quietStart<0)quietStart=at
            longest=max(longest,at-quietStart)
        }else quietStart=-1
    }
    fun series()=IntArray(min(samples,trace.size)){trace[(max(0,samples-trace.size)+it)%trace.size]}
}

internal object FieldMath9732 {
    fun clock(ms:Long)=java.lang.String.format(java.util.Locale.ROOT,"%02d:%02d",ms.coerceAtLeast(0)/60000,ms.coerceAtLeast(0)/1000%60)
    fun shift(space:Float,anchor:Int)=space.coerceAtLeast(0f)*anchor.coerceIn(0,100)/100f
    fun remaining(sec:Int,elapsed:Long)=sec.coerceIn(1,3600)*1000L-elapsed.coerceAtLeast(0)
    fun next(size:Int,selected:Int)=if(selected+1 in 0 until size)selected+1 else selected
    fun db(value:Int)=if(value< -80)"—" else "$value dBFS"
}
