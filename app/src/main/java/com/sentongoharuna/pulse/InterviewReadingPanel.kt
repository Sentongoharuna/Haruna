package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import java.util.Locale

/** Time-aligned reading panel. Gaps and subject changes break the plotted traces. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class InterviewReadingPanel(
    private val timeline: DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary,
    private val settings: OverlaySettings
) : BitmapOverlay() {
    private var cachedSecond = -1L
    private var cached: Bitmap? = null
    private val samples = timeline.samples
    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = settings

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val second = presentationTimeUs.coerceAtLeast(0) / 1_000_000L
        cached?.let { if (second == cachedSecond) return it }
        val now = second * 1000
        val found = samples.binarySearchBy(now) { it.elapsedMs }
        val end = if (found >= 0) found else -found - 2
        val last = samples.getOrNull(end)?.takeIf { now - it.elapsedMs <= 1500 }
        val image = Bitmap.createBitmap(1024, 348, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val surface = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(229, 12, 19, 30) }
        canvas.drawRoundRect(0f, 0f, 1024f, 348f, 24f, 24f, surface)
        surface.color = Color.rgb(101, 223, 240)
        canvas.drawRoundRect(22f, 10f, 76f, 14f, 2f, 2f, surface)
        surface.color = Color.argb(135, 62, 79, 102)
        canvas.drawLine(420f, 77f, 420f, 289f, surface)
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-medium", 0) }
        fun label(text: String, x: Int, y: Int, size: Float = 28f, color: Int = Color.WHITE) {
            pen.color = color
            pen.textSize = size
            canvas.drawText(text, x.toFloat(), y.toFloat(), pen)
        }
        val cyan = Color.rgb(101, 223, 240)
        val gold = Color.rgb(255, 203, 115)
        val id = last?.subject ?: "—"
        label("Interview · Live readings", 22, 46, 35f)
        label(String.format(Locale.US, "%02d:%02d   ·   Track %s", second / 60, second % 60, id), 705, 43, 25f, cyan)
        label("Face and head measurements", 22, 82, 23f, cyan)
        fun number(v: Float?, unit: String) = v?.let { String.format(Locale.US,"%.1f%s",it,unit) } ?: "—"
        val values = listOf(
            "Faces in frame" to (last?.faceCount?.toString() ?: "—"),
            "Face box / frame" to number(last?.areaPercent,"%"),
            "Head yaw" to number(last?.yaw,"°"),
            "Head roll" to number(last?.roll,"°")
        )
        values.forEachIndexed { i, row ->
            label(row.first,22,125+i*49, 26f, Color.rgb(185, 205, 223))
            label(row.second,310,125+i*49, 28f)
        }
        fun graph(title: String, top: Int, min: Float, max: Float, colour: Int,
                  value: (DevelopUgandaInterviewObservationEngine.InterviewOverlaySample) -> Float?) {
            label(title,462,top,23f,colour)
            val y0 = top + 10f
            pen.color = Color.DKGRAY
            pen.strokeWidth = 1.4f
            canvas.drawLine(465f,y0+46,990f,y0+46,pen)
            var begin = end
            while (begin > 0 && samples[begin-1].elapsedMs >= now-10000) begin--
            var prevX = 0f
            var prevY = 0f
            var prevTime = -10000L
            var prevId = ""
            for (i in begin.coerceAtLeast(0)..end) {
                val s = samples[i]
                if (s.elapsedMs < now - 10000) continue
                val v = value(s) ?: continue
                val x = 465f + (s.elapsedMs - now + 10000) * 525f / 10000
                val y = y0 + (max-v.coerceIn(min,max))/(max-min)*46
                pen.color = colour
                pen.strokeWidth = 4f
                if (s.subject == prevId && s.elapsedMs-prevTime <= 1500) canvas.drawLine(prevX,prevY,x,y,pen)
                canvas.drawCircle(x,y,3f,pen)
                prevX=x; prevY=y; prevTime=s.elapsedMs; prevId=s.subject
            }
        }
        graph("Head yaw · −90° to +90°",83,-90f,90f,cyan) { it.yaw }
        graph("Face area · 0 to 100%",198,0f,100f,gold) { it.areaPercent }
        label("10 s ago",462,292,21f)
        label("now",946,292,21f)
        label(if (last != null) "Visual measurements only · gaps show missing readings"
            else if (timeline.analysisWasEnabled) "No recent face measurement"
            else "Analysis off or unavailable", 22, 326, 24f, Color.rgb(185, 205, 223))
        cachedSecond = second
        cached = image
        return image
    }
}
