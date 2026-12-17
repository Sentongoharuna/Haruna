package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.SystemClock
import android.view.*
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.SeekBar
import kotlin.math.*

/** A single dial for continuous values and discrete camera modes.
 * Discrete operations that restart capture are committed once, on release. */
internal class PictureDial23(
    c:Context, private val label:String,private val limit:Int,initial:Int,
    private val accent:Int,private val format:(Int)->String,
    private val live:Boolean,private val caption:(Int)->Unit,
    private val commit:(Int)->Boolean
):View(c){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim=SweepGradient(0f,0f,intArrayOf(0xff52697a.toInt(),0xffe6f4ff.toInt(),
        0xff556579.toInt(),0xff1b2837.toInt(),0xff98b2c3.toInt(),Color.WHITE,0xff52697a.toInt()),null)
    private val lip=LinearGradient(0f,-56f,0f,56f,0xff060b12.toInt(),0xff40566b.toInt(),Shader.TileMode.CLAMP)
    private val model40=InterfaceSkin.active(c).forCamera().instrument30
    private val face=run {
        val tone=model40?.enamel?.or(Color.BLACK)
        RadialGradient(-18f,-35f,105f,
            if(tone==null)0xff526678.toInt() else androidx.core.graphics.ColorUtils.blendARGB(tone,Color.WHITE,.33f),
            if(tone==null)0xff08111d.toInt() else androidx.core.graphics.ColorUtils.blendARGB(tone,Color.BLACK,.65f),Shader.TileMode.CLAMP)
    }
    private val tracking=RectF(-61f,-61f,61f,61f)
    private val slop=ViewConfiguration.get(c).scaledTouchSlop
    private var index=initial.coerceIn(0,limit)
    private var saved=index
    private var start=index
    private var dragged=false
    private var finger=-1
    private var x0=0f
    private var y0=0f
    private val page45=(c as? android.app.Activity)?.let{ModeManager.identity(it,Cam19.MAIN)} ?:Cam19.MAIN
    private val cadence45=if(Studio41.on(c,page45,89))22L+Studio41.value(c,page45,89,40) else 52L
    private val depth45=Studio41.on(c,page45,88)
    private val travel45=if(!Studio41.on(c,page45,87))1f else when(model40){
        Instrument30.RELAY->1.24f;Instrument30.VALVE->1.12f;Instrument30.ORBIT->.83f
        Instrument30.MATRIX->.92f;Instrument30.BRASS->1.39f;Instrument30.SIGNAL->1.04f;else->1f
    }
    private var tick=0L
    init{
        require(limit>0)
        isClickable=true;isFocusable=true
        describe()
        setOnClickListener{adjust(if(index==limit)index-1 else index+1)}
    }
    private fun describe(){contentDescription=label+", "+format(index)}
    fun sync(i:Int){index=i.coerceIn(0,limit);saved=index;describe();invalidate()}
    private fun update(i:Int,send:Boolean):Boolean{
        val n=i.coerceIn(0,limit)
        if(n!=index){
            index=n
            val now=SystemClock.uptimeMillis()
            if(now-tick>=cadence45 && dragged){WorkflowTouch.detent(this);tick=now}
        }
        var ok=true
        if(send && saved!=index){
            ok=commit(index)
            if(ok)saved=index else index=saved
        }
        caption(index);describe();invalidate()
        return ok
    }
    fun adjust(n:Int):Boolean {
        if(!isEnabled || n !in 0..limit || n==index)return false
        return update(n,true)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(!isEnabled)return false
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{
                finger=e.getPointerId(0);start=index;dragged=false
                x0=e.rawX;y0=e.rawY;isPressed=true
                if(depth45)animate().scaleX(.94f).scaleY(.94f).setDuration(70).start()
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE->{
                if(finger!=e.getPointerId(0))return true
                val dx=e.rawX-x0;val dy=y0-e.rawY
                if(!dragged && max(abs(dx),abs(dy))>slop)dragged=true
                if(dragged){
                    val distance=if(abs(dx)>=abs(dy))dx else dy
                    val span=max(width.coerceAtMost(height).toFloat(),resources.displayMetrics.density*64)
                    val increment=if(limit<6)span*.38f else span*1.75f*travel45/limit
                    val n=(start+(distance/increment).roundToInt()).coerceIn(0,limit)
                    if(n!=index)update(n,live)
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN->{
                if(finger<0)return true
                finger=-1;parent?.requestDisallowInterceptTouchEvent(false)
                if(depth45)animate().scaleX(1f).scaleY(1f).setDuration(175).setInterpolator(android.view.animation.OvershootInterpolator(1.6f)).start()
                if(e.actionMasked!=MotionEvent.ACTION_UP)update(start,live)
                else if(dragged)update(index,true)
                else performClick()
                isPressed=false
            }
        }
        return true
    }
    override fun onKeyDown(code:Int,event:KeyEvent):Boolean=when(code){
        KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_MINUS->adjust(index-1)
        KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_PLUS->adjust(index+1)
        else->super.onKeyDown(code,event)
    }
    override fun onInitializeAccessibilityNodeInfo(info:AccessibilityNodeInfo){
        super.onInitializeAccessibilityNodeInfo(info)
        info.className=SeekBar::class.java.name
        info.rangeInfo=AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,0f,limit.toFloat(),index.toFloat())
        if(isEnabled){
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
            if(index<limit)info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            if(index>0)info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        }
    }
    override fun performAccessibilityAction(action:Int,args:Bundle?):Boolean{
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)return adjust(index+1)
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)return adjust(index-1)
        if(action==AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id){
            val x=args?.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,Float.NaN) ?:return false
            return x.isFinite() && adjust(x.roundToInt())
        }
        return super.performAccessibilityAction(action,args)
    }
    override fun onDraw(c:Canvas){
        val scale=min(width,height)/138f
        if(scale<=0)return
        c.save();c.translate(width*.5f,height*.5f);c.scale(scale,scale)
        pen.style=Paint.Style.FILL;pen.shader=null;pen.color=0xd5050b12.toInt()
        c.drawCircle(0f,3f,57f,pen)
        pen.style=Paint.Style.STROKE;pen.strokeCap=Paint.Cap.ROUND;pen.strokeWidth=3.6f
        pen.color=0xff3b4e60.toInt();c.drawArc(tracking,135f,270f,false,pen)
        val angle=270f*index/limit
        pen.color=if(isEnabled)accent else 0xff899698.toInt()
        if(model40==Instrument30.VALVE || model40==Instrument30.ORBIT){
            val stride=if(model40==Instrument30.VALVE)7.5f else 30f
            for(k in 0 until (270/stride).toInt()){
                val deg=k*stride
                if(deg>=angle)break
                pen.strokeWidth=if(model40==Instrument30.ORBIT)7f else 3.6f
                c.drawArc(tracking,135f+deg,min(stride*.67f,angle-deg),false,pen)
            }
        }else c.drawArc(tracking,135f,angle,false,pen)
        c.save();c.rotate(-135f)
        val marks=if(limit<=12)limit else 24
        for(i in 0..marks){
            pen.color=if(i*limit<=index*marks && isEnabled)accent else 0xff728ba0.toInt()
            pen.strokeWidth=if(limit<=12 || i%4==0)2.6f else 1.3f
            c.drawLine(0f,-65f,0f,if(limit<=12 || i%4==0)-68f else -66f,pen)
            c.rotate(270f/marks)
        }
        c.restore()
        pen.style=Paint.Style.FILL;pen.shader=lip;c.drawCircle(0f,0f,55f,pen)
        c.translate(0f,if(isPressed)1f else -2f)
        pen.shader=rim;c.drawCircle(0f,0f,51f,pen);pen.shader=null
        c.save();c.rotate(angle)
        pen.strokeWidth=1.6f
        for(i in 0 until 60){
            pen.color=if(i%2==0)0x9a0c1b25.toInt() else 0x78ffffff
            c.drawLine(0f,-50f,0f,-45f,pen);c.rotate(6f)
        }
        c.restore()
        pen.shader=face
        if(model40==Instrument30.MATRIX)c.drawRoundRect(-35f,-35f,35f,35f,10f,10f,pen)
        else c.drawCircle(0f,0f,44f,pen)
        pen.shader=null
        pen.style=Paint.Style.STROKE;pen.strokeWidth=.9f;pen.color=0x35cfe5ff
        for(i in 31..43 step 3)c.drawCircle(0f,0f,i.toFloat(),pen)
        c.rotate(angle-135f)
        pen.strokeWidth=5f;pen.color=if(isEnabled)accent else Color.GRAY
        if(model40!=null && isEnabled)pen.color=model40.secondary or Color.BLACK
        c.drawLine(0f,-41f,0f,when(model40){Instrument30.RELAY->6f;Instrument30.BRASS->-10f;else->-27f},pen)
        pen.style=Paint.Style.FILL;pen.shader=rim;c.drawCircle(0f,0f,9f,pen);pen.shader=null
        c.restore()
    }
}
