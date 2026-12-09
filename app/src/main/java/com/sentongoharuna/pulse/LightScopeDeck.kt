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
import kotlin.math.sqrt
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
    data class Slice(val at: Long, val bins: List<Float>, val levels: LightScopeHistogram.Levels) {
        val midtone get() = levels.midtones
    }

    private val slices = ArrayDeque<Slice>()

    fun clear() = slices.clear()

    fun add(at: Long, counts: List<Int>) {
        val last = slices.lastOrNull()
        if (last != null && at < last.at) clear()
        while (slices.firstOrNull()?.let { at - it.at > WINDOW_MS } == true) slices.removeFirst()
        if (slices.lastOrNull()?.let { at - it.at < MIN_INTERVAL_MS } == true) return
        val bins = LightScopeHistogram.fractions(counts)
        val levels = LightScopeHistogram.levels(counts) ?: return
        slices.addLast(Slice(at, bins, levels))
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
    private val ink = 0xFF07121A.toInt()
    private val panel = 0xFF0F222B.toInt()
    private val line = 0xFF335666.toInt()
    private val cyan = 0xFF52E8E3.toInt()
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
    private var scopeMode = ScopeMode.SURFACE
    private val graph = LightScopeChart(context, cyan, amber).apply { tag = "tool03_scope_histogram" }
    private var reference: LightScopeState? = null
    private val chartCaption = label(11f, muted)
    private val historyTab = button("Surface", "tool03_scope_history") { selectScope(ScopeMode.SURFACE) }
    private val trailsTab = button("Trails", "tool03_scope_trails") { selectScope(ScopeMode.TRAILS) }
    private val histogramTab = button("A/B", "tool03_scope_ab") { selectScope(ScopeMode.COMPARE) }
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

        val modeControls = LinearLayout(context)
        modeControls.addView(historyTab, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        modeControls.addView(trailsTab, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        modeControls.addView(histogramTab, LayoutParams(0, -2, 1f))
        addRow(graphColumn, modeControls)
        graphColumn.addView(graph, LayoutParams(-1, dp(338)))
        addRow(graphColumn, chartCaption)
        addRow(readings, live)
        addRow(readings, delta)
        addRow(readings, hold)
        val actions = LinearLayout(context)
        actions.addView(clear, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        actions.addView(copy, LayoutParams(0, -2, 1f))
        addRow(readings, actions)
        addRow(readings, phases)
        addView(columns)
        setWide(false)
        selectScope(ScopeMode.SURFACE)
    }

    private fun selectScope(mode: ScopeMode) {
        scopeMode = mode
        for ((tab, choice) in listOf(historyTab to ScopeMode.SURFACE, trailsTab to ScopeMode.TRAILS,
                histogramTab to ScopeMode.COMPARE)) {
            tab.isSelected = choice == mode
            tab.background = plate(if (tab.isSelected) 0xFF21434A.toInt() else ink)
            tab.setTextColor(if (tab.isSelected) cyan else muted)
        }
        bind(camera.lightScopeState())
    }

    fun setWide(wide: Boolean) {
        if (columns.childCount != 0 && (columns.orientation == HORIZONTAL) == wide) return
        columns.removeAllViews()
        columns.orientation = if (wide) HORIZONTAL else VERTICAL
        if (wide) {
            columns.addView(graphColumn, LayoutParams(0, -2, 2.2f).apply { marginEnd = dp(12) })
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
        if (scopeMode != ScopeMode.COMPARE) {
            val slices = history.readings()
            chartCaption.show(if (scopeMode == ScopeMode.TRAILS) "P10 shadows   ·   P50 midtones   ·   P90 highlights"
                else "Brightness 0–255   ·   Depth = time   ·   Height = √ frequency")
            graph.bindHistory(slices, scopeMode)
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

private enum class ScopeMode { SURFACE, TRAILS, COMPARE }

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

    private var mode = ScopeMode.SURFACE

    fun bindHistory(slices: List<LightScopeHistory.Slice>, nextMode: ScopeMode) {
        if (history == slices && mode == nextMode) return
        mode = nextMode
        history = slices
        contentDescription = if (slices.isEmpty()) "Waiting for luminance history"
            else if (mode == ScopeMode.TRAILS) "Live percentile trails, ${slices.size} frame samples"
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
        paint.color = 0xFF07131D.toInt()
        canvas.drawRoundRect(border, border, width - border, height - border, 8 * density, 8 * density, paint)
        val slices = history
        if (slices != null) {
            if (mode == ScopeMode.TRAILS) drawTrails(canvas, slices, left, top, right, bottom)
            else drawHistory(canvas, slices, left, top, right, bottom)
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

    private fun caption(canvas: Canvas, text: String, x: Float, y: Float, color: Int, align: Paint.Align) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textAlign = align
        canvas.drawText(text, x, y, paint)
    }

    private val rock = intArrayOf(0xFF273B4C.toInt(), 0xFF457178.toInt(), 0xFF8DACA0.toInt(),
        0xFFE6D6A8.toInt(), 0xFFF0BE86.toInt(), 0xFFCA7255.toInt(), 0xFF964442.toInt())

    private fun mineral(height: Float, light: Float): Int {
        val position = height.coerceIn(0f, 1f) * (rock.size - 1)
        val i = position.toInt()
        val a = rock[i]
        val b = rock[minOf(i + 1, rock.lastIndex)]
        fun channel(a: Int, b: Int) = ((a + (b - a) * (position - i)) * light).roundToInt().coerceIn(0, 255)
        return Color.rgb(channel(Color.red(a), Color.red(b)), channel(Color.green(a), Color.green(b)),
            channel(Color.blue(a), Color.blue(b)))
    }

    private fun face(canvas: Canvas, x0: Float, y0: Float, x1: Float, y1: Float,
                     x2: Float, y2: Float, x3: Float, y3: Float, color: Int) {
        fill.reset()
        fill.moveTo(x0, y0); fill.lineTo(x1, y1); fill.lineTo(x2, y2); fill.lineTo(x3, y3); fill.close()
        paint.color = color
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeWidth = .45f * density
        canvas.drawPath(fill, paint)
        paint.style = Paint.Style.FILL
    }

    // Monotone cubic interpolation passes through every measured bin, including exact zeros.
    // A local maximum has a horizontal tangent, so a drawn crest cannot exceed its measurement.
    private fun ridge(slice: LightScopeHistory.Slice, peak: Float, subdivisions: Int): FloatArray {
        val measured = FloatArray(slice.bins.size) { sqrt(slice.bins[it] / peak) }
        val slopes = FloatArray(measured.size)
        slopes[0] = measured[1] - measured[0]
        slopes[slopes.lastIndex] = measured.last() - measured[measured.lastIndex - 1]
        for (i in 1 until measured.lastIndex) {
            val left = measured[i] - measured[i - 1]
            val right = measured[i + 1] - measured[i]
            if (left * right > 0f) slopes[i] = 2f * left * right / (left + right)
        }
        return FloatArray(measured.lastIndex * subdivisions + 1) { index ->
            val bin = index / subdivisions
            val step = index % subdivisions
            if (step == 0) measured[bin] else {
                val t = step.toFloat() / subdivisions
                val u = 1f - t
                u * u * ((1f + 2f * t) * measured[bin] + t * slopes[bin]) +
                    t * t * ((3f - 2f * t) * measured[bin + 1] - u * slopes[bin + 1])
            }
        }
    }

    private fun drawHistory(canvas: Canvas, slices: List<LightScopeHistory.Slice>,
                            left: Float, top: Float, right: Float, bottom: Float) {
        val latest = slices.lastOrNull() ?: return
        val peak = slices.maxOf { it.bins.maxOrNull() ?: 0f }
        if (peak <= 0f) return
        val w = right - left
        val h = bottom - top
        val lift = h * .57f
        val span = (latest.at - slices.first().at).coerceAtLeast(1L)
        fun age(s: LightScopeHistory.Slice) = (latest.at - s.at).toFloat() / span
        fun x(bin: Int, a: Float) = left + w * (.025f + .77f * bin / (LightScopeHistogram.BIN_COUNT - 1) + .18f * a)
        fun base(bin: Int, a: Float) = bottom - h * (.045f + .12f * bin / (LightScopeHistogram.BIN_COUNT - 1) + .26f * a)
        fun level(s: LightScopeHistory.Slice, b: Int) = sqrt(s.bins[b] / peak)
        fun y(s: LightScopeHistory.Slice, b: Int, a: Float) = base(b, a) - lift * level(s, b)
        val lastBin = latest.bins.lastIndex
        val subdivisions = 3
        val profiles = slices.map { ridge(it, peak, subdivisions) }
        fun sampleX(point: Int, a: Float) = left + w * (.025f + .77f * point / (lastBin * subdivisions) + .18f * a)
        fun sampleBase(point: Int, a: Float) = bottom - h * (.045f + .12f * point / (lastBin * subdivisions) + .26f * a)
        fun sampleY(profile: FloatArray, point: Int, a: Float) = sampleBase(point, a) - lift * profile[point]
        paint.color = 0x334D7481
        paint.strokeWidth = density * .55f
        for (bin in 0..lastBin step 8) canvas.drawLine(x(bin, 0f), base(bin, 0f), x(bin, 1f), base(bin, 1f), paint)
        for (i in 1 until slices.size) {
            val back = slices[i - 1]
            val front = slices[i]
            val a = age(back)
            val b = age(front)
            val backProfile = profiles[i - 1]
            val frontProfile = profiles[i]
            for (j in 0 until frontProfile.lastIndex) {
                val l = frontProfile[j]
                val r = frontProfile[j + 1]
                val elevation = (l + r + backProfile[j] + backProfile[j + 1]) / 4f
                val illumination = (.91f + (r - l) * .48f + a * .09f).coerceIn(.56f, 1.17f)
                face(canvas, sampleX(j, a), sampleY(backProfile, j, a), sampleX(j+1, a), sampleY(backProfile, j+1, a),
                    sampleX(j+1, b), sampleY(frontProfile, j+1, b), sampleX(j, b), sampleY(frontProfile, j, b),
                    mineral(elevation, illumination))
            }
            // Trace each measured time slice over its lit faces, before the next slice occludes it.
            line.reset()
            line.moveTo(sampleX(0, b), sampleY(frontProfile, 0, b))
            for (j in 1..frontProfile.lastIndex) line.lineTo(sampleX(j, b), sampleY(frontProfile, j, b))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density * .85f
            paint.color = 0x78D1E6D8
            canvas.drawPath(line, paint)
            paint.style = Paint.Style.FILL
        }
        // Shade bands as fractions of the latest ridge, keeping every outer bin height exact.
        val strata = 12
        val frontProfile = profiles.last()
        for (j in 0 until frontProfile.lastIndex) {
            val l = frontProfile[j]
            val r = frontProfile[j + 1]
            if (l == 0f && r == 0f) continue
            for (band in 0 until strata) {
                val low = band.toFloat() / strata
                val high = (band + 1f) / strata
                val light = (.96f + (r - l) * .36f - if (band % 3 == 0) .13f else 0f).coerceIn(.62f, 1.14f)
                face(canvas, sampleX(j, 0f), sampleBase(j, 0f) - lift * l * low,
                    sampleX(j + 1, 0f), sampleBase(j + 1, 0f) - lift * r * low,
                    sampleX(j + 1, 0f), sampleBase(j + 1, 0f) - lift * r * high,
                    sampleX(j, 0f), sampleBase(j, 0f) - lift * l * high, mineral((low + high) * .5f, light))
            }
        }
        line.reset()
        line.moveTo(sampleX(0, 0f), sampleY(frontProfile, 0, 0f))
        for (j in 1..frontProfile.lastIndex) line.lineTo(sampleX(j, 0f), sampleY(frontProfile, j, 0f))
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * 1.3f
        paint.color = 0xFFFFE5B3.toInt()
        canvas.drawPath(line, paint)
        // Place depth pins only on separate, measured local maxima of the back ridge.
        val rear = slices.first()
        val maxima = (1 until lastBin).filter { j ->
            rear.bins[j] > rear.bins[j - 1] && rear.bins[j] >= rear.bins[j + 1] && level(rear, j) > .15f
        }.sortedByDescending { rear.bins[it] }
        val pinned = ArrayList<Int>(3)
        for (j in maxima) {
            if (pinned.any { kotlin.math.abs(it - j) < 9 }) continue
            val a = age(rear)
            val px = x(j, a)
            val py = y(rear, j, a)
            val tip = maxOf(top + 18 * density, py - h * .09f)
            paint.style = Paint.Style.FILL
            paint.color = 0xAAA6C4BF.toInt()
            paint.strokeWidth = density * .7f
            canvas.drawLine(px, py, px, tip, paint)
            canvas.drawCircle(px, tip, 2 * density, paint)
            pinned.add(j)
            if (pinned.size == 3) break
        }
        val peakBin = latest.bins.indices.maxByOrNull { latest.bins[it] } ?: 0
        val px = x(peakBin,0f)
        val py = y(latest,peakBin,0f)
        val pin = maxOf(top + 15*density, py - h * .19f)
        paint.color = referenceColor
        canvas.drawLine(px,py,px,pin,paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(px,pin,2.6f*density,paint)
        caption(canvas, "Peak Y " + (peakBin * 4 + 1), px, pin-6*density, referenceColor,
            if (peakBin > 32) Paint.Align.RIGHT else Paint.Align.LEFT)
        caption(canvas, String.format(Locale.US, "%.1f s  /  %d frames", (latest.at-slices.first().at)/1000.0, slices.size),
            left, top, 0xFFB9D4D8.toInt(), Paint.Align.LEFT)
        for (bin in listOf(0, 16, 32, 48, 63)) {
            caption(canvas, (if (bin == 63) 255 else bin * 4).toString(), x(bin,0f), base(bin,0f)+12*density,
                0xFFB9D4D8.toInt(), Paint.Align.CENTER)
        }
    }

    private fun drawTrails(canvas: Canvas, slices: List<LightScopeHistory.Slice>,
                           left: Float, top: Float, right: Float, bottom: Float) {
        val latest = slices.lastOrNull() ?: return
        val span = (latest.at - slices.first().at).coerceAtLeast(1L)
        val start = left + 20*density
        val end = right - 8*density
        fun x(s: LightScopeHistory.Slice) = end - (end-start) * (latest.at - s.at).toFloat()/span
        val low = ((slices.minOf { it.levels.shadows } - 12).coerceAtLeast(0) / 16) * 16
        val high = (((slices.maxOf { it.levels.highlights } + 27) / 16) * 16).coerceAtMost(255)
        fun y(v: Int) = bottom - (bottom-top) * (v - low) / (high - low)
        for (tick in 0..4) {
            val level = low + (high - low) * tick / 4
            caption(canvas, level.toString(), start-4*density,y(level),0xFF879EA6.toInt(),Paint.Align.RIGHT)
            paint.color = 0x333B5D67
            paint.strokeWidth = .6f*density
            canvas.drawLine(start,y(level),end,y(level),paint)
        }
        fill.reset()
        fill.moveTo(x(slices.first()), bottom)
        for (s in slices) fill.lineTo(x(s), y(s.levels.midtones))
        fill.lineTo(x(latest), bottom)
        fill.close()
        paint.style = Paint.Style.FILL
        paint.color = 0x193A989D
        canvas.drawPath(fill, paint)
        // Each vertical strand is the P10–P90 interval of one measured camera frame.
        for (s in slices) {
            val px = x(s)
            paint.color = 0x5559B9BF
            paint.strokeWidth = .7f * density
            canvas.drawLine(px, y(s.levels.shadows), px, y(s.levels.highlights), paint)
            for (part in 1..6) {
                val level = s.levels.shadows + (s.levels.highlights - s.levels.shadows) * part / 7
                canvas.drawCircle(px, y(level), density * .9f, paint)
            }
        }
        fun trail(color: Int, read: (LightScopeHistogram.Levels) -> Int) {
            line.reset()
            slices.forEachIndexed { i, s ->
                if (i == 0) line.moveTo(x(s),y(read(s.levels))) else line.lineTo(x(s),y(read(s.levels)))
            }
            paint.style = Paint.Style.STROKE
            for ((alpha, weight) in listOf(28 to 7f, 75 to 3.3f, 255 to 1.4f)) {
                paint.color = color
                paint.alpha = alpha
                paint.strokeWidth = density * weight
                canvas.drawPath(line, paint)
            }
            paint.style = Paint.Style.FILL
            for (s in slices) canvas.drawCircle(x(s), y(read(s.levels)), 1.5f*density, paint)
            canvas.drawCircle(x(latest), y(read(latest.levels)), 3*density, paint)
        }
        trail(0xFF5EADD8.toInt()) { it.shadows }
        trail(liveColor) { it.midtones }
        trail(referenceColor) { it.highlights }
        caption(canvas,"P50  ${latest.midtone}",start, top-3*density,liveColor,Paint.Align.LEFT)
        caption(canvas,String.format(Locale.US,"%.1f s ago",span/1000.0),start,bottom+13*density,0xFF9EBAC2.toInt(),Paint.Align.LEFT)
        caption(canvas,"Now",end,bottom+13*density,0xFF9EBAC2.toInt(),Paint.Align.RIGHT)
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
