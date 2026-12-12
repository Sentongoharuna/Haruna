package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

internal class ClarityLoupe(c:Context):View(c) {
    var source:Bitmap?=null
    var result:ClarityImage.Sample?=null
    var style=ClarityStyle()
    var move:(Int,Int)->Unit={_,_->}
    private val d=resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val area=RectF()
    private val detailBox=RectF()
    internal var split=.5f
        private set
    private var dragging=false
    private fun shift(x:Float) {
        split=((x-detailBox.left)/detailBox.width()).coerceIn(.04f,.96f)
        invalidate()
    }
    init {
        tag="clarity_loupe"
        contentDescription="Tap the left frame to inspect detail. Original on the left, filtered on the right."
    }
    override fun onDraw(canvas:Canvas) {
        canvas.drawColor(Color.rgb(7,19,32))
        val image=source ?: return
        val right=width.toFloat()-5*d
        val h=height.toFloat()-32*d
        val size=minOf(h,width*.56f)
        val left=right-size
        val top=(h-size)*.5f+4*d
        val zoomBox=RectF(left,top,right,top+size)
        detailBox.set(zoomBox)
        val seam=left+size*split
        val imageBox=RectF(4*d,4*d,left-6*d,h+4*d)
        area.set(CameraFraming.frame(imageBox,image.width.toFloat()/image.height))
        pen.color=Color.WHITE
        pen.style=Paint.Style.FILL
        pen.isFilterBitmap=true
        canvas.drawBitmap(image,null,area,pen)
        val sample=result ?: return
        if(style.location) {
            val r=sample.crop
            val k=area.width()/image.width
            pen.color=Color.rgb(82,243,209)
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=1.6f*d
            canvas.drawRect(area.left+r.left*k,area.top+r.top*k,area.left+r.right*k,area.top+r.bottom*k,pen)
        }
        pen.color=Color.WHITE
        pen.style=Paint.Style.FILL
        canvas.drawBitmap(sample.adjusted,null,zoomBox,pen)
        if(style.applies && style.compare) {
            val save=canvas.save()
            canvas.clipRect(left,top,seam,zoomBox.bottom)
            canvas.drawBitmap(sample.original,null,zoomBox,pen)
            canvas.restoreToCount(save)
            pen.color=Color.rgb(82,243,209)
            pen.strokeWidth=d
            canvas.drawLine(seam,top,seam,zoomBox.bottom,pen)
            canvas.drawRoundRect(seam-2*d,zoomBox.centerY()-10*d,seam+2*d,zoomBox.centerY()+10*d,2*d,2*d,pen)
        }
        sample.monitor?.let {
            pen.color=Color.WHITE
            pen.isFilterBitmap=false
            canvas.drawBitmap(it,null,zoomBox,pen)
        }
        pen.textAlign=Paint.Align.CENTER
        pen.textSize=minOf(12*d,imageBox.width()/8,size/10)
        pen.color=Color.WHITE
        val base=height-9*d
        canvas.drawText("Tap to inspect",imageBox.centerX(),base,pen)
        if(style.applies && style.compare) {
            canvas.drawText("Original",left+size*.25f,base,pen)
            pen.color=Color.rgb(96,236,204)
            canvas.drawText("Clarity",left+size*.75f,base,pen)
        } else canvas.drawText(if(style.applies) "Clarity" else "Original",zoomBox.centerX(),base,pen)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(area.isEmpty) return false
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragging=style.applies && style.compare && detailBox.contains(e.x,e.y)
                if(dragging) shift(e.x) else if(!area.contains(e.x,e.y)) return false
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> if(dragging) shift(e.x)
            MotionEvent.ACTION_CANCEL -> { dragging=false; parent.requestDisallowInterceptTouchEvent(false); return true }
            MotionEvent.ACTION_UP -> {
                parent.requestDisallowInterceptTouchEvent(false)
                performClick()
                if(dragging) { shift(e.x); dragging=false; return true }
                move((100*(e.x-area.left)/area.width()).roundToInt().coerceIn(0,100),
                    (100*(e.y-area.top)/area.height()).roundToInt().coerceIn(0,100))
            }
        }
        return true
    }
    override fun performClick():Boolean { super.performClick(); return true }
}
