package com.sentongoharuna.pulse

import kotlin.math.*

/** All metrics use the same luma buffer as Main tracking. Values describe the preview. */
internal object Quality102 {
    val names=listOf("Natural","Ultra Clear","High Detail","Professional","Cinema","Low Light","Custom")
    data class Recipe(val mode:Int=1,val detail:Int=56,val haze:Int=0,val texture:Int=80,val noise:Int=0)
    data class Read(val mean:Int,val contrast:Int,val detail:Int,val noise:Int,val bright:Int,val flat:Int)
    fun read(luma:IntArray,w:Int):Read{
        val h=luma.size/w
        require(w>=5&&h>=5)
        var sum=0L;var energy=0L;var count=0;var edge=0;var flat=0;var bright=0
        var scatter=0;var quiet=0
        val stride=max(1,min(w,h)/98)
        for(y in 2 until h-2 step stride)for(x in 2 until w-2 step stride){
            val i=y*w+x;val v=luma[i]
            sum+=v;energy+=v*v;count++
            if(v>228)bright++
            val across=abs(luma[i-2]-luma[i+2])+abs(luma[i-2*w]-luma[i+2*w])
            val lap=abs(4*v-luma[i-1]-luma[i+1]-luma[i-w]-luma[i+w])
            if(across<14){flat++;if(lap<100){scatter+=lap;quiet++}}
            edge+=min(64,min(lap,across))
        }
        val mean=sum.toDouble()/count
        val noise=if(quiet<count/20)0 else (scatter/max(1,quiet)/3).coerceIn(0,24)
        return Read(mean.roundToInt(),sqrt(max(0.0,energy.toDouble()/count-mean*mean)).roundToInt(),
            ((edge*5/count)-noise).coerceIn(0,100),noise,bright*100/count,flat*100/count)
    }
    fun recipe(mode:Int,custom:Int,haze:Int,texture:Int,s:Scene101?,r:Read?,calibration:Int):Recipe{
        val lens=s?.lens
        val base=when(mode){0->24;1->56;2->80;3->0;4->28;5->18;else->custom.coerceIn(0,100)}
        if(mode==3)return Recipe(3,0,0,100,0)
        val role=when(lens?.role){"Wide"->4;"Front"->-9;"Tele"->-5;else->0}
        val noise=r?.noise?:0
        val penalty=(if((lens?.iso?:0)>1000)12 else 0)+(if(lens?.digital==true)10 else 0)+
            (if((s?.movement?:0)>20)12 else 0)+noise*2
        val detail=if(mode==6)base else (base+role-penalty+((65-calibration)/4).coerceIn(-6,6)).coerceIn(0,96)
        return Recipe(mode,detail,haze.coerceIn(0,100),texture.coerceIn(0,100),noise)
    }
    // Restrict gain to coherent detail. Strong transitions, small noise and local extrema
    // should not produce halos. This modifies luma only, preserving chroma.
    fun adjust(q:Recipe,c:Int,y:Int,left:Int,right:Int,up:Int,down:Int):Float{
        if(q.mode==3)return 0f
        val hi=max(max(left,right),max(up,down))
        val lo=min(min(left,right),min(up,down))
        val range=hi-lo
        val dx=abs(left-right);val dy=abs(up-down)
        val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
        val warm=r>g&&g>b&&r-b in 10..128
        val residual=y-(left+right+up+down)*.25f
        val floor=3+q.noise
        val detail=if(range<=floor||abs(residual)<floor*.20f)0f else {
            val structure=(max(dx,dy)/18f).coerceIn(0f,1f)
            val guard=((135f-range)/85).coerceIn(0f,1f)
            val protect=if(warm&&range<52)1f-.005f*q.texture else 1f
            (residual*.009f*q.detail*structure*guard*protect)
                .coerceIn(-min(11,max(0,y-lo)).toFloat(),min(11,max(0,hi-y)).toFloat())
        }
        val soften=if(q.mode==5&&range<floor*2&&abs(residual)<floor*2) -residual*(100-q.texture)*.006f else 0f
        val curve=(y-122)*.0028f*q.haze*min(y,255-y)/128f
        return (detail+soften+curve).coerceIn(-min(b,min(r,g)).toFloat(),255f-max(r,max(g,b)))
    }
    fun sameFrame(w:Int,h:Int,x:Int,y:Int)=when{
        minOf(w,h,x,y)<=0->"Waiting for dimensions"
        abs(min(w,h).toDouble()/max(w,h)-min(x,y).toDouble()/max(x,y))>.014->"Different aspect ratios · check the edges"
        else->"Matching aspect ratios"
    }
}

internal class Bench102 {
    data class Result(val key:String,val detail:Int,val contrast:Int,val noise:Int,val score:Int)
    private val values=ArrayList<Quality102.Read>(9)
    var key:String?=null;private set
    val count get()=values.size
    private var limit=0L
    fun begin(id:String,now:Long){values.clear();key=id;limit=now+30000}
    fun cancel(){values.clear();key=null}
    fun expired(now:Long)=key!=null&&now>limit
    fun add(id:String,reading:Quality102.Read,now:Long,motion:Int):Result?{
        if(key==null)return null
        if(key!=id||expired(now)){cancel();return null}
        if(motion>18||reading.mean !in 26..230||reading.contrast<12||reading.bright>40)return null
        values+=reading
        if(values.size<9)return null
        val d=values.map{it.detail}.sorted()[4]
        val n=values.map{it.noise}.sorted()[4]
        val c=values.map{it.contrast}.sorted()[4]
        cancel()
        return Result(id,d,c,n,(d/2+min(45,c)-n*2).coerceIn(0,100))
    }
}

internal class Haze102 {
    private var count=0
    private var since=0L
    fun reset(){count=0;since=0}
    fun sample(r:Quality102.Read,now:Long,moving:Boolean):Boolean{
        if(moving||r.mean !in 90..214||r.contrast>34||r.flat<50||r.detail>25||r.bright !in 1..18){reset();return false}
        if(count++==0)since=now
        return count>=5&&now-since>=2000
    }
}
