package com.sentongoharuna.pulse

import kotlin.math.*

internal object Engine13 {
    val profiles=listOf("Inherited","Maximum","Professional","Balanced","Long Take","Night","Sports","Interview")
    val modes=listOf("Inherited","Off","Optical only","Standard","Walking","Running","Professional pan","Horizon lock","Tripod","Automatic")
    fun supported(id:Int,optical:Boolean,eis:Boolean,gyro:Boolean,gravity:Boolean)=when(id){
        0,1->true
        2->optical
        3->eis
        4,5,6,8->gyro
        7->gravity
        9->gyro||optical||eis
        else->false
    }
    fun motionFlags(mode:Int,gyro:Boolean,gravity:Boolean,skew:Boolean):Set<Int> = buildSet {
        if(gyro&&mode in 4..9){
            add(when(mode){5->51;6->52;else->50})
            if(mode==6||mode==9)add(56)
            if(skew)add(55)
        }
        if(gravity&&mode==7)add(54)
    }
    // A target for the next encoder configuration. Never renegotiate a live stream.
    fun bitrate(base:Int,profile:Int,motion:Int,texture:Int,maxRate:Int):Int {
        if(base<=0||profile !in 1..7||maxRate<base)return base
        val factor=listOf(1.0,1.38,1.22,1.0,.78,1.08,1.32,1.04)[profile]
        val complexity=(motion.coerceIn(0,100)*.0018+texture.coerceIn(0,100)*.0009)
        return (base*(factor+complexity)).roundToInt().coerceIn(minOf(base,4000000),maxRate)
    }
    fun minutes(free:Long,rate:Int,copies:Int):Long? =
        if(rate<=0||free<=0)null else ((free-384000000).coerceAtLeast(0)*8.0/60/(rate+512000)/copies.coerceAtLeast(1)).toLong()
    fun shake(x:Float,y:Float,z:Float,panX:Float,panY:Float):String {
        val jitter=hypot(x-panX,y-panY)
        return when{
            abs(z)>.5f->"Fast roll"
            jitter>.46f->"Uneven movement"
            max(abs(panX),abs(panY))>.18f->if(abs(panX)>abs(panY))"Tilting" else "Panning"
            jitter<.065f&&abs(z)<.055f->"Steady"
            else->"Handheld"
        }
    }
}

/** Video encoder PTS only. Do not use callback arrival time or count microphone packets. */
internal class Cadence13 {
    @Volatile var format=""
    @Volatile var fps=0.0
    @Volatile var bps=0
    @Volatile var slow=false
    private var start=-1L
    private var last=-1L
    private var frames=0
    private var bytes=0L
    private var gaps=0
    private var good=0
    fun sample(us:Long,size:Int){
        if(size<=0||us<0||us<=last)return
        if(start<0){start=us;last=us;return}
        if(fps>0 && us-last>1_760_000/fps){gaps++;good=0;if(gaps>=2)slow=true}
        else if(++good>=45){slow=false;gaps=0}
        last=us;bytes+=size;frames++
        val span=us-start
        if(span>=900000){
            fps=frames*1e6/span;bps=(bytes*8e6/span).roundToInt()
            frames=0;bytes=0;start=us
        }
    }
    fun line()=format.ifEmpty{"Waiting for video"}+if(fps<=0)" · measuring" else
        java.lang.String.format(java.util.Locale.US," · %.1f fps · %.1f Mb/s",fps,bps/1e6)
}
