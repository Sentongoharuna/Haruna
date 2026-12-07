package com.sentongoharuna.pulse

import java.util.Locale
import kotlin.math.abs

internal object MainZoomReading {
    data class Lens(val logical: String, val physical: String, val focal: Float)
    fun ratio(value: Float) = String.format(Locale.US,"%.2f",value).trimEnd('0').trimEnd('.') + "×"
    fun describe(ratio: Float, active: Lens?, main: Lens?, nativeRatio: Float?): String {
        val zoom = ratio(ratio)
        if (active == null) return zoom
        val role = when {
            main?.logical != active.logical -> null
            main.physical == active.physical && abs(main.focal-active.focal)<.05f ->
                if (ratio>1.05f) "Main camera · digital crop" else "Main camera"
            nativeRatio == null -> null
            nativeRatio >= 1.25f -> if (ratio>nativeRatio*1.12f) "Telephoto · digital crop" else "Telephoto"
            nativeRatio < .85f -> "Ultra wide"
            else -> null
        }
        return listOfNotNull(zoom,role,"Lens ${active.physical} · ${active.focal} mm").joinToString("  ·  ")
    }
}
