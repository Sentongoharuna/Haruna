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
    Tag.SHOT_GUARD, Tag.THERMAL, Tag.BATTERY_STORAGE,
    Tag.OPTICS, Tag.GRADE, Tag.SUBJECTS, Tag.ACTION, Tag.TOOLS_1, Tag.TOOLS_2, Tag.TOOLS_3, Tag.TOOLS_4
)

data class BrandTelemetryCue(val elapsedMs: Long, val fields: Map<Tag, String?>)

internal class BrandTelemetryTimeline {
    private val cues = mutableListOf<BrandTelemetryCue>()

    private var lastSampleMs = -1000L
    private var lastFastMs = -200L
    private var current: Map<Tag, String?> = emptyMap()

    fun start() {
        cues.clear()
        current = emptyMap()
        lastSampleMs = -1000L
        lastFastMs = -200L
    }

    fun sample(elapsedMs: Long, fast: (() -> Map<Tag, String?>)? = null, fields: () -> Map<Tag, String?>) {
        val at = elapsedMs.coerceAtLeast(0)
        if (at - lastSampleMs >= 1000L) {
            val fresh = runCatching(fields).getOrNull() ?: return
            current = fresh
            lastSampleMs = at
        } else if (fast == null || at - lastFastMs < 200L) return
        if (fast != null) {
            current = current + runCatching { fast() }.getOrDefault(emptyMap())
            lastFastMs = at
        }
        if (cues.lastOrNull()?.fields != current) cues.add(BrandTelemetryCue(at, current))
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
    private val clock = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
    private var lastFrame: Triple<Int, Int, Long>? = null
    private val priorities = listOf(Tag.LOCATION, Tag.GPS_COORDS, Tag.WEATHER, Tag.COMPASS, Tag.HORIZON, Tag.SPEED_MOTION)
    private val liveFields = listOf(Tag.OPTICS, Tag.GRADE, Tag.SUBJECTS, Tag.ACTION)
    private val details = Tag.entries.filter { it in enabled && it != Tag.BRAND && it !in priorities && it !in liveFields }
        .filter { base[it] != null || cues.any { cue -> cue.fields[it] != null } }
    private val tools = setOf(Tag.TOOLS_1, Tag.TOOLS_2, Tag.TOOLS_3, Tag.TOOLS_4)
    private val pages = details.filterNot { it in tools }.chunked(4) + details.filter { it in tools }.map { listOf(it) }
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
        val secondary = pages.getOrNull(page).orEmpty().flatMap { tag ->
            val text = value(tag)
            when {
                text == null -> emptyList()
                tag in tools -> text.lines()
                tag == Tag.DATE_TIME -> listOf(clock.format(java.util.Date(capturedAtMs + second * 1000L)))
                else -> listOf(text.replace('\n', ' '))
            }
        }
        val live = liveFields.filter { it in enabled }.mapNotNull { tag ->
            value(tag)?.let { tag to it.replace('\n', ' ') }
        }.sortedBy { (tag, _) -> when (tag) { Tag.ACTION -> 0; Tag.SUBJECTS -> 1; Tag.OPTICS -> 2; else -> 3 } }
        if (header == null && primary.isEmpty() && secondary.isEmpty() && live.isEmpty() && credit.isBlank()) return

        val shortEdge = minOf(canvas.width, canvas.height).toFloat()
        val scale = shortEdge / 1080f
        val left = shortEdge * .05f
        val top = shortEdge * .05f
        val width = minOf(canvas.width - 2 * left, shortEdge * 1.05f)
        val titleHeight = 51f * scale
        val rowHeight = 34f * scale

        fun outlined(text: String, baseline: Float, edgeAlpha: Int) {
            paint.strokeJoin = Paint.Join.ROUND
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = paint.textSize * .11f
            paint.color = Color.argb(edgeAlpha, 16, 25, 35)
            canvas.drawText(text,left,baseline,paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawText(text,left,baseline,paint)
        }
        fun draw(text: String, baseline: Float, size: Float, prominent: Boolean = false) {
            paint.textSize = size * scale
            paint.color = Color.WHITE
            paint.typeface = if (prominent) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.DEFAULT
            val measured = paint.measureText(text)
            if (measured > width) {
                paint.textSize = (paint.textSize * width / measured).coerceAtLeast(19f * scale)
            }
            val fitted = TextUtils.ellipsize(text, paint, width, TextUtils.TruncateAt.END).toString()
            outlined(fitted, baseline, edgeAlpha = 64)
        }
        var y = top
        header?.let { draw(it, y + 36f * scale, 39f, true); y += titleHeight }
        primary.forEachIndexed { i, text ->
            draw(text, y + 26f * scale, 28f, i == 0 && location != null)
            y += rowHeight
        }
        secondary.forEach { text ->
            draw(text, y + 25f * scale, 25f)
            y += rowHeight
        }
        if (credit.isNotBlank() || pages.size > 1) {
            val footer = listOfNotNull(credit.takeIf { it.isNotBlank() },
                if (pages.size > 1) "${page + 1} / ${pages.size}" else null).joinToString("   ·   ")
            draw(footer, y + 24f * scale, 22f)
        }
        if (live.isNotEmpty()) {
            val available = canvas.width - 2*left
            val lines = mutableListOf<Pair<String,Float>>()
            for ((tag, reading) in live) {
                val title = tag == Tag.ACTION || tag == Tag.SUBJECTS
                val size = (if (title) 36f else 30f) * scale
                paint.textSize = size
                paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                var text = reading
                if (title && paint.measureText(text) > available) {
                    val end = paint.breakText(text,true,available,null)
                    val split = text.lastIndexOf(' ',end.coerceAtMost(text.lastIndex)).takeIf { it > 0 } ?: end
                    lines.add(text.take(split).trimEnd() to size)
                    text = text.drop(split).trimStart()
                }
                lines.add(TextUtils.ellipsize(text,paint,available,TextUtils.TruncateAt.END).toString() to size)
            }
            val block = lines.sumOf { (it.second * 1.16f).toDouble() }.toFloat()
            var baseline = minOf(canvas.height * .69f, canvas.height * .89f - block + lines.first().second)
            for ((text,size) in lines) {
                paint.textSize = size
                outlined(text, baseline, edgeAlpha = 255)
                baseline += size * 1.16f
            }
        }
    }
}
