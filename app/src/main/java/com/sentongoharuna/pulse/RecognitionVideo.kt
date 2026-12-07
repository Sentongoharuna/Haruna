package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import kotlin.math.roundToInt

internal data class RecognitionSetting(val mode: String, val minimumScore: Float) {
    val enabled get() = DevelopUgandaTypedDetector.isTypedMode(mode) && mode != "ACTION"
}

data class RecognitionCue(val startUs: Long, val mode: String, val minimumScore: Float)

internal class RecognitionTimeline {
    private val cues = mutableListOf<RecognitionCue>()
    fun start(setting: RecognitionSetting) { cues.clear(); update(0, setting) }
    fun update(timeUs: Long, setting: RecognitionSetting) {
        val last = cues.lastOrNull()
        val mode = if (setting.enabled) setting.mode else "OFF"
        if (last?.mode == mode && (mode == "OFF" || last.minimumScore == setting.minimumScore)) return
        val at = maxOf(0, timeUs, last?.startUs ?: 0)
        if (last?.startUs == at) cues.removeAt(cues.lastIndex)
        cues.add(RecognitionCue(at, mode, setting.minimumScore))
    }
    fun finish() = cues.toList().takeIf { copy -> copy.any { it.mode != "OFF" } }.orEmpty()
}

internal class RecognitionFrames {
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.rgb(72, 255, 193) }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 50, 43) }

    fun draw(canvas: Canvas, objects: List<DevelopUgandaTypedDetector.Subject>, width: Int, height: Int) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val scale = minOf(w, h)
        outline.strokeWidth = maxOf(2f, scale / 240f)
        ink.textSize = (scale / 34f).coerceIn(12f, 80f)
        val pad = outline.strokeWidth
        for (item in objects) {
            val r = item.bounds
            val left = r.left * w / width
            val top = r.top * h / height
            val right = r.right * w / width
            val bottom = r.bottom * h / height
            canvas.drawRect(left, top, right, bottom, outline)
            val tagWidth = ink.measureText(item.label) + 2 * pad
            val x = minOf(left, (w - tagWidth).coerceAtLeast(0f))
            val tagHeight = ink.descent() - ink.ascent() + 2 * pad
            val y = if (top >= tagHeight) top - tagHeight else top.coerceAtMost((h - tagHeight).coerceAtLeast(0f))
            canvas.drawRect(x, y, x + tagWidth, y + tagHeight, tag)
            canvas.drawText(item.label, x + pad, y + pad - ink.ascent(), ink)
        }
    }
}

/** Match detections to the source picture at the export timestamp, in display orientation.
 * Export never reuses a stale preview box after a zoom, rotation, or scene change. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class RecognitionVideoOverlay(
    private val context: Context, private val source: Uri, private val cues: List<RecognitionCue>,
) : CanvasOverlay(true) {
    private var reader: MediaMetadataRetriever? = null
    private var detector: DevelopUgandaTypedDetector? = null
    private val frames = RecognitionFrames()
    private var lastUs = Long.MIN_VALUE

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        if (lastUs == presentationTimeUs) return
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        lastUs = presentationTimeUs
        val index = cues.binarySearchBy(presentationTimeUs) { it.startUs }
        val cue = cues.getOrNull(if (index >= 0) index else -index - 2) ?: return
        if (cue.mode == "OFF") return
        val retriever = reader ?: MediaMetadataRetriever().also {
            reader = it
            it.setDataSource(context, source)
        }
        val bitmap = if (Build.VERSION.SDK_INT >= 27) {
            retriever.getScaledFrameAtTime(presentationTimeUs, MediaMetadataRetriever.OPTION_CLOSEST, 512, 512)
        } else {
            retriever.getFrameAtTime(presentationTimeUs, MediaMetadataRetriever.OPTION_CLOSEST)?.let { full ->
                val ratio = minOf(1f, 512f / maxOf(full.width, full.height))
                Bitmap.createScaledBitmap(full, maxOf(1, (full.width * ratio).roundToInt()),
                    maxOf(1, (full.height * ratio).roundToInt()), true).also { if (it !== full) full.recycle() }
            }
        } ?: error("Unable to read the recognition video frame")
        try {
            val model = detector ?: DevelopUgandaTypedDetector(context).also { detector = it }
            val matches = DevelopUgandaTypedDetector.subjectsFor(cue.mode, model.detect(bitmap), cue.minimumScore)
            frames.draw(canvas, matches, bitmap.width, bitmap.height)
        } finally { bitmap.recycle() }
    }

    override fun release() {
        try { detector?.close() } finally {
            detector = null
            try { reader?.release() } finally { reader = null; super.release() }
        }
    }
}
