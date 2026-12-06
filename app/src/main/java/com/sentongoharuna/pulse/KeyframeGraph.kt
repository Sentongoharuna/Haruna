package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View

internal class KeyframeGraph(context: Context, start: Float, end: Float) : View(context) {
    var first = start
        private set
    var second = end
        private set
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val inset = 14 * resources.displayMetrics.density
    private var editFirst = true

    init { contentDescription = "Easing graph. Drag the left or right handle vertically, or choose a preset." }

    fun setHandles(a: Float,b: Float) {
        first = a.coerceIn(0f,1f)
        second = b.coerceIn(0f,1f)
        invalidate()
    }
    private fun x(t: Float) = inset + (width-2*inset)*t
    private fun y(v: Float) = height-inset-(height-2*inset)*v
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        pen.strokeWidth = 2f
        pen.color = Color.GRAY
        canvas.drawLine(x(0f),y(0f),x(1f/3),y(first),pen)
        canvas.drawLine(x(1f),y(1f),x(2f/3),y(second),pen)
        pen.color = Color.WHITE
        pen.style = Paint.Style.STROKE
        val path = Path().apply {
            moveTo(x(0f),y(0f))
            cubicTo(x(1f/3),y(first),x(2f/3),y(second),x(1f),y(1f))
        }
        canvas.drawPath(path,pen)
        pen.style = Paint.Style.FILL
        canvas.drawCircle(x(1f/3),y(first),inset/2,pen)
        canvas.drawCircle(x(2f/3),y(second),inset/2,pen)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                editFirst = event.x < width/2f
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent.requestDisallowInterceptTouchEvent(false)
                if(event.actionMasked == MotionEvent.ACTION_UP) performClick()
                return true
            }
            MotionEvent.ACTION_MOVE -> Unit
            else -> return false
        }
        val value = (height-inset-event.y)/(height-2*inset)
        if(editFirst) setHandles(value,second) else setHandles(first,value)
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
