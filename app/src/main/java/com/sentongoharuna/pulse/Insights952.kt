package com.sentongoharuna.pulse

import kotlin.math.*
import android.graphics.Bitmap

internal object Insights952{
    fun balance(p:IntArray,w:Int,h:Int):String?{
        if(w<9||h<9||p.size<w*h)return null
        val counts=IntArray(9)
        val sum=Array(3){IntArray(9)}
        for(y in 0 until h step 2)for(x in 0 until w step 2){
            val rgb=p[y*w+x];val r=rgb shr 16 and 255;val g=rgb shr 8 and 255;val b=rgb and 255
            val lo=minOf(r,g,b);val hi=maxOf(r,g,b)
            if(lo<38||hi>232||hi-lo>min(52,hi*35/100))continue
            val k=y*3/h*3+x*3/w
            counts[k]++;sum[0][k]+=r;sum[1][k]+=g;sum[2][k]+=b
        }
        val votes=mutableListOf<String>()
        val zones=counts.indices.filter{counts[it]>=max(5,w*h/360)}
        if(zones.size<3)return "Too few neutral areas. Check a grey card under the subject light."
        for(i in zones){
            fun mean(channel:Int)=sum[channel][i].toDouble()/counts[i]
            Rules951.cast(mean(0),mean(1),mean(2))?.let{votes.add(it.substringAfter("appears ").substringBefore(" if"))}
        }
        val ranked=votes.groupingBy{it}.eachCount().entries.sortedByDescending{it.value}
        return when{
            ranked.size>=2&&ranked[1].value>=2->"Possible mixed light • different casts across the frame. Match light sources and check a grey card by the subject."
            ranked.isNotEmpty()&&ranked.first().value*3>=zones.size*2->"Neutral candidates in "+ranked.first().value+" regions appear "+ranked.first().key+". Verify against a grey card before adjusting."
            else->null
        }
    }
    fun margin(top:Float,height:Float,extra:Boolean)=top-height*(if(extra).36f else .19f)
    fun headroom(margin:Float,count:Int,wide:Boolean):String?{
        val label=if(count>1)"Highest of $count faces" else "Estimated head clearance"
        return when{
            margin<.025f->"$label • check for cropping. Tilt up or widen the frame. Leave space for hair and headwear."
            margin>(if(wide).4f else .26f)->"$label • consider tilting down unless you want extra space above the subject."
            else->null
        }
    }
}
internal class Highlights952{
    private val hit=IntArray(3)
    private var near=0;private var white=0;private var total=0
    fun feed(r:Double,g:Double,b:Double){
        total++
        if(r>=1)hit[0]++
        if(g>=1)hit[1]++
        if(b>=1)hit[2]++
        if(minOf(r,g,b)>=1)white++ else if(maxOf(r,g,b) in .9..0.999999)near++
    }
    fun report():String{
        if(total==0)return "No source samples"
        val label="Source samples at or over nominal white • R ${hit[0]}  G ${hit[1]}  B ${hit[2]} / $total"
        return label+"\n"+when{
            white>0->"$white samples at the limit in all channels. Lower highlights on a copy and inspect texture. Flat clipped detail may be lost."
            hit.any{it>0}->"Individual channels at risk. Compare colour on the RGB parade before lifting saturation."
            near>0->"$near bright samples below the limit. Check for recoverable detail with a small highlight reduction."
            else->"No near-white sample here. Check other frames."
        }
    }
}

// All input is the already downsized analysis bitmap. Keep only aggregate measurements.
internal class Detail952{
    private val tracker=Patch953()
    private var reference=0.0;private var drops=0
    private var oldX=-1f;private var oldY=-1f;private var last=0L
    @Volatile private var warning:Pair<Long,String>?=null
    @Volatile var target:Pair<Float,Float>?=null
    fun message(now:Long)=warning?.takeIf{now-it.first in 0..2000L}?.second
    fun measure(score:Double,x:Float,y:Float,now:Long):Boolean{
        if(now-last>2200 || abs(oldX-x)+abs(oldY-y)>.12f){reference=0.0;drops=0}
        oldX=x;oldY=y;last=now
        drops=if(reference>=9 && score<reference*.5)drops+1 else 0
        reference=max(score,reference*.97)
        return drops>=3
    }
    fun frame(b:Bitmap,x:Float,y:Float,now:Long){
        if(now-last<350L||b.width<10||b.height<10)return
        val at=target
        val xy=tracker.track(b.width,b.height,at,now){i,j->b.getPixel(i,j) shr 8 and 255}
        val u=xy?.first?:x;val v=xy?.second?:y
        val cx=(u*b.width).toInt();val cy=(v*b.height).toInt()
        var sum=0;var n=0
        for(j in max(0,cy-12)..min(b.height-2,cy+12) step 2)
            for(i in max(0,cx-12)..min(b.width-2,cx+12) step 2){
                val g=b.getPixel(i,j) shr 8 and 255
                sum+=abs(g-(b.getPixel(i+1,j) shr 8 and 255))+abs(g-(b.getPixel(i,j+1) shr 8 and 255));n++
            }
        if(n==0)return
        val loss=measure(sum.toDouble()/n,u,v,now)
        warning=tracker.message?.let{now to it}?:if(loss)now to
            "Detail fell across several frames. Check motion and refocus on "+(if(at==null)"the face or centre." else "the selected region.") else null
    }
}

// Short, authorised 16 kHz mic check. Statistics only, no audio is retained.
internal class Noise952{
    private var n=0;private var power=0.0;private var low=0.0;private var slow=0.0
    private var bursts=0;private var crossings=0;private var samples=0;private var prev=0.0;private var wasActive=false
    private var blocks=0;private var active=0;private var maxP=0.0;private var sum=0.0;private var rumble=0
    fun feed(data:ShortArray,length:Int){
        for(i in 0 until length){
            val v=data[i]/32768.0
            if((v>=0)!=(prev>=0))crossings++
            prev=v;samples++
            slow+=.055*(v-slow)
            low+=slow*slow;power+=v*v
            if(++n==640){
                blocks++
                if(power>.04&&!wasActive)bursts++
                wasActive=power>.04
                if(wasActive){
                    active++;sum+=power;maxP=max(maxP,power)
                    if(low>.52*power)rumble++
                }
                low=0.0;power=0.0;n=0
            }
        }
    }
    fun character()=Room953.pattern(blocks,active,rumble,bursts,crossings.toDouble()/max(1,samples),maxP*active/max(.001,sum))
    fun summary()=when{
        blocks<10->"Short sample. Repeat the room test."
        active*5<blocks->"Mostly quiet during this sample."
        rumble*3>active*2->"Low-frequency rumble. Shield the mic from wind, isolate handling and check fans or traffic."
        active*5>=blocks*4 && maxP*active<sum*2.4->"Steady background level. Move away from fans or machinery and repeat in silence."
        else->"Changing sound, possibly speech or intermittent noise. Retest with nobody speaking."
    }
}
