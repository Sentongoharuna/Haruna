package com.sentongoharuna.pulse

import kotlin.math.*

/** The calibrated scale and the physical lens reading are distinct. */
internal object Range12 {
    fun zoom(lo:Float,hi:Float,t:Float)=lo*(hi/lo).pow(t.coerceIn(0f,1f))
    fun fraction(lo:Float,hi:Float,z:Float)=if(hi<=lo)0f else (ln(z/lo)/ln(hi/lo)).coerceIn(0f,1f)
    fun source(native:Float?,z:Float,crop:Float?):String=when{
        native==null||z<native*.91f->"Unconfirmed"
        z>native*1.55f->"Digital enlargement likely"
        (crop?:1f)>1.1f||z>native*1.09f->"Sensor crop likely"
        else->"Native range"
    }
    fun boundary(native:Float,light:Int,motion:Int)=native*when{
        light<55||motion>30->1.22f
        light<95->1.40f
        else->1.65f
    }
    fun pace(distance:Float,level:Int):Float {
        val d=((abs(distance)-.07f)/.93f).coerceIn(0f,1f)
        return sign(distance)*d*d*listOf(.32f,.92f,1.85f)[level.coerceIn(0,2)]
    }
    fun hold(z:Float,initial:Float,width:Float,x:Float,y:Float):Float {
        if(initial<=0||width<=0||x !in .25f.. .75f||y !in .23f.. .77f)return z
        val ratio=initial/width
        return if(abs(1f-ratio)<.08f)z else z*ratio.coerceIn(.935f,1.07f)
    }
    fun iso(now:Int,target:Int,low:Int,high:Int):Int {
        val step=max(1,(now*.085f).roundToInt())
        return target.coerceIn(now-step,now+step).coerceIn(low,high)
    }
    fun lightHz(hz:Int)=when(hz){
        50->"50 Hz   ·   try 1/50 or 1/100 s"
        60->"60 Hz   ·   try 1/60 or 1/120 s"
        else->"Frequency unconfirmed   ·   check a test clip"
    }
    data class Light(val subject:Int,val surround:Int,val bright:Int,val dark:Int,val warmth:Int,val tint:Int,
                     val mixed:Boolean,val side:Int,val face:Boolean,val neutralCount:Int){
        val advice get()=when{
            surround-subject>42&&bright>=2->"Turn towards the window or bounce light onto the subject."
            bright>=3->"Soften direct light. Check bright areas before lowering exposure."
            mixed->"Move into one light source. Turn off competing lamps or use a grey card."
            abs(side)>36->"Brighter on the "+(if(side>0)"right" else "left")+". Turn towards that side and bounce light into the shadows."
            dark>14||subject<39->"Move closer to a soft light. Add fill before raising ISO."
            else->"Even light. Place your key slightly above eye level."
        }
        val ev get()=when{
            bright>=3&&subject>=75->-.33f
            bright>=7&&subject>=52->-.33f
            bright<2&&surround-subject>42&&subject<90->.33f
            !face&&bright==0&&dark>15&&subject<45->.33f
            else->0f
        }
    }
    // The subject box is excluded from the surround. Only low-chroma samples vote on illuminants.
    fun measure(p:IntArray,w:Int,h:Int,q:Point101,faceWidth:Float?):Light{
        val rad=(faceWidth?.times(.34f)?:.105f).coerceIn(.035f,.23f)
        val n=IntArray(4);val cast=IntArray(4);var tint=0
        var subj=0;var sn=0;var bg=0;var bn=0;var hot=0;var dark=0;var left=0;var right=0
        var ln=0;var rn=0
        for(y in 0 until h step max(1,h/64))for(x in 0 until w step max(1,w/64)){
            val c=p[y*w+x];val v=Optics101.luma(c)
            val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
            if(maxOf(r,g,b)>=248)hot++
            if(v<=19)dark++
            if(abs(x-q.x*w)<=rad*w&&abs(y-q.y*h)<=rad*w){subj+=v;sn++}else{bg+=v;bn++}
            if(x<w/2){left+=v;ln++}else{right+=v;rn++}
            if(v in 42..220&&maxOf(r,g,b)-minOf(r,g,b)<55){
                val i=x*2/w+2*(y*2/h)
                cast[i]+=r-b;n[i]++;tint+=g-(r+b)/2
            }
        }
        val vals=n.indices.filter{n[it]>=16}.map{cast[it]/n[it]}
        val count=n.sum();val total=max(1,sn+bn)
        return Light(subj/max(1,sn),bg/max(1,bn),100*hot/total,100*dark/total,
            cast.sum()/max(1,count),tint/max(1,count),vals.size>1&&vals.max()-vals.min()>27,
            right/max(1,rn)-left/max(1,ln),faceWidth!=null,count)
    }
    // Bounded, common RGB gain preserves channel proportions and tapers near black and white.
    fun lift(c:Int):Int{
        val y=Optics101.luma(c)
        if(y !in 5..150)return c
        val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
        val warm=r>=g&&g>=b&&r-b>5
        val gain=min(255f/maxOf(r,g,b),1f+(if(warm).16f else .26f)*min(1f,(y-4)/28f)*(151-y)/146f)
        return (c and -16777216) or ((r*gain).roundToInt() shl 16) or ((g*gain).roundToInt() shl 8) or (b*gain).roundToInt()
    }
    fun mix(a:Int,b:Int,c:Int,d:Int,x:Float,y:Float):Int{
        fun ch(s:Int):Int{
            val f=(a ushr s and 255)*(1-x)+(b ushr s and 255)*x
            val g=(c ushr s and 255)*(1-x)+(d ushr s and 255)*x
            return ((1-y)*f+y*g).roundToInt() shl s
        }
        return -16777216 or ch(16) or ch(8) or ch(0)
    }
}
