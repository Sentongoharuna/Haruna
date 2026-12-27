package com.sentongoharuna.pulse

import android.content.Context
import android.os.Build
import android.os.PowerManager

/** Thermal status budgets optional UI work. It never grants or revokes recording access. */
internal object RecordPressure9721 {
    fun read(context:Context):Int {
        if(Build.VERSION.SDK_INT<29)return -1
        return runCatching{context.getSystemService(PowerManager::class.java).currentThermalStatus}
            .getOrDefault(-2)
    }

    fun reduceExtras(level:Int)=level>=PowerManager.THERMAL_STATUS_SEVERE

    fun needsPrompt(warnings:List<String>)=warnings.any{!it.startsWith("THERMAL ")}

    fun delay(level:Int,regular:Long)=when {
        reduceExtras(level) -> maxOf(regular,2600L)
        level==PowerManager.THERMAL_STATUS_MODERATE -> maxOf(regular,1200L)
        else -> regular
    }
}
