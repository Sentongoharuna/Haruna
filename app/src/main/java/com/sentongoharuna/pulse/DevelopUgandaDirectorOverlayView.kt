package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.objects.DetectedObject
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.roundToInt

internal object TrackerControls {
    enum class Setting(val default: String, val choices: List<String>) {
        PRIORITY("CENTER", listOf("CENTER", "LARGEST")),
        HOLD("NORMAL", listOf("QUICK", "NORMAL", "LONG")),
        EFFECT("CORNERS", listOf("CORNERS", "BOX", "DOT", "OFF")),
        READOUT("FULL", listOf("FULL", "TARGET ONLY", "OFF")),
        METERING("AF + AE + WB", listOf("AF", "AF + AE", "AF + AE + WB")),
        ZOOM_PACE("NORMAL", listOf("SMOOTH", "NORMAL", "FAST")),
        RECOGNITION_SCORE("STANDARD", listOf("STANDARD", "STRICT")),
        LOST_ZOOM("RETURN", listOf("RETURN", "HOLD ZOOM"))
    }

    private fun preferences(context: Context) =
        context.duSharedPreferences("develop_uganda_tracker_controls", Context.MODE_PRIVATE)

    fun get(context: Context, setting: Setting): String =
        preferences(context).getString(setting.name, setting.default)
            ?.takeIf { it in setting.choices } ?: setting.default

    fun set(context: Context, setting: Setting, value: String) {
        if (value in setting.choices) preferences(context).edit().putString(setting.name, value).apply()
    }

    fun holdMs(context: Context): Long = when (get(context, Setting.HOLD)) {
        "QUICK" -> 450L
        "LONG" -> 2200L
        else -> 900L
    }
}

/** A strictly physical, on-device face observation for Interview Cam. */
data class DevelopUgandaFaceObservation(
    val observedAtMs: Long,
    val subjectId: String,
    val centerX: Float,
    val centerY: Float,
    val areaRatio: Float,
    val yawDegrees: Float,
    val rollDegrees: Float,
    val leftEyeOpen: Float?,
    val rightEyeOpen: Float?,
    val smileProbability: Float?,
    val faceCount: Int
)

/**
 * V227 screen-only Director + Preview Histogram.
 *
 * This view never participates in CameraX OverlayEffect, so its face guides
 * and histogram are operator aids only and are never burned into saved media.
 */
class DevelopUgandaDirectorOverlayView(
    context: Context,
    private val interviewObservationsEnabled: Boolean = false,
    private val compactSubjectGuide: Boolean = false,
) : View(context) {

    private val worker =
        Executors.newSingleThreadExecutor()

    private val busy =
        AtomicBoolean(false)

    private val disposed = AtomicBoolean(false)

    @Volatile
    private var frameGeneration = 0

    fun invalidatePendingFrames() {
        frameGeneration += 1
        visibleItems = emptyList()
        actionPrevious = emptyList()
        actionChallenger = null
        clearDetectionBoxes()
        compactFrameAt = 0L
    }

    private fun frameIsCurrent(generation: Int): Boolean =
        !disposed.get() && enabled && generation == frameGeneration

    private val faceDetector = lazy<FaceDetector> {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(
                    FaceDetectorOptions.PERFORMANCE_MODE_FAST
                )
                .setMinFaceSize(
                    0.12f
                )
                .apply {
                    // Main and Live retain their original FAST detector.
                    // Interview Cam asks this same overlay layer for the
                    // additional classifier/tracking values it can observe.
                    if (interviewObservationsEnabled) {
                        setClassificationMode(
                            FaceDetectorOptions.CLASSIFICATION_MODE_ALL
                        )
                    }
                    if (interviewObservationsEnabled || compactSubjectGuide) enableTracking()
                }
                .build()
        )
    }

    @Volatile
    private var enabled =
        true

    @Volatile
    private var peopleMode =
        false

    @Volatile
    private var inputWidth =
        1

    @Volatile
    private var inputHeight =
        1

    @Volatile
    private var faces =
        emptyList<Face>()

    private data class DetectionBoxMotion(
        val id: String,
        val from: RectF,
        val to: RectF,
        val startedAtMs: Long,
        val primary: Boolean,
        val measuredAreaRatio: Float,
        val lockState: String,
    )

    private val detectionLock = Any()

    @Volatile
    private var detectionBoxes = emptyList<DetectionBoxMotion>()

    @Volatile
    private var lastDetectionAtMs = 0L

    @Volatile
    private var detectionBoxesEnabled = interviewObservationsEnabled

    @Volatile
    private var detectionLegendEnabled = false

    private val detectionLegendBounds = RectF()

    private val detectionInterpolator =
        DevelopUgandaFivemods8Theme.motionInterpolator(context)

    @Volatile
    internal var headTop951:Pair<Long,Float>?=null
    internal val detail952=Detail952()
    @Volatile private var focusPoint952=.5f to .5f
    @Volatile internal var faces952=0
    private var primaryFaceListener: ((Float, Float, Float) -> Unit)? =
        null

    @Volatile
    private var interviewObservationListener:
        ((DevelopUgandaFaceObservation) -> Unit)? = null


    private val interviewSlots = arrayOfNulls<Int>(2)
    private var interviewSlot = 0
    private var interviewPinned = false
    private var interviewVisibleSince = 0L
    private var interviewWasVisible = false
    private var interviewCandidates = emptyList<Face>()
    private var interviewFrameAt = 0L
    var interviewGuide = 0
    val interviewTargetId: Int? get() = if (interviewPinned) interviewSlots[interviewSlot] else null
    var interviewFocus = ""
    var interviewSwitchListener: (() -> Unit)? = null
    private val interviewPen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.CYAN; strokeWidth = 2f }

    fun resetInterviewGuests() {
        interviewSlots.fill(null)
        interviewCandidates = emptyList()
        interviewPinned = false
        interviewFocus = ""
    }

    fun chooseInterviewSlot(slot: Int) {
        interviewWasVisible = false
        interviewSlot = slot
        interviewPinned = true
        interviewFocus = ""
        interviewSwitchListener?.invoke()
        invalidate()
    }

    fun tapInterviewFace(x: Float, y: Float): Boolean {
        if (SystemClock.uptimeMillis() - interviewFrameAt > 1500L) return false
        val face = interviewCandidates.filter { it.trackingId != null &&
            it.boundingBox.contains((x * inputWidth).toInt(), (y * inputHeight).toInt()) }
            .minByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return false
        val existing = interviewSlots.indexOf(face.trackingId)
        if (existing >= 0) interviewSlot = existing else interviewSlots[interviewSlot] = face.trackingId
        chooseInterviewSlot(interviewSlot)
        return true
    }

    private fun drawInterviewGuide(canvas: Canvas, w: Float, h: Float) {
        val pen = interviewPen
        pen.alpha = 255
        pen.style = Paint.Style.STROKE
        if (interviewGuide != 0) {
            val centers = when (interviewGuide) { 1 -> listOf(0.33f); 2 -> listOf(0.67f); else -> listOf(0.3f,0.7f) }
            canvas.drawLine(w*0.08f,h*0.31f,w*0.92f,h*0.31f,pen)
            for (x in centers) canvas.drawOval(w*(x-0.11f),h*0.15f,w*(x+0.11f),h*0.48f,pen)
        }
        if (!interviewPinned) return
        val face = interviewCandidates.firstOrNull { it.trackingId != null && it.trackingId == interviewSlots[interviewSlot] }
        val fresh = SystemClock.uptimeMillis() - interviewFrameAt <= 1500L
        val name = if (interviewSlot == 0) "A" else "B"
        val status = when {
            interviewSlots[interviewSlot] == null -> "Tap a face for $name"
            !fresh || face == null -> "Searching for $name"
            else -> "$name  $interviewFocus"
        }
        val visible = fresh && face != null
        val now = SystemClock.uptimeMillis()
        if (visible && !interviewWasVisible) interviewVisibleSince = now
        interviewWasVisible = visible
        if (visible && interviewFocus != "Focus unconfirmed") {
            val age = now - interviewVisibleSince
            pen.alpha = ((2200L - age) * 255 / 600L).coerceIn(0, 255).toInt()
            if (age < 2200L) postInvalidateDelayed(80L)
        }
        if (fresh && face != null) {
            val r = face.boundingBox
            canvas.drawRect(r.left*w/inputWidth,r.top*h/inputHeight,r.right*w/inputWidth,r.bottom*h/inputHeight,pen)
        }
        pen.style = Paint.Style.FILL
        pen.textSize = 16f * resources.displayMetrics.scaledDensity
        canvas.drawText(status, w*0.06f, h*0.64f, pen)
    }

    @Volatile
    private var trackingMode = "OFF"

    private fun isTypedTracking() = DevelopUgandaTypedDetector.isTypedMode(trackingMode)

    private fun isObjectTracking() =
        trackingMode == "TAP OBJECT" || trackingMode == "AUTO OBJECT" || isTypedTracking()

    @Volatile
    private var typedAnalysisUnavailable = false
    private val detailTracker = PreviewDetailTracker()
    private val typedDetector = lazy { DevelopUgandaTypedDetector(context.applicationContext) }
    private var actionPrevious = emptyList<DevelopUgandaTypedDetector.Subject>()
    private var actionChallenger: DevelopUgandaTypedDetector.Subject? = null
    private var actionTapLock = false

    private var typedTarget: DevelopUgandaTypedDetector.Subject? = null
    @Volatile private var nextRecognitionFrameAt = 0L
    private var lastRecognitionAt=0L
    private var recognitionFps=0f
    private val recognitionReliability=RecognitionReliability65()
    private var recognitionQuality=""
    private var pauseRecognitionCount=false
    private var pinnedMissing = false
    private var pinAfterTap = false
    internal var recognitionFocus = "AF pending"
    internal fun recognitionTargetKey(): Int? = compactTrackId?.takeIf { detectionBoxes.isNotEmpty() }
    private val recognitionWidth by lazy {
        val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        if (manager.isLowRamDevice) 288 else 420
    }
    internal fun setRecognitionHold(enabled: Boolean) {
        pinAfterTap = enabled
        pinnedMissing = false
        postInvalidateOnAnimation()
    }
    internal fun recognitionHold() = pinAfterTap
    private var typedTrackSerial = 0
    private var typedTrackModeGeneration = 0
    private var trackedTypeLabel: String? = null
    private var typedCounts = emptyMap<String, Int>()
    private val sceneLog06 = RecognitionSceneLog()
    private var sceneReading06: RecognitionSceneLog.Reading? = null
    private val itemFrames = RecognitionFrames()
    private var visibleItems = emptyList<DevelopUgandaTypedDetector.Subject>()
    internal fun subjectRectsIn(host:android.view.View):List<android.graphics.Rect>{
        if(!isShown || SystemClock.uptimeMillis()-visibleItemsAt>1200L || itemsWidth<=0 || itemsHeight<=0)return emptyList()
        val here=IntArray(2).also{getLocationInWindow(it)}
        val there=IntArray(2).also{host.getLocationInWindow(it)}
        return visibleItems.filter{it.score>=.55f}.take(8).map{item->
            android.graphics.Rect(
                here[0]-there[0]+item.bounds.left*width/itemsWidth,
                here[1]-there[1]+item.bounds.top*height/itemsHeight,
                here[0]-there[0]+item.bounds.right*width/itemsWidth,
                here[1]-there[1]+item.bounds.bottom*height/itemsHeight)
        }
    }
    private var visibleItemsAt = 0L
    private var itemsWidth = 1
    private var itemsHeight = 1

    internal fun subjectAt(x: Float, y: Float): LiveRecognitionTarget? {
        if (!enabled || visibility != VISIBLE || !compactSubjectGuide || !isTypedTracking() ||
            trackingMode == "ACTION" || width <= 0 || height <= 0 ||
            SystemClock.uptimeMillis() - visibleItemsAt >= 1200L) return null
        val item = visibleItems.filter {
            it.bounds.contains((x * itemsWidth).toInt(), (y * itemsHeight).toInt())
        }.minByOrNull { it.bounds.width() * it.bounds.height() } ?: return null
        return LiveRecognitionTarget(item.label, item.category, item.score, RectF(
            item.bounds.left.toFloat() / itemsWidth, item.bounds.top.toFloat() / itemsHeight,
            item.bounds.right.toFloat() / itemsWidth, item.bounds.bottom.toFloat() / itemsHeight
        ))
    }

    private fun previouslySeenWithoutBox() = typedTarget != null && detectionBoxes.isEmpty()

    internal fun recordedActionPriority(): String {
        if (trackingMode != "ACTION") return "Action priority · Off"
        if (typedAnalysisUnavailable || objectAnalysisFailed) return "Action priority · Detector unavailable"
        if (!enabled || visibleItemsAt == 0L || SystemClock.uptimeMillis() - visibleItemsAt >= 1200L)
            return "Action priority · Waiting for analysis"
        val target = typedTarget?.takeIf { detectionBoxes.isNotEmpty() }
            ?: return "Action priority · Searching"
        val method = if (actionTapLock) "Tap lock" else "Motion selection"
        return "Action priority · $method · ${target.label} · ${(target.score * 100).roundToInt()}%"
    }

    internal fun islandSubject():String? {
        if (!isTypedTracking() || typedAnalysisUnavailable || objectAnalysisFailed || pinnedMissing ||
            detectionBoxes.isEmpty() || compactFrameAt==0L || SystemClock.uptimeMillis()-compactFrameAt !in 0L..1500L) return null
        val target=typedTarget ?: return null
        return target.score.takeIf {it.isFinite() && it in 0f..1f}?.let {target.label+"  "+(it*100).roundToInt()+"%"}
    }

    fun subjectRecognitionReading(): String {
        if (!isTypedTracking() || trackingMode == "ACTION") return "SELECT A RECOGNITION MODE"
        if (typedAnalysisUnavailable || objectAnalysisFailed) return "DETECTOR UNAVAILABLE"
        if (compactFrameAt == 0L || SystemClock.uptimeMillis() - compactFrameAt >= 1550L) {
            return "WAITING FOR A FRESH PREVIEW SAMPLE"
        }
        val counts = typedCounts.entries.joinToString("  •  ") { "${it.key} ${it.value}" }
        val target = typedTarget?.takeIf { detectionBoxes.isNotEmpty() }
        return buildString {
            if (pinnedMissing) append("HELD SUBJECT LOST • TAP TO SELECT AGAIN\n")
            else if (previouslySeenWithoutBox()) append("SEARCHING FOR SUBJECT\n")
            append(counts.ifEmpty { "NO MATCHING SUBJECTS IN FRAME" })
            sceneReading06?.let { append("\nOBSERVED  •  ${it.event}  •  Appearances ~${it.unique}\nCROSSINGS  •  ${it.crossings}") }
            append("\nANALYSIS  •  ").append(String.format(java.util.Locale.US,"%.1f fps",recognitionFps))
            if(recognitionQuality.isNotBlank())append("\n").append(recognitionQuality)
            if (target != null) {
                append("\n$recognitionFocus")
                append("\nTRACKED  ${target.label}  •  SCORE ${(target.score * 100f).roundToInt()}%")
            }
        }
    }

    private var compactTrackId: Int? = null
    private var compactTrackSeenAt = 0L
    private var compactFaceCount = 0
    private var compactPoiNumber = 0
    private val compactPoiLabels = linkedMapOf<Int, Int>()
    private var compactFrameAt = 0L
    private var objectAnalysisFailed = false
    private val objectDetector = lazy {
        ObjectDetection.getClient(
            ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                .enableMultipleObjects()
                .build(),
        )
    }
    private var onCompactSubjectLost: (() -> Unit)? = null

    fun setCompactSubjectLostListener(listener: () -> Unit) {
        onCompactSubjectLost = listener
    }

    @Volatile
    private var trackingAnchorX: Float? = null

    @Volatile
    private var trackingAnchorY: Float? = null

    @Volatile
    private var histogram =
        IntArray(
            32
        )

    @Volatile
    private var histogramMax =
        1

    @Volatile
    private var histogramMessage =
        "PREVIEW HISTOGRAM • ANALYSING"

    @Volatile
    private var compositionMessage =
        "DIRECTOR • COMPOSITION READY"

    private val guidePaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.contentDim

            style =
                Paint.Style.STROKE

            strokeWidth =
                3f
        }

    private val warningPaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.accent

            style =
                Paint.Style.STROKE

            strokeWidth =
                3f
        }

    private val gridPaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.contentScrim(40)

            strokeWidth =
                1f
        }

    private val panelPaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.surfaceScrim(204)

            style =
                Paint.Style.FILL
        }

    private val histogramPaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.accent

            style =
                Paint.Style.FILL
        }

    private val labelPaint =
        Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color =
                DevelopUgandaFivemods8Theme.content

            textSize =
                22f

        }

    private val detectionPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = resources.displayMetrics.density
        }

    private val detectionTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            textSize = resources.displayMetrics.scaledDensity * 11f
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.MONOSPACE,
                android.graphics.Typeface.BOLD,
            )
        }

    var onFrontFacePose: ((Int?, Float, Float, Float, Float, Float) -> Unit)? = null

    fun setPrimaryFaceListener(
        listener: ((Float, Float, Float) -> Unit)?
    ) {
        primaryFaceListener =
            listener
    }

    fun setInterviewObservationListener(
        listener: ((DevelopUgandaFaceObservation) -> Unit)?
    ) {
        interviewObservationListener = listener
    }


    fun setTrackingMode(value: String) {
        val next = value.trim().uppercase()
        if (compactSubjectGuide && trackingMode != next) {
            visibleItems = emptyList()
            setRecognitionHold(false)
            recognitionFocus = "AF pending"
            compactTrackId = null
            typedTarget = null
            actionPrevious = emptyList()
            actionChallenger = null
            actionTapLock = false
            trackedTypeLabel = null
            typedTrackModeGeneration += 1
            typedAnalysisUnavailable = false
            objectAnalysisFailed = false
            compactTrackSeenAt = 0L
            compactFaceCount = 0
            compactPoiNumber = 0
            compactPoiLabels.clear()
            compactFrameAt = 0L
            trackingAnchorX = null
            trackingAnchorY = null
            clearDetectionBoxes()
        }
        trackingMode = next
        if (trackingMode == "OFF") {
            trackingAnchorX = null
            trackingAnchorY = null
        }
        postInvalidateOnAnimation()
    }

    fun setTrackingAnchor(normalizedX: Float, normalizedY: Float) {
        pinnedMissing = false
        recognitionFocus = "AF pending"
        if (compactSubjectGuide) {
            compactTrackId = null
            typedTarget = null
            actionPrevious = emptyList()
            actionChallenger = null
            actionTapLock = false
            trackedTypeLabel = null
            typedTrackModeGeneration += 1
            typedAnalysisUnavailable = false
            objectAnalysisFailed = false
            compactTrackSeenAt = 0L
            clearDetectionBoxes()
        }
        trackingAnchorX = normalizedX.coerceIn(0f, 1f)
        trackingAnchorY = normalizedY.coerceIn(0f, 1f)
        postInvalidateOnAnimation()
    }

    fun setDetectionBoxesEnabled(value: Boolean) {
        detectionBoxesEnabled = value
        if (!value) clearDetectionBoxes()
        postInvalidateOnAnimation()
    }

    fun setDetectionLegendEnabled(value: Boolean) {
        detectionLegendEnabled = value
        postInvalidateOnAnimation()
    }

    /** Called before subject selection so the dismiss target never selects a face. */
    fun dismissDetectionLegendIfHit(x: Float, y: Float): Boolean {
        if (!detectionLegendEnabled || !detectionLegendBounds.contains(x, y)) return false
        detectionLegendEnabled = false
        postInvalidateOnAnimation()
        return true
    }

    fun setDirectorEnabled(
        value: Boolean
    ) {
        enabled =
            value

        if (
            !value
        ) {
            faces =
                emptyList()

            clearDetectionBoxes()

            histogram =
                IntArray(
                    32
                )

            compositionMessage =
                "DIRECTOR • OFF"
        }

        postInvalidateOnAnimation()
    }

    fun submitFrame(
        source: Bitmap,
        enablePeopleGuidance: Boolean
    ) {
        if (
            disposed.get() || !isAttachedToWindow || !enabled || source.isRecycled ||
            (isTypedTracking() && (typedAnalysisUnavailable || SystemClock.uptimeMillis() < nextRecognitionFrameAt)) ||
            source.width <=
                0 ||
            source.height <=
                0 ||
            !busy.compareAndSet(
                false,
                true
            )
        ) {
            return
        }

        peopleMode =
            enablePeopleGuidance

        val frame = frameGeneration
        try {
            worker.execute { analyseFrame(source, enablePeopleGuidance, frame) }
        } catch (_: RejectedExecutionException) {
            busy.set(false)
        }
    }

    private fun analyseFrame(source: Bitmap, enablePeopleGuidance: Boolean, frame: Int) {
        if (!frameIsCurrent(frame)) {
            busy.set(false)
            return
        }
        var scaled: Bitmap? = null
        try {
            val targetWidth =
                minOf(
                    if (isTypedTracking()) recognitionWidth else 420,
                    source.width
                )
                    .coerceAtLeast(
                        96
                    )

            val targetHeight =
                max(
                    96,
                    (
                        source.height.toFloat() *
                            targetWidth.toFloat() /
                            source.width.toFloat()
                        ).roundToInt()
                )

            scaled =
                Bitmap.createScaledBitmap(
                    source,
                    targetWidth,
                    targetHeight,
                    false
                )

            inputWidth =
                scaled.width

            inputHeight =
                scaled.height
            val focus=focusPoint952
            detail952.frame(scaled,focus.first,focus.second,android.os.SystemClock.elapsedRealtime())

            calculateHistogram(
                scaled
            )

            if (
                !enablePeopleGuidance
            ) {
                faces =
                    emptyList()

                clearDetectionBoxes()

                compositionMessage =
                    "DIRECTOR • GRID / HISTOGRAM"

                val finished =
                    scaled

                post {
                    postInvalidateOnAnimation()
                }

                try {
                    if (finished !== source) finished.recycle()
                } catch (_: Exception) {
                }

                busy.set(
                    false
                )

                return
            }

            val image =
                InputImage.fromBitmap(
                    scaled,
                    0
                )

            val imageForClose =
                scaled

            if (compactSubjectGuide && isTypedTracking()) {
                val generation = typedTrackModeGeneration
                val mode = trackingMode
                try {
                    val started = SystemClock.uptimeMillis()
                    val frameQuality=recognitionReliability.assess(imageForClose,started,emptyList())
                    // Auto Type also needs the original pixels for detail tracking after MediaPipe closes its image.
                    val detectorInput = if (mode == "AUTO TYPE") imageForClose.copy(Bitmap.Config.ARGB_8888, false) else imageForClose
                    val named = try { typedDetector.value.detect(detectorInput, mode) }
                        finally { if (detectorInput !== imageForClose) detectorInput.recycle() }
                    val detail = if (mode == "AUTO TYPE") {
                        detailTracker.update(imageForClose, generation, trackingAnchorX, trackingAnchorY, named)
                    } else null
                    val subjects = when {
                        detail != null -> named + detail
                        mode == "AUTO TYPE" && named.isEmpty() -> {
                            try {
                                com.google.android.gms.tasks.Tasks.await(objectDetector.value.process(image))
                                    .map { DevelopUgandaTypedDetector.Subject("OBJECT", android.graphics.Rect(it.boundingBox)) }
                            } catch (failure: java.util.concurrent.ExecutionException) {
                                android.util.Log.d("DU_TYPED_TRACKER", "Generic detection unavailable", failure)
                                emptyList()
                            }
                        }
                        else -> named
                    }
                    val elapsed = SystemClock.uptimeMillis() - started
                    val quality=frameQuality.copy(
                        blurred=frameQuality.blurred && subjects.isNotEmpty(),
                        small=subjects.any{it.bounds.width()<imageForClose.width*.07f || it.bounds.height()<imageForClose.height*.07f})
                    val rate=WorkflowSetup.prefs(context).getString("tool06.rate","BALANCED")
                    val interval=when(rate){"SAVER"->900L;"FULL"->0L;else->300L}
                    nextRecognitionFrameAt = SystemClock.uptimeMillis() + maxOf(interval,if(elapsed>180L)elapsed.coerceAtMost(350L) else 0L)
                    post {
                        if (frameIsCurrent(frame) && isTypedTracking() && generation == typedTrackModeGeneration) {
                            pauseRecognitionCount=quality.majorChange
                            recognitionQuality=listOfNotNull(
                                "COUNT PAUSED · major frame change".takeIf{quality.majorChange},
                                "Small subject · move closer".takeIf{quality.small},
                                "Low detail / possible blur".takeIf{quality.blurred}).joinToString("  ·  ")
                            updateTypedSubjects(subjects)
                        }
                    }
                } catch (error: Throwable) {
                    if (error !is Exception && error !is LinkageError) throw error
                    android.util.Log.w("DU_TYPED_TRACKER", "Typed detection unavailable", error)
                    post {
                        runCatching {
                            DevelopUgandaV28012RuntimeGuard.recordUiFault(context, "SUBJECT RECOGNITION", error)
                        }
                        if (frameIsCurrent(frame) && isTypedTracking() && generation == typedTrackModeGeneration) {
                            typedAnalysisUnavailable = true
                            objectAnalysisFailed = true
                            compactFrameAt = 0L
                            clearDetectionBoxes()
                            onCompactSubjectLost?.invoke()
                            postInvalidateOnAnimation()
                        }
                    }
                } finally {
                    if (imageForClose !== source) imageForClose.recycle()
                    busy.set(false)
                }
                return
            }

            if (compactSubjectGuide && isObjectTracking()) {
                objectDetector.value.process(image)
                    .addOnSuccessListener { objects ->
                        if (frameIsCurrent(frame) && isObjectTracking() && !isTypedTracking()) updateCompactObjects(objects)
                    }
                    .addOnFailureListener {
                        if (frameIsCurrent(frame) && isObjectTracking() && !isTypedTracking()) {
                            objectAnalysisFailed = true
                            compactFrameAt = 0L
                            clearDetectionBoxes()
                            onCompactSubjectLost?.invoke()
                            postInvalidateOnAnimation()
                        }
                    }
                    .addOnCompleteListener {
                        if (imageForClose !== source) imageForClose.recycle()
                        busy.set(false)
                    }
                return
            }

            faceDetector.value
                .process(
                    image
                )
                .addOnSuccessListener {
                        detected ->
                    if (!frameIsCurrent(frame)) return@addOnSuccessListener
                    val sorted =
                        detected
                            .sortedByDescending {
                                it.boundingBox.width() *
                                    it.boundingBox.height()
                            }

                    if (compactSubjectGuide && isObjectTracking()) return@addOnSuccessListener
                    val compactTracking = compactSubjectGuide && trackingMode != "OFF"
                    if (interviewObservationsEnabled) {
                        interviewCandidates = sorted
                        interviewFrameAt = SystemClock.uptimeMillis()
                    }
                    val selected =
                        if (interviewObservationsEnabled && interviewPinned)
                            sorted.firstOrNull { it.trackingId != null && it.trackingId == interviewSlots[interviewSlot] }
                        else if (compactTracking) selectCompactSubject(sorted)
                        else when (trackingMode) {
                            "TAP FACE" -> {
                                val ax = trackingAnchorX
                                val ay = trackingAnchorY
                                if (ax != null && ay != null && inputWidth > 0 && inputHeight > 0) {
                                    sorted.minByOrNull { face ->
                                        val box = face.boundingBox
                                        val cx = (box.left + box.right) / 2f / inputWidth.toFloat()
                                        val cy = (box.top + box.bottom) / 2f / inputHeight.toFloat()
                                        val dx = cx - ax
                                        val dy = cy - ay
                                        dx * dx + dy * dy
                                    }
                                } else {
                                    sorted.firstOrNull()
                                }
                            }

                            "PRIMARY FACE" ->
                                sorted.firstOrNull()

                            else ->
                                sorted.firstOrNull()
                        }

                    faces =
                        if (compactTracking) {
                            listOfNotNull(selected)
                        } else if (trackingMode != "OFF" && selected != null) {
                            listOf(selected) + sorted.filterNot { it === selected }
                        } else {
                            sorted
                        }

                    if (compactTracking) {
                        compactFaceCount = sorted.size
                        val frameAt = SystemClock.uptimeMillis()
                        compactFrameAt = frameAt
                        postDelayed({
                            if (compactFrameAt == frameAt) postInvalidateOnAnimation()
                        }, 1600L)
                        selected?.trackingId?.let { id ->
                            if (id !in compactPoiLabels && compactPoiLabels.size >= 64) {
                                compactPoiLabels.remove(compactPoiLabels.keys.first())
                            }
                            compactPoiLabels.getOrPut(id) { ++compactPoiNumber }
                        }
                        if (selected == null) onCompactSubjectLost?.invoke()
                    }
                    updateDetectionBoxes(faces)

                    faces952=faces.size
                    if(faces.isEmpty()){headTop951=null;focusPoint952=.5f to .5f}
                    val primary = if (interviewObservationsEnabled && interviewPinned) selected else faces.firstOrNull()

                    compositionMessage =
                        if (trackingMode != "OFF") {
                            if (primary != null) {
                                "TRACK • FACE LOCK • ${trackingMode}"
                            } else {
                                "TRACK • SEARCHING FOR FACE"
                            }
                        } else {
                            compositionFor(primary)
                        }

                    if (
                        primary != null &&
                        inputWidth > 0 &&
                        inputHeight > 0
                    ) {
                        val box = primary.boundingBox
                        val centerX = (box.left + box.right) / 2f / inputWidth.toFloat()
                        val centerY = (box.top + box.bottom) / 2f / inputHeight.toFloat()
                        val areaRatio =
                            (box.width().toFloat() * box.height().toFloat()) /
                                (inputWidth.toFloat() * inputHeight.toFloat())

                        if (trackingMode == "TAP FACE" && !compactTracking) {
                            trackingAnchorX = centerX.coerceIn(0f, 1f)
                            trackingAnchorY = centerY.coerceIn(0f, 1f)
                        }

                        onFrontFacePose?.invoke(
                            primary.trackingId, centerX, centerY, areaRatio,
                            primary.headEulerAngleY, primary.headEulerAngleX,
                        )
                        focusPoint952=centerX to centerY
                        val extra=Guidance95.prefs(context).getBoolean("headwear952",false)
                        val top=faces.minOfOrNull{f->
                            val b=f.boundingBox
                            Insights952.margin(b.top.toFloat()/inputHeight,b.height().toFloat()/inputHeight,extra)
                        }?:0f
                        headTop951=android.os.SystemClock.elapsedRealtime() to top
                        primaryFaceListener?.invoke(
                            centerX.coerceIn(0f, 1f),
                            centerY.coerceIn(0f, 1f),
                            areaRatio.coerceIn(0f, 1f)
                        )

                        if (interviewObservationsEnabled) {
                            interviewObservationListener?.invoke(
                                DevelopUgandaFaceObservation(
                                    observedAtMs = android.os.SystemClock.elapsedRealtime(),
                                    subjectId = primary.trackingId?.toString() ?: "face-0",
                                    centerX = centerX.coerceIn(0f, 1f),
                                    centerY = centerY.coerceIn(0f, 1f),
                                    areaRatio = areaRatio.coerceIn(0f, 1f),
                                    yawDegrees = primary.headEulerAngleY,
                                    rollDegrees = primary.headEulerAngleZ,
                                    leftEyeOpen = primary.leftEyeOpenProbability,
                                    rightEyeOpen = primary.rightEyeOpenProbability,
                                    smileProbability = primary.smilingProbability,
                                    faceCount = sorted.size
                                )
                            )
                        }
                    }

                    postInvalidateOnAnimation()
                }
                .addOnFailureListener {
                    if (!frameIsCurrent(frame)) return@addOnFailureListener
                    faces =
                        emptyList()

                    clearDetectionBoxes()

                    compositionMessage =
                        "DIRECTOR • FACE CHECK UNAVAILABLE"

                    postInvalidateOnAnimation()
                }
                .addOnCompleteListener {
                    try {
                        if (imageForClose !== source) imageForClose.recycle()
                    } catch (_: Exception) {
                    }

                    busy.set(
                        false
                    )
                }
        } catch (error: Throwable) {
            if (error !is Exception && error !is LinkageError) throw error
            scaled?.takeUnless { it === source }?.recycle()
            busy.set(false)
            post {
                if (frameIsCurrent(frame)) {
                    clearDetectionBoxes()
                    compactFrameAt = 0L
                    if (isObjectTracking()) objectAnalysisFailed = true
                    compositionMessage = "DIRECTOR • ANALYSIS UNAVAILABLE"
                    postInvalidateOnAnimation()
                }
            }
            android.util.Log.w("DU_CAMERA_ANALYSIS", "Preview analysis unavailable", error)
        }
    }

    private fun updateTypedSubjects(subjects: List<DevelopUgandaTypedDetector.Subject>) {
        val now = SystemClock.uptimeMillis()
        val dt=now-lastRecognitionAt
        if(dt in 1L..5000L){val fps=1000f/dt;recognitionFps=if(recognitionFps==0f)fps else recognitionFps*.75f+fps*.25f}
        lastRecognitionAt=now
        val minimumScore = if (trackingMode != "ACTION" &&
            TrackerControls.get(context, TrackerControls.Setting.RECOGNITION_SCORE) == "STRICT"
        ) 0.55f else 0.30f
        val candidates = DevelopUgandaTypedDetector.subjectsFor(trackingMode, subjects, minimumScore)
        visibleItems = if (trackingMode == "ACTION") emptyList() else candidates
        visibleItemsAt = now
        itemsWidth = inputWidth
        itemsHeight = inputHeight
        typedCounts = candidates.groupingBy { it.label }.eachCount().toSortedMap()
        if(trackingMode!="ACTION") sceneReading06=sceneLog06.update(now,candidates,inputWidth,inputHeight,
            WorkflowSetup.prefs(context).getString("tool06.line","VERTICAL") ?: "VERTICAL",pauseRecognitionCount,
            WorkflowSetup.prefs(context).getInt("tool06.linePercent",50).coerceIn(15,85)/100f)
        if(trackingMode!="ACTION")visibleItems=candidates.mapIndexed{index,item->item.copy(trackId=sceneLog06.ids().getOrNull(index))}
        val previous = typedTarget
        val followed = previous?.let { if (pinAfterTap) DevelopUgandaTypedDetector.followHeld(it, candidates) else DevelopUgandaTypedDetector.follow(it, candidates) }
        val x = trackingAnchorX
        val y = trackingAnchorY
        val actionMode = trackingMode == "ACTION"
        val waitingForHeld = previous != null && followed == null &&
            now - compactTrackSeenAt < TrackerControls.holdMs(context)
        if (followed == null && !waitingForHeld) actionTapLock = false
        val proposal = if (actionMode && x == null && !waitingForHeld && !actionTapLock) {
            DevelopUgandaTypedDetector.actionCandidate(actionPrevious, candidates, followed, inputWidth, inputHeight)
        } else null
        val followAction = proposal != null && actionChallenger?.let {
            DevelopUgandaTypedDetector.follow(it, candidates) == proposal
        } == true
        actionPrevious = if (actionMode) candidates else emptyList()
        actionChallenger = if (followAction) null else proposal
        if (!actionMode && pinAfterTap && previous != null && followed == null && !waitingForHeld) pinnedMissing = true
        val selected = when {
            !actionMode && pinnedMissing -> null
            followAction -> proposal
            followed != null -> followed
            waitingForHeld -> null
            x != null && y != null -> candidates
                .filter { it.bounds.contains((x * inputWidth).toInt(), (y * inputHeight).toInt()) }
                .minByOrNull { it.bounds.width() * it.bounds.height() }
            actionMode -> null
            else -> chooseCandidate(candidates) { it.bounds }
        }
        if (selected == null) {
            updateCompactObjectSelection(now, candidates.size, null, null)
            return
        }
        if (selected != followed || compactTrackId == null) typedTrackSerial += 1
        if (actionMode && x != null && y != null) actionTapLock = true
        typedTarget = selected
        trackedTypeLabel = if (actionMode && !actionTapLock) "ACTION" else selected.label
        trackingAnchorX = null
        trackingAnchorY = null
        updateCompactObjectSelection(now, candidates.size, typedTrackSerial, selected.bounds)
    }

    private fun updateCompactObjects(objects: List<DetectedObject>) {
        val now = SystemClock.uptimeMillis()
        objectAnalysisFailed = false
        compactFrameAt = now
        compactFaceCount = objects.size
        val heldId = compactTrackId
        val x = trackingAnchorX
        val y = trackingAnchorY
        val held = heldId?.let { id -> objects.firstOrNull { it.trackingId == id } }
        val candidates = objects.filter { it.trackingId != null }
        val selected = when {
            held != null -> held
            heldId != null && (trackingMode == "TAP OBJECT" || now - compactTrackSeenAt < TrackerControls.holdMs(context)) -> null
            x != null && y != null && heldId == null -> candidates
                .filter { it.boundingBox.contains((x * inputWidth).toInt(), (y * inputHeight).toInt()) }
                .minByOrNull { it.boundingBox.width() * it.boundingBox.height() }
            trackingMode == "AUTO OBJECT" -> chooseCandidate(candidates) { it.boundingBox }
            else -> null
        }
        updateCompactObjectSelection(now, objects.size, selected?.trackingId, selected?.boundingBox)
    }

    private fun updateCompactObjectSelection(now: Long, count: Int, id: Int?, box: android.graphics.Rect?) {
        compactFrameAt = now
        compactFaceCount = count
        objectAnalysisFailed = false
        if (box == null || id == null) {
            clearDetectionBoxes()
            onCompactSubjectLost?.invoke()
        } else {
            compactTrackId = id
            compactTrackSeenAt = now
            if (id !in compactPoiLabels && compactPoiLabels.size >= 64) {
                compactPoiLabels.remove(compactPoiLabels.keys.first())
            }
            compactPoiLabels.getOrPut(id) { ++compactPoiNumber }
            val target = RectF(
                box.left.toFloat() / inputWidth, box.top.toFloat() / inputHeight,
                box.right.toFloat() / inputWidth, box.bottom.toFloat() / inputHeight,
            )
            val area = (target.width() * target.height()).coerceIn(0f, 1f)
            synchronized(detectionLock) {
                val previous = detectionBoxes.firstOrNull { it.id == id.toString() }
                detectionBoxes = listOf(DetectionBoxMotion(
                    id.toString(), previous?.let { interpolatedRect(it, now) } ?: RectF(target),
                    target, now, true, area, "OBJECT TRACK",
                ))
                lastDetectionAtMs = now
            }
            primaryFaceListener?.invoke(target.centerX(), target.centerY(), area)
        }
        postInvalidateOnAnimation()
        postDelayed({
            if (compactFrameAt == now) {
                clearDetectionBoxes()
                onCompactSubjectLost?.invoke()
                postInvalidateOnAnimation()
            }
        }, 1600L)
    }

    private fun selectCompactSubject(orderedFaces: List<Face>): Face? {
        val now = SystemClock.uptimeMillis()
        val touch = trackingMode == "TAP FACE"
        compactTrackId?.let { id ->
            orderedFaces.firstOrNull { it.trackingId == id }?.let { face ->
                compactTrackSeenAt = now
                return face
            }
            if (touch || now - compactTrackSeenAt < TrackerControls.holdMs(context)) return null
        }

        val subject = if (touch) {
            val x = trackingAnchorX ?: return null
            val y = trackingAnchorY ?: return null
            orderedFaces.firstOrNull {
                val box = it.boundingBox
                it.trackingId != null &&
                    x * inputWidth >= box.left && x * inputWidth <= box.right &&
                    y * inputHeight >= box.top && y * inputHeight <= box.bottom
            }
        } else {
            chooseCandidate(orderedFaces) { it.boundingBox }
        }
        compactTrackId = subject?.trackingId
        if (subject != null) compactTrackSeenAt = now
        return subject
    }

    private fun <T> chooseCandidate(candidates: List<T>, bounds: (T) -> android.graphics.Rect): T? {
        return if (TrackerControls.get(context, TrackerControls.Setting.PRIORITY) == "CENTER") {
            candidates.minByOrNull {
                val box = bounds(it)
                val dx = box.exactCenterX() / inputWidth - 0.5f
                val dy = box.exactCenterY() / inputHeight - 0.5f
                dx * dx + dy * dy
            }
        } else {
            candidates.maxByOrNull { bounds(it).let { box -> box.width() * box.height() } }
        }
    }

    private fun clearDetectionBoxes() {
        synchronized(detectionLock) {
            detectionBoxes = emptyList()
            lastDetectionAtMs = 0L
        }
    }

    private fun updateDetectionBoxes(orderedFaces: List<Face>) {
        val guideActive = compactSubjectGuide && trackingMode != "OFF"
        if ((!detectionBoxesEnabled && !guideActive) ||
            inputWidth <= 0 || inputHeight <= 0 || orderedFaces.isEmpty()
        ) {
            clearDetectionBoxes()
            return
        }
        val now = SystemClock.uptimeMillis()
        synchronized(detectionLock) {
            val old = detectionBoxes.associateBy { it.id }
            detectionBoxes = orderedFaces.take(3).mapIndexed { index, face ->
                val box = face.boundingBox
                val target = RectF(
                    box.left.toFloat() / inputWidth.toFloat(),
                    box.top.toFloat() / inputHeight.toFloat(),
                    box.right.toFloat() / inputWidth.toFloat(),
                    box.bottom.toFloat() / inputHeight.toFloat(),
                )
                val id = face.trackingId?.toString() ?: "face-${orderedFaces.indexOf(face)}"
                val previous = old[id]
                val start = previous?.let { interpolatedRect(it, now) } ?: RectF(target)
                DetectionBoxMotion(
                    id = id,
                    from = start,
                    to = target,
                    startedAtMs = now,
                    primary = trackingMode != "OFF" && index == 0,
                    measuredAreaRatio = (target.width() * target.height()).coerceIn(0f, 1f),
                    lockState = if (trackingMode == "TAP FACE") "TAP LOCK" else "PRIMARY LOCK",
                )
            }
            lastDetectionAtMs = now
        }
        postDelayed(
            {
                if (lastDetectionAtMs == now) {
                    if (compactSubjectGuide) compactFaceCount = 0
                    clearDetectionBoxes()
                    postInvalidateOnAnimation()
                }
            },
            DevelopUgandaFivemods8Theme.motionDurationMs * 10L,
        )
    }

    private fun interpolatedRect(box: DetectionBoxMotion, now: Long): RectF {
        val raw = ((now - box.startedAtMs).toFloat() /
            DevelopUgandaFivemods8Theme.motionDurationMs.toFloat()).coerceIn(0f, 1f)
        val amount = detectionInterpolator.getInterpolation(raw)
        return RectF(
            box.from.left + (box.to.left - box.from.left) * amount,
            box.from.top + (box.to.top - box.from.top) * amount,
            box.from.right + (box.to.right - box.from.right) * amount,
            box.from.bottom + (box.to.bottom - box.from.bottom) * amount,
        )
    }

    private fun calculateHistogram(
        bitmap: Bitmap
    ) {
        val bins =
            IntArray(
                32
            )

        var count =
            0

        var sum =
            0L

        var highlights =
            0

        var shadows =
            0

        val step =
            4

        var y =
            0

        while (
            y <
                bitmap.height
        ) {
            var x =
                0

            while (
                x <
                    bitmap.width
            ) {
                val pixel =
                    bitmap.getPixel(
                        x,
                        y
                    )

                val r =
                    Color.red(
                        pixel
                    )

                val g =
                    Color.green(
                        pixel
                    )

                val b =
                    Color.blue(
                        pixel
                    )

                val luma =
                    (
                        r *
                            54 +
                            g *
                                183 +
                            b *
                                19
                        ) /
                        256

                val bin =
                    (
                        luma *
                            bins.size /
                            256
                        )
                        .coerceIn(
                            0,
                            bins.lastIndex
                        )

                bins[
                    bin
                ] +=
                    1

                sum +=
                    luma

                count +=
                    1

                if (
                    luma >=
                        235
                ) {
                    highlights +=
                        1
                }

                if (
                    luma <=
                        25
                ) {
                    shadows +=
                        1
                }

                x +=
                    step
            }

            y +=
                step
        }

        histogram =
            bins

        histogramMax =
            (
                bins.maxOrNull()
                    ?: 1
                )
                .coerceAtLeast(
                    1
                )

        val mean =
            if (
                count >
                    0
            ) {
                sum.toFloat() /
                    count.toFloat()
            } else {
                0f
            }

        val highPct =
            if (
                count >
                    0
            ) {
                highlights.toFloat() /
                    count.toFloat()
            } else {
                0f
            }

        val shadowPct =
            if (
                count >
                    0
            ) {
                shadows.toFloat() /
                    count.toFloat()
            } else {
                0f
            }

        histogramMessage =
            when {
                highPct >
                    0.12f ->
                        "PREVIEW HISTOGRAM • HIGHLIGHTS HIGH"

                shadowPct >
                    0.36f ->
                        "PREVIEW HISTOGRAM • SHADOWS HEAVY"

                mean in
                    85f..180f ->
                        "PREVIEW HISTOGRAM • EXPOSURE BALANCED"

                mean <
                    80f ->
                        "PREVIEW HISTOGRAM • PREVIEW DARK"

                else ->
                    "PREVIEW HISTOGRAM • HIGHLIGHTS SAFE"
            }
    }

    private fun compositionFor(
        face: Face?
    ): String {
        if (
            face ==
                null
        ) {
            return "DIRECTOR • NO FACE CONFIRMED"
        }

        val rect =
            face.boundingBox

        val w =
            inputWidth
                .toFloat()
                .coerceAtLeast(
                    1f
                )

        val h =
            inputHeight
                .toFloat()
                .coerceAtLeast(
                    1f
                )

        val cx =
            rect.centerX() /
                w

        val faceWidth =
            rect.width() /
                w

        val faceHeight =
            rect.height() /
                h

        val estimatedEyeY =
            (
                rect.top +
                    rect.height() *
                        0.33f
                ) /
                h

        return when {
            faceWidth >
                0.62f ||
            faceHeight >
                0.58f ->
                    "DIRECTOR • FACE TOO CLOSE"

            cx <
                0.34f ->
                    "DIRECTOR • MOVE SUBJECT RIGHT"

            cx >
                0.66f ->
                    "DIRECTOR • MOVE SUBJECT LEFT"

            estimatedEyeY <
                0.22f ->
                    "DIRECTOR • EYE LINE HIGH"

            estimatedEyeY >
                0.42f ->
                    "DIRECTOR • EYE LINE LOW"

            else ->
                "DIRECTOR • HEADROOM GOOD • EYE LINE NEAR THIRD"
        }
    }

    private fun drawCompactSubjectGuide(canvas: Canvas, width: Float, height: Float) {
        val now = SystemClock.uptimeMillis()
        val subject = synchronized(detectionLock) {
            detectionBoxes.firstOrNull { it.primary }
        }
        val readout = TrackerControls.get(context, TrackerControls.Setting.READOUT)
        val noun = when (trackingMode) {
            "PERSON", "ACTION" -> "PEOPLE"
            "VEHICLE" -> "VEHICLES"
            "ANIMAL" -> "ANIMALS"
            "BIRD" -> "BIRDS"
            "AIRCRAFT" -> "AIRCRAFT"
            ParticipantRoster.MODE -> "PARTICIPANTS"
            ObjectReferenceMemory.MODE -> "SAVED REFERENCES"
            "CONSTRUCTION" -> "MATERIALS"
            "AUTO TYPE" -> "SUBJECTS"
            else -> if (isObjectTracking()) "OBJECTS" else "FACES"
        }
        val count = if (compactFrameAt > 0L && now - compactFrameAt < 1550L) {
            "$noun IN FRAME • $compactFaceCount"
        } else {
            "$noun IN FRAME • —"
        }
        detectionTextPaint.color = DevelopUgandaFivemods8Theme.content
        if (readout == "FULL") canvas.drawText(
            count,
            ((width - detectionTextPaint.measureText(count)) / 2f).coerceAtLeast(0f),
            height * 0.17f,
            detectionTextPaint,
        )
        if (subject == null) {
            if (readout == "OFF") return
            val hint = when {
                isTypedTracking() && typedAnalysisUnavailable -> "SUBJECT DETECTOR UNAVAILABLE"
                isObjectTracking() && objectAnalysisFailed -> "OBJECT DETECTOR NOT READY"
                isTypedTracking() && pinnedMissing -> "HELD SUBJECT LOST • TAP TO SELECT"
                isTypedTracking() && previouslySeenWithoutBox() -> "SEARCHING FOR SUBJECT"
                trackingMode == "ACTION" -> "WAITING FOR ACTION • TAP TO SELECT"
                trackingMode == "PERSON" -> "LOOKING FOR PERSON"
                trackingMode == "VEHICLE" -> "LOOKING FOR VEHICLE"
                trackingMode == "ANIMAL" -> "LOOKING FOR ANIMAL"
                trackingMode == "BIRD" -> "LOOKING FOR BIRD"
                trackingMode == "AIRCRAFT" -> "LOOKING FOR AIRCRAFT"
                trackingMode == ParticipantRoster.MODE -> "LOOKING FOR ENROLLED PARTICIPANTS"
                trackingMode == ObjectReferenceMemory.MODE -> "SCANNING FOR OBJECTS AND SAVED REFERENCES"
                trackingMode == "CONSTRUCTION" -> "LOOKING FOR TIMBER OR REBAR"
                trackingMode == "AUTO TYPE" -> "LOOKING FOR SUPPORTED SUBJECT"
                trackingMode == "AUTO OBJECT" -> "LOOKING FOR OBJECT"
                trackingMode == "TAP OBJECT" && compactTrackId == null -> "TAP AN OBJECT"
                trackingMode == "TAP OBJECT" -> "OBJECT LOST • TAP TO SELECT"
                trackingMode != "TAP FACE" -> "LOOKING FOR FACE"
                compactTrackId == null -> "TAP A FACE"
                else -> "SUBJECT LOST • TAP TO SELECT"
            }
            detectionTextPaint.color = DevelopUgandaFivemods8Theme.content
            canvas.drawText(
                hint,
                ((width - detectionTextPaint.measureText(hint)) / 2f).coerceAtLeast(0f),
                height * 0.22f,
                detectionTextPaint,
            )
            return
        }
        val motion = DevelopUgandaMotionPreferences.level(context) != DevelopUgandaMotionLevel.OFF
        val normalized = if (motion) interpolatedRect(subject, now) else subject.to
        val left = (normalized.left * width).coerceIn(0f, width)
        val right = (normalized.right * width).coerceIn(0f, width)
        val top = (normalized.top * height).coerceIn(0f, height)
        val bottom = (normalized.bottom * height).coerceIn(0f, height)
        val density = resources.displayMetrics.density
        val corner = minOf((right - left) / 3f, (bottom - top) / 3f, 16f * density)
        if (corner <= 0f) return

        detectionPaint.color = DevelopUgandaFivemods8Theme.accent
        val brackets = floatArrayOf(
            left, top, left + corner, top, left, top, left, top + corner,
            right, top, right - corner, top, right, top, right, top + corner,
            left, bottom, left + corner, bottom, left, bottom, left, bottom - corner,
            right, bottom, right - corner, bottom, right, bottom, right, bottom - corner,
        )
        val effect = TrackerControls.get(context, TrackerControls.Setting.EFFECT)
        when (effect) {
            "CORNERS" -> canvas.drawLines(brackets, detectionPaint)
            "BOX" -> canvas.drawRoundRect(left, top, right, bottom, 4f * density, 4f * density, detectionPaint)
            "DOT" -> canvas.drawCircle((left + right) / 2f, (top + bottom) / 2f, 5f * density, detectionPaint)
        }
        detectionTextPaint.color = DevelopUgandaFivemods8Theme.content
        val poi = compactTrackId?.let(compactPoiLabels::get)?.let { "POI $it" } ?: "SUBJECT TRACK"
        val subjectLabel = trackedTypeLabel?.let { if (isTypedTracking() && trackingMode != "ACTION") "$it • $recognitionFocus" else "$poi • $it" } ?: poi
        val label = if (readout == "FULL") {
            "$subjectLabel • ${(subject.measuredAreaRatio * 100).roundToInt()}% FRAME"
        } else subjectLabel
        val labelLeft = left.coerceAtMost((width - detectionTextPaint.measureText(label)).coerceAtLeast(0f))
        if (readout != "OFF") canvas.drawText(
            label, labelLeft,
            (top - 4f * density).coerceAtLeast(detectionTextPaint.textSize),
            detectionTextPaint,
        )
        if (motion && now - subject.startedAtMs < DevelopUgandaFivemods8Theme.motionDurationMs) {
            postInvalidateOnAnimation()
        }
    }

    internal var interviewLimit57=Float.MAX_VALUE
        set(value){if(field!=value){field=value;invalidate()}}

    override fun onDraw(
        canvas: Canvas
    ) {
        super.onDraw(
            canvas
        )

        if (
            !enabled
        ) {
            return
        }

        val w =
            width.toFloat()

        val h =
            height.toFloat()

        if (
            w <=
                0f ||
            h <=
                0f
        ) {
            return
        }

        if (interviewObservationsEnabled) drawInterviewGuide(canvas, w, h)
        if (compactSubjectGuide && trackingMode != "OFF") {
            drawCompactSubjectGuide(canvas, w, h)
            if(isTypedTracking() && trackingMode!="ACTION"){
                val p=WorkflowSetup.prefs(context)
                val fraction=p.getInt("tool06.linePercent",50).coerceIn(15,85)/100f
                val rule=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
                    color=0x997fcfff.toInt();style=android.graphics.Paint.Style.STROKE;strokeWidth=2f*resources.displayMetrics.density
                    pathEffect=android.graphics.DashPathEffect(floatArrayOf(12f,8f),0f)
                }
                when(p.getString("tool06.line","VERTICAL")){
                    "VERTICAL"->canvas.drawLine(w*fraction,0f,w*fraction,h,rule)
                    "HORIZONTAL"->canvas.drawLine(0f,h*fraction,w,h*fraction,rule)
                    "ZONE"->canvas.drawRect(w*.25f,h*.25f,w*.75f,h*.75f,rule)
                }
            }
            if (visibleItems.isNotEmpty() && isTypedTracking() && trackingMode != "ACTION") {
                val age = SystemClock.uptimeMillis() - visibleItemsAt
                if (age < 1200) {
                    val prefs=WorkflowSetup.prefs(context)
                    val shown=when(prefs.getString("tool06.density","FULL")){
                        "MINIMAL"->visibleItems.take(3);"BALANCED"->visibleItems.take(8);else->visibleItems
                    }.take(prefs.getInt("tool06.maxLabels",20).coerceIn(1,20))
                    itemFrames.draw(canvas, shown, itemsWidth, itemsHeight)
                    if(prefs.getBoolean("tool06.previewBurn",true)){
                        val elapsed=ModeFaces.session()?.let{(SystemClock.elapsedRealtime()-it.since).coerceAtLeast(0)} ?: 0L
                        val current=sceneReading06 ?: RecognitionSceneLog.Reading("No confirmed subjects",
                            "Waiting for a visible event",0,"No crossings",0)
                        RecognitionPanel65.draw(canvas,current.copy(eventAtMs=elapsed),
                            prefs.getString("tool06.session","GENERAL") ?: "GENERAL",elapsed,
                            shown,itemsWidth,itemsHeight)
                    }
                    postInvalidateDelayed(1200 - age)
                }
            }
            return
        }

        canvas.drawLine(
            w /
                3f,
            0f,
            w /
                3f,
            h,
            gridPaint
        )

        canvas.drawLine(
            w *
                2f /
                3f,
            0f,
            w *
                2f /
                3f,
            h,
            gridPaint
        )

        canvas.drawLine(
            0f,
            h /
                3f,
            w,
            h /
                3f,
            gridPaint
        )

        canvas.drawLine(
            0f,
            h *
                2f /
                3f,
            w,
            h *
                2f /
                3f,
            gridPaint
        )

        val motionGraphics = (context as? DevelopUgandaCameraActivity)?.readings27?.rendering == true
        if (peopleMode && detectionBoxesEnabled) {
            val now = SystemClock.uptimeMillis()
            val safeTop = if (interviewObservationsEnabled) resources.displayMetrics.density * 68f else 0f
            val safeBottom = if (interviewObservationsEnabled) {
                h - max(resources.displayMetrics.density * 204f, h * 0.20f)
            } else {
                h
            }
            val boxes = if (motionGraphics) emptyList() else synchronized(detectionLock) {
                if (lastDetectionAtMs == 0L || now - lastDetectionAtMs >
                    DevelopUgandaFivemods8Theme.motionDurationMs * 10L) {
                    detectionBoxes = emptyList()
                }
                detectionBoxes.toList()
            }
            var easing = false
            canvas.save()
            canvas.clipRect(0f, safeTop, w, safeBottom.coerceAtLeast(safeTop))
            boxes.forEach { box ->
                val normalized = interpolatedRect(box, now)
                if (interviewObservationsEnabled && interviewPinned && box.primary) return@forEach
                val rect = RectF(
                    normalized.left * w,
                    normalized.top * h,
                    normalized.right * w,
                    normalized.bottom * h,
                )
                val band = when {
                    !box.primary -> DevelopUgandaMeasuredBand.UNKNOWN
                    box.measuredAreaRatio < 0.18f -> DevelopUgandaMeasuredBand.NORMAL
                    box.measuredAreaRatio <= 0.30f -> DevelopUgandaMeasuredBand.DEGRADED
                    else -> DevelopUgandaMeasuredBand.CRITICAL
                }
                val color = if (box.primary) band.color() else DevelopUgandaFivemods8Theme.contentDim
                detectionPaint.color = color
                detectionTextPaint.color = color
                canvas.drawRect(rect, detectionPaint)
                if (box.primary) {
                    val measured = String.format(
                        java.util.Locale.US,
                        "ID %s • %s • CROP %.1f%%",
                        box.id,
                        box.lockState,
                        box.measuredAreaRatio * 100f,
                    )
                    val baseline = (rect.top - resources.displayMetrics.density * 4f)
                        .coerceAtLeast(detectionTextPaint.textSize)
                    canvas.drawText(measured, rect.left, baseline, detectionTextPaint)
                }
                if (now - box.startedAtMs < DevelopUgandaFivemods8Theme.motionDurationMs) easing = true
            }
            if (easing) postInvalidateOnAnimation()
            if (detectionLegendEnabled) drawDetectionLegend(canvas, w, safeTop)
            canvas.restore()
        } else {
            detectionLegendBounds.setEmpty()
        }

        // Short preview panes leave room for framing guides only.
        val firstPanelY = 190f
        val lastPanelY = minOf(h - 300f,interviewLimit57 - 92f)
        if (lastPanelY < firstPanelY || w < 64f) return
        val panelLeft = 18f
        val panelTop = (h * 0.56f).coerceIn(firstPanelY, lastPanelY)

        val panelBottom =
            panelTop +
                92f

        val panelRight =
            minOf(
                w -
                    18f,
                365f
            )

        canvas.drawRoundRect(
            panelLeft,
            panelTop,
            panelRight,
            panelBottom,
            16f,
            16f,
            panelPaint
        )

        val bins =
            histogram

        val usableW =
            panelRight -
                panelLeft -
                18f

        val usableH =
            48f

        val barW =
            usableW /
                bins.size
                    .toFloat()

        bins.forEachIndexed {
                index,
                value ->
            val fraction =
                value.toFloat() /
                    histogramMax
                        .toFloat()

            val left =
                panelLeft +
                    9f +
                    index *
                        barW

            val bottom =
                panelBottom -
                    13f

            val top =
                bottom -
                    usableH *
                        fraction

            canvas.drawRect(
                left,
                top,
                left +
                    max(
                        1f,
                        barW -
                            1.2f
                    ),
                bottom,
                histogramPaint
            )
        }

        labelPaint.textSize =
            18f

        canvas.drawText(
            histogramMessage,
            panelLeft +
                10f,
            panelTop +
                24f,
            labelPaint
        )

        if (
            peopleMode
        ) {
            val textY =
                (
                    panelTop -
                        18f
                    )
                    .coerceAtLeast(
                        80f
                    )

            canvas.drawRoundRect(
                18f,
                textY -
                    30f,
                w -
                    18f,
                textY +
                    12f,
                13f,
                13f,
                panelPaint
            )

            labelPaint.textSize =
                19f

            canvas.drawText(
                compositionMessage,
                30f,
                textY,
                labelPaint
            )
        }
    }

    private fun drawDetectionLegend(canvas: Canvas, width: Float, safeTop: Float) {
        val margin = resources.displayMetrics.density * 8f
        val lineHeight = detectionTextPaint.textSize * 1.35f
        val values = listOf(
            "BOX BANDS ×" to DevelopUgandaFivemods8Theme.contentDim,
            "CONTENT  <18% CROP" to DevelopUgandaFivemods8Theme.content,
            "WARNING  18–30%" to DevelopUgandaFivemods8Theme.warning,
            "RECORD   >30%" to DevelopUgandaFivemods8Theme.record,
        )
        val widest = values.maxOf { detectionTextPaint.measureText(it.first) }
        val left = (width - widest - margin).coerceAtLeast(margin)
        val top = safeTop + margin + detectionTextPaint.textSize
        values.forEachIndexed { index, (value, color) ->
            detectionTextPaint.color = color
            canvas.drawText(value, left, top + lineHeight * index, detectionTextPaint)
        }
        detectionLegendBounds.set(
            left - margin,
            safeTop,
            width,
            top + lineHeight * values.size,
        )
    }

    fun dispose() {
        if (!disposed.compareAndSet(false, true)) return
        invalidatePendingFrames()
        worker.execute {
            runCatching { if (faceDetector.isInitialized()) faceDetector.value.close() }
            runCatching { if (objectDetector.isInitialized()) objectDetector.value.close() }
            runCatching { if (typedDetector.isInitialized()) typedDetector.value.close() }
        }
        worker.shutdown()
    }

    override fun onDetachedFromWindow() {
        invalidatePendingFrames()
        super.onDetachedFromWindow()
    }
}
