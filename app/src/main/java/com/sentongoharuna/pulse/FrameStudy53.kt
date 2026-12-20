package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

internal typealias Subject53=DevelopUgandaTypedDetector.Subject
internal object FrameStudy53 {
    data class Reading(val ms:Long,val image:Bitmap,val light:Int,val noise:Int,val sharp:Int,
        val shadow:Int,val clip:Int,val motion:Int,val zones:List<Int>,val targets:List<Subject53>){
        val score get()=sharp*4-noise-shadow-clip
        fun summary()=time47(ms)+"    ·    Detail "+sharp+"    Light "+light+"/255    Dark "+shadow+"%    Clipped "+clip+"%"
    }
    fun pixels(b:Bitmap):IntArray=IntArray(b.width*b.height).also{b.getPixels(it,0,b.width,0,0,b.width,b.height)}
    fun luma(c:Int)=(54*Color.red(c)+183*Color.green(c)+19*Color.blue(c))/256
    fun read(ms:Long,b:Bitmap,prior:Bitmap?,detector:DevelopUgandaTypedDetector?=null,construction:Boolean=false):Reading{
        val w=b.width;val h=b.height
        val p=pixels(b);val prev=prior?.takeIf{it.width==w && it.height==h}?.let{pixels(it)}
        val zones=IntArray(9);val cells=IntArray(9)
        var low=0;var high=0;var total=0L;var residual=0L;var flat=0;var travel=0L
        for(i in p.indices){
            val v=luma(p[i]);p[i]=v;total+=v
            if(v<32)low++
            if(v>=245)high++
            if(prev!=null){
                val d=abs(v-luma(prev[i]))
                val j=(i/w*3/h)*3+(i%w)*3/w
                travel+=d;zones[j]+=d;cells[j]++
            }
        }
        for(y in 1 until h-1 step 2)for(x in 1 until w-1 step 2){
            val i=y*w+x
            if(abs(p[i-1]-p[i+1])+abs(p[i-w]-p[i+w])<14){
                residual+=abs(p[i]-(p[i-1]+p[i+1]+p[i-w]+p[i+w])/4);flat++
            }
        }
        val objects=detector?.let{it.detect(b)+(if(construction)it.detect(b,"CONSTRUCTION") else emptyList())}.orEmpty()
        return Reading(ms,b,(total/p.size).toInt(),(residual/max(1,flat)).toInt(),Studio41.sharp42(p,w,h),
            low*100/p.size,high*100/p.size,(travel/p.size).toInt(),zones.indices.map{zones[it]/max(1,cells[it])},objects)
    }
    /** Blend only neighbouring exposures which agree at this pixel. No motion trails across cuts. */
    fun stack(samples:List<Reading>):Bitmap{
        val ref=samples[samples.size/2].image;val p=pixels(ref)
        val layers=samples.filter{it.image!==ref && it.image.width==ref.width && it.image.height==ref.height}.map{pixels(it.image)}
        for(i in p.indices){
            val c=p[i];var n=1;var r=Color.red(c);var g=Color.green(c);var b=Color.blue(c)
            for(layer in layers){
                val d=layer[i]
                if(abs(luma(d)-luma(c))>12 || abs(Color.red(d)-Color.red(c))>28 || abs(Color.blue(d)-Color.blue(c))>28)continue
                r+=Color.red(d);g+=Color.green(d);b+=Color.blue(d);n++
            }
            val v=luma(c)/255f
            val k=1f+.44f*(1-v)*(1-v)
            p[i]=Color.rgb(min(255,(r*k/n).roundToInt()),min(255,(g*k/n).roundToInt()),min(255,(b*k/n).roundToInt()))
        }
        return Bitmap.createBitmap(p,ref.width,ref.height,Bitmap.Config.ARGB_8888)
    }
    fun scopes(b:Bitmap):Bitmap{
        val out=Bitmap.createBitmap(920,520,Bitmap.Config.ARGB_8888)
        val c=Canvas(out);c.drawColor(0xff071421.toInt())
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=0xff355168.toInt()
        for(y in 0..4)c.drawLine(10f,12+y*60f,590f,12+y*60f,p)
        p.style=Paint.Style.STROKE
        for(r in 1..3)c.drawCircle(754f,132f,40f*r,p)
        c.drawLine(624f,132f,884f,132f,p);c.drawLine(754f,7f,754f,257f,p)
        p.style=Paint.Style.FILL
        val falsePixels=pixels(b)
        for(i in falsePixels.indices){
            val v=falsePixels[i];val y=luma(v)
            val r=Color.red(v);val g=Color.green(v);val bl=Color.blue(v)
            falsePixels[i]=when{y<16->0xff7558d3;y<45->0xff2168be;y in 105..129->0xff42ae77;y>244->0xffff4d40;y>213->0xffefb33f;else->Color.rgb(y,y,y).toLong()}.toInt()
            if(i%3!=0)continue
            val x=12+(i%b.width)*185f/b.width
            p.color=0x77ff6a62;c.drawPoint(x,252-r*.94f,p)
            p.color=0x776cffb5;c.drawPoint(x+194,252-g*.94f,p)
            p.color=0x7786baff;c.drawPoint(x+388,252-bl*.94f,p)
            p.color=Color.argb(128,max(r,85),max(g,85),max(bl,85));c.drawPoint(754f+(bl-y)*.53f,132f-(r-y)*.53f,p)
        }
        val falseImage=Bitmap.createBitmap(falsePixels,b.width,b.height,Bitmap.Config.ARGB_8888)
        val scale=min(570f/b.width,246f/b.height)
        c.drawBitmap(falseImage,null,RectF(10f,265f,10f+b.width*scale,265f+b.height*scale),p.apply{color=Color.WHITE})
        falseImage.recycle()
        p.textSize=24f
        for((i,s)in listOf("RGB parade   /   Vector","Purple   < 16","Blue   16–44","Green   105–129","Amber   214–244","Red   245+").withIndex())c.drawText(s,617f,300f+i*37,p)
        return out
    }
    data class Tie(val x:Int,val y:Int,val dx:Int,val dy:Int)
    /** Local block matching for a slow sideways move in a static scene. Reject repeated and flat texture. */
    fun ties(a:Bitmap,b:Bitmap):List<Tie>{
        val w=192;val h=128
        fun thumb(src:Bitmap):IntArray{
            val t=Bitmap.createScaledBitmap(src,w,h,true);val px=pixels(t)
            if(t!==src)t.recycle()
            for(i in px.indices)px[i]=luma(px[i])
            return px
        }
        val left=thumb(a);val right=thumb(b);val out=mutableListOf<Tie>()
        for(y in 13..114 step 9)for(x in 20..170 step 10){
            val i=y*w+x
            var first=Int.MAX_VALUE;var second=Int.MAX_VALUE;var dx=0;var dy=0
            for(v in -7..7)for(u in -15..15){
                val off=v*w+u
                var cost=0
                for(j in -3..3)for(k in -3..3){
                    val q=i+j*w+k;cost+=abs(left[q]-right[q+off])
                }
                if(cost<first){second=first;first=cost;dx=u;dy=v}else if(cost<second)second=cost
            }
            if(first<540 && second>first*1.28+18 && abs(dx)<15 && abs(dy)<7)out.add(Tie(x,y,dx,dy))
        }
        return out
    }
    fun relative(ties:List<Tie>):List<Tie>{
        val same=ties.filter{abs(it.dy)<=1 && abs(it.dx)>=2}
        val reliable=same.groupBy{it.dx>0}.values.maxByOrNull{it.size}.orEmpty()
        if(reliable.size<15 || reliable.size<ties.size*.55 || reliable.map{it.dx}.distinct().size<3)return emptyList()
        return reliable
    }
    fun cloud(pts:List<Tie>)=buildString{
        require(pts.size>=15)
        appendLine("ply");appendLine("format ascii 1.0")
        appendLine("comment relative disparity study only - unknown scale and lens")
        appendLine("element vertex "+pts.size)
        appendLine("property float x");appendLine("property float y");appendLine("property float z");appendLine("end_header")
        for(t in pts){
            val z=1f/abs(t.dx)
            appendLine(""+(t.x-96)*z/96+" "+(64-t.y)*z/96+" "+z)
        }
    }
    fun plot(pts:List<Tie>,depth:Boolean):Bitmap{
        val b=Bitmap.createBitmap(768,512,Bitmap.Config.ARGB_8888);val c=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG);c.drawColor(0xff081928.toInt())
        for(t in pts){
            val z=1f/max(1,abs(t.dx))
            val x=if(depth)380+(t.x-96)*z*7 else t.x*4f
            val y=if(depth)180+(t.y-64)*z*6+260*z else t.y*4f
            p.color=if(depth)Color.rgb((z*480).toInt(),194,245)else 0xff6bf1cd.toInt()
            if(!depth){p.strokeWidth=2f;c.drawLine(x,y,x+t.dx*4,y+t.dy*4,p)}
            c.drawCircle(x,y,if(depth)5f else 3f,p)
        }
        return b
    }
}
