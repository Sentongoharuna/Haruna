package com.sentongoharuna.pulse

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.PowerManager

/** All recording attempts use fresh platform readings. Only the notice is deduplicated. */
internal object RecordPressure9721 {
    fun read(context:Context):Int {
        if(Build.VERSION.SDK_INT<29)return -1
        return runCatching{context.getSystemService(PowerManager::class.java).currentThermalStatus}
            .getOrDefault(-2)
    }

    fun blocked(level:Int)=level>=PowerManager.THERMAL_STATUS_SEVERE

    fun reason(level:Int):String?=when {
        level == -2 -> "Android status unavailable · retry recording"
        level>=PowerManager.THERMAL_STATUS_CRITICAL -> "Critical heat · stop using the camera"
        blocked(level) -> "Android reports severe heat · recording unavailable"
        else -> null
    }

    fun delay(level:Int,regular:Long)=when {
        blocked(level) -> maxOf(regular,2600L)
        level==PowerManager.THERMAL_STATUS_MODERATE -> maxOf(regular,1200L)
        else -> regular
    }
}

/** Observe recovery on the caller's looper. Never queue or restart a recording. */
internal class RecordRecovery9721(
    private val queue:Handler,
    private val level:()->Int,
    private val canRetry:()->Boolean,
    private val notifyUser:(String)->Unit
) {
    private var last:Int?=null
    val waiting get()=last!=null
    private val check=object:Runnable{
        override fun run(){
            if(last==null)return
            val now=level()
            when {
                now<0 -> queue.postDelayed(this,2000)
                RecordPressure9721.blocked(now) -> waitForChange(now)
                else -> {
                    cancel()
                    if(canRetry()) notifyUser("Heat limit cleared · tap Record to retry")
                }
            }
        }
    }
    private fun waitForChange(value:Int){
        val reason=RecordPressure9721.reason(value)?:return
        val previous=last
        last=value
        queue.removeCallbacks(check)
        queue.postDelayed(check,2000)
        if(previous==null || RecordPressure9721.reason(previous)!=reason)notifyUser(reason)
    }
    fun mayStart(otherIssue:()->String?):Boolean{
        val value=level()
        if(RecordPressure9721.blocked(value)){
            waitForChange(value)
            return false
        }
        cancel()
        val reason=otherIssue()?:return true
        notifyUser(reason)
        return false
    }
    fun cancel(){last=null;queue.removeCallbacks(check)}
}
