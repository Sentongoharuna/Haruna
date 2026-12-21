package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The camera supplies integer compensation indices. EV is a display unit only. */
internal class MainExposureScale(
    context: Context,
    private val range: IntRange,
    private val step: Float,
    start: Int,
    private val expanded: Boolean,
    private val expand: () -> Unit,
    private val setIndex: (Int) -> Boolean,
    private val dismiss: () -> Unit,
    private val managedIdle: Boolean = false,
) : View(context) {
    var recordingLabel: String = ""
        set(value) { field = value; describe(); invalidate() }
    private val density = resources.displayMetrics.density
    private val theme = DevelopUgandaFivemods8Theme
    private val accent = DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).chromeAccentColor
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 12f * resources.displayMetrics.scaledDensity * DevelopUgandaAppearance.textSize(context).scale
    }
    private val fade = Runnable { animate().alpha(0f).setDuration(180).withEndAction { dismiss() }.start() }
    private val margin get() = minOf(height * .20f, 22f * density)
    private val span get() = (height - 2f * margin).coerceAtLeast(1f)
    private var index = start.coerceIn(range)
    private val decimals = when { step >= .1f -> 1; step >= .01f -> 2; else -> 3 }
    private fun label(i: Int) = String.format(Locale.US, if (i == 0) "%.${decimals}f" else "%+.${decimals}f", i * step)

    init {
        tag = if (expanded) "main_ev_scale" else "main_ev_value"
        isFocusable = true
        isClickable = true
        background = if(!expanded && Pro59.spec(context).surface==0)ToolFace60(this)
            else DevelopUgandaBroadcastPresentation.workflowPanel(android.graphics.Color.TRANSPARENT)
        describe()
    }

    private fun describe() {
        contentDescription = if (expanded) "Exposure compensation, ${label(index)} EV. Slide up to brighten or down to darken."
            else listOf("Exposure ${label(index)} EV.", recordingLabel, "Show exposure scale.").filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun choose(value: Int) {
        val next = value.coerceIn(range)
        if (next == index) return
        if (!setIndex(next)) { dismiss(); return }
        if (next == 0) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        index = next
        describe()
        invalidate()
    }

    private fun y(i: Int) = margin + (range.last - i).toFloat() / (range.last - range.first) * span
    private fun pick(y: Float) = choose((range.last - ((y - margin) / span).coerceIn(0f, 1f) * (range.last - range.first)).roundToInt())

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        ink.color = theme.content
        if (!expanded) {
            ink.textAlign = Paint.Align.CENTER
            val middle = (height - ink.ascent() - ink.descent()) / 2f
            if (recordingLabel.isEmpty()) canvas.drawText("EV ${label(index)}", width / 2f, middle, ink)
            else {
                canvas.drawText("EV ${label(index)}", width / 2f, middle - ink.fontSpacing * .47f, ink)
                val size = ink.textSize
                ink.textSize = minOf(size * .87f, size * (width - 6f * density) / ink.measureText(recordingLabel).coerceAtLeast(1f))
                canvas.drawText(recordingLabel, width / 2f, middle + ink.fontSpacing * .67f, ink)
                ink.textSize = size
            }
            return
        }
        ink.textAlign = Paint.Align.LEFT
        val gap = maxOf(18f * density, ink.fontSpacing)
        val stride = kotlin.math.ceil((range.last - range.first) * gap / span).toInt().coerceAtLeast(1)
        val selectedY = y(index)
        for (i in range) {
            val pos = y(i)
            val major = i == range.first || i == range.last || i % stride == 0
            if (!major && span / (range.last - range.first) < 3f * density) continue
            ink.color = if (i == index) accent else theme.contentDim
            ink.strokeWidth = if (i == index) 3f * density else density
            canvas.drawLine(5f * density, pos, (if (major || i == index) 15f else 9f) * density, pos, ink)
            if (major && abs(pos - selectedY) >= gap &&
                (i == range.first || i == range.last || (abs(pos - y(range.first)) >= gap && abs(pos - y(range.last)) >= gap))) {
                canvas.drawText(label(i), 20f * density, pos - (ink.ascent() + ink.descent()) / 2f, ink)
            }
        }
        ink.color = accent
        canvas.drawText(label(index), 20f * density, selectedY - (ink.ascent() + ink.descent()) / 2f, ink)
    }

    private fun hold() { removeCallbacks(fade); animate().cancel(); alpha = 1f }
    private fun fadeAfter(ms: Long) {
        hold()
        if (managedIdle && ms>=5000) return
        val timeout = if (ms < 5000) {
            if (context.duSharedPreferences("camera_shortcuts", Context.MODE_PRIVATE).getBoolean("keep_ev_after_release",false)) return
            CameraOptionTimeout.feedbackDuration(context,ms)
        } else CameraOptionTimeout.duration(context,ms)
        if (timeout>0) postDelayed(fade,timeout)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); fadeAfter(5000) }
    override fun onDetachedFromWindow() { hold(); super.onDetachedFromWindow() }
    override fun performClick(): Boolean { super.performClick(); if (!expanded) expand(); return true }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!expanded) return super.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { hold(); parent?.requestDisallowInterceptTouchEvent(true); pick(e.y) }
            MotionEvent.ACTION_MOVE -> pick(e.y)
            MotionEvent.ACTION_UP -> { pick(e.y); performClick(); parent?.requestDisallowInterceptTouchEvent(false); fadeAfter(420) }
            MotionEvent.ACTION_CANCEL -> { parent?.requestDisallowInterceptTouchEvent(false); fadeAfter(420) }
        }
        return true
    }

    override fun onKeyDown(code: Int, event: KeyEvent): Boolean {
        if (expanded && code in listOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN)) {
            choose(index + if (code == KeyEvent.KEYCODE_DPAD_UP) 1 else -1)
            fadeAfter(5000)
            return true
        }
        return super.onKeyDown(code, event)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (!expanded) { info.className = "android.widget.Button"; return }
        info.className = "android.widget.SeekBar"
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,
            range.first * step, range.last * step, index * step)
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
        if (index < range.last) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (index > range.first) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(action: Int, args: Bundle?): Boolean {
        if (!expanded) return super.performAccessibilityAction(action, args)
        when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> choose(index + 1)
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> choose(index - 1)
            android.R.id.accessibilityActionSetProgress -> {
                val ev = args?.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, Float.NaN) ?: return false
                if (!ev.isFinite()) return false
                choose((ev / step).roundToInt())
            }
            else -> return super.performAccessibilityAction(action, args)
        }
        fadeAfter(5000)
        return true
    }
}
