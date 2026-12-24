package com.sentongoharuna.pulse

import kotlin.math.*

/** Look at local drift as well as the whole-file mean. B-frame timestamps can arrive
 * out of order. Compare presentation order and never infer timing from the header. */
internal object Cadence962 {
    data class Verdict(val state:String,val rate:Double,val windows:Int,val worst:Double,val drift:Double) {
        val line get()="$state  ·  "+CineMath94.text(rate,3)+" fps\n"+windows+
            " timing windows   ·   worst "+CineMath94.text(worst,3)+" fps   ·   drift "+CineMath94.text(drift,2)+" frames"
    }
    fun inspect(pts:List<Long>,nominal:Int,fractional:Boolean,partial:Boolean):Verdict {
        val target=Film961.rate(nominal,fractional)
        val sorted=pts.sorted()
        if(sorted.size<2||sorted.first()==sorted.last())return Verdict("Insufficient timing",0.0,0,0.0,0.0)
        val elapsed=(sorted.last()-sorted.first())/1e6
        val overall=sorted.lastIndex/elapsed
        val interval=1e6/target
        val steps=nominal*2
        var worst=0.0;var windows=0;var drift=0.0;var missing=false
        for(i in 1..sorted.lastIndex){
            val delta=sorted[i]-sorted[i-1]
            if(delta.toDouble() !in interval*.75..interval*1.25)missing=true
            drift=max(drift,abs((sorted[i]-sorted.first())/interval-i))
            if(i%steps==0||i==sorted.lastIndex&&i>=steps){
                val t=sorted[i]-sorted[i-steps]
                if(t>0){worst=max(worst,abs(steps*1e6/t-target));windows++}else missing=true
            }
        }
        val state=when{
            partial->"Sample limit · full take unconfirmed"
            missing||worst>target*.003->"Uneven frame timing"
            elapsed<10->"Short test · record at least 11 seconds"
            fractional&&abs(overall-nominal)<target*.00045->"Rounded to whole fps"
            abs(overall-target)>target*.00045||drift>max(1.0,sorted.size*.00045)->"Requested rate unconfirmed"
            else->"Requested rate measured"
        }
        return Verdict(state,overall,windows,worst,drift)
    }
}
