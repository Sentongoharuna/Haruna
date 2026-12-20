package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.*
import kotlin.math.*

/** Same relative coordinates as the PLY writer. No invented surface between sparse matches. */
internal class Cloud54(val host:Activity, matches:List<FrameStudy53.Tie>):View(host){
    private data class V(val x:Float,val y:Float,val z:Float)
    private val samples=matches.map{
        val z=1f/abs(it.dx)
        V((it.x-96)*z/96,(64-it.y)*z/96,z)
    }
    private val mid=samples.map{it.z}.sorted()[samples.size/2]
    private val span=samples.maxOf{max(abs(it.x),max(abs(it.y),abs(it.z-mid)))}.coerceAtLeast(.01f)
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG)
    var yaw=0f
    var pitch=0f
    var factor=1f
    var changed:()->Unit={}
    private var x0=0f
    private var y0=0f
    private val pinch=ScaleGestureDetector(host,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(detector:ScaleGestureDetector):Boolean{
            move(yaw,pitch,factor*detector.scaleFactor)
            return true
        }
    })
    fun move(h:Float,v:Float,m:Float){
        yaw=((h+540)%360)-180;pitch=v.coerceIn(-89f,89f);factor=m.coerceIn(.4f,6f)
        invalidate();changed()
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.actionMasked==MotionEvent.ACTION_DOWN)parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(e)
        if(e.pointerCount==1 && e.actionMasked==MotionEvent.ACTION_MOVE && !pinch.isInProgress){
            move(yaw+180*(e.x-x0)/width.coerceAtLeast(1),pitch-120*(e.y-y0)/height.coerceAtLeast(1),factor)
        }
        val index=if(e.actionMasked==MotionEvent.ACTION_POINTER_UP && e.actionIndex==0)1 else 0
        x0=e.getX(index);y0=e.getY(index)
        if(e.actionMasked==MotionEvent.ACTION_CANCEL || e.actionMasked==MotionEvent.ACTION_UP)parent?.requestDisallowInterceptTouchEvent(false)
        return true
    }
    override fun onDraw(c:Canvas){
        c.drawColor(0xff081420.toInt())
        val h=yaw*PI.toFloat()/180;val v=pitch*PI.toFloat()/180
        val ch=cos(h);val sh=sin(h);val cv=cos(v);val sv=sin(v)
        val scale=.41f*min(width,height)*factor/span
        val rotated=samples.map{
            val d=it.z-mid
            val z=ch*d-sh*it.x
            V(it.x*ch+d*sh,cv*it.y-sv*z,sv*it.y+cv*z)
        }
        for(q in rotated.sortedByDescending{it.z}){
            val close=(.5f-.38f*q.z/span).coerceIn(0f,1f)
            val perspective=scale*3f/(3f+q.z/span)
            brush.color=Color.rgb(62+(173*close).toInt(),132+(109*close).toInt(),239)
            c.drawCircle(width*.5f+q.x*perspective,height*.5f-q.y*perspective,host.px15(2)*(1f+close),brush)
        }
    }
    companion object {
        fun open(a:Activity,matches:List<FrameStudy53.Tie>,whenTaken:String){
            val box=WorkflowSetup.column(a)
            val scene=Cloud54(a,matches)
            val status=WorkflowSetup.title(a,whenTaken)
            box.addView(status)
            box.addView(scene,-1,(a.resources.displayMetrics.heightPixels*.43f).toInt())
            scene.changed={
                status.text=whenTaken+"   ·   "+matches.size+" points\nPan "+scene.yaw.roundToInt()+"°   Tilt "+scene.pitch.roundToInt()+"°   Zoom "+MainZoomReading.ratio(scene.factor)
                scene.contentDescription=status.text
            }
            scene.changed()
            fun line(vararg actions:Pair<String,()->Unit>){
                val row=LinearLayout(a);box.addView(row,-1,-2)
                for((title,fn)in actions)row.addView(WorkflowSetup.button(a,title,"depth54_"+title,fn),LinearLayout.LayoutParams(0,-2,1f))
            }
            with(scene){
                line("Left" to {move(yaw-15,pitch,factor)},"Right" to {move(yaw+15,pitch,factor)},"Up" to {move(yaw,pitch+15,factor)},"Down" to {move(yaw,pitch-15,factor)})
                line("Wider" to {move(yaw,pitch,factor/1.25f)},"Reset" to {move(0f,0f,1f)},"Closer" to {move(yaw,pitch,factor*1.25f)})
            }
            box.addView(WorkflowSetup.title(a,"Drag to rotate or pinch to zoom. Bright points are nearer in this view. Relative depth uses matched texture. Physical distance and hidden surfaces are unknown."))
            WorkflowSetup.sheet(a,"Inspect 3D points",box)
        }
    }
}
