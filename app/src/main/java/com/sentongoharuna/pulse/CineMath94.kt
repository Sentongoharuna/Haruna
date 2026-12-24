package com.sentongoharuna.pulse

import kotlin.math.*
import java.util.Locale

internal object CineMath94 {
    fun text(value:Double,places:Int=1)=String.format(Locale.US,"%."+places+"f",value)
    fun shutter(fps:Int,angle:Int):Long {
        require(fps in 1..240 && angle in 1..360)
        return (1e9*angle/360/fps).roundToLong()
    }
    fun degrees(fps:Int,ns:Long)=360.0*fps*ns/1e9
    fun ndStops(meterNs:Long,meterIso:Int,targetNs:Long,targetIso:Int):Double{
        require(minOf(meterNs,targetNs)>0&&minOf(meterIso,targetIso)>0)
        return max(0.0,log2(targetNs.toDouble()*targetIso/(meterNs.toDouble()*meterIso)))
    }
    fun minutes(bytes:Long,bps:Long)=((bytes-256_000_000L).coerceAtLeast(0L)*8/(bps.coerceAtLeast(1)+256000)/60)
    // Engineering experiment only. Never apply to processed camera frames or tag a capture with this profile.
    fun encodeStudy(linear:Double):Double{require(linear in 0.0..16.0);return ln1p(linear*64)/ln(1025.0)}
    fun decodeStudy(code:Double):Double{require(code in 0.0..1.0);return expm1(code*ln(1025.0))/64}
    fun wb(k:Int,tint:Int):FloatArray{
        require(k in 2000..9500 && tint in -25..25)
        val shift=(k-5500)/4500.0
        return normalise(2*exp(.58*shift),1-tint/100.0,1.8*exp(-.70*shift))
    }
    fun normalise(r:Double,g:Double,b:Double):FloatArray{
        val m=minOf(r,g,b)
        require(m>0 && maxOf(r,g,b)/m<=4.0)
        return floatArrayOf((r/m).toFloat(),(g/m).toFloat(),(b/m).toFloat())
    }
    data class Meter(val r:Double,val g:Double,val b:Double,val clipped:List<Double>,val noise:Double){
        val grey get()=(.2126*r+.7152*g+.0722*b)/255*100
        fun gains(prev:FloatArray):FloatArray{
            require(grey in 14.0..84.0 && minOf(r,g,b)>16 && maxOf(r,g,b)<238 && noise<15)
            return normalise(prev[0]/r,(prev[1]+prev[2])*.5/g,prev[3]/b)
        }
    }
    fun meter(pixels:IntArray,w:Int):Meter{
        require(w>0 && pixels.isNotEmpty() && pixels.size%w==0)
        val h=pixels.size/w
        var r=0.0;var g=0.0;var b=0.0;var g2=0.0;var n=0
        val clip=IntArray(3)
        for((i,p) in pixels.withIndex()){
            val cr=p shr 16 and 255;val cg=p shr 8 and 255;val cb=p and 255
            if(cr>=250)clip[0]++
            if(cg>=250)clip[1]++
            if(cb>=250)clip[2]++
            if(abs(i%w-w/2)<=w/10 && abs(i/w-h/2)<=h/10){
                r+=cr;g+=cg;b+=cb;g2+=cg*cg;n++
            }
        }
        return Meter(r/n,g/n,b/n,clip.map{100.0*it/pixels.size},sqrt(max(0.0,g2/n-(g/n).pow(2))))
    }
    /** Presentation timestamps may be out of decode order in an HEVC file. */
    data class Cadence(val fps:Double,val count:Int,val gaps:Int,val same:Int,val irregular:Int){
        val warning get()=fps<=0.0||gaps>0||same>0||irregular*10>count
        override fun toString()=when{
            count<2->"Too few timestamps"
            fps<=0.0->"Invalid frame timestamps"
            else->text(fps,2)+" fps · "+count+" samples\n$gaps gaps · $same repeated timestamps · $irregular uneven"
        }
    }
    fun cadence(pts:List<Long>,target:Int)=timing(pts,target).toString()
    fun timing(pts:List<Long>,target:Int):Cadence{
        if(pts.size<2)return Cadence(0.0,pts.size,0,0,0)
        val times=pts.sorted()
        val elapsed=times.last()-times.first()
        if(elapsed<=0)return Cadence(0.0,pts.size,0,0,0)
        val fps=(times.size-1)*1e6/elapsed
        val interval=1e6/target.takeIf{it>0}?.toDouble().let{it?:fps}
        var gaps=0;var same=0;var irregular=0
        for(i in 1..times.lastIndex){
            val step=times[i]-times[i-1]
            if(step==0L)same++ else if(step>interval*1.5)gaps++ else if(abs(step-interval)>interval*.12)irregular++
        }
        return Cadence(fps,pts.size,gaps,same,irregular)
    }
}
