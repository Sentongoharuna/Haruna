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
import com.sentongoharuna.pulse.DevelopUgandaBrandMetadataStore.Tag
import java.util.Locale

internal val timedBrandFields = setOf(
    Tag.LOCATION, Tag.GPS_COORDS, Tag.GPS_ACCURACY, Tag.ALTITUDE, Tag.COMPASS,
    Tag.SPEED_MOTION, Tag.HORIZON, Tag.WEATHER, Tag.AUDIO, Tag.NETWORK,
    Tag.SHOT_GUARD, Tag.THERMAL, Tag.BATTERY_STORAGE
)

data class BrandTelemetryCue(val elapsedMs: Long, val fields: Map<Tag, String?>)

internal class BrandTelemetryTimeline {
    private val cues = mutableListOf<BrandTelemetryCue>()

    fun start() = cues.clear()

    fun sample(elapsedMs: Long, fields: () -> Map<Tag, String?>) {
        val at = elapsedMs.coerceAtLeast(0)
        if (cues.lastOrNull()?.let { at - it.elapsedMs < 1_000L } == true) return
        val data = runCatching(fields).getOrNull() ?: return
        if (cues.lastOrNull()?.fields != data) cues.add(BrandTelemetryCue(at, data))
    }

    fun finish(): List<BrandTelemetryCue> = cues.toList().also { cues.clear() }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class TimedBrandPanel(
    private val base: Map<Tag, String?>,
    private val enabled: Set<Tag>,
    private val cues: List<BrandTelemetryCue>,
    private val credit: String,
    private val takeDurationMs: Long,
    private val capturedAtMs: Long
) : CanvasOverlay(true) {
    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val background = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clock = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
    private var lastFrame: Triple<Int, Int, Long>? = null
    private val priorities = listOf(Tag.LOCATION, Tag.GPS_COORDS, Tag.WEATHER, Tag.COMPASS, Tag.HORIZON, Tag.SPEED_MOTION)
    private val details = Tag.entries.filter { it in enabled && it != Tag.BRAND && it !in priorities }
        .filter { base[it] != null || cues.any { cue -> cue.fields[it] != null } }
    private val pages = details.chunked(4)
    private val interval = if (pages.isEmpty()) 3_000L else
        (takeDurationMs / pages.size).coerceIn(250L, 3_000L)

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val elapsed = presentationTimeUs.coerceAtLeast(0) / 1000L
        val found = cues.binarySearchBy(elapsed) { it.elapsedMs }
        val sample = if (found >= 0) found else -found - 2
        val page = if (pages.isEmpty()) 0 else ((elapsed / interval) % pages.size).toInt()
        val second = elapsed / 1000L
        val key = Triple(sample, page, if (Tag.DATE_TIME in enabled) second else 0L)
        if (key == lastFrame) return
        lastFrame = key
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val values = base + cues.getOrNull(sample)?.fields.orEmpty()
        fun value(tag: Tag): String? = values[tag]?.takeIf { it.isNotBlank() }
        fun combined(tags: List<Tag>): String? = tags.filter { it in enabled }.mapNotNull(::value)
            .joinToString("   ·   ").takeIf { it.isNotBlank() }
        val header = if (Tag.BRAND in enabled) value(Tag.BRAND)?.replace("\n", " · ") else null
        val location = if (Tag.LOCATION in enabled) value(Tag.LOCATION) else null
        val primary = listOfNotNull(
            location,
            combined(listOf(Tag.GPS_COORDS, Tag.WEATHER)),
            combined(listOf(Tag.COMPASS, Tag.HORIZON, Tag.SPEED_MOTION))
        )
        val secondary = pages.getOrNull(page).orEmpty().mapNotNull { tag ->
            value(tag)?.let { text ->
                if (tag == Tag.DATE_TIME) clock.format(java.util.Date(capturedAtMs + second * 1000L))
                else text.replace('\n', ' ')
            }
        }
        if (header == null && primary.isEmpty() && secondary.isEmpty() && credit.isBlank()) return

        val shortEdge = minOf(canvas.width, canvas.height).toFloat()
        val scale = shortEdge / 1080f
        val left = shortEdge * .035f
        val top = shortEdge * .04f
        val width = minOf(canvas.width * .93f, shortEdge * 1.05f)
        val padding = 23f * scale
        val right = left + width
        val titleHeight = if (header == null) 0f else 51f * scale
        val rowHeight = 34f * scale
        val foot = if (credit.isBlank() && pages.size <= 1) 0f else 32f * scale
        val bottom = top + 2 * padding + titleHeight + (primary.size + secondary.size) * rowHeight + foot
        background.color = Color.argb(222, 12, 19, 30)
        canvas.drawRoundRect(left, top, right, bottom, 23f * scale, 23f * scale, background)
        background.color = Color.rgb(100, 230, 207)
        canvas.drawRoundRect(left + padding, top + 10f * scale, left + padding + 54f * scale,
            top + 14f * scale, 2f * scale, 2f * scale, background)

        fun draw(text: String, baseline: Float, size: Float, color: Int, prominent: Boolean = false) {
            paint.textSize = size * scale
            paint.color = color
            paint.typeface = if (prominent) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.DEFAULT
            val usableWidth = width - padding * 2
            if (paint.measureText(text) > usableWidth) {
                paint.textSize = (paint.textSize * usableWidth / paint.measureText(text)).coerceAtLeast(19f * scale)
            }
            val fitted = TextUtils.ellipsize(text, paint, usableWidth, TextUtils.TruncateAt.END).toString()
            canvas.drawText(fitted, left + padding, baseline, paint)
        }
        var y = top + padding
        header?.let { draw(it, y + 36f * scale, 39f, Color.WHITE, true); y += titleHeight }
        primary.forEachIndexed { i, text ->
            draw(text, y + 26f * scale, 28f, Color.WHITE, i == 0 && location != null)
            y += rowHeight
        }
        secondary.forEach { text ->
            draw(text, y + 25f * scale, 25f, Color.WHITE)
            y += rowHeight
        }
        if (foot > 0) {
            val footer = listOfNotNull(credit.takeIf { it.isNotBlank() },
                if (pages.size > 1) "${page + 1} / ${pages.size}" else null).joinToString("   ·   ")
            draw(footer, y + 24f * scale, 22f, Color.rgb(131, 227, 210))
        }
    }
}
