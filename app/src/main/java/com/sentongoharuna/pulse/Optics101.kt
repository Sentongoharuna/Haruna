package com.sentongoharuna.pulse

import kotlin.math.*

internal data class Point101(val x:Float,val y:Float){
    fun distance(p:Point101)=hypot(x-p.x,y-p.y)
    fun valid()=Point101(x.coerceIn(.02f,.98f),y.coerceIn(.02f,.98f))
}

internal data class Lens101(val id:String,val role:String,val iso:Int,val distance:Float?,val af:Int?,
                           val digital:Boolean,val format:String,val frame:String)
internal data class Scene101(val sharp:Int,val confidence:Int,val light:Int,val contrast:Int,val movement:Int,
                            val haze:Boolean,val reason:String,val lens:Lens101)

internal object Optics101 {
    fun luma(c:Int)=((c shr 16 and 255)*54+(c shr 8 and 255)*183+(c and 255)*19) shr 8
    fun defaults(role:String)=when(role){
        "Front"->38
        "Tele"->58
        "Wide"->52
        else->46
    }
    fun strength(scene:Scene101,amount:Int):Int{
        val l=scene.lens
        val close=(l.distance?:0f)>3f
        val scale=(if(close).87 else 1.0)*(if(l.iso>1000||scene.light<47).65 else 1.0)*
                (if(scene.movement>32).72 else 1.0)*(if(l.digital).77 else 1.0)
        return (amount*scale).roundToInt()
    }
    // Local luma correction. Limit overshoot at edges and leave chroma untouched.
    fun pixel(center:Int,n:Int,s:Int,e:Int,w:Int,amount:Int,noise:Int):Int{
        val y=luma(center)
        val a=luma(n);val b=luma(s);val c=luma(e);val d=luma(w)
        val lo=min(min(a,b),min(c,d));val hi=max(max(a,b),max(c,d))
        val residual=y-(a+b+c+d+2)/4
        val flat=abs(residual)<=(if(y<65)10 else if(y>190)4 else 6)&&hi-lo<21
        val delta=if(flat){
            -residual*noise*(if(y<65)75 else if(y>190)22 else 40)/10000
        }else{
            val ceiling=min(9,(hi-lo)/5)
            (residual*amount/105).coerceIn(-ceiling,ceiling)
                .coerceIn(min(lo,y)-2-y,max(hi,y)+2-y)
        }
        fun channel(k:Int)=(((center shr k and 255)+delta).coerceIn(0,255) shl k)
        return (center and -16777216) or channel(16) or channel(8) or channel(0)
    }
}

internal class Inspection101 {
    private var last:IntArray?=null
    private var mist=0
    private var previousId=""
    private var oldWidth=0
    fun read(v:IntArray,w:Int,h:Int,p:Point101,l:Lens101,baseline:Int):Scene101{
        if(l.id!=previousId){last=null;mist=0;previousId=l.id}
        val old=last?.takeIf{it.size==v.size&&oldWidth==w}
        oldWidth=w
        val cx=(p.x*w).toInt();val cy=(p.y*h).toInt()
        val radius=max(6,min(w,h)/8)
        var sum=0L;var energy=0L;var count=0;var motion=0L;var grad=0L;var area=0
        var bright=0;var haze=0
        for(y in 1 until h-1 step 2)for(x in 1 until w-1 step 2){
            val i=y*w+x;val t=v[i];sum+=t;energy+=t*t;count++
            if(t>218)bright++
            if(t in 108..208)haze++
            if(old!=null)motion+=abs(old[i]-t)
            if(abs(x-cx)<radius&&abs(y-cy)<radius){
                grad+=abs(4*t-v[i-1]-v[i+1]-v[i+w]-v[i-w]);area++
            }
        }
        last=v
        val mean=(sum/count).toInt()
        val sd=sqrt(max(0.0,energy.toDouble()/count-(sum.toDouble()/count).pow(2))).toInt()
        // Discount a moderate uniform exposure ramp, preserving local displacement.
        // Strong changes are still an unreliable time to combine exposures.
        val offset=if(old!=null&&motion>=count*10L){
            var sumDiff=0L
            for(y in 1 until h-1 step 2)for(x in 1 until w-1 step 2){
                val i=y*w+x;sumDiff+=v[i]-old[i]
            }
            (sumDiff/count).toInt()
        }else 0
        if(old!=null&&abs(offset) in 6..48){
            motion=0
            for(y in 1 until h-1 step 2)for(x in 1 until w-1 step 2){
                val i=y*w+x;motion+=abs(v[i]-old[i]-offset)
            }
        }
        val moving=(motion/count).toInt()
        val sharp=(grad*6/max(1,area)).toInt().coerceIn(0,100)
        mist=if(sd<35&&mean in 108..205&&bright>count/200&&haze>count*.60&&sharp<25&&moving<15)mist+1 else 0
        val focused=l.af==2||l.af==4
        val searching=l.af==1||l.af==3||l.af==5||l.af==6
        val score=(sharp*55/max(38,baseline)+min(18,sd/2)+(if(focused)27 else if(searching)0 else 10)
            -min(20,moving/2)-(if(l.iso>1250)10 else 0)).coerceIn(0,100)
        val reason=when{
            mist>=5->"Persistent haze · inspect glass or backlight"
            moving>32->"Motion · steady the camera"
            searching->"Focus unconfirmed · tap a clear edge"
            mean<45||l.iso>1250->"Low light · add light or steady the phone"
            score<55&&l.digital->"Soft crop · move closer or reduce zoom"
            score<55&&sd<18->"Low contrast · aim at visible texture"
            score<55->"Low detail · check focus and smoothing"
            else->"Detail looks steady"
        }
        return Scene101(sharp,score,mean,sd,moving,mist>=5,reason,l)
    }
}

// Keep a reference to the selected patch, never to the entire camera frame.
internal class Follow101 {
    private var reference:IntArray?=null
    var point:Point101?=null;private set
    private var seen=0L
    fun select(p:Point101?){point=p;reference=null;seen=0}
    fun follow(v:IntArray,w:Int,h:Int,now:Long):Point101?{
        val p=point?:return null
        if(reference!=null&&now-seen>2300){select(null);return null}
        val step=max(1,min(w,h)/66);val edge=step*4
        val cx=(p.x*w).roundToInt().coerceIn(edge,w-1-edge)
        val cy=(p.y*h).roundToInt().coerceIn(edge,h-1-edge)
        val ref=reference
        if(ref==null){
            val patch=IntArray(81){v[(cy+(it/9-4)*step)*w+cx+(it%9-4)*step]}
            if(patch.max()-patch.min()<20)return null
            reference=patch;seen=now;return p
        }
        var best=Int.MAX_VALUE;var bx=cx;var by=cy
        val radius=if(now-seen>800)17 else 10
        for(dy in -radius..radius)for(dx in -radius..radius){
            val x=cx+dx*step;val y=cy+dy*step
            if(x !in edge until w-edge||y !in edge until h-edge)continue
            // Estimate a uniform shift on a sparse 3 x 3 grid. Reject
            // textureless obstructions instead of following their average.
            var delta=0
            for(j in 1..7 step 3)for(i in 1..7 step 3)
                delta+=v[(y+(j-4)*step)*w+x+(i-4)*step]-ref[j*9+i]
            delta=(delta/9).coerceIn(-48,48)
            var score=(abs(dx)+abs(dy))*12+abs(delta)*3
            var low=255;var high=0
            for(i in ref.indices){
                val value=v[(y+(i/9-4)*step)*w+x+(i%9-4)*step]
                low=min(low,value);high=max(high,value)
                score+=abs(value-ref[i]-delta)
                if(score>=best)break
            }
            if(high-low>=14&&score<best){best=score;bx=x;by=y}
        }
        if(best>81*21)return null
        seen=now
        return Point101(bx.toFloat()/w,by.toFloat()/h).also{point=it}
    }
}

internal class Aim101 {
    private var last:Point101?=null
    private var pending:Point101?=null
    private var whenSeen=0L
    private var whenSent=-10000L
    private var sent:Point101?=null
    fun next(p:Point101?,now:Long,speed:Int):Point101?{
        if(p==null)return null
        val prev=last
        if(prev!=null&&p.distance(prev)>.20f&&now-whenSeen<2300){
            val other=pending;pending=p
            if(other==null||p.distance(other)>.07f||speed==0)return null
        }
        pending=null
        val elapsed=now-whenSeen
        last=p;whenSeen=now
        if(speed==0&&sent!=null)return null
        if(now-whenSent<listOf(0,1600,850,510,310)[speed])return null
        if(sent?.distance(p)?.let{it<.035f&&now-whenSent<2800}==true)return null
        val lead=if(elapsed in 60..900&&prev!=null&&p.distance(prev)<.18f)min(.55f,155f/elapsed) else 0f
        val target=if(prev==null)p else Point101(p.x+(p.x-prev.x)*lead,p.y+(p.y-prev.y)*lead).valid()
        sent=target;whenSent=now
        return target
    }
}
internal class RecordIntent101 {
    private var deadline=0L
    val active get()=deadline!=0L
    fun press(now:Long){deadline=if(active)0 else now+8000}
    fun cancel(){deadline=0}
    fun consume(now:Long,foreground:Boolean,ready:Boolean):Boolean{
        if(!active)return false
        if(!foreground||now>=deadline){cancel();return false}
        if(!ready)return false
        cancel();return true
    }
}
