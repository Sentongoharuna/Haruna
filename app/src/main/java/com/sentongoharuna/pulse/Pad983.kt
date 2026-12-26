package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

/** Cached colour surfaces. Wheel and spectrum edits are absolute, not velocity based. */
internal class Pad983(c:Context,private val begin:()->Unit,private val edit:(Int,Int)->Unit):View(c){
    private val d=resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val colours=IntArray(13){Color.HSVToColor(floatArrayOf(it*30f,1f,1f))}
    private val sweep=SweepGradient(0f,0f,colours,null)
    private val fade=RadialGradient(0f,0f,1f,Color.WHITE,0x00ffffff,Shader.TileMode.CLAMP)
    private val rainbow=LinearGradient(0f,0f,1f,0f,colours,null,Shader.TileMode.CLAMP)
    private val fall=LinearGradient(0f,0f,0f,1f,0x00ffffff,0xaaffffff.toInt(),Shader.TileMode.CLAMP)
    var wheel=true
    var u=0
    var v=0
    var widthHue=0
    var feather=0
    private val radius get()=max(1f,min(width,height)/2f-9*d)
    private val span get()=max(1f,width-24*d)
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val x=width*.5f;val y=height*.5f
        pen.style=Paint.Style.FILL
        if(wheel){
            val r=radius
            c.save();c.translate(x,y);c.scale(r,r)
            pen.shader=sweep;c.drawCircle(0f,0f,1f,pen)
            pen.shader=fade;c.drawCircle(0f,0f,1f,pen);c.restore()
            pen.shader=null;pen.style=Paint.Style.STROKE;pen.color=0x77ffffff;pen.strokeWidth=d
            c.drawCircle(x,y,r,pen);c.drawCircle(x,y,r*.5f,pen)
            c.drawLine(x-r,y,x+r,y,pen);c.drawLine(x,y-r,x,y+r,pen)
            val limit=max(100f,hypot(u.toFloat(),v.toFloat()))
            for(pass in 0..1){
                pen.strokeWidth=(5-3*pass)*d;pen.color=if(pass==0)Color.BLACK else Color.WHITE
                c.drawCircle(x+u*r/limit,y+v*r/limit,6*d,pen)
            }
        }else{
            val top=8*d;val tall=max(1f,height-16*d)
            c.save();c.translate(12*d,top);c.scale(span,tall)
            pen.shader=rainbow;c.drawRect(0f,0f,1f,1f,pen)
            pen.shader=fall;c.drawRect(0f,0f,1f,1f,pen)
            c.restore();pen.shader=null
            c.save();c.clipRect(12*d,top,width-12*d,height-top)
            for(turn in -1..1){
                val center=12*d+(u/360f+turn)*span
                val reach=widthHue*span/360
                pen.color=0xbb0e1320.toInt()
                c.drawRect(center-reach,top,center+reach,top+4*d,pen)
                pen.color=Color.WHITE
                val core=reach*(1-feather*.01f)
                c.drawRect(center-core,top,center+core,top+3*d,pen)
                pen.strokeWidth=d*5;pen.color=Color.BLACK;c.drawLine(center,top,center,height-top,pen)
                pen.strokeWidth=d*2;pen.color=Color.WHITE;c.drawLine(center,top,center,height-top,pen)
            }
            c.restore()
        }
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        val x=e.x-width/2f;val y=e.y-height/2f
        if(e.actionMasked==MotionEvent.ACTION_DOWN){
            if(wheel && hypot(x,y)>radius+9*d)return false
            parent.requestDisallowInterceptTouchEvent(true)
            begin()
        }
        if(e.actionMasked==MotionEvent.ACTION_CANCEL||e.actionMasked==MotionEvent.ACTION_UP)parent.requestDisallowInterceptTouchEvent(false)
        if(e.actionMasked!=MotionEvent.ACTION_CANCEL){
            if(wheel){
                val r=max(radius,hypot(x,y))
                edit((x*100/r).roundToInt(),(y*100/r).roundToInt())
            }else edit(((e.x-12*d)/span*360).roundToInt().coerceIn(0,359),0)
        }
        if(e.actionMasked==MotionEvent.ACTION_UP)performClick()
        return true
    }
    override fun performClick():Boolean{super.performClick();return true}
}
