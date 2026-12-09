package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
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

    fun fractions(counts: List<Int>): List<Float> {
        if (counts.size != BIN_COUNT || counts.any { it < 0 }) return emptyList()
        val total = counts.sumOf(Int::toLong)
        if (total == 0L) return emptyList()
        return counts.map { it.toFloat() / total }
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
    private val graph = LightScopeChart(context, amber).apply { tag = "tool03_scope_histogram" }
    private var reference: LightScopeState? = null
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
        addRow(graphColumn, label(14f, Color.WHITE).apply { text = "Luminance" })
        graphColumn.addView(graph, LayoutParams(-1, dp(158)))
        val legend = LinearLayout(context)
        legend.addView(label(11f, Color.WHITE).apply { text = "━ Live B" }, LayoutParams(0, -2, 1f))
        legend.addView(label(11f, amber).apply { text = "┄ Reference A" }, LayoutParams(0, -2, 1f))
        addRow(graphColumn, legend)
        addRow(readings, live)
        addRow(readings, delta)
        addRow(readings, hold)
        val actions = LinearLayout(context)
        actions.addView(clear, LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        actions.addView(copy, LayoutParams(0, -2, 1f))
        addRow(readings, actions)
        addView(columns)
        setWide(false)
        bind(LightScopeState("Waiting for live preview"))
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
        }
        val previousAt = sampleAt
        if (sample != null && sample.timestampMs != previousAt) {
            intervalMs = previousAt?.let { (sample.timestampMs - it).takeIf { gap -> gap > 0 } }
            sampleAt = sample.timestampMs
            measured++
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
        live.show(sample?.let {
            "B  Mean ${it.meanLuma} / 255  ·  Centre ${it.centerLuma} / 255\n" +
                "Near black ${it.shadowPct}%  ·  Near white ${it.highlightPct}%"
        } ?: "No live reading")
        delta.show(when {
            baseline == null -> "Hold A to compare a lighting change."
            sample == null -> "A held  ·  waiting for B"
            reading.lens != held?.lens -> "A is from a different lens. Hold a new A on this lens."
            else -> String.format(
                Locale.US, "B − A  Mean %+d / 255\nNear black %+d pp  ·  Near white %+d pp",
                sample.meanLuma - baseline.meanLuma, sample.shadowPct - baseline.shadowPct,
                sample.highlightPct - baseline.highlightPct,
            )
        })
        graph.bind(sample?.histogram.orEmpty(), baseline?.histogram.orEmpty())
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

private class LightScopeChart(context: Context, private val referenceColor: Int) : View(context) {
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
    private var liveFill: LinearGradient? = null

    fun bind(liveCounts: List<Int>, heldCounts: List<Int>) {
        if (liveCounts == liveBins && heldCounts == heldBins && contentDescription != null) return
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

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        liveFill = if (h > 0) LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            0xC0CBDFF2.toInt(), 0x0AC1D6E9, Shader.TileMode.CLAMP,
        ) else null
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

        paint.color = 0xFFB3C3D1.toInt()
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
            paint.shader = liveFill
            canvas.drawPath(fill, paint)
            paint.shader = null
        }
        paint.style = Paint.Style.STROKE
        paint.color = if (held) referenceColor else 0xFFECF3FA.toInt()
        paint.strokeWidth = density * if (held) 1f else 1.4f
        paint.pathEffect = if (held) referenceDash else null
        canvas.drawPath(line, paint)
        paint.pathEffect = null
        paint.style = Paint.Style.FILL
    }
}
