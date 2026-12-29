package com.sentongoharuna.pulse

import kotlin.math.roundToInt

/** Durations from Fruit Rush 1.27 crossroads.js. Run against elapsed time, never count broadcasts. */
internal data class RushClock125(val mode:Int=0,val left:Long=0,val since:Long=0,val epoch:Long=0) {
    companion object {
        val labels=listOf("Free","Standard","Relaxed","Sprint")
        fun start(mode:Int,budget:Int):RushClock125 {
            val base=120+((budget-20)*7.5).roundToInt()
            return RushClock125(mode,(base*listOf(0.0,1.0,1.5,.75)[mode]).roundToInt()*1000L)
        }
        fun neighbor(cell:Int,button:Int):Int {
            if(cell !in 0..63 || button !in 71..74)return -1
            val next=cell+listOf(-1,-8,8,1)[button-71]
            return if(next in 0..63 && Orchard124.adjacent(cell,next))next else -1
        }
    }
    val running get()=since>0 && mode!=0
    val expired get()=mode!=0 && left==0L
    fun at(now:Long,boot:Long):RushClock125 {
        if(!running)return this
        if(now<since || boot!=epoch)return copy(since=0)
        val remaining=(left-(now-since)).coerceAtLeast(0L)
        return copy(left=remaining,since=if(remaining==0L)0L else now)
    }
    fun toggle(now:Long,boot:Long):RushClock125 {
        val current=at(now,boot)
        return if(current.expired || mode==0)current else current.copy(since=if(current.running)0 else now,epoch=boot)
    }
}
