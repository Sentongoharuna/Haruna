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
        canvas.drawColor(Color.rgb(11, 24, 36))
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-medium", 0) }
        fun label(text: String, x: Int, y: Int, size: Float = 28f, color: Int = Color.WHITE) {
            pen.color = color
            pen.textSize = size
            canvas.drawText(text, x.toFloat(), y.toFloat(), pen)
        }
        val cyan = Color.rgb(101, 223, 240)
        val gold = Color.rgb(255, 203, 115)
        val id = last?.subject ?: "—"
        label(String.format(Locale.US,"INTERVIEW   %02d:%02d   •   Face ID %s", second / 60, second % 60, id), 20, 36, 31f)
        label("DETECTOR READING", 20, 82, 22f, cyan)
        label("VALUE", 325, 82, 22f, cyan)
        fun number(v: Float?, unit: String) = v?.let { String.format(Locale.US,"%.1f%s",it,unit) } ?: "—"
        val values = listOf(
            "Faces in frame" to (last?.faceCount?.toString() ?: "—"),
            "Face box / frame" to number(last?.areaPercent,"%"),
            "Head yaw" to number(last?.yaw,"°"),
            "Head roll" to number(last?.roll,"°")
        )
        values.forEachIndexed { i, row ->
            label(row.first,20,123+i*51)
            label(row.second,325,123+i*51)
        }
        fun graph(title: String, top: Int, min: Float, max: Float, colour: Int,
                  value: (DevelopUgandaInterviewObservationEngine.InterviewOverlaySample) -> Float?) {
            label(title,462,top,23f,colour)
            val y0 = top + 10f
            pen.color = Color.DKGRAY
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
        graph("HEAD YAW    −90° to +90°",83,-90f,90f,cyan) { it.yaw }
        graph("FACE BOX AREA    0 to 100%",198,0f,100f,gold) { it.areaPercent }
        label("10 s ago",462,292,21f)
        label("now",946,292,21f)
        label(if (last != null) "Detector estimates • gaps indicate missing readings" else if (timeline.analysisWasEnabled) "No current face sample • missing values shown as —" else "Analysis off or unavailable at this time",20,330,25f)
        cachedSecond = second
        cached = image
        return image
    }
}
