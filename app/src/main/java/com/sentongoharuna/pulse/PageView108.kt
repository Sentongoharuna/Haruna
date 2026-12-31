package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.*
import android.widget.ImageView
import kotlin.math.*

/** PDF reading surface. Pan only within the paper and keep the pinch focus fixed. */
internal class PageView108(c:Context):ImageView(c){
    private var zoom=1f
    private var scale=1f
    private var left=0f
    private var top=0f
    private var wide=false
    private var page:Bitmap?=null
    private val matrix108=Matrix()
    init{scaleType=ScaleType.MATRIX;contentDescription="Page preview. Pinch to zoom or double tap to fit."}
    fun display(image:Bitmap?){
        page=image
        image?.density=resources.displayMetrics.densityDpi
        setImageBitmap(image)
        fit(wide)
    }
    fun fit(widthMode:Boolean){
        wide=widthMode
        val p=page?:return
        if(width==0 || height==0)return
        scale=min(width.toFloat()/p.width,height.toFloat()/p.height)
        zoom=if(wide)width/(scale*p.width) else 1f
        left=0f;top=0f;place()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){super.onSizeChanged(w,h,oldw,oldh);fit(wide)}
    private fun place(){
        val p=page?:return
        val s=zoom*scale
        fun bound(delta:Float,offset:Float)=if(delta>=0)delta/2 else offset.coerceIn(delta,0f)
        left=bound(width-p.width*s,left);top=bound(height-p.height*s,top)
        matrix108.setScale(s,s);matrix108.postTranslate(left,top)
        imageMatrix=matrix108
    }
    private val pinch=ScaleGestureDetector(c,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(d:ScaleGestureDetector):Boolean{
            val next=(zoom*d.scaleFactor).coerceIn(1f,10f)
            left=d.focusX+(left-d.focusX)*next/zoom
            top=d.focusY+(top-d.focusY)*next/zoom
            zoom=next;place();return true
        }
    })
    private val gesture=GestureDetector(c,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onDoubleTap(e:MotionEvent):Boolean{
            if(zoom>1.01f)fit(false) else{zoom=2.5f;left=e.x+(left-e.x)*zoom;top=e.y+(top-e.y)*zoom;place()}
            return true
        }
        override fun onScroll(e:MotionEvent?,n:MotionEvent,dx:Float,dy:Float):Boolean{
            if(!pinch.isInProgress){left-=dx;top-=dy;place()}
            return true
        }
    })
    override fun onTouchEvent(event:MotionEvent):Boolean{
        pinch.onTouchEvent(event);gesture.onTouchEvent(event);return true
    }
}
