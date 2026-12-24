package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

internal object NightViewPolicy {
    val modes = listOf("OFF", "ADAPTIVE", "SOFT", "STRONG", "MONO", "SHADOW MAP")

    /** The light sensor is ambient evidence. Sensor gain is a fallback when it is absent. */
    fun adaptive(previous: String, lux: Float?, iso: Int?): String {
        val level = lux?.takeIf { it.isFinite() && it >= 0 }
        if (level != null) return when {
            level < 8f || (previous == "STRONG" && level < 13f) -> "STRONG"
            level < 45f || (previous != "OFF" && level < 60f) -> "SOFT"
            else -> "OFF"
        }
        return when {
            iso == null || iso <= 0 -> "SOFT"
            iso >= 1600 || (previous == "STRONG" && iso >= 1250) -> "STRONG"
            iso >= 500 || (previous != "OFF" && iso >= 400) -> "SOFT"
            else -> "OFF"
        }
    }

    fun exposureShare(shutter: Long?, frame: Long?): Int? {
        if (shutter == null || shutter <= 0 || frame == null || frame <= 0) return null
        return (100.0 * shutter / frame).coerceIn(0.0, 100.0).roundToInt()
    }
}

/** Only fresh, active-lens camera results and actual preview samples enter the deck. */
internal data class NightViewSignals(
    val lux: Float?,
    val exposureNs: Long?,
    val frameNs: Long?,
    val sample: ExposureSample?,
    val metering: Boolean,
    val lensKey: String?,
)

internal class NightViewDeck(
    private val camera: DevelopUgandaCameraActivity,
    private val close: () -> Unit,
) : LinearLayout(camera) {
    private val backgroundInk = 0xF916211D.toInt()
    private val card = 0xFF1D2E27.toInt()
    private val line = 0xFF53695A.toInt()
    private val mint = 0xFFB9F884.toInt()
    private val amber = 0xFFFFC773.toInt()
    private val iris = 0xFFC1ADFF.toInt()
    private val muted = 0xFFD8E4DB.toInt()
    private val rows = LinearLayout(camera)
    private val controls = column()
    private val scope = column()
    private val readout = label(14f).apply {
        tag = "night_video_reading"
        typeface = Typeface.MONOSPACE
        setPadding(dp(9),dp(7),dp(9),dp(7))
        background = plate(card,line)
    }
    private val state = label(12f).apply { tag = "tool02_state"; setTextColor(mint) }
    private val legend = label(12f).apply { setTextColor(muted) }
    private val horizon = NightViewTrend(camera, mint, amber).apply { tag = "tool02_trend" }
    private val scene = label(13f).apply { tag = "tool02_measured_light" }
    private val assessment = NightViewAssessment()
    private var held: HeldReview? = null
    private val assessmentState = label(13f).apply {
        tag = "tool02_assessment_state"
        setTextColor(mint)
    }
    private val reviewButton = action("Review lighting", "tool02_review") {
        val now = SystemClock.elapsedRealtime()
        if (held != null) {
            held = null
            assessment.reset(now)
        } else {
            val signals = camera.nightVideoReading().signals
            collect(signals, now)
            assessment.review(now)?.let {
                held = HeldReview(it, now, NightViewPolicy.exposureShare(signals.exposureNs, signals.frameNs))
            }
        }
        update()
    }
    private val rateState = label(12f).apply { setTextColor(muted) }
    private val modeButtons = linkedMapOf<String, Button>()
    private val compare = action("Compare original","tool02_compare") {
        camera.compareNightPreview(!camera.nightPreviewComparing())
        update()
    }
    private val rate = action("Use 30 fps for next take","night_video_rate") {
        camera.toggleNightVideoRate()
        update()
    }
    private val snapshot = action("Copy readings","tool02_copy") {
        val review = held
        val report = if (review != null) {
            "Night View lighting review\n${review.summary()}"
        } else {
            "Night View live readings\n${state.text}\n${readout.text}\n${scene.text}"
        }
        camera.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("Night View readings", report))
    }
    private val refresh = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if (isShown) update()
            postDelayed(this, 400)
        }
    }

    init {
        tag = "tool02_night_deck"
        orientation = VERTICAL
        setPadding(dp(10), dp(6), dp(10), dp(8))
        background = plate(backgroundInk, line, 16)
        val title = label(20f).apply { text = "Night View"; setTypeface(typeface,Typeface.BOLD) }
        val header = LinearLayout(camera).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(title,LayoutParams(0,WRAP_CONTENT,1f))
            addView(action("Done","tool02_done",close))
        }
        addView(header)
        place(this,state, bottom=5)
        place(this,readout,bottom=7)

        place(controls,label(13f).apply { text = "Viewfinder look"; setTextColor(mint) },bottom=3)
        val captions = listOf("Original","Adaptive","Soft","Strong","Mono","Shadow map")
        NightViewPolicy.modes.zip(captions).chunked(3).forEach { group ->
            val modeRow = LinearLayout(camera)
            group.forEach { (key,title) ->
                val button = action(title,"tool02_mode_" + key.lowercase(Locale.US).replace(' ','_')) {
                    camera.setNightPreviewMode(key)
                    update()
                }
                modeButtons[key] = button
                modeRow.addView(button,LayoutParams(0,WRAP_CONTENT,1f).apply { marginEnd=dp(3) })
            }
            place(controls,modeRow,bottom=3)
        }
        place(controls,compare,bottom=3)
        place(controls,legend,bottom=7)
        place(controls,label(13f).apply { text = "Recording cadence"; setTextColor(amber) },bottom=3)
        place(controls,rateState,bottom=3)
        place(controls,rate,bottom=4)

        place(scope,label(13f).apply { text = "Light over the last 12 seconds"; setTextColor(iris) },bottom=3)
        place(scope,horizon,dp(69),bottom=3)
        place(scope,label(11f).apply { text = "Green  Near black    Amber  Near white"; setTextColor(muted) },bottom=4)
        place(scope,scene,bottom=5)
        place(scope,assessmentState,bottom=5)
        place(scope,reviewButton,bottom=5)
        place(scope,snapshot)
        addView(rows)
        setWide(false)
        update()
    }

    fun setWide(wide: Boolean) {
        if (rows.childCount > 0 && (rows.orientation == HORIZONTAL) == wide) return
        rows.removeAllViews()
        rows.orientation = if (wide) HORIZONTAL else VERTICAL
        if (wide) {
            rows.addView(controls,LayoutParams(0,WRAP_CONTENT,1f).apply { marginEnd = dp(10) })
            rows.addView(scope,LayoutParams(0,WRAP_CONTENT,1f))
        } else {
            place(rows,controls,bottom=9)
            place(rows,scope)
        }
        rows.tag = if(wide) "tool02_layout_wide" else "tool02_layout_compact"
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh.run()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(refresh)
        camera.compareNightPreview(false)
        super.onDetachedFromWindow()
    }

    private fun update() {
        val night = camera.nightVideoReading()
        val signals = night.signals
        val mode = camera.nightPreviewMode()
        val strength = camera.nightPreviewStrength()
        val comparing = camera.nightPreviewComparing()
        val supported = mode != "UNAVAILABLE"
        val active = when {
            !supported -> "Android 13 or later required for viewfinder looks"
            comparing -> "Showing original for comparison"
            mode == "ADAPTIVE" -> "Adaptive · " + strength.lowercase(Locale.US).replaceFirstChar(Char::uppercase)
            else -> "${pretty(mode)} preview"
        }
        state.show(active + if (signals.metering) "  ·  Live" else "  ·  Waiting for camera")
        readout.show(night.details)
        modeButtons.forEach { (key,button) ->
            button.requires953("Select a lens that supports this night mode.").isEnabled = supported
            if (button.isSelected != (key == mode)) {
                button.isSelected = key == mode
                button.background = plate(if (button.isSelected) 0xFF3B572A.toInt() else card,if (button.isSelected) mint else line)
            }
            val title = button.text.toString()
            button.contentDescription = if (button.isSelected) "$title, selected" else title
        }
        compare.requires953("Turn on a supported night mode before comparing.").isEnabled = supported && mode != "OFF"
        compare.show(if (comparing) "Return to night view" else "Compare original")
        legend.show(if (mode == "SHADOW MAP" && !comparing)
            "Violet  Very dark   ·   Mint  Shadows   ·   Amber  Near white. Viewfinder only."
        else "Viewfinder looks leave the recorded exposure and color unchanged.")
        rateState.show(if (camera.studioRecording()) "Recording · cadence follows the active take." else
            "The 30 fps override applies to one compatible low-light take.")
        rate.visibility = if (night.action != null) VISIBLE else GONE
        rate.show(night.action.orEmpty())
        val sample = signals.sample
        val lux = signals.lux?.let { String.format(Locale.US,"%.0f lx",it) } ?: "—"
        val cadence = signals.frameNs?.takeIf { it > 0 }?.let { String.format(Locale.US,"%.1f fps", 1e9 / it) } ?: "—"
        val share = NightViewPolicy.exposureShare(signals.exposureNs,signals.frameNs)
        val caution = if ((share ?: 0) >= 75) " · long exposure, watch motion" else ""
        scene.show(buildString {
            append("Ambient  $lux   ·   Sensor cadence  $cadence")
            share?.let { append("\nExposure uses $it% of the sensor frame$caution") }
            if (sample == null) append("\nWaiting for fresh preview light samples")
            else append(String.format(Locale.US,"\nNear black  %.0f%%   ·   Near white  %.0f%%",sample.shadow,sample.bright))
        })
        val now = SystemClock.elapsedRealtime()
        collect(signals, now)
        val review = held
        val ready = assessment.review(now) != null
        assessmentState.show(review?.summary() ?: if (ready) {
            "Live samples ready for review"
        } else {
            "Collecting light samples. Keep the camera on the scene."
        })
        reviewButton.requires953("Wait for a measurement or load a saved review.").isEnabled = review != null || ready
        reviewButton.show(if (review == null) "Review lighting" else "Start new reading")
        snapshot.requires953("Wait for a light reading, metering or an existing review.").isEnabled = review != null || signals.metering || signals.lux != null
        snapshot.show(if (review == null) "Copy readings" else "Copy lighting review")
        horizon.bind(review?.result?.readings ?: assessment.liveReadings(), review?.at ?: now, review != null)
    }

    private fun collect(signals: NightViewSignals, now: Long) {
        assessment.update(signals.lensKey, signals.sample?.let {
            NightViewAssessment.Reading(it.at, it.shadow, it.bright)
        }, now)
    }

    private data class HeldReview(val result: NightViewAssessment.Review, val at: Long, val exposureShare: Int?) {
        fun summary(): String = buildString {
            append(String.format(
                Locale.US, "Held review · %d samples over %.1f s\nNear black %.0f%% · Near white %.0f%%",
                result.readings.size, result.durationMs / 1000.0, result.nearBlack, result.nearWhite,
            ))
            exposureShare?.let { append("\nExposure uses $it% of the sensor frame") }
            append("\n" + result.guidance(exposureShare))
        }
    }

    private fun pretty(mode: String) = if (mode == "OFF") "Original" else mode.lowercase(Locale.US).replaceFirstChar(Char::uppercase)
    private fun dp(value: Int) = (value*resources.displayMetrics.density).roundToInt()
    private fun TextView.show(value: String) { if (text.toString() != value) text = value }
    private fun column(): LinearLayout = LinearLayout(camera).apply { orientation = VERTICAL }
    private fun place(parent: LinearLayout, view: View, height: Int = WRAP_CONTENT, bottom: Int = 0) {
        parent.addView(view,LayoutParams(MATCH_PARENT,height).apply { bottomMargin = dp(bottom) })
    }
    private fun label(sp: Float) = TextView(camera).apply { textSize = sp; setTextColor(Color.WHITE) }
    private fun action(title: String, id: String, run: () -> Unit) = Button(camera).apply {
        tag = id
        text = title
        textSize = 12f
        isAllCaps = false
        gravity = Gravity.CENTER
        minHeight = dp(48)
        minimumHeight = minHeight
        minimumWidth = 0
        minWidth = 0
        setPadding(dp(3),dp(2),dp(3),dp(2))
        setTextColor(Color.WHITE)
        background = plate(card,line)
        setOnClickListener { WorkflowTouch.action(this); run() }
    }

    private fun plate(fill: Int, edge: Int, radius: Int = 8) = GradientDrawable().apply {
        setColor(fill)
        setStroke(dp(1),edge)
        cornerRadius = dp(radius).toFloat()
    }

    private companion object {
        const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}

private class NightViewTrend(context: Context, private val dark: Int, private val bright: Int) : View(context) {
    private var samples: List<NightViewAssessment.Reading> = emptyList()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var latestAt = 0L

    fun bind(readings: List<NightViewAssessment.Reading>, now: Long, held: Boolean) {
        samples = readings
        latestAt = now
        val next = when {
            samples.isEmpty() -> "Waiting for live exposure samples"
            held -> "Held lighting review with ${samples.size} samples"
            else -> "${samples.size} exposure samples in the last 12 seconds"
        }
        if (contentDescription != next) contentDescription = next
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = 5*resources.displayMetrics.density
        val plotWidth = width-2*pad
        val plotHeight = height-2*pad
        if(plotWidth <= 0 || plotHeight <= 0)return
        ink.color=0xFF111B17.toInt()
        ink.style=Paint.Style.FILL
        canvas.drawRoundRect(0f,0f,width.toFloat(),height.toFloat(),pad,pad,ink)
        ink.color=0xFF374940.toInt();ink.strokeWidth=1f
        for(i in 0..4) {
            val x = pad+plotWidth*i/4f
            val y = pad+plotHeight*i/4f
            canvas.drawLine(x,pad,x,pad+plotHeight,ink)
            canvas.drawLine(pad,y,pad+plotWidth,y,ink)
        }
        drawTrace(canvas,dark,pad,plotWidth,plotHeight) { it.shadow }
        drawTrace(canvas,bright,pad,plotWidth,plotHeight) { it.highlight }
    }

    private fun drawTrace(canvas: Canvas, color: Int, pad: Float, w: Float, h: Float, value: (NightViewAssessment.Reading) -> Float) {
        path.reset()
        var lastAt = Long.MIN_VALUE
        ink.color = color
        ink.strokeWidth = 2*resources.displayMetrics.density
        for (sample in samples) {
            val x = pad + w*(1f-((latestAt-sample.at)/NightViewAssessment.WINDOW_MS.toFloat()).coerceIn(0f,1f))
            val y = pad + h*(1f-value(sample).coerceIn(0f,100f)/100f)
            if (lastAt == Long.MIN_VALUE || sample.at-lastAt > NightViewAssessment.MAX_SAMPLE_GAP_MS) {
                path.moveTo(x,y)
                ink.style=Paint.Style.FILL
                canvas.drawCircle(x,y,ink.strokeWidth,ink)
            } else path.lineTo(x,y)
            lastAt = sample.at
        }
        ink.style=Paint.Style.STROKE
        canvas.drawPath(path,ink)
    }
}
