package com.sentongoharuna.pulse

import java.util.Locale
import kotlin.math.roundToInt

/** The one-take override follows the recording session without changing the saved profile. */
internal class NightVideoRate {
    data class Scope(val cameraId: String, val profile: String, val target: Int)
    var queued: Scope? = null
        private set
    var bound = false
        private set

    fun queue(scope: Scope) { queued = scope }
    fun clear() { queued = null; bound = false }
    fun bind(scope: Scope?, fixed30: Boolean) {
        bound = queued != null && queued == scope && fixed30
        if (!bound) clear()
    }
    fun finish(continues: Boolean): Boolean {
        if (continues || queued == null) return false
        if (bound) clear()
        return true // Restore the previous rate, or apply a request made during this take.
    }
    companion object {
        fun offer(target: Int, fixed30: Boolean, lux: Float?, iso: Int?, nightProfile: Boolean) =
            target == 60 && fixed30 && (nightProfile || (lux != null && lux in 0f..99.99f) || (iso ?: 0) >= 800)

        fun shutter(ns: Long?): String = when {
            ns == null || ns <= 0 -> "—"
            ns >= 1_000_000_000L -> String.format(Locale.US, "%.1f s", ns / 1e9)
            else -> "1/${(1e9 / ns).roundToInt()} s"
        }
    }
}
