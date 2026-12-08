package com.sentongoharuna.pulse

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay

@androidx.annotation.OptIn(UnstableApi::class)
internal class InterviewTitleOverlay(
    private val speaker: String,
    private val markers: List<InterviewTakeMarker>
) : CanvasOverlay(true) {
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG)
    private var previous = Int.MIN_VALUE

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val elapsed = presentationTimeUs / 1000L
        val marker = markers.indexOfLast { it.elapsedMs <= elapsed }
            .takeIf { it >= 0 && elapsed - markers[it].elapsedMs < 2200L }
        val title = speaker.takeIf { it.isNotBlank() && (elapsed < 6000L || marker != null) }
        val key = marker ?: if (title == null) -2 else -1
        if (key == previous) return
        previous = key
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        if (title == null && marker == null) return
        val unit = minOf(canvas.width, canvas.height) / 1080f
        val right = canvas.width - 42f * unit
        val left = right - minOf(canvas.width * .62f, 670f * unit)
        val top = canvas.height * .35f
        val bottom = top + (if (title == null) 58f else 106f) * unit
        panel.color = Color.argb(234, 13, 20, 30)
        canvas.drawRoundRect(left, top, right, bottom, 10f * unit, 10f * unit, panel)
        panel.color = Color.rgb(100, 230, 207)
        canvas.drawRect(left, top + 12f * unit, left + 4f * unit, bottom - 12f * unit, panel)
        ink.textSize = 22f * unit
        ink.typeface = Typeface.DEFAULT
        ink.color = Color.WHITE
        canvas.drawText(if (marker == null) "INTERVIEW" else "ANSWER ${marker + 1}",
            left + 22f * unit, top + 35f * unit, ink)
        if (title != null) {
            ink.textSize = 36f * unit
            ink.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            val fit = TextUtils.ellipsize(title, ink, right - left - 44f * unit, TextUtils.TruncateAt.END).toString()
            canvas.drawText(fit, left + 22f * unit, top + 80f * unit, ink)
        }
    }
}
