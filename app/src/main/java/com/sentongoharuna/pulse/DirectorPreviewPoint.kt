package com.sentongoharuna.pulse

import android.graphics.Matrix
import android.widget.ImageView

/** Convert taps through FIT_CENTER, including video letterboxing. */
internal fun directorPreviewPoint(view: ImageView, x: Float, y: Float): Pair<Float, Float>? {
    val image = view.drawable ?: return null
    val width = image.intrinsicWidth.takeIf { it > 0 } ?: return null
    val height = image.intrinsicHeight.takeIf { it > 0 } ?: return null
    val inverse = Matrix()
    if (!view.imageMatrix.invert(inverse)) return null
    val target = floatArrayOf(x - view.paddingLeft, y - view.paddingTop)
    inverse.mapPoints(target)
    val nx = target[0] / width
    val ny = target[1] / height
    return if (nx in 0f..1f && ny in 0f..1f) nx to ny else null
}
