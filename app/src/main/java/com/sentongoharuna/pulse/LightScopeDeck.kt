package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

internal data class LightScopeState(
    val status: String,
    val lens: String? = null,
    val sample: DevelopUgandaV277LightingExposure.Snapshot? = null,
)

internal object LightScopeHistogram {
    const val BIN_COUNT = 64
    const val NEAR_BLACK_MAX = 22
    const val NEAR_WHITE_MIN = 242

    fun bin(luma: Int) = luma.coerceIn(0, 255) / (256 / BIN_COUNT)

    private fun total(counts: List<Int>): Long =
        if (counts.size != BIN_COUNT || counts.any { it < 0 }) 0 else counts.sumOf(Int::toLong)

    fun fractions(counts: List<Int>): List<Float> {
        val total = total(counts)
        if (total == 0L) return emptyList()
        return counts.map { it.toFloat() / total }
    }

    data class Levels(val shadows: Int, val midtones: Int, val highlights: Int)

    fun levels(counts: List<Int>): Levels? {
        val total = total(counts)
        if (total == 0L) return null
        val targets = listOf(10, 50, 90).map { (total * it + 99L) / 100L }
        val values = ArrayList<Int>(3)
        var cumulative = 0L
        val binWidth = 256 / BIN_COUNT
        counts.forEachIndexed { index, count ->
            cumulative += count
            while (values.size < targets.size && cumulative >= targets[values.size]) {
                values.add(index * binWidth + (binWidth - 1) / 2)
            }
        }
        return Levels(values[0], values[1], values[2])
    }
}

internal class LightScopeHistory {
    data class Slice(val at: Long, val bins: List<Float>, val midtone: Int)

    private val slices = ArrayDeque<Slice>()

    fun clear() = slices.clear()

    fun add(at: Long, counts: List<Int>) {
        val last = slices.lastOrNull()
        if (last != null && at < last.at) clear()
        while (slices.firstOrNull()?.let { at - it.at > WINDOW_MS } == true) slices.removeFirst()
        if (slices.lastOrNull()?.let { at - it.at < MIN_INTERVAL_MS } == true) return
        val bins = LightScopeHistogram.fractions(counts)
        val midtone = LightScopeHistogram.levels(counts)?.midtones ?: return
        slices.addLast(Slice(at, bins, midtone))
    }

    fun readings() = slices.toList()

    companion object {
        const val WINDOW_MS = 8000L
        private const val MIN_INTERVAL_MS = 550L
    }
}

internal class LightScopeDeck(
    private val camera: DevelopUgandaCameraActivity,
    close: () -> Unit,
) : LinearLayout(camera) {
    private val ink = 0xFF0B2236.toInt()
    private val panel = 0xFF142D46.toInt()
    private val line = 0xFF567791.toInt()
    private val cyan = 0xFFA3D7F5.toInt()
    private val amber = 0xFFFFC484.toInt()
    private val muted = 0xFFCEDCE8.toInt()
    private val columns = LinearLayout(context)
    private val graphColumn = column()
    private val readings = column()
    private val status = label(13f, cyan, "tool03_scope_status")
    private val live = label(13f, Color.WHITE, "tool03_scope_live")
    private val delta = label(13f, amber, "tool03_scope_delta")
    private val phases = label(12f, Color.WHITE, "tool03_scope_phases").apply {
        background = plate(panel)
        setPadding(dp(8), dp(5), dp(8), dp(5))
        typeface = Typeface.MONOSPACE
    }
    private var sampleLens: String? = null
    private var sampleAt: Long? = null
    private var intervalMs: Long? = null
    private var measured = 0
    private val history = LightScopeHistory()
    private var historyMode = true
    private val graph = LightScopeChart(context, cyan, amber).apply { tag = "tool03_scope_histogram" }
    private var reference: LightScopeState? = null
    private val chartCaption = label(11f, muted)
    private val historyTab = button("Live history", "tool03_scope_history") { selectScope(true) }
    private val histogramTab = button("Luminance A/B", "tool03_scope_ab") { selectScope(false) }
    private val hold = button("Hold as reference A", "tool03_scope_hold") {
        val reading = camera.lightScopeState()
        if (reading.sample != null && reading.lens == sampleLens && measured >= 3) reference = reading
        bind(reading)
    }
    private val clear = button("Clear A", "tool03_scope_clear") {
        reference = null
        bind(camera.lightScopeState())
    }
    private val copy = button("Copy readings", "tool03_scope_copy") {
        val held = reference?.sample?.let { "A  Mean ${it.meanLuma} / 255  ·  Near black ${it.shadowPct}%  ·  Near white ${it.highlightPct}%\n" }.orEmpty()
        val report = "Light Scope\n${status.text}\n$held${live.text}\n${delta.text}".trimEnd()
        camera.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("Light Scope readings", report))
    }
    private val refresh = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if (isShown) bind(camera.lightScopeState())
            postDelayed(this, 400)
        }
    }

    init {
        orientation = VERTICAL
        setPadding(dp(10), dp(6), dp(10), dp(8))
        background = plate(ink)
        val header = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(label(20f, Color.WHITE).apply {
                text = "Light Scope"
                setTypeface(typeface, Typeface.BOLD)
            }, LayoutParams(0, -2, 1f))
            addView(button("Done", "tool03_scope_done", close))
        }
        addView(header)
        addRow(this, status)
        addRow(this, phases)
        val modeControls = LinearLayout(context)
        modeControls.addView(historyTab, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        modeControls.addView(histogramTab, LayoutParams(0, -2, 1f))
        addRow(graphColumn, modeControls)
        graphColumn.addView(graph, LayoutParams(-1, dp(158)))
        addRow(graphColumn, chartCaption)
        addRow(readings, live)
        addRow(readings, delta)
        addRow(readings, hold)
        val actions = LinearLayout(context)
        actions.addView(clear, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        actions.addView(copy, LayoutParams(0, -2, 1f))
        addRow(readings, actions)
        addView(columns)
        setWide(false)
        selectScope(true)
    }

    private fun selectScope(showHistory: Boolean) {
        historyMode = showHistory
        historyTab.isSelected = showHistory
        histogramTab.isSelected = !showHistory
        historyTab.background = plate(if (showHistory) line else panel)
        histogramTab.background = plate(if (showHistory) panel else line)
        bind(camera.lightScopeState())
    }

    fun setWide(wide: Boolean) {
        if (columns.childCount != 0 && (columns.orientation == HORIZONTAL) == wide) return
        columns.removeAllViews()
        columns.orientation = if (wide) HORIZONTAL else VERTICAL
        if (wide) {
            columns.addView(graphColumn, LayoutParams(0, -2, 1f).apply { marginEnd = dp(10) })
            columns.addView(readings, LayoutParams(0, -2, 1f))
        } else {
            addRow(columns, graphColumn)
            addRow(columns, readings)
        }
        columns.tag = if (wide) "tool03_layout_wide" else "tool03_layout_compact"
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh.run()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(refresh)
        super.onDetachedFromWindow()
    }

    private fun bind(reading: LightScopeState) {
        val sample = reading.sample
        if (reading.lens != sampleLens || sample == null) {
            sampleLens = reading.lens
            measured = 0
            sampleAt = null
            intervalMs = null
            history.clear()
        }
        val previousAt = sampleAt
        if (sample != null && sample.timestampMs != previousAt) {
            intervalMs = previousAt?.let { (sample.timestampMs - it).takeIf { gap -> gap > 0 } }
            sampleAt = sample.timestampMs
            measured++
            history.add(sample.timestampMs, sample.histogram)
        }
        val held = reference
        val baseline = held?.sample
        status.show(reading.status)
        val phase = when {
            sample == null -> "Awaiting frame"
            measured == 1 -> "Reading luminance"
            measured == 2 -> "Checking the live signal"
            baseline != null && reading.lens == held?.lens -> "Comparing A with live B"
            else -> "Measuring live B"
        }
        phases.show(buildString {
            append(phase)
            append("\nPreview  ${if (reading.lens != null) "lens linked" else "waiting"}")
            append("\nLuma     ${if (sample == null) "waiting" else "${sample.histogram.sum()} samples · ${LightScopeHistogram.BIN_COUNT} bins"}")
            append("\nFrames   $measured")
            intervalMs?.let { append("  ·  ${it} ms interval") }
            append("\nCompare  ${if (baseline == null) "waiting for A" else "A held"}")
        })
        val liveLevels = sample?.let { LightScopeHistogram.levels(it.histogram) }
        val heldLevels = baseline?.let { LightScopeHistogram.levels(it.histogram) }
        live.show(sample?.let {
            buildString {
                append("B  Mean ${it.meanLuma} / 255  ·  Centre ${it.centerLuma} / 255")
                liveLevels?.let { levels ->
                    append("\nP10 ${levels.shadows}  ·  P50 ${levels.midtones}  ·  P90 ${levels.highlights}")
                }
                append("\nNear black ${it.shadowPct}%  ·  Near white ${it.highlightPct}%")
            }
        } ?: "No live reading")
        delta.show(when {
            baseline == null -> "Hold A to compare a lighting change."
            sample == null -> "A held  ·  waiting for B"
            reading.lens != held?.lens -> "A is from a different lens. Hold a new A on this lens."
            else -> buildString {
                append(String.format(Locale.US, "B − A  Mean %+d / 255", sample.meanLuma - baseline.meanLuma))
                if (liveLevels != null && heldLevels != null) append(String.format(
                    Locale.US, "  ·  Midtones %+d", liveLevels.midtones - heldLevels.midtones,
                ))
                append(String.format(Locale.US, "\nNear black %+d pp  ·  Near white %+d pp",
                    sample.shadowPct - baseline.shadowPct, sample.highlightPct - baseline.highlightPct))
            }
        })
        if (historyMode) {
            val slices = history.readings()
            chartCaption.show("Cyan · newest  /  Gold · median  /  ${slices.size} frames")
            graph.bindHistory(slices)
        } else {
            chartCaption.show("━ Live B     ┄ Reference A")
            graph.bind(sample?.histogram.orEmpty(), baseline?.histogram.orEmpty())
        }
        hold.isEnabled = sample != null && measured >= 3
        hold.show(if (held == null) "Hold as reference A" else "Replace reference A")
        clear.isEnabled = held != null
        copy.isEnabled = sample != null || baseline != null
    }

    private fun column() = LinearLayout(context).apply { orientation = VERTICAL }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
    private fun addRow(parent: LinearLayout, view: View) {
        parent.addView(view, LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
    }
    private fun TextView.show(next: String) {
        if (text.toString() != next) text = next
    }
    private fun label(size: Float, color: Int, id: String? = null) = TextView(context).apply {
        textSize = size
        setTextColor(color)
        tag = id
    }
    private fun button(title: String, id: String, click: () -> Unit) = Button(context).apply {
        text = title
        tag = id
        textSize = 12f
        isAllCaps = false
        minHeight = dp(48)
        minimumHeight = minHeight
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(6), 0, dp(6), 0)
        setTextColor(Color.WHITE)
        background = plate(panel)
        setOnClickListener { WorkflowTouch.action(this); click() }
    }
    private fun plate(color: Int) = GradientDrawable().apply {
        setColor(color)
        setStroke(dp(1), line)
        cornerRadius = dp(9).toFloat()
    }
}

private class LightScopeChart(
    context: Context,
    private val liveColor: Int,
    private val referenceColor: Int,
) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10 * resources.displayMetrics.scaledDensity
        typeface = Typeface.MONOSPACE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val line = Path()
    private val fill = Path()
    private val referenceDash = DashPathEffect(floatArrayOf(4 * density, 3 * density), 0f)
    private var liveBins = emptyList<Int>()
    private var heldBins = emptyList<Int>()
    private var live = emptyList<Float>()
    private var reference = emptyList<Float>()
    private var history: List<LightScopeHistory.Slice>? = null

    fun bindHistory(slices: List<LightScopeHistory.Slice>) {
        if (history == slices) return
        history = slices
        contentDescription = if (slices.isEmpty()) "Waiting for luminance history"
            else "Live luminance history, ${slices.size} frame samples"
        invalidate()
    }

    fun bind(liveCounts: List<Int>, heldCounts: List<Int>) {
        if (history == null && liveCounts == liveBins && heldCounts == heldBins && contentDescription != null) return
        history = null
        liveBins = liveCounts
        heldBins = heldCounts
        live = LightScopeHistogram.fractions(liveCounts)
        reference = LightScopeHistogram.fractions(heldCounts)
        contentDescription = when {
            live.isNotEmpty() && reference.isNotEmpty() -> "Live and reference brightness histograms"
            live.isNotEmpty() -> "Live brightness histogram"
            reference.isNotEmpty() -> "Reference brightness histogram"
            else -> "Waiting for brightness readings"
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val textHeight = paint.fontMetrics.let { it.descent - it.ascent }
        val border = 4 * density
        val left = 11 * density
        val right = width - 11 * density
        val top = textHeight + 9 * density
        val bottom = height - textHeight - 9 * density
        if (right <= left || bottom <= top) return
        val plotWidth = right - left
        val plotHeight = bottom - top

        paint.style = Paint.Style.FILL
        paint.color = 0xFF0A121D.toInt()
        canvas.drawRoundRect(border, border, width - border, height - border, 8 * density, 8 * density, paint)
        val slices = history
        if (slices != null) {
            drawHistory(canvas, slices, left, top, right, bottom)
            return
        }
        paint.color = 0x153FB5ED
        val low = left + plotWidth * (LightScopeHistogram.NEAR_BLACK_MAX + 1) / 256f
        canvas.drawRect(left, top, low, bottom, paint)
        paint.color = 0x22F1AD68
        val high = left + plotWidth * LightScopeHistogram.NEAR_WHITE_MIN / 256f
        canvas.drawRect(high, top, right, bottom, paint)

        paint.color = 0x405A6D83
        paint.strokeWidth = density * .65f
        for (division in 0..4) {
            val x = left + plotWidth * division / 4f
            val y = top + plotHeight * division / 4f
            canvas.drawLine(x, top, x, bottom, paint)
            canvas.drawLine(left, y, right, y, paint)
        }

        val peak = maxOf(live.maxOrNull() ?: 0f, reference.maxOrNull() ?: 0f)
        if (peak > 0f) {
            val scalePercent = ceil(peak * 20f).toInt() * 5
            val displayScale = scalePercent / 100f
            drawTrace(canvas, live, left, top, right, bottom, displayScale, false)
            drawTrace(canvas, reference, left, top, right, bottom, displayScale, true)
            paint.color = 0xFFB3C3D1.toInt()
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("$scalePercent% / bin", right, top - 4 * density, paint)
        }

        drawAxis(canvas, left, right, bottom)
    }

    private fun drawAxis(canvas: Canvas, left: Float, right: Float, bottom: Float) {
        paint.color = 0xFFB3C3D1.toInt()
        val plotWidth = right - left
        val axisBaseline = bottom + 4 * density - paint.ascent()
        for ((index, level) in listOf(0, 64, 128, 192, 255).withIndex()) {
            paint.textAlign = when (index) {
                0 -> Paint.Align.LEFT
                4 -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            canvas.drawText(level.toString(), left + plotWidth * index / 4f, axisBaseline, paint)
        }
    }

    private fun drawHistory(
        canvas: Canvas, slices: List<LightScopeHistory.Slice>,
        left: Float, top: Float, right: Float, bottom: Float,
    ) {
        val peak = slices.maxOfOrNull { it.bins.maxOrNull() ?: 0f } ?: 0f
        if (peak <= 0f) {
            drawAxis(canvas, left, right, bottom)
            return
        }
        val plotHeight = bottom - top
        val depth = plotHeight * .58f
        val height = plotHeight - depth
        val latestAt = slices.last().at
        val span = latestAt - slices.first().at
        paint.color = 0x405A6D83
        paint.strokeWidth = density * .65f
        for (tick in 0..4) {
            val x = left + (right - left) * tick / 4f
            canvas.drawLine(x, top + height, x, bottom, paint)
        }
        for (slice in slices) {
            val age = (latestAt - slice.at) / LightScopeHistory.WINDOW_MS.toFloat()
            val baseline = bottom - depth * age
            val newest = slice === slices.last()
            line.reset()
            slice.bins.forEachIndexed { index, value ->
                val x = left + (right - left) * index / slice.bins.lastIndex
                val y = baseline - height * (value / peak)
                if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
            }
            fill.set(line)
            fill.lineTo(right, baseline)
            fill.lineTo(left, baseline)
            fill.close()
            paint.style = Paint.Style.FILL
            paint.color = if (newest) 0x553BB5DC else 0xB015293C.toInt()
            canvas.drawPath(fill, paint)
            paint.style = Paint.Style.STROKE
            paint.color = if (newest) liveColor else 0x9976A6C8.toInt()
            paint.strokeWidth = density * if (newest) 1.6f else .8f
            canvas.drawPath(line, paint)
            val midtoneBin = LightScopeHistogram.bin(slice.midtone)
            val x = left + (right - left) * midtoneBin / slice.bins.lastIndex
            val y = baseline - height * slice.bins[midtoneBin] / peak
            paint.style = Paint.Style.FILL
            paint.color = referenceColor
            canvas.drawCircle(x, y, density * if (newest) 2.4f else 1.4f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.RIGHT
        paint.color = 0xFFB3C3D1.toInt()
        canvas.drawText(String.format(Locale.US, "%.1f s captured", span / 1000.0), right, top - 4 * density, paint)
        drawAxis(canvas, left, right, bottom)
    }

    private fun drawTrace(
        canvas: Canvas, bins: List<Float>,
        left: Float, top: Float, right: Float, bottom: Float,
        scale: Float, held: Boolean,
    ) {
        if (bins.isEmpty()) return
        line.reset()
        bins.forEachIndexed { index, value ->
            val x = left + (right - left) * index / bins.lastIndex
            val y = bottom - (bottom - top) * (value / scale).coerceIn(0f, 1f)
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        if (!held) {
            fill.set(line)
            fill.lineTo(right, bottom)
            fill.lineTo(left, bottom)
            fill.close()
            paint.style = Paint.Style.FILL
            paint.color = 0x62CBDFF2.toInt()
            canvas.drawPath(fill, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.color = if (held) referenceColor else liveColor
        paint.strokeWidth = density * if (held) 1f else 1.4f
        paint.pathEffect = if (held) referenceDash else null
        canvas.drawPath(line, paint)
        paint.pathEffect = null
        paint.style = Paint.Style.FILL
    }
}
