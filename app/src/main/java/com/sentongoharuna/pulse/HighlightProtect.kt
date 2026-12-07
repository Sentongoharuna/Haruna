package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

/** Samples the displayed camera picture, before viewfinder graphics. No sensor range is assumed. */
internal class HighlightMap : Drawable() {
    private val zones = Path()
    private val stripes = Paint().apply { color = 0xd8ffbd48.toInt() }
    private var columns = 1
    private var rows = 1
    data class Reading(val bright: Int, val channel: Int, val count: Int) {
        fun percent(samples: Int) = String.format(Locale.getDefault(), "%.1f%%", samples * 100.0 / count)
    }

    fun measure(frame: Bitmap, zebraPercent: Int): Reading {
        columns = minOf(frame.width, 64)
        rows = (columns.toFloat() * frame.height / frame.width).roundToInt().coerceIn(1, minOf(96, frame.height))
        val small = Bitmap.createScaledBitmap(frame, columns, rows, false)
        val pixels = IntArray(columns * rows)
        try {
            small.getPixels(pixels, 0, columns, 0, 0, columns, rows)
        } finally {
            if (small !== frame) small.recycle()
        }
        zones.rewind()
        val threshold = (255 * zebraPercent.coerceIn(70, 100) / 100f).roundToInt()
        var bright = 0
        var channel = 0
        for (y in 0 until rows) {
            var start = -1
            for (x in 0 until columns) {
                val rgb = pixels[y * columns + x]
                val r = (rgb ushr 16) and 255
                val g = (rgb ushr 8) and 255
                val b = rgb and 255
                val hot = (54 * r + 183 * g + 19 * b) / 256 >= threshold
                val nearLimit = maxOf(r, g, b) >= 250
                if (hot) bright++
                if (nearLimit) channel++
                if (hot || nearLimit) {
                    if (start < 0) start = x
                } else if (start >= 0) {
                    zones.addRect(start.toFloat(), y.toFloat(), x.toFloat(), y + 1f, Path.Direction.CW)
                    start = -1
                }
            }
            if (start >= 0) zones.addRect(start.toFloat(), y.toFloat(), columns.toFloat(), y + 1f, Path.Direction.CW)
        }
        invalidateSelf()
        return Reading(bright, channel, pixels.size)
    }

    fun clear() { zones.rewind(); invalidateSelf() }

    override fun draw(canvas: Canvas) {
        if (zones.isEmpty || bounds.isEmpty) return
        val save = canvas.save()
        val sx = bounds.width().toFloat() / columns
        val sy = bounds.height().toFloat() / rows
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(sx, sy)
        canvas.clipPath(zones)
        canvas.scale(1f / sx, 1f / sy)
        val spacing = (bounds.width() / 65f).coerceIn(7f, 20f)
        stripes.strokeWidth = spacing * .32f
        var x = -bounds.height().toFloat()
        while (x < bounds.width()) {
            canvas.drawLine(x, bounds.height().toFloat(), x + bounds.height(), 0f, stripes)
            x += spacing
        }
        canvas.restoreToCount(save)
    }
    override fun setAlpha(alpha: Int) { stripes.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(filter: ColorFilter?) { stripes.colorFilter = filter; invalidateSelf() }
    @Deprecated("Deprecated by Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

internal class HighlightProtect(
    context: Context,
    private val preview: View,
    private val dial: () -> DevelopUgandaCameraActivity.MainEvDial?,
    private val close: () -> Unit,
) : LinearLayout(context) {
    private val theme = DevelopUgandaFivemods8Theme
    private val map = HighlightMap()
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private val meter = TextView(context).apply { textSize = 13f; setTextColor(theme.content); tag = "highlight_reading" }
    private val exposure = TextView(context).apply { textSize = 13f; setTextColor(theme.contentDim) }
    private var baseline: Int? = null
    private var pending: Int? = null
    private var lastSet: Int? = null
    private var requestAt = 0L
    private var fresh = false
    private val stale = Runnable {
        fresh = false; map.clear()
        meter.text = "Waiting for preview"; meter.contentDescription = null
        refresh()
    }
    private fun action(caption: String, id: String, work: () -> Unit) = Button(context).apply {
        text = caption; tag = id; isAllCaps = false; textSize = 13f; minWidth = 0; minimumWidth = 0
        setPadding(dp(3), 0, dp(3), 0); setTextColor(theme.content)
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(theme.surface); setStroke(dp(1), theme.outline)
        }
        setOnClickListener { work() }
    }
    private val lower = action("Lower EV", "highlight_lower") { change(false) }
    private val restore = action("Restore", "highlight_restore") { change(true) }

    init {
        tag = "highlight_protect_panel"; orientation = VERTICAL; isClickable = true
        setPadding(dp(8), dp(4), dp(8), 0)
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat(); setColor(theme.surfaceScrim(232)); setStroke(dp(1), theme.outline)
        }
        meter.text = "Waiting for preview"
        addView(meter); addView(exposure)
        val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        for (button in listOf(lower, restore, action("Done", "highlight_done", close))) {
            row.addView(button, LayoutParams(0, dp(48), 1f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
        }
        addView(row)
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        preview.overlay.add(map)
    }
    override fun onDetachedFromWindow() {
        removeCallbacks(stale); preview.overlay.remove(map)
        super.onDetachedFromWindow()
    }
    fun frame(bitmap: Bitmap, threshold: Int) {
        if (width <= 0 || preview.width <= 0 || preview.height <= 0) return
        map.setBounds(0, 0, preview.width, preview.height)
        val reading = map.measure(bitmap, threshold)
        meter.text = "Preview · Bright ${reading.percent(reading.bright)} · RGB near max ${reading.percent(reading.channel)}"
        meter.contentDescription = "Preview area at or above $threshold percent brightness: ${reading.percent(reading.bright)}. " +
            "Area with a colour channel near its limit: ${reading.percent(reading.channel)}."
        fresh = true
        removeCallbacks(stale); postDelayed(stale, 2200L)
        refresh()
    }
    private fun change(undo: Boolean) {
        val d = dial() ?: return refresh()
        if (!fresh || pending != null) return
        val next = if (undo) baseline?.takeIf { lastSet == d.index } ?: return else d.index - 1
        if (next !in d.indices || next == d.index) return
        if (d.set(next)) {
            if (!undo && (baseline == null || lastSet != d.index)) baseline = d.index
            pending = next; lastSet = next; requestAt = SystemClock.elapsedRealtime()
        }
        refresh()
    }
    private fun refresh() {
        val d = dial()
        if (pending != null && (pending == d?.index || SystemClock.elapsedRealtime() - requestAt > 2000)) pending = null
        if (pending == null && d != null && lastSet != null && (lastSet != d.index || d.index == baseline)) {
            baseline = null; lastSet = null
        }
        exposure.text = when {
            d == null -> "Highlight Protect · EV unavailable"
            pending != null -> "Highlight Protect · Adjusting EV…"
            else -> "Highlight Protect · " + String.format(Locale.getDefault(), "%+.2f EV", d.index * d.step)
        }
        lower.isEnabled = fresh && pending == null && d != null && d.index > d.indices.first
        restore.isEnabled = fresh && pending == null && d != null && baseline != null && lastSet == d.index && baseline != d.index
        for (b in listOf(lower, restore)) b.alpha = if (b.isEnabled) 1f else .45f
    }
}
