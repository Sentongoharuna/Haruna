package com.sentongoharuna.pulse

import kotlin.math.*

/** Sparse 9x9 patch, fixed cost bounded search. The operator selects one subject.
 * No camera frames retained. Ambiguous matches never update the original template. */
internal class Patch953 {
    private var anchor:IntArray?=null
    private var cx=0
    private var cy=0
    private var oldW=0
    private var oldH=0
    private var last=0L
    private var selected:Pair<Float,Float>?=null
    private var weak=0
    var message:String?=null
        private set
    fun track(w:Int,h:Int,point:Pair<Float,Float>?,time:Long,green:(Int,Int)->Int):Pair<Float,Float>?{
        if(selected!==point || oldW!=w || oldH!=h || time-last>2100){
            selected=point;anchor=null;oldW=w;oldH=h;weak=0;message=null
        }
        last=time
        if(point==null||w<32||h<32)return null
        val r=min(w,h).div(32).coerceIn(8,20)
        val step=r/4
        if(anchor==null){
            cx=(point.first*w).roundToInt().coerceIn(r,w-r-1)
            cy=(point.second*h).roundToInt().coerceIn(r,h-r-1)
        }
        val sample=IntArray(81)
        fun read(x:Int,y:Int):Double{
            var i=0;var sum=0
            for(dy in -4..4)for(dx in -4..4){
                val v=green(x+dx*step,y+dy*step)
                sample[i++]=v;sum+=v
            }
            val mean=sum/81
            var energy=0.0
            for(n in sample.indices){sample[n]-=mean;energy+=sample[n]*sample[n]}
            return sqrt(energy/81)
        }
        val template=anchor
        if(template==null){
            if(read(cx,cy)<9){
                if(++weak>=3)message="No clear subject edge. Check light and focus on a textured part of the subject."
            }else{anchor=sample.copyOf();weak=0;message=null}
        }else{
            var bx=cx;var by=cy;var best=Double.MAX_VALUE
            fun trial(x:Int,y:Int){
                if(x !in r until w-r||y !in r until h-r)return
                val spread=read(x,y)
                if(spread<5)return
                var diff=0
                for(i in sample.indices)diff+=abs(sample[i]-template[i])
                val cost=diff/81.0+.07*(abs(x-cx)+abs(y-cy))
                if(cost<best){best=cost;bx=x;by=y}
            }
            for(y in -16..16 step 4)for(x in -16..16 step 4)trial(cx+x,cy+y)
            val x0=bx;val y0=by
            for(y in -2..2)for(x in -2..2)trial(x0+x,y0+y)
            if(best<19){
                cx=bx;cy=by;weak=0;message=null
            }else if(++weak>=2)message="Subject match uncertain. Hold steady and select the subject again before judging focus."
        }
        return cx.toFloat()/w to cy.toFloat()/h
    }
}

/** Estimates from short, user-initiated room checks. Keep a number, never raw samples. */
internal object Room953{
    fun change(db:Double,baseline:Float?):String{
        if(baseline==null)return "First reading. Repeat in the same position after a change."
        val d=db-baseline
        return when{
            d<=-3->"Quiet test is "+(-d).roundToInt()+" dB lower than before. Keep this position."
            d>=3->"Quiet test is "+d.roundToInt()+" dB louder than before. Check the route and nearby equipment."
            else->"Within 3 dB of the previous quiet test."
        }
    }
    fun pattern(blocks:Int,active:Int,rumble:Int,bursts:Int,crossings:Double,spread:Double):String=when{
        blocks<10->"Repeat for a longer reading."
        active*5<blocks->"Quiet sample. Check speech separately."
        rumble*3>=active*2 && spread>3.0->"Uneven low rumble. Check wind or handling. Shield and isolate the mic."
        rumble*3>=active*2->"Sustained low hum. Check HVAC, fans or traffic. Move away and repeat."
        bursts>=3||active*5<blocks*4||spread>=2.4->"Changing levels. Speech or passing noise may affect this test. Repeat in silence."
        crossings>.24->"Steady high-frequency noise. Check hiss or airflow. Move the mic closer and lower gain."
        else->"Steady room sound. Check machines and fans. Move away and repeat."
    }
}
