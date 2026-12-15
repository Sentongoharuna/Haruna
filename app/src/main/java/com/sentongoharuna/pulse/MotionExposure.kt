package com.sentongoharuna.pulse

import android.content.Context
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

/** Limits apply to one metered exposure only. Never lengthen an already short
 * shutter to reach a nominal preset, or change ISO in response to a later frame. */
internal enum class MotionExposure(val title:String,val limitNs:Long) {
    BALANCED("Balanced",Long.MAX_VALUE),
    INDOOR("Indoor",20_000_000L),
    MOTION("Motion",10_000_000L),
    PAN("Planned pan",5_000_000L),
    ACTION("Fast Action",4_000_000L),
    NIGHT("Night motion",10_000_000L);

    fun available(c:ExposureCapabilities?):Boolean = this==BALANCED ||
        (c?.manual==true && c.shutter!!.lower<=limitNs)
    fun describe()=when(this){
        BALANCED->"Use the metered shutter"
        NIGHT->"1/100 to 1/250 s at start"
        INDOOR->"Aim for 1/50 s or faster"
        MOTION->"Aim for 1/100 s or faster"
        PAN->"Aim for 1/200 s or faster"
        ACTION->"Aim for 1/250 s or faster"
    }
    fun plan(c:ExposureCapabilities,iso:Int,ns:Long,period:Long,evShift:Double=0.0,gain:GainBudget=GainBudget.FULL,targetNs:Long=limitNs):SensorSetting? {
        if(!available(c) || !c.manual || period<=0 || iso<1 || ns<1 || !evShift.isFinite())return null
        val range=requireNotNull(c.iso)
        val times=requireNotNull(c.shutter)
        val longest=minOf(period,requireNotNull(c.maxFrame),times.upper)
        if(longest<times.lower)return null
        val energy=iso.toDouble()*ns*2.0.pow(evShift.coerceIn(-12.0,12.0))
        // Avoid underexposing dark subjects when the lens runs out of gain.
        // Preserve exposure and the frame period if both aims cannot be met.
        // Only relax the gain budget when even a full frame needs more light.
        val ceiling=gain.ceiling(iso,range)
        val low=ceil(energy/ceiling).toLong().coerceIn(times.lower,longest)
        val high=(energy/range.lower).toLong().coerceIn(low,longest)
        val limit=when(this){
            MOTION -> targetNs.coerceIn(1_250_000L,limitNs)
            NIGHT -> targetNs.coerceIn(4_000_000L,limitNs)
            else -> limitNs
        }
        val time=minOf(limit,ns).coerceIn(low,high)
        return SensorSetting.fit(c,(energy/time).roundToInt(),time,period)
    }
    companion object {
        private fun key(page:DevelopUgandaCameraPage,mode:ShootMode,lens:String)="detail5.$page.$mode.$lens."
        fun defaultFor(mode:ShootMode,shortSide:Int,hz:Int):MotionExposure =
            if(mode==ShootMode.VIDEO && shortSide>=2160 && hz==30) MOTION else BALANCED
        fun saved(c:Context,p:DevelopUgandaCameraPage,m:ShootMode,id:String)=
            WorkflowSetup.prefs(c).contains(key(p,m,id)+"motion")
        fun clear(c:Context,page:DevelopUgandaCameraPage,mode:ShootMode,lens:String){
            WorkflowSetup.prefs(c).edit().remove(key(page,mode,lens)+"motion").apply()
        }
        fun read(c:Context,page:DevelopUgandaCameraPage,mode:ShootMode,lens:String,
                 fallback:MotionExposure=BALANCED):MotionExposure{
            val name=WorkflowSetup.prefs(c).getString(key(page,mode,lens)+"motion",null)
            return entries.firstOrNull{it.name==name} ?: fallback
        }
        fun save(c:Context,page:DevelopUgandaCameraPage,mode:ShootMode,lens:String,value:MotionExposure){
            WorkflowSetup.prefs(c).edit().putString(key(page,mode,lens)+"motion",value.name).apply()
        }
    }
}
