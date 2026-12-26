package com.sentongoharuna.pulse

import kotlin.math.*

/** Display-referred trim after the technical transform, match and existing look.
 * Compile each recipe once. All twelve keys use the same pre-selection pixel. */
internal object Colour983 {
    const val prefix="c983."
    val wheels=listOf("Lift","Gamma","Gain","Offset","Shadows","Midtones","Highlights")
    val primaries=listOf("Temperature","Tint","Exposure","Contrast","Pivot","Smart sat","Vibrance",
        "Black point","White point","Roll-off","Shadow end","Highlight start")
    val curves=listOf("Dark sat","Mid sat","Bright sat","Muted sat","Normal sat","Vivid sat")
    val secondary=listOf("Hue","Width","Softness","Rotate","Saturation","Lightness")
    fun slot(id:Int)="S$id."
    fun isBand(k:String)=k.startsWith(prefix+"S")&&k.getOrNull(prefix.length+1)?.isDigit()==true
    fun range(k:String):IntRange=when(k.substringAfter('.')){
        "Hue"->0..359
        "Rotate"->-180..180
        "Width"->1..180
        "Softness","Roll-off","Pivot"->0..100
        "Shadow end"->5..49
        "Highlight start"->51..95
        "Black point"->0..49
        "White point"->51..100
        "Exposure"->-400..400
        "Enabled"->0..1
        else->-100..100
    }
    fun default(k:String)=when(k.substringAfter('.')){
        "Hue"->(k.substringBefore('.').drop(1).toIntOrNull()?:0)*30
        "Width"->24
        "Softness","Pivot"->50
        "Shadow end"->30
        "Highlight start"->70
        "White point"->100
        else->0
    }
    private val supported=buildSet{
        addAll(primaries);addAll(curves)
        for(i in wheels.indices)for(axis in listOf("X","Y","Level"))add("W$i.$axis")
        for(i in 0..11)for(control in secondary+"Enabled")add(slot(i)+control)
    }
    fun valid(name:String,value:Int):Boolean{
        val k=name.removePrefix(prefix)
        return k in supported && value in range(k)
    }
    fun get(m:Map<String,Int>,k:String)=m[prefix+k]?:default(k)
    fun put(m:MutableMap<String,Int>,k:String,v:Int){
        require(valid(prefix+k,v))
        if(v==default(k))m.remove(prefix+k) else m[prefix+k]=v
    }
    private fun smooth(x:Double):Double{
        val t=x.coerceIn(0.0,1.0)
        return t*t*(3-2*t)
    }
    private fun luma(v:DoubleArray)=.2126*v[0]+.7152*v[1]+.0722*v[2]
    // HSV hue at full chroma, with green at 120 degrees.
    private fun component(h:Double,i:Int):Double{
        val d=Paint943.delta(h,i*120.0)
        return (2-d/60).coerceIn(0.0,1.0)
    }
    private class Band(p:Map<String,Int>,val id:Int){
        private fun key(n:String)=slot(id)+n
        val hue=get(p,key("Hue")).toDouble()
        val width=get(p,key("Width")).toDouble()
        val feather=get(p,key("Softness"))*.01*width
        val angle=get(p,key("Rotate"))
        val sat=get(p,key("Saturation"))*.01
        val light=get(p,key("Lightness"))*.005
        fun weight(h:Double,c:Double):Double{
            val d=width-Paint943.delta(h,hue)
            return smooth(c/.055)*if(feather==0.0){if(d>=0)1.0 else 0.0}else smooth(d/feather)
        }
    }
    class Engine(p:Map<String,Int>,private val isolate:Int=-1){
        private val bands=(0..11).filter{get(p,slot(it)+"Enabled")==1 || it==isolate}.map{Band(p,it)}.toTypedArray()
        private val ev=2.0.pow(get(p,"Exposure")*.01)
        private val warm=get(p,"Temperature")*.003
        private val tint=get(p,"Tint")*.002
        private val multiplier=doubleArrayOf(1+warm+tint,1-tint,1-warm+tint)
        private val low=get(p,"Black point")*.01
        private val high=get(p,"White point")*.01
        private val pivot=get(p,"Pivot")*.01
        private val contrast=1+get(p,"Contrast")*.01
        private val smart=get(p,"Smart sat")*.01
        private val vib=get(p,"Vibrance")*.01
        private val roll=get(p,"Roll-off")*.008
        private val floor=get(p,"Shadow end")*.01
        private val ceil=get(p,"Highlight start")*.01
        private val shape=DoubleArray(6){get(p,curves[it])*.01}
        private val wheel=Array(7){i->
            val x=get(p,"W$i.X").toDouble();val y=get(p,"W$i.Y").toDouble()
            val h=(Math.toDegrees(atan2(y,x))+360)%360
            val d=min(hypot(x,y),100.0)*.003
            val a=DoubleArray(3){component(h,it)}
            val level=get(p,"W$i.Level")*.003-luma(a)*d
            DoubleArray(3){level+d*a[it]}
        }
        private val gamma=DoubleArray(3){2.0.pow(-3*wheel[1][it])}
        private val primary=primaries.any{get(p,it)!=default(it)}||wheel.any{v->v.any{it!=0.0}}
        private fun ramp(t:Double,j:Int):Double{
            val i=if(t<.5)j else j+1
            return shape[i]+(shape[i+1]-shape[i])*smooth(if(i==j)t*2 else t*2-1)
        }
        private fun balance(v:DoubleArray){
            if(ev!=1.0)for(i in 0..2)v[i]=Prism942.signal(Prism942.linear(v[i])*ev)
            val y=luma(v).coerceIn(0.0,1.0)
            val edge=min(.1,(ceil-floor)*.5)
            val dark=1-smooth((y-floor+edge)/(edge*2))
            val bright=smooth((y-ceil+edge)/(edge*2))
            for(i in 0..2){
                var t=(v[i]*multiplier[i]-low)/(high-low)
                t+=wheel[0][i]*(1-t)
                if(gamma[i]!=1.0)t=max(0.0,t).pow(gamma[i])
                t=t*(1+wheel[2][i]*2)+wheel[3][i]
                t+=dark*wheel[4][i]+(1-dark-bright)*wheel[5][i]+bright*wheel[6][i]
                v[i]=pivot+(t-pivot)*contrast
            }
            val peak=maxOf(v[0],v[1],v[2])
            val knee=1-roll
            val scale=if(roll>0 && peak>knee)(1-roll*exp(-(peak-knee)/roll))/peak else 1.0
            for(i in 0..2)v[i]=(v[i]*scale).coerceIn(0.0,1.0)
        }
        fun map(v:DoubleArray){
            if(primary)balance(v)
            val peak=maxOf(v[0],v[1],v[2])
            val c=peak-minOf(v[0],v[1],v[2])
            if(c<1e-9)return
            val h=Paint943.hue(v[0],v[1],v[2])
            val y=luma(v)
            val s=c/peak
            val skin=smooth((36-Paint943.delta(h,29.0))/22)
            var sat=smart*(if(smart>0)1-s*s else 1.0)+vib*(1-s)*(1-s)*1.8*(1-.85*skin)
            sat+=ramp(y,0)+ramp(s,3)
            var rotation=0.0;var light=0.0;var mask=if(isolate<0)1.0 else 0.0
            for(b in bands){
                val w=b.weight(h,c)
                if(b.id==isolate)mask=w
                rotation+=w*b.angle;sat+=w*b.sat;light+=w*b.light
            }
            if(rotation!=0.0){
                val angle=((h+rotation)%360+360)%360
                for(i in 0..2)v[i]=component(angle,i)*c
            }
            val centre=if(rotation!=0.0)luma(v) else y
            val target=(y+light).coerceIn(0.0,1.0)
            // Limit chroma as a group so clipping cannot rotate the selected hue.
            var scale=max(0.0,1+sat)*mask
            for(i in 0..2){
                val t=v[i]-centre
                if(t>0)scale=min(scale,(1-target)/t)
                if(t<0)scale=min(scale,-target/t)
            }
            for(i in 0..2)v[i]=(target+(v[i]-centre)*scale).coerceIn(0.0,1.0)
        }
    }
}
