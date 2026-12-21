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
                                       val countingLine:String="VERTICAL", val session:String="GENERAL",val lineFraction:Float=.5f) {
    val enabled get() = DevelopUgandaTypedDetector.isTypedMode(mode) && mode != "ACTION" && (mode != ParticipantRoster.MODE || people.isNotEmpty())
}

data class RecognitionCue(val startUs: Long, val mode: String, val minimumScore: Float, val people: List<String> = emptyList(),
                          val countingLine:String="VERTICAL",val session:String="GENERAL",val lineFraction:Float=.5f)

internal class RecognitionTimeline {
    private val cues = mutableListOf<RecognitionCue>()
    fun start(setting: RecognitionSetting) { cues.clear(); update(0, setting) }
    fun update(timeUs: Long, setting: RecognitionSetting) {
        val last = cues.lastOrNull()
        val mode = if (setting.enabled) setting.mode else "OFF"
        if (last?.mode == mode && (mode == "OFF" || last.minimumScore == setting.minimumScore &&
            last.people == setting.people && last.countingLine == setting.countingLine && last.session==setting.session &&
            last.lineFraction==setting.lineFraction)) return
        val at = maxOf(0, timeUs, last?.startUs ?: 0)
        if (last?.startUs == at) cues.removeAt(cues.lastIndex)
        cues.add(RecognitionCue(at, mode, setting.minimumScore, setting.people.toList(),setting.countingLine,setting.session,setting.lineFraction))
    }
    fun finish() = cues.toList().takeIf { copy -> copy.any { it.mode != "OFF" } }.orEmpty()
}

internal class RecognitionFrames {
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.rgb(72, 255, 193) }
    private val ink = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 50, 43) }
    private fun categoryColour(category:String):Int=when(category.uppercase(Locale.US)){
        "PERSON"->0xff64d9ff.toInt();"VEHICLE","CAR","TRUCK","BUS"->0xffffbc68.toInt()
        "ANIMAL","BIRD"->0xffb9ed86.toInt();"CONSTRUCTION"->0xffc7a6ff.toInt()
        else->0xff69f0c1.toInt()
    }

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
        boxes.forEachIndexed { index, box ->
            val item=objects[index]
            val uncertain=item.score<.55f || item.label==item.category
            outline.color=if(uncertain)0xffb6a5a5.toInt() else categoryColour(item.category)
            outline.pathEffect=if(uncertain)DashPathEffect(floatArrayOf(9f,6f),0f) else null
            canvas.drawRect(box,outline)
        }
        outline.pathEffect=null
        val occupied = mutableListOf<RectF>()
        for ((index, item) in objects.withIndex()) {
            val box = boxes[index]
            val uncertain=item.score<.55f || item.label==item.category
            val caption="${item.label}${item.trackId?.let { " #$it" } ?: ""}  ${(item.score*100).roundToInt()}%"+
                if(uncertain)"  ?" else ""
            val labelText = android.text.TextUtils.ellipsize(caption, ink, (w - 2 * pad).coerceAtLeast(1f),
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
            fun clear(r:RectF)=occupied.none{RectF.intersects(it,r)} &&
                boxes.none{RectF.intersects(it,r)}
            var label = ys.asSequence().flatMap { y -> xs.asSequence().map { x -> position(x, y) } }
                .firstOrNull(::clear)
            if (label == null) {
                label = (occupied+boxes).asSequence().flatMap { used -> sequenceOf(
                    position(box.left, used.bottom + pad), position(box.left, used.top - th - pad),
                    position(used.right + pad, box.top), position(used.left - tw - pad, box.top)) }
                    .filter(::clear)
                    .minByOrNull { r -> kotlin.math.abs(r.left - box.left) + kotlin.math.abs(r.bottom - box.top) }
            }
            val place = label ?: continue
            occupied.add(place)
            tag.color=if(uncertain)0xd339343a.toInt() else 0xd30b2430.toInt()
            canvas.drawRoundRect(place, 5f * pad, 5f * pad, tag)
            canvas.drawText(labelText, place.left + pad, place.top + pad - ink.ascent(), ink)
        }
    }
}

/** Shared export/review renderer so the pre-export layout uses the same geometry. */
internal object RecognitionPanel65 {
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE;typeface=Typeface.create("sans-serif",Typeface.NORMAL)}
    private val plate=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xd7091720.toInt()}
    fun draw(canvas:Canvas,reading:RecognitionSceneLog.Reading,session:String,timeMs:Long,
             subjects:List<DevelopUgandaTypedDetector.Subject>,sourceWidth:Int,sourceHeight:Int,
             w:Float=canvas.width.toFloat(),h:Float=canvas.height.toFloat()){
        val size=(minOf(w,h)/45f).coerceIn(13f,43f)
        val pad=size*.55f;val lineHeight=size*1.35f
        val width=(w*.58f).coerceAtMost(w-pad*2)
        val height=lineHeight*4+pad*2
        if(h<height+pad*2 || width<=0f)return
        val candidates=listOf(RectF(pad,pad,pad+width,pad+height),
            RectF(w-pad-width,pad,w-pad,pad+height),
            RectF(pad,h-pad-height,pad+width,h-pad),
            RectF(w-pad-width,h-pad-height,w-pad,h-pad))
        val mainIndex=subjects.indices.maxByOrNull{subjects[it].bounds.width()*subjects[it].bounds.height()}
        fun overlap(panel:RectF):Float{
            val boxes=subjects.map{RectF(it.bounds.left*w/sourceWidth,it.bounds.top*h/sourceHeight,
                it.bounds.right*w/sourceWidth,it.bounds.bottom*h/sourceHeight)}
            return boxes.withIndex().sumOf{(index,box)->
                val left=maxOf(panel.left,box.left);val right=minOf(panel.right,box.right)
                val top=maxOf(panel.top,box.top);val bottom=minOf(panel.bottom,box.bottom)
                ((right-left).coerceAtLeast(0f)*(bottom-top).coerceAtLeast(0f)*
                    if(index==mainIndex)3f else 1f).toDouble()
            }.toFloat()
        }
        val area=candidates.minByOrNull(::overlap) ?: return
        ink.textSize=size
        fun clock(ms:Long)=String.format(Locale.US,"%02d:%02d",ms/60000,(ms/1000)%60)
        val lines=listOf("TOOL 06  •  ${clock(timeMs)}  •  $session",reading.counts,
            "${clock(reading.eventAtMs)}  ${reading.event}  •  Seen ~${reading.unique}",reading.crossings)
        canvas.drawRoundRect(area,pad,pad,plate)
        lines.forEachIndexed{index,line->
            val shown=android.text.TextUtils.ellipsize(line,android.text.TextPaint(ink),
                (area.width()-pad*2).coerceAtLeast(1f),android.text.TextUtils.TruncateAt.END).toString()
            canvas.drawText(shown,area.left+pad,area.top+pad+size+index*lineHeight,ink)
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
    private val reliability=RecognitionReliability65()
    private var pose:Tool06Pose64?=null
    private var poseUnavailable=false
    private val countingRule=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        color=0x9586caff.toInt();style=Paint.Style.STROKE;strokeWidth=2f
        pathEffect=DashPathEffect(floatArrayOf(12f,9f),0f)
    }
    private var lastUs = Long.MIN_VALUE
    fun eventsSnapshot():List<RecognitionSceneLog.Event> = scene.events()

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
            // MediaPipe may close its input. Inspect pixels before handing it to the detector.
            val frameQuality=reliability.assess(bitmap,presentationTimeUs/1000,emptyList())
            val model = detector ?: DevelopUgandaTypedDetector(context).also { detector = it }
            val matches = DevelopUgandaTypedDetector.subjectsFor(cue.mode, model.detect(bitmap, cue.mode, cue.people), cue.minimumScore)
            val visible=matches.withReplayEdits(edits, presentationTimeUs, bitmap.width, bitmap.height)
            val quality=frameQuality.copy(
                blurred=frameQuality.blurred && visible.isNotEmpty(),
                small=visible.any{it.bounds.width()<bitmap.width*.07f || it.bounds.height()<bitmap.height*.07f})
            var reading=scene.update(presentationTimeUs/1000,visible,bitmap.width,bitmap.height,
                cue.countingLine,quality.majorChange,cue.lineFraction)
            if(cue.countingLine=="ZONE" && reading.event.contains("entry in selected area") &&
                cue.session in setOf("STOCK RECEIVING","STOCK DISPATCH")){
                val suggestion=if(cue.session=="STOCK RECEIVING")"possible unloading" else "possible loading"
                reading=reading.copy(event="$suggestion · ${reading.event}")
            }
            val tracked=visible.mapIndexed{index,item->item.copy(trackId=scene.ids().getOrNull(index))}
            val maxLabels=WorkflowSetup.prefs(context).getInt("tool06.maxLabels",20).coerceIn(1,20)
            val shown=when(WorkflowSetup.prefs(context).getString("tool06.density","FULL")){
                "MINIMAL"->tracked.take(3);"BALANCED"->tracked.take(8);else->tracked
            }.take(maxLabels)
            frames.draw(canvas, shown, bitmap.width, bitmap.height)
            if(quality.blurred || quality.small){
                val issue=if(quality.small)"Subject small · label uncertain" else "Low detail / possible motion blur"
                reading=reading.copy(event=issue,eventAtMs=presentationTimeUs/1000)
            }
            if(!poseUnavailable && WorkflowSetup.prefs(context).getBoolean("tool06.pose",true) &&
                visible.any{it.category=="PERSON"}){
                val observations=runCatching{
                    val analyzer=pose ?: Tool06Pose64(context).also{pose=it}
                    analyzer.read(bitmap,presentationTimeUs/1000,visible)
                }.getOrElse{poseUnavailable=true;pose?.close();pose=null;emptyList()}
                observations.forEach{event->
                    val update=scene.observe(presentationTimeUs/1000,event)
                    reading=reading.copy(event=update.event,eventAtMs=update.eventAtMs)
                }
            }
            // Put the factual scene log in the encoded frames, separate from screen-only controls.
            val w=canvas.width.toFloat();val h=canvas.height.toFloat()
            when(cue.countingLine){
                "VERTICAL"->canvas.drawLine(w*cue.lineFraction,0f,w*cue.lineFraction,h,countingRule)
                "HORIZONTAL"->canvas.drawLine(0f,h*cue.lineFraction,w,h*cue.lineFraction,countingRule)
                "ZONE"->canvas.drawRect(w*.25f,h*.25f,w*.75f,h*.75f,countingRule)
            }
            RecognitionPanel65.draw(canvas,reading,cue.session,presentationTimeUs/1000,
                shown,bitmap.width,bitmap.height)
        } finally { bitmap.recycle() }
    }

    override fun release() {
        try { detector?.close() } finally {
            detector = null
            try { pose?.close();pose=null;reader?.release() } finally { reader = null; super.release() }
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
