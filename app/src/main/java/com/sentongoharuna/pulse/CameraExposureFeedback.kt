package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.TextView
import java.util.Locale

internal data class ExposureSample(val lens: String, val at: Long, val bright: Float, val shadow: Float,
    val mid: Float, val warning: Boolean) {
    fun fresh(key: String?, now: Long) = lens == key && now - at in 0..1800
    companion object {
        fun next(lens: String, at: Long, bright: Float, shadow: Float, mid: Float, previous: ExposureSample?) =
            ExposureSample(lens, at, bright, shadow, mid, bright >= 3f ||
                (bright > 1.5f && previous?.fresh(lens, at) == true && previous.warning))
    }
}

internal data class ExposureReadout(val lock: String, val sample: ExposureSample?, val warn: Boolean,
    val detail: Boolean, val full: Boolean) {
    val warning get() = warn && sample?.warning == true
    val label: String get() = buildString {
        append(lock)
        sample?.let {
            if (warn || detail) append(String.format(Locale.US, if (warning) "  HIGH %.0f%%" else "  HI %.0f%%", it.bright))
            if (detail) append(String.format(Locale.US, "  SH %.0f%%", it.shadow))
            if (detail && full) append(String.format(Locale.US, "  MID %.0f%%", it.mid))
        }
    }
}

/** Draw the bright area fraction along the existing row without changing its measured size. */
internal class ExposureFeedbackRow(context: Context) : androidx.appcompat.widget.AppCompatTextView(context) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var progress = 0f
    private var target = 0f
    private var animator: ValueAnimator? = null
    fun bind(value: ExposureReadout) {
        val label = value.label
        if (text.toString() != label) text = label
        val amount = value.sample?.bright?.takeIf { value.warn || value.detail }
        val description = listOfNotNull(value.lock, amount?.let {
            String.format(Locale.US, "%s%.1f percent of the preview near white",
                if (value.warning) "Highlight warning. " else "", it)
        }, value.sample?.shadow?.takeIf { value.detail }?.let { String.format(Locale.US,"%.1f percent near black",it) }).joinToString(". ")
        if (contentDescription != description) contentDescription = description
        val color = if (value.warning) 0xFFFFCE72.toInt() else DevelopUgandaFivemods8Theme.content
        setTextColor(color)
        ink.color = color
        val next = (amount ?: 0f) / 100f
        if (target != next) {
            target = next
            animator?.cancel()
            if (amount == null || !isShown || DevelopUgandaBroadcastPresentation.motionLevel(context) == DevelopUgandaMotionLevel.OFF) {
                progress = next
            } else {
                animator = ValueAnimator.ofFloat(progress, next).apply {
                    duration = 150
                    addUpdateListener { progress = it.animatedValue as Float; invalidate() }
                    start()
                }
            }
        }
        invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val length = (width-paddingLeft-paddingRight)*progress
        if (length <= 0f) return
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width-paddingRight-length else paddingLeft.toFloat()
        canvas.drawRect(left, height - 2*resources.displayMetrics.density, left+length, height.toFloat(), ink)
    }
    override fun onDetachedFromWindow() {
        animator?.cancel()
        progress = target
        super.onDetachedFromWindow()
    }
}
