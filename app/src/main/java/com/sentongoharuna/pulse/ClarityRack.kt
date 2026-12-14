package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/** A single source of truth for the loupe, Review copy and recording preferences. */
internal class ClarityRack(private val a:Activity,private val changed:()->Unit):LinearLayout(a) {
    private val skin=InterfaceSkin.active(a)
    private val density=resources.displayMetrics.density
    private fun px(n:Int)=(density*n).roundToInt()
    private val names=listOf("Detail","Smooth","Rate boost")
    private val channels=listOf("detail","smooth","rate")
    private val maximum=intArrayOf(150,100,60)
    private val defaults=intArrayOf(65,30,20)
    private val strip=LinearLayout(a)
    private val caption=WorkflowSetup.title(a,"")
    private var mode=DevelopUgandaModeProfiles.selected(a).page
    private var current=Clarity.cameraStyle(a,mode)
    private val dials=channels.indices.map { Dial(it) }
    private fun values(s:ClarityStyle)=intArrayOf(s.strength,s.smoothing,s.boost)
    private fun armed(i:Int,s:ClarityStyle)=when(i) {
        0 -> s.enabled && s.sharpen
        1 -> s.enabled && s.smooth
        else -> s.richer
    }
    private fun save(index:Int,value:Int,enable:Boolean?=null) {
        val s=Clarity.cameraStyle(a,mode)
        val v=value.coerceIn(0,maximum[index])
        val next=when(index) {
            0 -> s.copy(strength=v,enabled=enable==true || s.enabled,sharpen=enable ?: s.sharpen)
            1 -> s.copy(smoothing=v,enabled=enable==true || s.enabled,smooth=enable ?: s.smooth)
            else -> s.copy(boost=v,richer=enable ?: s.richer)
        }
        WorkflowSetup.prefs(a).edit().putString(Clarity.key(mode),next.encode()).apply()
        changed()
        sync()
    }
    fun sync() {
        mode=DevelopUgandaModeProfiles.selected(a).page
        current=Clarity.cameraStyle(a,mode)
        val v=values(current)
        dials.forEachIndexed { i,dial -> dial.update(v[i],armed(i,current)) }
        caption.text=studioName(mode)+"   /   Clarity & bitrate"
    }
    init {
        tag="clarity_rack"
        orientation=VERTICAL
        background=StudioCardStyle.surface(a,ColorUtils.blendARGB(skin.page,Color.BLACK,.18f))
        setPadding(px(7),px(5),px(7),px(5))
        caption.setTextColor(skin.accent)
        caption.setPadding(px(5),0,0,px(1))
        ViewCompat.setAccessibilityHeading(caption,true)
        addView(caption)
        val order=if(skin.flag("reverseKnobs",false))dials.reversed() else dials
        for(dial in order)strip.addView(dial,LayoutParams(0,-2,1f))
        addView(strip)
        sync()
    }
    private fun edit(i:Int) {
        val page=mode
        val s=Clarity.cameraStyle(a,page)
        val body=WorkflowSetup.column(a)
        var on=armed(i,s)
        val explanation=if(i==2) "Boost the automatic master bitrate. Manual rates, Safe mode and the device limit take priority." else
            "Affects the Clarity loupe and filtered Review copy. Enabling this setting also enables the filter. The original stays untouched."
        body.addView(WorkflowSetup.title(a,explanation).apply { setPadding(0,0,0,px(10)) })
        WorkflowSetup.toggleFor(a,body,if(i==2)"Higher master bitrate" else if(i==0)"Sharpen detail" else "Smooth flat areas",
            "rack_enabled","Shoot",{on}) { on=it }
        val value=WorkflowSetup.title(a,"").apply { gravity=Gravity.CENTER;setTextColor(skin.accent);setPadding(0,px(9),0,0) }
        body.addView(value)
        val bar=SeekBar(a).apply {
            tag="rack_value"
            max=maximum[i]
            progress=values(s)[i]
            contentDescription=names[i]
            minimumHeight=px(48)
            progressTintList=android.content.res.ColorStateList.valueOf(skin.accent)
            thumbTintList=progressTintList
        }
        fun reflect() {
            value.text=names[i]+"   "+bar.progress+"%"
            ViewCompat.setStateDescription(bar,bar.progress.toString()+"%")
        }
        reflect()
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean)=reflect()
            override fun onStartTrackingTouch(b:SeekBar) {}
            override fun onStopTrackingTouch(b:SeekBar) { WorkflowTouch.action(b) }
        })
        body.addView(bar)
        val step=StudioTileGrid(a,70,3)
        step.addView(WorkflowSetup.button(a,"− 1","rack_minus"){ bar.progress-- })
        step.addView(WorkflowSetup.button(a,"Default","rack_default"){ bar.progress=defaults[i] })
        step.addView(WorkflowSetup.button(a,"+ 1","rack_plus"){ bar.progress++ })
        body.addView(step)
        val dialog=WorkflowSetup.sheet(a,studioName(page)+" · "+names[i],body)
        dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE)?.text="Cancel"
        body.addView(WorkflowSetup.button(a,"Apply to "+studioName(page),"rack_apply") {
            if(page==mode)save(i,bar.progress,on)
            dialog.dismiss()
        },LayoutParams(-1,-2).apply { topMargin=px(10) })
    }

    private inner class Dial(val index:Int):View(a) {
        val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        val slop=ViewConfiguration.get(a).scaledTouchSlop
        val custom=skin.deck.takeIf{it.hardware && skin.knob=="Interface" && skin.depth>0 && SwitchDesign.raised(a)}?.let{ConsoleArt(it)}
        val silver=skin.knob=="Silver"
        val metal=if(silver) intArrayOf(0xffffffff.toInt(),0xffbec7cb.toInt(),0xff65727d.toInt())
            else intArrayOf(0xff56626c.toInt(),0xff26313a.toInt(),0xff0b1119.toInt())
        val rim=GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if(skin.knob=="Brass")intArrayOf(0xffffe5aa.toInt(),0xffa95e2b.toInt(),0xffffb56d.toInt())
            else intArrayOf(0xffc9d5d6.toInt(),0xff364652.toInt(),0xff11161d.toInt())).apply { shape=GradientDrawable.OVAL }
        val face=GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,metal).apply {shape=GradientDrawable.OVAL}
        var value=0
        var start=0
        var active=false
        var downX=0f
        var downY=0f
        var dragging=false
        var cancelled=false
        init {
            tag="knob_"+channels[index]
            isFocusable=true
            isClickable=true
            contentDescription=names[index]
            setLayerType(LAYER_TYPE_SOFTWARE,null)
            setOnClickListener { WorkflowTouch.action(it);edit(index) }
            WorkflowTouch.bind(this,WorkflowTouch.Group.TOOLS)
        }
        fun update(n:Int,on:Boolean) {
            value=n
            active=on
            ViewCompat.setStateDescription(this,"$value%"+if(active)"" else ", off")
            invalidate()
        }
        override fun onMeasure(w:Int,h:Int) {
            val extra=resources.configuration.fontScale.coerceIn(1f,1.8f)
            setMeasuredDimension(MeasureSpec.getSize(w),resolveSize((density*(60+34*extra)).roundToInt(),h))
        }
        override fun onInitializeAccessibilityNodeInfo(info:AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.className="android.widget.SeekBar"
            info.rangeInfo=AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,0f,maximum[index].toFloat(),value.toFloat())
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
            if(value>0)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
            if(value<maximum[index])info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        }
        override fun performAccessibilityAction(action:Int,args:Bundle?):Boolean {
            val v=when(action) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> value+1
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> value-1
                AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id ->
                    args?.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE)?.takeIf { it.isFinite() }?.roundToInt() ?: return false
                else -> return super.performAccessibilityAction(action,args)
            }
            save(index,v);return true
        }
        override fun onKeyDown(key:Int,event:KeyEvent):Boolean {
            if(key==KeyEvent.KEYCODE_DPAD_LEFT || key==KeyEvent.KEYCODE_DPAD_RIGHT) {
                save(index,value+if(key==KeyEvent.KEYCODE_DPAD_RIGHT)1 else -1)
                return true
            }
            return super.onKeyDown(key,event)
        }
        override fun onTouchEvent(e:MotionEvent):Boolean {
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    start=value;downX=e.x;downY=e.y;dragging=false;cancelled=false;isPressed=true
                }
                MotionEvent.ACTION_POINTER_DOWN -> cancelled=true
                MotionEvent.ACTION_MOVE -> {
                    val dx=e.x-downX
                    val dy=abs(e.y-downY)
                    if(!dragging && dy>slop && dy>abs(dx))cancelled=true
                    if(!cancelled && abs(dx)>slop && !dragging) {
                        dragging=true;parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if(dragging && !cancelled) {
                        val travel=skin.n("travel",150,90,260)*density
                        val n=(start+dx*maximum[index]/travel).roundToInt().coerceIn(0,maximum[index])
                        if(value!=n)update(n,active)
                    }
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                    isPressed=false;parent?.requestDisallowInterceptTouchEvent(false)
                    if(cancelled || e.actionMasked==MotionEvent.ACTION_CANCEL)sync()
                    else if(dragging) { WorkflowTouch.action(this);save(index,value) }
                    else performClick()
                    dragging=false
                }
            }
            return true
        }
        override fun onDraw(c:Canvas) {
            val w=width.toFloat()
            val h=height.toFloat()
            val cx=w*.5f
            val cy=31*density
            val r=minOf(w*.34f,28*density)
            val tint=if(active) skin.accent else ColorUtils.blendARGB(skin.ink,skin.panel,.4f)
            if(isFocused) {
                ink.style=Paint.Style.STROKE;ink.color=tint;ink.strokeWidth=density
                c.drawRoundRect(1f,1f,w-1f,h-1f,density*8,density*8,ink)
            }
            c.save()
            c.translate(cx,cy)
            c.scale(r/50f,r/50f)
            val percent=value.toFloat()/maximum[index]
            if(custom!=null){
                custom.dial(c,percent,tint,isPressed)
            }else{
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=3f;ink.strokeCap=Paint.Cap.ROUND
            ink.color=skin.border;c.drawArc(-46f,-46f,46f,46f,135f,270f,false,ink)
            ink.color=tint;c.drawArc(-46f,-46f,46f,46f,135f,270f*percent,false,ink)
            c.save()
            c.rotate(-135f)
            for(i in 0..20) {
                ink.color=if(i<=20*percent)tint else skin.border
                ink.strokeWidth=if(i%5==0)2.6f else 1.35f
                c.drawLine(0f,-50f,0f,if(i%5==0)-44f else -48f,ink)
                c.rotate(13.5f)
            }
            c.restore()
            ink.style=Paint.Style.FILL;ink.color=Color.BLACK;c.drawCircle(0f,2f,40f,ink)
            rim.setBounds(-38,-38,38,38);rim.draw(c)
            face.setBounds(-35,-35,35,35);face.draw(c)
            c.rotate(-135f+270f*percent)
            ink.color=if(silver)skin.page else tint
            ink.strokeWidth=4.7f;c.drawLine(0f,-29f,0f,-15f,ink)
            }
            c.restore()
            ink.style=Paint.Style.FILL
            ink.textAlign=Paint.Align.CENTER
            fun label(s:String,y:Float,font:Typeface,size:Float,color:Int) {
                ink.typeface=font;ink.color=color;ink.textSize=size*density*resources.configuration.fontScale.coerceIn(.95f,1.55f)
                val span=ink.measureText(s)
                if(span>w-6*density && span>0f)ink.textSize*=((w-6*density)/span).coerceAtLeast(.25f)
                c.drawText(s,cx,y,ink)
            }
            label((if(active)"" else "OFF · ")+"$value%",cy+r+(h-cy-r)*.34f,Typeface.MONOSPACE,12f,tint)
            label(names[index],h-4*density,skin.font(false),13f,skin.ink)
        }
    }
}
