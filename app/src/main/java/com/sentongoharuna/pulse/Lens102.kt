package com.sentongoharuna.pulse

import kotlin.math.*

/** Angles are relative to the logical camera's base view, never advertised as optical proof. */
internal object Lens102 {
    data class Lens(val id:String,val ratio:Float,val near:Float,val aperture:Float,val width:Float)
    // Require a calibrated lens capable of focusing within 50 cm.
    fun nearLimit(calibrated:Boolean,near:Float,distance:Float?)=
        calibrated&&near.isFinite()&&near>=2f&&distance!=null&&distance in near*.95f..near*1.05f
    fun pick(lenses:List<Lens>,zoom:Float,iso:Int,diopters:Float):Lens? {
        val possible=lenses.filter{it.ratio>0&&it.ratio<=zoom*1.05f}
        val viable=possible.filter{diopters<=0||it.near>=diopters}
        return (viable.ifEmpty{possible}).maxByOrNull{
            val light=if(it.aperture>0&&it.width>0)ln(it.width/it.aperture) else 0f
            ln(it.ratio)+light*((iso-400)/1000f).coerceIn(0f,1.6f)
        }
    }
    fun path(points:List<Float>,fraction:Float,easing:Int):Float{
        require(points.size>=2&&points.all{it>0})
        val t=fraction.coerceIn(0f,1f)*points.lastIndex
        val i=min(t.toInt(),points.lastIndex-1)
        val x=t-i
        val u=when(easing){1->x*x*(3-2*x);2->x*x;else->x}
        return points[i]*(points[i+1]/points[i]).pow(u)
    }
    data class Light(val median:Int,val subject:Int,val whites:Int,val blacks:Int,val cast:Int,val green:Int){
        fun knee()=when{
            whites>=5->25
            whites>=2||median>=190->35
            whites==0&&median<78->60
            else->45
        }
        val backlit get()=median>subject+44&&subject<105
        val advice get()=when{
            whites>=2&&backlit->"Add fill light on the subject"
            whites>=2->"Lower EV or soften the key light"
            backlit->"Bounce light onto the subject"
            median<55->"Move the key closer · brace camera"
            blacks>10->"Add a reflector on the shadow side"
            abs(cast)>28||abs(green)>18->"Check white balance on a grey card"
            else->"Light balanced · check your subject"
        }
        fun ev(portrait:Boolean):Float=when{
            whites>=5->-0.67f
            whites>=2->-0.33f
            backlit->0.67f
            portrait&&subject<65->0.33f
            median<48&&blacks>8->0.33f
            else->0f
        }
    }
    fun light(p:IntArray,w:Int,h:Int,x:Float,y:Float):Light{
        val hist=IntArray(256)
        var sum=0;var count=0;var whites=0;var blacks=0
        var cast=0;var tint=0;var n=0
        val cx=(x.coerceIn(0f,1f)*(w-1)).roundToInt()
        val cy=(y.coerceIn(0f,1f)*(h-1)).roundToInt()
        for(i in p.indices){
            val c=p[i];val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
            val v=(54*r+183*g+19*b) shr 8
            hist[v]++
            if(maxOf(r,g,b)>=250)whites++
            if(v<12)blacks++
            if(abs(i%w-cx)<=w/12&&abs(i/w-cy)<=h/12){sum+=v;count++}
            if(v in 35..219&&maxOf(r,g,b)-minOf(r,g,b)<65){cast+=r-b;tint+=g-(r+b)/2;n++}
        }
        var middle=0;var rest=(p.size+1)/2
        while(rest>hist[middle])rest-=hist[middle++]
        return Light(middle,sum/count,whites*100/p.size,blacks*100/p.size,cast/max(n,1),tint/max(n,1))
    }
    // Subpixel vertex of the local alignment cost surface.
    fun phase(left:Double,centre:Double,right:Double):Float {
        val curvature=left+right-2*centre
        return if(curvature<=0.0001)0f else ((left-right)/(2*curvature)).toFloat().coerceIn(-.5f,.5f)
    }
    // Common RGB gain keeps hue in dark skin and tapers to unity for bright channels.
    fun develop(c:Int,night:Boolean,person:Boolean):Int{
        val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
        val v=(54*r+183*g+19*b)/65536f
        val peak=maxOf(r,g,b)
        val warm=(r>=g&&g>=b&&r-b>4&&r-b<132)
        val lift=if(person&&warm).32f else if(night).43f else .14f
        val gain=1+lift*(1-v)*(1-peak/255f)*min(1f,v*16)
        return (255 shl 24) or ((r*gain).roundToInt() shl 16) or ((g*gain).roundToInt() shl 8) or (b*gain).roundToInt()
    }
}
