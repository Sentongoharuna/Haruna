package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.*
import android.widget.*

/** Match Top62's 30 dp default face while retaining the larger hit rectangle. */
private class Ring1092(val d:Float,val selected:Boolean,val field:Boolean=false,val caption:Boolean=false):Drawable(){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE}
    private val area=RectF()
    private val outline=Paint()
    override fun isStateful()=true
    override fun onStateChange(s:IntArray):Boolean{invalidateSelf();return true}
    override fun draw(c:Canvas){
        // Match the main camera's letter keyline on bright paper.
        val v=callback as? TextView
        val layout=v?.layout
        if(v!=null && layout!=null && layout.lineCount>0){
            // Some Android single-line layouts keep a separate paint. Draw the
            // displayed glyphs directly, without altering the TextView paint.
            if(layout.lineCount==1){
                outline.set(v.paint)
                outline.style=Paint.Style.STROKE
                outline.strokeWidth=2.3f*d
                outline.color=0xfa000000.toInt()
                val txt=layout.text
                val label=if(txt.isEmpty()) v.hint ?: "" else txt
                val x=if(v.gravity and Gravity.HORIZONTAL_GRAVITY_MASK==Gravity.CENTER_HORIZONTAL && layout.getLineWidth(0)<v.width-v.compoundPaddingLeft-v.compoundPaddingRight){
                    (v.width+v.compoundPaddingLeft-v.compoundPaddingRight-outline.measureText(label,0,label.length))/2f
                }else v.compoundPaddingLeft+layout.getLineLeft(0)-v.scrollX
                c.save()
                c.clipRect(v.compoundPaddingLeft,0,v.width-v.compoundPaddingRight,v.height)
                c.drawText(label,0,label.length,x,v.baseline.toFloat(),outline)
                c.restore()
            }else if(!v.isTextSelectable && v !is EditText && v.scrollX==0 && v.scrollY==0){
                val ink=layout.paint
                val old=ink.color;val style=ink.style;val width=ink.strokeWidth
                c.save()
                c.translate(v.compoundPaddingLeft.toFloat(),(v.baseline-layout.getLineBaseline(0)).toFloat())
                ink.style=Paint.Style.STROKE;ink.strokeWidth=2.3f*d;ink.color=0xfa000000.toInt()
                try{layout.draw(c)}finally{ink.style=style;ink.strokeWidth=width;ink.color=old;c.restore()}
            }
        }
        if(caption)return
        val h=if(field)bounds.height()-4*d else minOf(30*d,bounds.height()-4*d)
        if(h<=0)return
        val cy=bounds.exactCenterY()
        area.set(bounds.left+2*d,cy-h/2,bounds.right-2*d,cy+h/2)
        val weight=if(selected || android.R.attr.state_pressed in state || android.R.attr.state_focused in state)2.1f else 1.15f
        paint.strokeWidth=(weight+1.65f)*d
        paint.color=0xb8000000.toInt()
        c.drawRoundRect(area,10*d,10*d,paint)
        paint.strokeWidth=weight*d;paint.color=honey108
        c.drawRoundRect(area,10*d,10*d,paint)
    }
    override fun setAlpha(alpha:Int){}
    override fun setColorFilter(filter:ColorFilter?){}
    @Deprecated("Legacy") override fun getOpacity()=PixelFormat.TRANSLUCENT
}

internal fun TextView.scanFace(active:Boolean=false){
    val d=resources.displayMetrics.density
    background=Ring1092(d,active)
    setTextColor(if(active)honey108 else Color.WHITE)
    includeFontPadding=false
    gravity=Gravity.CENTER
    setPadding((5*d).toInt(),0,(5*d).toInt(),0)
    if(this !is EditText){
        isSingleLine=true
        ellipsize=android.text.TextUtils.TruncateAt.END
        if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,12,1,android.util.TypedValue.COMPLEX_UNIT_SP)
    }
}

internal fun TextView.scanField(){
    val d=resources.displayMetrics.density
    background=Ring1092(d,false,true)
    setTextColor(Color.WHITE);setHintTextColor(0xffeeeede.toInt())
    pad76(10,6)
}

internal fun View.scanLegibility(){
    val accent=ColorStateList.valueOf(honey108)
    val d=resources.displayMetrics.density
    when(this){
        is SeekBar->{if(thumbTintList?.defaultColor==honey108)return;thumbTintList=accent;progressTintList=accent;progressBackgroundTintList=ColorStateList.valueOf(Color.WHITE)}
        is TextView->{
            if(background is Ring1092 || (background as? ColorDrawable)?.color==Color.WHITE)return
            when(this){
                is EditText->scanField()
                is CompoundButton->{
                    buttonTintList=accent
                    if(this is Switch){
                        thumbTintList=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(honey108,Color.WHITE))
                        trackTintList=accent
                    }
                    setTextColor(Color.WHITE)
                }
                is Button->{scanFace();isAllCaps=false}
                else->if(currentTextColor!=honey108 && currentTextColor!=Color.WHITE)setTextColor(Color.WHITE)
            }
            if(background==null || this is Switch)background=Ring1092(d,false,caption=true)
        }
        is ViewGroup->for(i in 0 until childCount)getChildAt(i).scanLegibility()
    }
}

internal fun Context.scannerHost():Scanner108Activity?{
    var c=this
    while(c is ContextWrapper){
        if(c is Scanner108Activity)return c
        c=c.baseContext?:return null
    }
    return null
}

internal fun AlertDialog.Builder.float1092()=create().also{it.float1092()}

internal fun Dialog.float1092(){
    val owner=context.scannerHost()
    if(owner==null){show();return}
    val w=window?:return
    w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    w.setDimAmount(0f)
    show()
    val decor=w.decorView
    owner.scannerWindow(decor,true)
    decor.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
        override fun onViewAttachedToWindow(v:View){}
        override fun onViewDetachedFromWindow(v:View){
            v.removeOnAttachStateChangeListener(this)
            owner.scannerWindow(v,false)
        }
    })
    val list=(this as? AlertDialog)?.listView
    list?.apply{
        divider=null
        setOnHierarchyChangeListener(object:ViewGroup.OnHierarchyChangeListener{
            override fun onChildViewAdded(parent:View?,v:View?){(v as? TextView)?.scanFace()}
            override fun onChildViewRemoved(parent:View?,v:View?){}
        })
    }
    decor.scanLegibility()
    decor.viewTreeObserver.addOnGlobalLayoutListener{
        decor.scanLegibility()
        if(list!=null)for(i in 0 until list.childCount){
            val v=list.getChildAt(i) as? TextView?:continue
            if((v.background as? Ring1092)?.caption!=false)v.scanFace()
        }
    }
}
