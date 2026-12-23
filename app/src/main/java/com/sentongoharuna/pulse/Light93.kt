package com.sentongoharuna.pulse

import kotlin.math.*

/** Motion is estimated on luma only. Large changes and ambiguous matches reset the crop. */
internal class Light93 {
    private var previous:IntArray?=null
    private var dx=0.0
    private var dy=0.0
    private var lift=0.0
    data class Choice(val x:Double,val y:Double,val lift:Int)
    fun step(sample:IntArray,walking:Boolean,portrait:Boolean):Choice {
        require(sample.size==64*36)
        val last=previous
        previous=sample
        var face=0;var outer=0;var pixels=0
        for(y in 0..35)for(x in 0..63){
            val n=sample[y*64+x]
            if(y in 7..28 && x in 20..43){face+=n;pixels++}else outer+=n
        }
        val center=face/pixels
        val rim=outer/(sample.size-pixels)
        // Leave well exposed faces alone. Never lower the whole frame to fix a bright window.
        val target=if(portrait)minOf((120-center).coerceAtLeast(0),((rim-center-12)*.42).toInt().coerceIn(0,26)) else 0
        lift=if(!portrait)0.0 else if(last==null)target.toDouble() else lift+(target-lift).coerceIn(-3.0,2.0)
        if(walking && last!=null){
            fun error(mx:Int,my:Int):Int {
                var sum=0
                for(y in 4..31 step 2)for(x in 4..59 step 2){
                    val at=y*64+x
                    sum+=abs(last[at]-sample[at+my*64+mx]).coerceAtMost(45)
                }
                return sum
            }
            val zero=error(0,0)
            var best=zero;var second=Int.MAX_VALUE;var sx=0;var sy=0
            for(y in -2..2)for(x in -3..3){
                if(x==0&&y==0)continue
                val e=error(x,y)
                if(e<best){second=best;best=e;sx=x;sy=y}else if(e<second)second=e
            }
            if(best>7000){dx=0.0;dy=0.0}
            else if(best*5<zero*4 && best*10<second*9){
                dx=(dx*.82+sx).coerceIn(-3.0,3.0)
                dy=(dy*.82+sy).coerceIn(-1.65,1.65)
            }else {dx*=.80;dy*=.80}
        }else{dx=0.0;dy=0.0}
        return Choice(dx/64,dy/36,lift.roundToInt())
    }
    companion object {
        fun tone(y:Int,amount:Int)=y+(amount*minOf((y-16).coerceAtLeast(0), (220-y).coerceAtLeast(0),60)+30)/60
    }
}
