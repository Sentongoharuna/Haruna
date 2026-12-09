package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.abs
import kotlin.math.roundToInt

internal class GalleryComparisonPanes(context: Context) : LinearLayout(context) {
    private val scale = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Rect()
    private var dragging = false

    var onDrag: ((Int) -> Unit)? = null
    var wipeEnabled = false
        set(value) {
            if (field == value) return
            field = value
            dragging = false
            requestLayout()
            invalidate()
        }
    var percent = 50
        set(value) {
            field = value.coerceIn(0, 100)
            if (wipeEnabled) {
                applyClips()
                invalidate()
            }
        }
    private val dividerX get() = (width * percent / 100f).roundToInt()

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        val h = MeasureSpec.getSize(heightSpec)
        for (i in 0 until childCount) {
            val label = getChildAt(i).findViewWithTag<View>("gallery_pane_label") ?: continue
            val params = label.layoutParams as FrameLayout.LayoutParams
            val gravity = Gravity.TOP or when {
                !wipeEnabled -> Gravity.START
                i == 0 -> Gravity.LEFT
                else -> Gravity.RIGHT
            }
            if (params.gravity != gravity) {
                params.gravity = gravity
                label.layoutParams = params
            }
        }
        if (wipeEnabled) {
            for (i in 0 until childCount) getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            setMeasuredDimension(w, h)
        } else {
            val direction = if (w >= (600 * scale).roundToInt() || w > h * 1.25f) HORIZONTAL else VERTICAL
            if (orientation != direction) {
                orientation = direction
                for (i in 0 until childCount) getChildAt(i).layoutParams =
                    if (direction == HORIZONTAL) LayoutParams(0, -1, 1f) else LayoutParams(-1, 0, 1f)
            }
            super.onMeasure(widthSpec, heightSpec)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (wipeEnabled) {
            for (i in 0 until childCount) getChildAt(i).layout(0, 0, r - l, b - t)
        } else super.onLayout(changed, l, t, r, b)
        applyClips()
    }

    private fun applyClips() {
        for (i in 0 until childCount) {
            val pane = getChildAt(i)
            if (wipeEnabled) {
                clip.set(if (i == 0) 0 else dividerX, 0, if (i == 0) dividerX else width, height)
                pane.clipBounds = clip
            } else pane.clipBounds = null
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!wipeEnabled) super.onDraw(canvas)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!wipeEnabled) return
        val x = dividerX.toFloat()
        val y = height * .5f
        paint.color = Color.BLACK
        paint.strokeWidth = 4 * scale
        canvas.drawLine(x, 0f, x, height.toFloat(), paint)
        paint.color = Color.WHITE
        paint.strokeWidth = 2 * scale
        canvas.drawLine(x, 0f, x, height.toFloat(), paint)
        paint.color = DevelopUgandaFivemods8Theme.surfaceRaised
        canvas.drawCircle(x, y, 12 * scale, paint)
        paint.color = Color.WHITE
        for (side in listOf(-1, 1)) {
            canvas.drawLine(x + side * 3 * scale, y - 4 * scale, x + side * 7 * scale, y, paint)
            canvas.drawLine(x + side * 7 * scale, y, x + side * 3 * scale, y + 4 * scale, paint)
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN)
            dragging = wipeEnabled && abs(event.x - dividerX) <= 24 * scale
        return dragging || super.onInterceptTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!dragging) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                onDrag?.invoke((event.x * 100 / width.coerceAtLeast(1)).roundToInt().coerceIn(0, 100))
                if (event.actionMasked == MotionEvent.ACTION_UP) dragging = false
            }
            MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return true
    }
}
