package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*
import java.util.Locale

internal fun time47(ms:Long)=String.format(Locale.US,"%02d:%02d.%03d",ms/60000,ms/1000%60,ms%1000)
internal data class Region47(val id:Int,val dots:List<PointF>,val values:Map<Signal27,Float>,
    val reference:Map<Signal27,Float>,val ratios:Map<Signal27,Float>,val quality:Map<Signal27,Int>,
    val previous:Map<Signal27,Float>,val pupils:List<PointF?>,val ready:Boolean){
    fun colour(s:Signal27):Int {
        val r=ratios[s] ?:0f
        return when{
            (quality[s] ?:0)<50->0xffa5afbc
            !ready || s !in ratios->0xff54aeff
            r<.65f->0xff55e4ad
            r<1f->0xffffdf61
            r<1.8f->0xffff9a48
            else->0xffff5261
        }.toInt()
    }
    fun peak()=ratios.keys.filter{(quality[it] ?: 0)>=50}.maxByOrNull{ratios.getValue(it)}
}

/** Scale in the eye axis, so minor camera roll does not masquerade as lip/cheek travel. */
internal class Regions47{
    private class Base{
        var last=-1L
        var start=0L
        var prior=emptyMap<Signal27,Float>()
        val mean=mutableMapOf<Signal27,Float>()
        val spread=mutableMapOf<Signal27,Float>()
        val hits=mutableMapOf<Signal27,Int>()
        var count=0
        var wasOpen=false
        var closing=-1L
        var blinks=0
        var blink=0L
        var blinkQuality=0
        var relaxed=0f
        var relaxedN=0
        var lastRatio=1f
        val openA=ArrayDeque<Float>()
        val openB=ArrayDeque<Float>()
    }
    private val tracks=mutableMapOf<Int,Base>()
    fun clear()=tracks.clear()
    private fun pupil(b:Bitmap,p:List<PointF>,i:Int,opening:Float):PointF? {
        if(p.size<=i+4 || opening<17)return null
        val x=p[i].x*b.width;val y=p[i].y*b.height
        val r=hypot((p[i+1].x-p[i+3].x)*b.width,(p[i+1].y-p[i+3].y)*b.height)*.5f
        if(r<3.1f || x-r<0 || y-r<0 || x+r>=b.width || y+r>=b.height)return null
        var core=0f;var edge=0f;var nc=0;var ne=0
        var dx=0f;var dy=0f;var sum=0f
        for(u in (x-r).toInt()..(x+r).toInt())for(v in (y-r).toInt()..(y+r).toInt()){
            val t=hypot(u-x,v-y)/r
            if(t>.92f)continue
            val rgb=b.getPixel(u,v)
            val l=(Color.red(rgb)*54+Color.green(rgb)*183+Color.blue(rgb)*19)/256f
            if(t<.52f){core+=l;nc++}else if(t>.72f){edge+=l;ne++}
            if(t<.67f){val w=max(0f,118f-l);sum+=w;dx+=w*u;dy+=w*v}
        }
        if(nc<4 || ne<6 || sum<50 || edge/ne-core/nc<9f)return null
        return PointF(dx/sum/b.width,dy/sum/b.height)
    }
    fun read(b:Bitmap,ms:Long,plan:Plan27,id:Int,p:List<PointF>,original:Map<Signal27,Float>,yaw:Float?,axes:Axes51?=null):Region47{
        tracks.entries.removeAll{ms-it.value.last>1450 || ms<it.value.last}
        val t=tracks.getOrPut(id){Base().apply{start=ms}}
        val aspect=b.width.toFloat()/b.height
        fun d(i:Int,j:Int)=hypot(p[i].x-p[j].x,(p[i].y-p[j].y)/aspect)
        val span=max(.002f,d(234,454))
        fun units(i:Int,j:Int)=axes?.distance(i,j) ?: d(i,j)*100/span
        val axis=atan2((p[263].y-p[33].y)/aspect,p[263].x-p[33].x)
        fun vertical(i:Int,j:Int)=axes?.y(i,j) ?: 100*((p[i].y-p[j].y)*cos(axis)/aspect-(p[i].x-p[j].x)*sin(axis))/span
        val v=original.toMutableMap()
        fun add(s:Signal27,a:Float){if(a.isFinite() && plan.on(s.name))v.putIfAbsent(s,a)}
        val eyeA=100*d(159,145)/max(.001f,d(33,133))
        val eyeB=100*d(386,374)/max(.001f,d(362,263))
        val eye=(eyeA+eyeB)/2
        add(Signal27.EYE_A,eyeA);add(Signal27.EYE_B,eyeB);add(Signal27.EYE,eye)
        // Use separate open-eye references because perspective and anatomy differ on each side.
        // A closure requires a bilateral dip, a visible reopening, and continuous observations.
        if(t.last>=0 && ms-t.last>175L){t.wasOpen=false;t.closing=-1}
        fun reference(q:ArrayDeque<Float>,v:Float):Float{
            if(v in 10f..105f){q.addLast(v);if(q.size>72)q.removeFirst()}
            return if(q.size<6)max(24f,v) else q.sorted()[((q.size-1)*.72f).roundToInt()]
        }
        val openA=reference(t.openA,eyeA);val openB=reference(t.openB,eyeB)
        val relA=eyeA/openA;val relB=eyeB/openB
        if(abs(yaw ?: 0f)>58f || span*b.width<76f){t.wasOpen=false;t.closing=-1}
        else if(min(relA,relB)>.73f && eye>16f){
            if(t.closing>=0){
                val end=if(t.lastRatio<.73f) t.last+((ms-t.last)*((.73f-t.lastRatio)/max(.001f,min(relA,relB)-t.lastRatio)).coerceIn(0f,1f)).roundToLong() else ms
                val length=end-t.closing
                if(length in 25L..470L){t.blinks++;t.blink=length;t.blinkQuality=min(t.blinkQuality,(110-(ms-t.last)/2).toInt())}
            }
            t.wasOpen=true;t.closing=-1L
        }else if(t.wasOpen && t.openA.size>=6 && t.openB.size>=6 &&
            max(relA,relB)<.66f && min(relA,relB)<.54f){
            val crossing=((t.lastRatio-.60f)/max(.001f,t.lastRatio-min(relA,relB))).coerceIn(0f,1f)
            t.closing=if(t.lastRatio>.60f)t.last+((ms-t.last)*crossing).roundToLong() else ms
            t.blinkQuality=(110-(ms-t.last)/2).toInt()
            t.wasOpen=false
        }
        t.lastRatio=min(relA,relB)
        if(ms-t.start>=5000L)add(Signal27.BLINK,t.blinks*60000f/(ms-t.start))
        if(t.blink>0)add(Signal27.CLOSE,t.blink.toFloat())
        add(Signal27.UP_A,vertical(159,33));add(Signal27.LOW_A,vertical(145,33))
        add(Signal27.UP_B,vertical(386,263));add(Signal27.LOW_B,vertical(374,263))
        val browA=(vertical(33,105)*2+vertical(33,107)+vertical(33,70))/4
        val browB=(vertical(263,334)*2+vertical(263,336)+vertical(263,300))/4
        add(Signal27.BROW_A,browA);add(Signal27.BROW_B,browB)
        if(plan.on("BROW"))v[Signal27.BROW]=(browA+browB)/2
        if(plan.on("ASYM"))v[Signal27.ASYM]=abs(browA-browB)
        add(Signal27.FLARE,units(98,327))
        // Visible vermilion thickness relative to this track's own closed-mouth reference.
        // Do not infer pressure from an open mouth.
        val thickness=(units(0,13)+units(14,17))*100/max(1f,units(61,291))
        if(units(13,14)<2.2f && abs(yaw ?:0f)<40f && span*b.width>90f && thickness>0){
            if(ms-t.start<plan.baseMs || t.relaxedN<4){t.relaxedN++;t.relaxed+=(thickness-t.relaxed)/t.relaxedN}
            else add(Signal27.PRESS,(100*(1-thickness/t.relaxed)).coerceIn(0f,100f))
        }
        add(Signal27.CHEEK_A,(vertical(50,33)*2+vertical(101,33)+vertical(205,33))/4);add(Signal27.CHEEK_B,(vertical(280,263)*2+vertical(330,263)+vertical(425,263))/4)
        add(Signal27.NOSE,vertical(1,168));add(Signal27.NOSTRIL_A,units(98,2));add(Signal27.NOSTRIL_B,units(327,2))
        add(Signal27.UPPER,units(0,13));add(Signal27.LOWER,units(14,17))
        add(Signal27.CORNER_A,vertical(61,1));add(Signal27.CORNER_B,vertical(291,1))
        add(Signal27.MIRROR,abs(vertical(61,291)));add(Signal27.GAP,units(13,14))
        add(Signal27.SPAN,units(61,291));add(Signal27.LIP,units(0,13)+units(14,17))
        add(Signal27.JAW_A,units(172,1));add(Signal27.JAW_B,units(397,1))
        add(Signal27.COMPRESS,100*(units(0,13)+units(14,17))/max(1f,units(61,291)))
        if(yaw!=null)add(Signal27.YAW,yaw)
        val pupils=mutableListOf<PointF?>()
        for(side in 0..1){
            val i=if(side==0)468 else 473
            val a=if(side==0)33 else 362;val z=if(side==0)133 else 263
            val opening=if(side==0)eyeA else eyeB
            val flag=if(side==0)Signal27.PUPIL_A else Signal27.PUPIL_B
            val pt=if(t.closing<0 && plan.on(flag.name))pupil(b,p,i,opening) else null
            pupils+=pt
            if(t.closing<0 && opening>15){
                val dx=p[z].x-p[a].x;val dy=(p[z].y-p[a].y)/aspect
                fun offset(u:PointF)=100*(((u.x-p[a].x)*dx+(u.y-p[a].y)/aspect*dy)/max(.000001f,dx*dx+dy*dy)-.5f)
                val x=offset(p[i])
                if(abs(x)<50)add(if(side==0)Signal27.IRIS_A else Signal27.IRIS_B,x)
                if(pt!=null && abs(offset(pt))<50)add(flag,offset(pt))
            }
        }
        t.count++
        val ready=ms-t.start>=plan.baseMs && t.count>=5
        val ratios=mutableMapOf<Signal27,Float>()
        val quality=mutableMapOf<Signal27,Int>()
        val pixels=span*b.width
        val light=mutableMapOf<Int,Float>()
        for((s,x) in v){
            val pt=p.getOrNull(s.point) ?:continue
            // Observation quality measures available pixels, track continuity, pose and edge clipping.
            // It is not a probability of a behaviour or a MediaPipe certainty score.
            val edge=minOf(pt.x,pt.y,1f-pt.x,1f-pt.y)
            var score=100f*(pixels/128f).coerceIn(.32f,1f)*(edge/.035f).coerceIn(.2f,1f)*
                (1-((abs(yaw ?:0f)-35f)/65f).coerceIn(0f,.7f))*(.65f+.35f*min(t.count,5)/5)
            if(abs(yaw?:0f)>52f && s.point in 0..477){
                val away=abs(pt.x-p[1].x)<span*.08f && s.name.endsWith(if((yaw?:0f)>0)"_B" else "_A")
                if(away)score*=.55f
            }
            if(s.point>=478)score=min(score,original[Signal27.VIS] ?:score)
            if(s==Signal27.PUPIL_A || s==Signal27.PUPIL_B)score*=.75f
            val luma=light.getOrPut(s.point){exposure51(b,pt.x,pt.y,span*.04f)}
            val room=min(luma,255f-luma)
            score*=(.4f+room/70f).coerceAtMost(1f)
            if(s==Signal27.CLOSE)score=min(score,t.blinkQuality.toFloat())
            quality[s]=score.roundToInt()
            if(score<50)continue
            val n=t.hits[s] ?:0
            val m=t.mean[s] ?:0f
            if(!ready || n<4){
                val avg=m+(x-m)/(n+1)
                t.mean[s]=avg;t.hits[s]=n+1;t.spread[s]=(t.spread[s] ?:0f)+(x-m)*(x-avg)
            }else if(s.threshold<900){
                val noise=sqrt(max(0f,(t.spread[s] ?:0f)/(n-1)))
                ratios[s]=abs(x-m)/(max(s.threshold,noise*2.35f)*(1.45f-.009f*plan.sensitivity))
            }
        }
        val result=Region47(id,p,v,t.mean.toMap(),ratios,quality,t.prior,pupils,ready)
        t.prior=v;t.last=ms
        return result
    }
}

