package com.sentongoharuna.pulse

import android.content.Context
import java.util.Locale
import kotlin.math.*

/** Values frozen with the recording recipe. One bounded neutral estimate per take. */
data class Indoor46(
    val mid:Float=1f,val shadow:Float=1f,val window:Float=1f,val yellow:Float=1f,val edge:Float=1f,
    val temperature:Float=0f,val tint:Float=0f
){
    companion object{
        internal fun settings(c:Context,p:Cam19):Indoor46{
            fun amount(i:Int)=Studio41.value(c,p,i,50)*.02f
            return Indoor46(amount(111),amount(112),amount(113),amount(117),amount(118))
        }
        fun budget(base:Int,enabled:Boolean,mime:String,hdr:Boolean)=
            if(enabled && !hdr && mime=="video/hevc")(base*.82).roundToInt() else base

        fun pan(prior:Long,iso:Int,ns:Long,gyro:Long):Long{
            if(gyro>=10_000_000L || iso<=0 || ns<=0L)return prior
            val limit=if(gyro<=4_000_000L)3_125_000L else 5_000_000L
            return if(ns>limit && iso.toDouble()*ns/limit<=560.0)min(prior,limit) else prior
        }

        /** Require twelve consecutive matching intervals to declare a new cadence.
         * Sorted presentation times avoid treating frame reordering as a rate change. */
        fun transitions(pts:LongArray):String{
            var last=0;var pending=0;var count=0
            val events=mutableListOf<String>()
            for(i in 1 until pts.size){
                val interval=pts[i]-pts[i-1]
                val hz=when(interval){
                    in 15_850L..17_500L->60
                    in 19_100L..20_900L->50
                    in 32_000L..34_750L->30
                    in 39_300L..40_690L->25
                    in 40_700L..43_200L->24
                    else->0
                }
                if(hz==0 || hz!=pending){pending=hz;count=0}
                if(hz==0 || ++count!=12 || last==hz)continue
                if(events.size==6){events.add("…");break}
                val at=(pts[i-12]-pts[0])/1e6
                events.add(String.format(Locale.US,"%.2f s · %d fps",at,hz))
                last=hz
            }
            return if(events.isEmpty())"No sustained standard rate measured" else "Sustained rates   "+events.joinToString("   →   ")
        }
        fun audit(codec:String,expected:String,hz:Int,actual:Double,color:String):String=buildString{
            append("Original · $codec")
            if(expected.isNotEmpty() && expected!=codec)append(" (requested $expected)")
            if(hz>0 && abs(actual-hz)>hz*.025)append(" · target $hz fps missed")
            if(color.contains("bt470bg") || color.contains("smpte170m"))
                append("\nCheck legacy SDR colour tags before grading")
        }
    }

    internal fun estimate(s:Scene31,q:Detail28):Indoor46{
        if(q.tint31==0 || !q.adapt31)return copy(temperature=0f,tint=0f)
        return copy(
            temperature=if(115 in q.flags41)s.temp46 else 0f,
            tint=if(116 in q.flags41)s.tint46 else 0f)
    }
}
