package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import androidx.appcompat.widget.AppCompatImageView

internal class LutComparisonView(context: Context) : AppCompatImageView(context) {
    var source: Bitmap? = null
    var split = false
        set(value) { field = value; invalidate() }
    var fraction = .5f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }
    var moved: ((Float) -> Unit)? = null
    private val photoBounds = RectF()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private fun frame(): RectF {
        val bounds = drawable?.bounds ?: return RectF()
        photoBounds.set(bounds)
        imageMatrix.mapRect(photoBounds)
        photoBounds.offset(paddingLeft.toFloat(), paddingTop.toFloat())
        return photoBounds
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val raw = source ?: return
        if (!split || drawable == null) return
        val area = frame()
        if (area.isEmpty) return
        val x = area.left + area.width() * fraction
        canvas.save()
        canvas.clipRect(area.left, area.top, x, area.bottom)
        ink.color = Color.WHITE
        canvas.drawBitmap(raw, null, area, ink)
        canvas.restore()
        val density = resources.displayMetrics.density
        ink.color = Color.rgb(16, 29, 39)
        ink.strokeWidth = 3 * density
        canvas.drawLine(x,area.top,x,area.bottom,ink)
        ink.color = Color.WHITE
        ink.strokeWidth = density
        canvas.drawLine(x,area.top,x,area.bottom,ink)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!split || drawable == null) return super.onTouchEvent(event)
        val bounds = frame()
        if (bounds.width() <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { if (!bounds.contains(event.x,event.y)) return false; parent?.requestDisallowInterceptTouchEvent(true) }
            MotionEvent.ACTION_CANCEL -> { parent?.requestDisallowInterceptTouchEvent(false); return true }
            MotionEvent.ACTION_UP -> { parent?.requestDisallowInterceptTouchEvent(false); performClick() }
            MotionEvent.ACTION_MOVE -> Unit
            else -> return false
        }
        fraction = (event.x-bounds.left)/bounds.width()
        moved?.invoke(fraction)
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
