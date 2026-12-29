package com.sentongoharuna.pulse

import android.graphics.*
import android.text.*
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.StaticOverlaySettings

/** Render after concatenation. Only rasterize and upload when the visible line changes. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class InterviewOverlay124(private val cues: List<Subtitle124>) : BitmapOverlay() {
    private val placement = StaticOverlaySettings.Builder()
        .setBackgroundFrameAnchor(0f,-.84f).setOverlayFrameAnchor(0f,-1f).build()
    private var width = 0
    private var unit = 0f
    private var active: Subtitle124? = null
    private var cached: Bitmap? = null

    override fun configure(videoSize: Size) {
        width = (videoSize.width * .88f).toInt()
        unit = minOf(videoSize.width,videoSize.height) / 720f
        cached = null
    }
    override fun getOverlaySettings(presentationTimeUs: Long) = placement

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val t = presentationTimeUs / 1000
        val i = cues.binarySearchBy(t) { it.start }
        val cue = cues.getOrNull(if (i >= 0) i else -i-2)?.takeIf { t < it.end }
        if (cue == active) cached?.let { return it }
        active = cue
        val image = if (cue == null) Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888) else draw(cue)
        cached = image
        return image
    }

    private fun draw(cue: Subtitle124): Bitmap {
        val pad = (18 * unit).toInt()
        fun layout(text: String, size: Float, ink: Int): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif-medium",Typeface.NORMAL)
                textSize = size * unit
                color = ink
            }
            return StaticLayout.Builder.obtain(text,0,text.length,paint,width-2*pad)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build()
        }
        val title = cue.speaker.takeIf { it.isNotBlank() }?.let { layout(it,26f,0xffffc126.toInt()) }
        val body = layout(cue.text,38f,Color.WHITE)
        val lines = listOfNotNull(title,body)
        val box = lines.maxOf { l -> (0 until l.lineCount).maxOf { l.getLineWidth(it) } } / 2 + pad
        val bitmap = Bitmap.createBitmap(width,lines.sumOf { it.height } + 2*pad,Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRoundRect(width/2f-box,0f,width/2f+box,bitmap.height.toFloat(),12*unit,12*unit,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xe0091019.toInt() })
        canvas.translate(pad.toFloat(),pad.toFloat())
        for (line in lines) {
            line.draw(canvas)
            canvas.translate(0f,line.height.toFloat())
        }
        return bitmap
    }
}
