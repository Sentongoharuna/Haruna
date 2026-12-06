package com.sentongoharuna.pulse

import android.graphics.Bitmap
import kotlin.math.pow
import kotlin.math.roundToInt

/** Meter a sparse grid of display-referred samples. The native sensor readback anchors each
 * update, so a late frame cannot compound an earlier ISO request. */
internal object MainExposureMeter {
    fun luminance(bitmap: Bitmap, pattern: String, tapX: Float, tapY: Float): Int {
        val samples = IntArray(121)
        var total=0
        val radius=when(pattern) { "Tap spot" -> .065f; "Centre" -> .22f; else -> .48f }
        val cx=if(pattern=="Tap spot") tapX else .5f
        val cy=if(pattern=="Tap spot") tapY else .5f
        for (y in 0..10) for (x in 0..10) {
            val px=((cx+radius*(x-5)/5)*(bitmap.width-1)).roundToInt().coerceIn(0,bitmap.width-1)
            val py=((cy+radius*(y-5)/5)*(bitmap.height-1)).roundToInt().coerceIn(0,bitmap.height-1)
            val rgb=bitmap.getPixel(px,py)
            val luma=(54*((rgb ushr 16) and 255)+183*((rgb ushr 8) and 255)+19*(rgb and 255))/256
            samples[11*y+x]=luma
            total+=luma
        }
        if(pattern!="Highlights") return total/samples.size
        samples.sort()
        return samples[(samples.lastIndex*.9f).roundToInt()]
    }

    fun nextIso(measured: Int, brightness: Int, target: Int, minimum: Int, maximum: Int): Int {
        val error=target.toDouble()/brightness.coerceAtLeast(1)
        if (error in .94..1.06) return measured.coerceIn(minimum,maximum)
        return (measured*error.pow(1.4).coerceIn(.70,1.42)).roundToInt().coerceIn(minimum,maximum)
    }
}
