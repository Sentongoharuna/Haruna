package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.text.*
import android.text.style.BackgroundColorSpan
import android.view.*
import android.widget.*
import java.util.Locale
import kotlin.math.*

/** Both panes stay inside the scanner, with independent pan and edit gestures. */
internal class ProofPage108(c:Context, val reading:Reading108, val image:Bitmap, val saved:String?):LinearLayout(c){
    val editor=EditText(c).apply{
        setBackgroundColor(Color.TRANSPARENT);setTextColor(Color.WHITE);setHintTextColor(cool108)
        textSize=17f;gravity=Gravity.TOP or Gravity.START
        pad76(12,12);setLineSpacing(0f,1.18f)
        inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        contentDescription="Recognised text";isSaveEnabled=false
        hint="No text found. Enter text manually or try a clearer image."
        setText(SpannableString(reading.text).apply{
            for(span in reading.doubt)setSpan(BackgroundColorSpan(0xff91390a.toInt()),span.first,span.last+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        })
        setSelection(0)
    }
    var baseline=saved.orEmpty()
    val dirty get()=editor.text.toString()!=baseline
    fun summary():String{
        val tags=reading.languages.map{Locale.forLanguageTag(it).displayLanguage}.filter{it.isNotBlank()}
        val language=tags.take(3).joinToString(" + ").ifBlank{"Language unknown"}
        val average=if(reading.scores.isEmpty())"No score" else "${(reading.scores.average()*100).roundToInt()}% mean"
        return "$language  ·  $average"
    }
    fun nextDoubt():Boolean{
        val t=editor.text
        val ranges=t.getSpans(0,t.length,BackgroundColorSpan::class.java).sortedBy{t.getSpanStart(it)}
        val span=ranges.firstOrNull{t.getSpanStart(it)>=editor.selectionEnd}?:ranges.firstOrNull()?:return false
        editor.requestFocus()
        editor.setSelection(t.getSpanStart(span),t.getSpanEnd(span))
        return true
    }
    fun toggle(){
        orientation=if(orientation==HORIZONTAL)VERTICAL else HORIZONTAL
        layoutPanes()
    }
    private fun layoutPanes(){
        for(i in 0 until childCount)getChildAt(i).layoutParams=if(orientation==HORIZONTAL)LayoutParams(0,-1,1f) else LayoutParams(-1,0,1f)
    }
    init{
        orientation=HORIZONTAL
        setBackgroundColor(Color.TRANSPARENT)
        addView(object:View(c){
            val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            var scale=1f;var dx=0f;var dy=0f
            var lastX=0f;var lastY=0f
            val detector=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
                override fun onScale(d:ScaleGestureDetector):Boolean{
                    scale=(scale*d.scaleFactor).coerceIn(1f,6f);invalidate();return true
                }
            })
            val taps=GestureDetector(context,object:GestureDetector.SimpleOnGestureListener(){
                override fun onDoubleTap(e:MotionEvent):Boolean{
                    scale=if(scale>1)1f else 2.75f
                    dx=(width/2-e.x)*(scale-1);dy=(height/2-e.y)*(scale-1)
                    invalidate();return true
                }
            })
            override fun onDraw(canvas:Canvas){
                val factor=min(width.toFloat()/image.width,height.toFloat()/image.height)*scale
                val w=image.width*factor;val h=image.height*factor
                val mx=max(0f,(w-width)/2);val my=max(0f,(h-height)/2)
                dx=dx.coerceIn(-mx,mx);dy=dy.coerceIn(-my,my)
                val left=(width-w)/2+dx;val top=(height-h)/2+dy
                canvas.drawBitmap(image,null,RectF(left,top,left+w,top+h),ink)
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                detector.onTouchEvent(e);taps.onTouchEvent(e)
                if(e.actionMasked==MotionEvent.ACTION_MOVE && !detector.isInProgress){
                    dx+=e.x-lastX;dy+=e.y-lastY;invalidate()
                }
                lastX=e.x;lastY=e.y;return true
            }
        }.apply{contentDescription="Page · pinch or double tap to zoom"})
        addView(editor)
        layoutPanes()
    }
}
