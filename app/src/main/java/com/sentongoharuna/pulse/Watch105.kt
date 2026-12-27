package com.sentongoharuna.pulse

import kotlin.math.*

/** Rolling PCM evidence on the existing authorised microphone path. No raw history. */
internal class Watch105(private val floor:Int,private val ceiling:Int){
    private var xx=0L;private var yy=0L;private var xy=0L
    private var n=0L;private var top=0
    private var peak=-100;private var quiet=0L;private var lowRun=0L;private var longest=0L
    private var hot=0L;private var imbalance=0L;private var anti=0L;private var first=-1L
    private var ticks=0L
    @Volatile var hint="";private set
    private fun db(v:Double)=if(v<1) -100 else (20*log10(v/32768)).roundToInt().coerceIn(-100,0)
    fun frame(l:Int,r:Int,stereo:Boolean,hz:Int){
        xx+=l.toLong()*l;yy+=r.toLong()*r;xy+=l.toLong()*r
        top=maxOf(top,abs(l),abs(r))
        if(++n<hz/10)return
        val a=db(sqrt(xx.toDouble()/n));val b=db(sqrt(yy.toDouble()/n))
        val rms=max(a,b)
        val reverse=stereo&&min(a,b)>-55&&xy<-.55*sqrt(xx.toDouble()*yy)
        val unbalanced=stereo&&rms>floor&&abs(a-b)>=12
        val loud=db(top.toDouble())
        if(reverse)anti++
        if(unbalanced)imbalance++
        if(loud>=ceiling){hot++;if(first<0)first=ticks}
        if(rms<floor){quiet++;lowRun++;longest=max(longest,lowRun)}else lowRun=0
        peak=max(peak,loud);ticks++
        val advice=when{
            loud>=ceiling->"Peak $loud · lower gain"
            reverse->"Check stereo phase"
            unbalanced->"Check "+(if(a<b)"left" else "right")+" input"
            lowRun>=15->"Quiet · check mic"
            else->"Peak hold $peak"
        }
        hint="RMS $rms   ·   $advice"
        xx=0;yy=0;xy=0;n=0;top=0
    }
    fun report()=if(ticks==0L)"" else buildString{
        append("Peak hold $peak dBFS   ·   ${hot*100} ms at or above $ceiling dBFS")
        if(first>=0)append("   ·   First at ${first*100} ms")
        append("\nQuiet below $floor dBFS   ${quiet*100} ms   ·   Longest ${longest*100} ms")
        if(imbalance>0)append("\nChannel difference ≥12 dB for ${imbalance*100} ms")
        if(anti>0)append("\nPossible phase cancellation for ${anti*100} ms. Check mono playback.")
    }
}
