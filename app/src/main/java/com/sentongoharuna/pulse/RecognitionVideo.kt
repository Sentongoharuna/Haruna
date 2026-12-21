package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import java.util.Locale
import kotlin.math.roundToInt

internal data class RecognitionSetting(val mode: String, val minimumScore: Float, val people: List<String> = emptyList(),
                                       val countingLine:String="VERTICAL") {
    val enabled get() = DevelopUgandaTypedDetector.isTypedMode(mode) && mode != "ACTION" && (mode != ParticipantRoster.MODE || people.isNotEmpty())
}

data class RecognitionCue(val startUs: Long, val mode: String, val minimumScore: Float, val people: List<String> = emptyList(),
                          val countingLine:String="VERTICAL")

internal class RecognitionTimeline {
    private val cues = mutableListOf<RecognitionCue>()
    fun start(setting: RecognitionSetting) { cues.clear(); update(0, setting) }
    fun update(timeUs: Long, setting: RecognitionSetting) {
        val last = cues.lastOrNull()
        val mode = if (setting.enabled) setting.mode else "OFF"
        if (last?.mode == mode && (mode == "OFF" || last.minimumScore == setting.minimumScore &&
            last.people == setting.people && last.countingLine == setting.countingLine)) return
        val at = maxOf(0, timeUs, last?.startUs ?: 0)
        if (last?.startUs == at) cues.removeAt(cues.lastIndex)
        cues.add(RecognitionCue(at, mode, setting.minimumScore, setting.people.toList(),setting.countingLine))
    }
    fun finish() = cues.toList().takeIf { copy -> copy.any { it.mode != "OFF" } }.orEmpty()
}

internal class RecognitionFrames {
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.rgb(72, 255, 193) }
    private val ink = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 50, 43) }

    fun draw(canvas: Canvas, objects: List<DevelopUgandaTypedDetector.Subject>, width: Int, height: Int,
             w: Float = canvas.width.toFloat(), h: Float = canvas.height.toFloat()) {
        val scale = minOf(w, h)
        outline.strokeWidth = maxOf(2f, scale / 240f)
        ink.textSize = (scale / 34f).coerceIn(12f, 80f)
        val pad = outline.strokeWidth
        val boxes = objects.map { item ->
            val r = item.bounds
            RectF(r.left * w / width, r.top * h / height, r.right * w / width, r.bottom * h / height)
        }
        boxes.forEach { canvas.drawRect(it, outline) }
        val occupied = mutableListOf<RectF>()
        for ((index, item) in objects.withIndex()) {
            val box = boxes[index]
            val labelText = android.text.TextUtils.ellipsize(item.label, ink, (w - 2 * pad).coerceAtLeast(1f),
                android.text.TextUtils.TruncateAt.END).toString()
            val tw = (ink.measureText(labelText) + 2 * pad).coerceAtMost(w)
            val th = (ink.descent() - ink.ascent() + 2 * pad).coerceAtMost(h)
            val xs = listOf(box.left, box.right - tw, box.right, box.left - tw)
            val ys = listOf(box.top - th, box.top, box.bottom - th, box.bottom)
            fun position(x: Float, y: Float): RectF {
                val l = x.coerceIn(0f, w - tw)
                val t = y.coerceIn(0f, h - th)
                return RectF(l, t, l + tw, t + th)
            }
            var label = ys.asSequence().flatMap { y -> xs.asSequence().map { x -> position(x, y) } }
                .firstOrNull { r -> occupied.none { RectF.intersects(it, r) } }
            if (label == null) {
                label = occupied.asSequence().flatMap { used -> sequenceOf(
                    position(box.left, used.bottom + pad), position(box.left, used.top - th - pad),
                    position(used.right + pad, box.top), position(used.left - tw - pad, box.top)) }
                    .filter { r -> occupied.none { RectF.intersects(it, r) } }
                    .minByOrNull { r -> kotlin.math.abs(r.left - box.left) + kotlin.math.abs(r.bottom - box.top) }
            }
            val place = label ?: continue
            occupied.add(place)
            canvas.drawRoundRect(place, 5f * pad, 5f * pad, tag)
            canvas.drawText(labelText, place.left + pad, place.top + pad - ink.ascent(), ink)
        }
    }
}

/** Match detections to the source picture at the export timestamp, in display orientation.
 * Export never reuses a stale preview box after a zoom, rotation, or scene change. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class RecognitionVideoOverlay(
    private val context: Context, private val source: Uri, private val cues: List<RecognitionCue>,
    private val edits: List<ReplayLabelEdit> = emptyList(),
) : CanvasOverlay(true) {
    private var reader: MediaMetadataRetriever? = null
    private var detector: DevelopUgandaTypedDetector? = null
    private val frames = RecognitionFrames()
    private val scene = RecognitionSceneLog()
    private val sceneInk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE; typeface=Typeface.create("sans-serif",Typeface.NORMAL) }
    private val scenePlate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xb9091720.toInt() }
    private var lastUs = Long.MIN_VALUE

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        if (lastUs == presentationTimeUs) return
        if (presentationTimeUs < lastUs) scene.reset()
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        lastUs = presentationTimeUs
        val cue = cues.cueAt(presentationTimeUs) ?: return
        val retriever = reader ?: MediaMetadataRetriever().also {
            reader = it
            it.setDataSource(context, source)
        }
        val bitmap = retriever.readRecognitionFrame(presentationTimeUs, 512)
            ?: error("Unable to read the recognition video frame")
        try {
            val model = detector ?: DevelopUgandaTypedDetector(context).also { detector = it }
            val matches = DevelopUgandaTypedDetector.subjectsFor(cue.mode, model.detect(bitmap, cue.mode, cue.people), cue.minimumScore)
            val visible=matches.withReplayEdits(edits, presentationTimeUs, bitmap.width, bitmap.height)
            frames.draw(canvas, visible, bitmap.width, bitmap.height)
            val reading=scene.update(presentationTimeUs/1000,visible,bitmap.width,bitmap.height,cue.countingLine)
            // Put the factual scene log in the encoded frames, separate from screen-only controls.
            val w=canvas.width.toFloat();val h=canvas.height.toFloat()
            val size=(minOf(w,h)/42f).coerceIn(13f,43f)
            val pad=size*.55f
            sceneInk.textSize=size
            fun clock(ms:Long)=String.format(Locale.US,"%02d:%02d",ms/60000,(ms/1000)%60)
            val lines=listOf("TOOL 06  •  ${clock(presentationTimeUs/1000)}",reading.counts,
                "${clock(reading.eventAtMs)}  ${reading.event}  •  Appearances ~${reading.unique}",reading.crossings)
            val lineHeight=size*1.35f
            val panelHeight=lineHeight*lines.size+pad*2
            canvas.drawRoundRect(pad,h-panelHeight-pad,w-pad,h-pad,pad,pad,scenePlate)
            lines.forEachIndexed { index,line ->
                val display=android.text.TextUtils.ellipsize(line,android.text.TextPaint(sceneInk),
                    (w-pad*4).coerceAtLeast(1f),android.text.TextUtils.TruncateAt.END).toString()
                canvas.drawText(display,pad*2,h-panelHeight+pad+size+index*lineHeight,sceneInk)
            }
        } finally { bitmap.recycle() }
    }

    override fun release() {
        try { detector?.close() } finally {
            detector = null
            try { reader?.release() } finally { reader = null; super.release() }
        }
    }
}

internal fun MediaMetadataRetriever.readRecognitionFrame(timeUs: Long, edge: Int): Bitmap? =
    if (Build.VERSION.SDK_INT >= 27) {
        getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST, edge, edge)
    } else {
        getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)?.let { full ->
            val ratio = minOf(1f, edge.toFloat() / maxOf(full.width, full.height))
            Bitmap.createScaledBitmap(full, maxOf(1, (full.width * ratio).roundToInt()),
                maxOf(1, (full.height * ratio).roundToInt()), true).also { if (it !== full) full.recycle() }
        }
    }
