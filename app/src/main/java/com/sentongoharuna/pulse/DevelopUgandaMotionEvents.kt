package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.ln

/**
 * Frame-derived ON/OFF events. The log-contrast reference follows the approach
 * described by SensorsINI v2e and the Metavision frame-to-event documentation.
 */
internal class DevelopUgandaContrastEvents(private val size: Int) {
    private val reference = FloatArray(size)
    private val logIntensity = FloatArray(256) { ln(1f + it) }
    private var initialized = false

    fun reset() { initialized = false }

    fun update(luma: IntArray, threshold: Float, output: ByteArray) {
        require(luma.size == size && output.size == size && threshold > 0f)
        for (i in luma.indices) {
            val current = logIntensity[luma[i].coerceIn(0, 255)]
            val delta = current - reference[i]
            output[i] = when {
                !initialized -> 0
                delta >= threshold -> 1
                delta <= -threshold -> -1
                else -> 0
            }.toByte()
            if (!initialized || output[i].toInt() != 0) reference[i] = current
        }
        initialized = true
    }
}

internal class DevelopUgandaMotionEventsView(context: Context) : View(context) {
    private val columns = MotionHistory.COLS
    private val rows = MotionHistory.ROWS
    private val luma = IntArray(columns * rows)
    private val changes = ByteArray(luma.size)
    val history = MotionHistory()
    private val engine = DevelopUgandaContrastEvents(luma.size)
    private val marker = Paint().apply { alpha = 190 }
    private val clearExpired = Runnable {
        clearEvents()
    }

    var sensitivity = "OFF"
        private set
    var polarity = "BOTH"
        private set
    private var up = 0
    private var down = 0
    private var sampled = false

    init {
        tag = "tool04_event_overlay"
        visibility = GONE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun configure(nextSensitivity: String = sensitivity, nextPolarity: String = polarity) {
        val changed = nextSensitivity != sensitivity
        sensitivity = nextSensitivity
        polarity = nextPolarity
        if (changed) reset() else invalidate()
    }

    fun reset() {
        removeCallbacks(clearExpired)
        engine.reset()
        clearEvents()
        visibility = if (sensitivity == "OFF") GONE else VISIBLE
    }

    private fun clearEvents() {
        history.clear()
        engine.reset()
        changes.fill(0)
        up = 0
        down = 0
        sampled = false
        invalidate()
    }

    fun readout(): String = when {
        sensitivity == "OFF" -> "MOTION EVENTS OFF"
        !sampled -> "WAITING FOR PREVIEW SAMPLES"
        else -> "BRIGHTER +$up  •  DARKER −$down CELLS"
    }

    fun submitFrame(bitmap: Bitmap) {
        val threshold = when (sensitivity) {
            "SUBTLE" -> 0.16f
            "BALANCED" -> 0.28f
            "LARGE" -> 0.45f
            else -> return
        }
        if (bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return
        for (y in 0 until rows) {
            val srcY = ((2 * y + 1) * bitmap.height) / (2 * rows)
            for (x in 0 until columns) {
                val srcX = ((2 * x + 1) * bitmap.width) / (2 * columns)
                val pixel = bitmap.getPixel(srcX, srcY)
                luma[y * columns + x] =
                    (54 * Color.red(pixel) + 183 * Color.green(pixel) + 19 * Color.blue(pixel)) shr 8
            }
        }
        val now = SystemClock.uptimeMillis()
        if (history.latest >= 0L && now - history.latest > 1500L) engine.reset()
        engine.update(luma, threshold, changes)
        history.add(now, changes)
        up = changes.count { it > 0 }
        down = changes.count { it < 0 }
        sampled = true
        removeCallbacks(clearExpired)
        postDelayed(clearExpired, 1500L)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dx = width.toFloat() / columns
        val dy = height.toFloat() / rows
        val radius = minOf(dx, dy) * 0.29f
        changes.forEachIndexed { i, event ->
            if (event > 0 && polarity != "DARKER") {
                marker.color = 0xC066DCFF.toInt()
            } else if (event < 0 && polarity != "BRIGHTER") {
                marker.color = 0xC0FF9E42.toInt()
            } else {
                return@forEachIndexed
            }
            canvas.drawCircle((i % columns + 0.5f) * dx, (i / columns + 0.5f) * dy, radius, marker)
        }
    }
}
