package com.sentongoharuna.pulse

import kotlin.math.*

/** Analysis uses transient, downsampled luma only. Coordinates are in the visible preview. */
internal object Detail100 {
    data class Size(val w:Int,val h:Int,val maxMode:Boolean){
        val pixels get()=w.toLong()*h
    }
    fun largest(modes:List<Size>)=modes.filter{it.w>0&&it.h>0}
        .maxWithOrNull(compareBy<Size>{it.pixels}.thenBy{!it.maxMode})
    fun rate(short:Int,fps:Int,hevc:Boolean,action:Boolean,minBits:Int,maxBits:Int):Int? {
        val low=ceil(minBits/1e6).toInt().coerceAtLeast(1)
        val high=min(400,maxBits/1000000)
        if(high<low)return null
        val base=when{short>=4320->200;short>=2160->88;short>=1440->52;short>=1080->32;else->16}
        return (base*(fps.coerceIn(24,120)/30.0).pow(.8)*(if(hevc).76 else 1.0)*
            (if(action)1.4 else 1.0)).roundToInt().coerceIn(low,high)
    }
    fun sequence(points:List<Float>,time:Double,ease:Boolean):Float {
        require(points.size>=2)
        val t=time.coerceIn(0.0,1.0)*(points.size-1)
        val i=min(t.toInt(),points.size-2)
        val f=Prism942.progress(t-i,ease).toFloat()
        return points[i]+(points[i+1]-points[i])*f
    }
    fun processing(profile:Int,iso:Int,prior:Boolean,face:Boolean):Pair<Int?,Int?>{
        val dark=iso>=800||prior&&iso>=500
        // Camera2 OFF / FAST / HIGH_QUALITY / MINIMAL. Never force high edge strength on faces.
        return when(profile){
            1->(if(dark||face)0 else 1) to (if(dark)1 else 3)
            2->0 to (if(dark)1 else 3)
            3->0 to (if(dark)2 else 1)
            else->null to null
        }
    }
    fun gray(rgb:Int)=((rgb shr 16 and 255)*77+(rgb shr 8 and 255)*150+(rgb and 255)*29) shr 8
    data class Point(val x:Float,val y:Float)
    class Tracker{
        private var pattern:IntArray?=null
        var lost=false;private set
        var at:Point?=null;private set
        fun reset(p:Point?=null){at=p;pattern=null;lost=false}
        fun step(y:IntArray,w:Int,h:Int):Point?{
            val focus=at?:return null
            if(lost||min(w,h)<16||y.size!=w*h)return null
            val x=(focus.x*w).roundToInt().coerceIn(5,w-6)
            val v=(focus.y*h).roundToInt().coerceIn(5,h-6)
            val ref=pattern
            if(ref==null){
                val patch=IntArray(121){y[(v-5+it/11)*w+x-5+it%11]}
                if(patch.max()-patch.min()<26){lost=true;return null}
                pattern=patch
                return focus
            }
            var best=Int.MAX_VALUE;var bx=x;var by=v
            for(j in max(5,v-12)..min(h-6,v+12))for(i in max(5,x-12)..min(w-6,x+12)){
                var score=abs(i-x)+abs(j-v)
                for(k in ref.indices){
                    score+=abs(ref[k]-y[(j-5+k/11)*w+i-5+k%11])
                    if(score>=best)break
                }
                if(score<best){best=score;bx=i;by=j}
            }
            if(best>121*22){lost=true;return null}
            return Point(bx.toFloat()/w,by.toFloat()/h).also{at=it}
        }
    }
    class Check{
        private var soft=0
        private var flat=0
        private var scenes=0
        private var previous=0
        var text="Tap a textured subject";private set
        fun read(pixels:IntArray,w:Int):String {
            val edge=Detail995.contrast(pixels,w)
            val y=IntArray(pixels.size){gray(pixels[it])}
            val range=y.max()-y.min()
            val mean=y.average().toInt()
            if(abs(mean-previous)>16)scenes++
            previous=mean
            soft=if(edge<3.2&&range>=38)soft+1 else 0
            if(range<60&&edge<3.2&&mean in 35..220)flat++ else {flat=0;scenes=0}
            text=when {
                mean<35->"Dark target · add light"
                mean>220->"Bright target · check highlights"
                flat>=6&&scenes>=2->"Low contrast across views · check lens for mist or smudges"
                soft>=3->"Possible softness · steady and refocus"
                range<38->"Plain target · aim at an edge"
                else->"Edge contrast %.1f".format(java.util.Locale.US,edge)
            }
            return text
        }
    }
}
