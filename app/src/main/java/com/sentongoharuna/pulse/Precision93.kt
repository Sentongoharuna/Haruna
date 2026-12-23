package com.sentongoharuna.pulse

import android.app.*
import android.graphics.*
import android.view.*
import android.widget.*
import kotlin.math.*

internal object DialScale93 {
    fun angle(i:Int,count:Int)=135f+270f*i.coerceIn(0,count-1)/(count-1).coerceAtLeast(1)
    fun index(angle:Float,count:Int):Int {
        require(count>1)
        val normalized=((angle-135f)%360f+360f)%360f
        val arc=if(normalized>315f)0f else normalized.coerceAtMost(270f)
        return (arc*(count-1)/270f).roundToInt().coerceIn(0,count-1)
    }
}

/** A preview value is committed once, through the original lens-aware control. */
internal object Precision93 {
    fun show(a:Activity,dial:CameraDial,commit:(Int)->Unit){
        if(dial.values.size<2)return
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val body=a.row76(true).apply{background=Glass93.panel(a,26);pad76(14)}
        val readout=a.type76("",22,ice76,true).apply{
            maxLines=4;gravity=Gravity.CENTER;pad76(8,6)
            accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val wheel=Wheel(a,dial,readout)
        body.add76(a.type76(dial.name,17,mint76,true).apply{gravity=Gravity.CENTER;maxLines=3})
        body.add76(wheel,-1,if(a.resources.configuration.screenHeightDp<480)134 else 196)
        body.add76(readout)
        val keys=a.row76()
        fun key(t:String,desc:String,action:()->Unit){
            keys.add76(a.btn76(t,action).apply{contentDescription=desc},0,-2,1f,3)
        }
        key("−","Previous value"){wheel.set(wheel.value-1)}
        key("Values","Choose exact value"){
            AlertDialog.Builder(a).setTitle(dial.name).setSingleChoiceItems(dial.values.toTypedArray(),wheel.value){d,i->
                wheel.set(i);d.dismiss()
            }.setNegativeButton("Cancel",null).show()
        }
        key("+","Next value"){wheel.set(wheel.value+1)}
        body.add76(keys)
        val footer=a.row76()
        footer.add76(a.btn76("Cancel"){dialog.dismiss()},0,50,1f,3)
        footer.add76(a.btn76("Apply"){
            dialog.dismiss()
            if(!a.isFinishing&&!a.isDestroyed)commit(wheel.value)
        }.apply{background=Glass93.action(a,primary=true)},0,50,1f,3)
        body.add76(footer)
        dialog.setContentView(ScrollView(a).apply{addView(body)})
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setLayout(minOf(a.resources.displayMetrics.widthPixels-a.dp76(16),a.dp76(400)),-2)
    }
    private class Wheel(val a:Activity,val dial:CameraDial,val label:TextView):View(a){
        private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
        private val ring=RectF()
        private val sw=Glass93.ink(a)
        private val d=resources.displayMetrics.density
        var value=dial.index.coerceIn(dial.values.indices)
            private set
        init {isClickable=true;set(value)}
        fun set(n:Int){
            val old=value
            value=n.coerceIn(dial.values.indices)
            if(old!=value && Glass93.get(a,"touch")!=2)WorkflowTouch.detent(this)
            label.text=dial.values[value]
            contentDescription=dial.name+" · "+label.text
            invalidate()
        }
        override fun onDraw(c:Canvas){
            val radius=min(width,height)*.435f
            val x=width*.5f;val y=height*.51f
            if(radius<=0)return
            val angle=DialScale93.angle(value,dial.values.size)
            ink.style=Paint.Style.STROKE;ink.strokeWidth=d*4;ink.color=sw.edge
            ring.set(x-radius,y-radius,x+radius,y+radius)
            c.drawArc(ring,135f,270f,false,ink)
            ink.color=sw.accent;c.drawArc(ring,135f,angle-135f,false,ink)
            ink.strokeWidth=1.6f*d
            val ticks=min(61,dial.values.size)
            for(i in 0 until ticks){
                val at=DialScale93.angle(i,ticks)
                val rad=Math.toRadians(at.toDouble())
                val dx=cos(rad).toFloat();val dy=sin(rad).toFloat()
                ink.color=if(at<=angle)sw.accent else sw.edge
                val start=radius-d*7;val end=start-if(i%5==0)d*12 else d*5
                c.drawLine(x+dx*start,y+dy*start,x+dx*end,y+dy*end,ink)
            }
            val rad=Math.toRadians(angle.toDouble());ink.style=Paint.Style.FILL
            ink.color=sw.text;c.drawCircle(x+radius*cos(rad).toFloat(),y+radius*sin(rad).toFloat(),d*6,ink)
            ink.textAlign=Paint.Align.CENTER;ink.textSize=min(radius*.23f,17*d)
            c.drawText((value+1).toString()+" / "+dial.values.size,x,y+ink.textSize*.35f,ink)
        }
        override fun performClick():Boolean {super.performClick();return true}
        override fun onTouchEvent(e:MotionEvent):Boolean{
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN -> parent.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP -> {parent.requestDisallowInterceptTouchEvent(false);performClick();return true}
                MotionEvent.ACTION_CANCEL -> {parent.requestDisallowInterceptTouchEvent(false);return true}
            }
            val dx=e.x-width*.5f;val dy=e.y-height*.51f
            if(hypot(dx,dy)>min(width,height)*.21f){
                val angle=Math.toDegrees(atan2(dy,dx).toDouble()).toFloat()
                set(DialScale93.index(angle,dial.values.size))
            }
            return true
        }
    }
}
