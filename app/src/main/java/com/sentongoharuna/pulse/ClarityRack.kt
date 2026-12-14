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

/** Independent from Android media volume and the recorded MP4 and WAV samples. */
internal object MonitorLevel {
    const val key="audio.main.wav.monitor"
    val default=DevelopUgandaV272FieldSoundContinuity.WavOptions().monitorPercent
    fun get(c:android.content.Context)=WorkflowSetup.prefs(c).getInt(key,default).coerceIn(0,100)
    fun set(c:android.content.Context,v:Int)=WorkflowSetup.prefs(c).edit().putInt(key,v.coerceIn(0,100)).apply()
}

/** A single source of truth for the loupe, Review copy and recording preferences. */
internal class ClarityRack(private val a:Activity,private val changed:()->Unit):LinearLayout(a) {
    private val skin=InterfaceSkin.active(a)
    private val density=resources.displayMetrics.density
    private fun px(n:Int)=(density*n).roundToInt()
    private val deck=skin.deck
    private val raised=skin.depth>0 && SwitchDesign.raised(a)
    private val names=listOf("Detail","Smooth","Rate boost","WAV vol")
    private val helper=when(deck){
        ConsoleStyle.LINES->"Slide to set  ·  Tap for exact values"
        ConsoleStyle.CERAMIC->"Swipe dials  ·  Tap to fine-tune"
        ConsoleStyle.MIXER->"Slide up or down"
        ConsoleStyle.TAPE->"Jog sideways  ·  Slide up for fine steps"
        ConsoleStyle.SAMPLER->"Tap − / +   ·   Hold to repeat"
        ConsoleStyle.DASH->"Turn the rims  ·  Tap to adjust"
    }
    private val channels=listOf("detail","smooth","rate","monitor")
    private val maximum=intArrayOf(150,100,60,100)
    private val defaults=intArrayOf(65,30,20,MonitorLevel.default)
    private val strip=LinearLayout(a)
    private val caption=WorkflowSetup.title(a,"")
    private var mode=DevelopUgandaModeProfiles.selected(a).page
    private var current=Clarity.cameraStyle(a,mode)
    private val dials=channels.indices.map { Dial(it) }
    private fun values(s:ClarityStyle)=intArrayOf(s.strength,s.smoothing,s.boost,MonitorLevel.get(a))
    private fun armed(i:Int,s:ClarityStyle)=when(i) {
        0 -> s.enabled && s.sharpen
        1 -> s.enabled && s.smooth
        2 -> s.richer
        else -> MonitorLevel.get(a)>0
    }
    private fun save(index:Int,value:Int,enable:Boolean?=null) {
        if(index==3){
            MonitorLevel.set(a,value)
            sync()
            return
        }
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
        caption.text=helper
        caption.contentDescription=studioName(mode)+". "+helper+". WAV volume always controls Main headphones."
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
        caption.textSize=if(deck==ConsoleStyle.MIXER)12f else 13f
        val columns=when(deck){
            ConsoleStyle.LINES->1
            ConsoleStyle.TAPE,ConsoleStyle.SAMPLER->2
            else->4
        }
        strip.orientation=VERTICAL
        for(group in order.chunked(columns)){
            val row=LinearLayout(a)
            for(dial in group)row.addView(dial,LayoutParams(0,-2,1f))
            strip.addView(row,LayoutParams(-1,-2))
        }
        addView(strip,LayoutParams(-1,-2))
        sync()
    }
    private fun edit(i:Int) {
        val page=mode
        val s=Clarity.cameraStyle(a,page)
        val body=WorkflowSetup.column(a)
        var on=armed(i,s)
        val explanation=if(i==3) "Headphone volume for the next Main take with wired or USB monitoring and a companion WAV. Zero mutes monitoring. The recorded sound and phone volume stay unchanged."
        else if(i==2) "Boost the automatic master bitrate. Manual rates, Safe mode and the device limit take priority." else
            "Affects the Clarity loupe and filtered Review copy. Enabling this setting also enables the filter. The original stays untouched."
        body.addView(WorkflowSetup.title(a,explanation).apply { setPadding(0,0,0,px(10)) })
        if(i!=3)WorkflowSetup.toggleFor(a,body,if(i==2)"Higher master bitrate" else if(i==0)"Sharpen detail" else "Smooth flat areas",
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
        val distinct=if(deck.hardware && raised && skin.flag("sliders3d")) {
            val direct=PhotoDial(a,names[i],(0..bar.max).map{"$it%"},{n->bar.progress=n},false,{s->value.text=names[i]+"   "+s})
            direct.tag="rack_face"
            direct.display(bar.progress)
            direct
        }else null
        fun reflect() {
            distinct?.display(bar.progress)
            value.text=names[i]+"   "+bar.progress+"%"
            ViewCompat.setStateDescription(bar,bar.progress.toString()+"%")
        }
        reflect()
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean)=reflect()
            override fun onStartTrackingTouch(b:SeekBar) {}
            override fun onStopTrackingTouch(b:SeekBar) { WorkflowTouch.action(b) }
        })
        if(distinct!=null){
            val wrap=LinearLayout(a).apply{gravity=Gravity.CENTER}
            val size=when(deck){
                ConsoleStyle.MIXER->px(100)
                ConsoleStyle.DASH->px(130)
                else->-1
            }
            wrap.addView(distinct,LayoutParams(size,-2))
            body.addView(wrap,LayoutParams(-1,-2))
        }
        body.addView(bar)
        val step=StudioTileGrid(a,70,3)
        step.addView(WorkflowSetup.button(a,"− 1","rack_minus"){ bar.progress-- })
        step.addView(WorkflowSetup.button(a,"Default","rack_default"){ bar.progress=defaults[i] })
        step.addView(WorkflowSetup.button(a,"+ 1","rack_plus"){ bar.progress++ })
        body.addView(step)
        val jumps=StudioTileGrid(a,68,4)
        for(n in intArrayOf(0,maximum[i]/4,maximum[i]/2,maximum[i])){
            jumps.addView(WorkflowSetup.button(a,if(n==0 && i==3)"Mute" else "$n%","rack_jump_$n"){bar.progress=n})
        }
        body.addView(jumps)
        val target=if(i==3)"Main headphones" else studioName(page)
        val dialog=DevelopUgandaDialogStyler.PageBuilder(a)
            .setTitle(target+" · "+names[i]).setView(ScrollView(a).apply{addView(body)})
            .setNegativeButton("Cancel",null).setPositiveButton("Apply",null).show()
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).apply{
            tag="rack_apply"
            contentDescription="Apply to "+target
            setOnClickListener{
                WorkflowTouch.action(it)
                if(page==mode)save(i,bar.progress,on)
                dialog.dismiss()
            }
        }
    }

    private inner class Dial(val index:Int):View(a) {
        val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        val slop=ViewConfiguration.get(a).scaledTouchSlop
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
            contentDescription=if(index==3)"Main WAV headphone volume" else names[index]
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
            val extent=when(deck){
                ConsoleStyle.CERAMIC->63+34*extra
                ConsoleStyle.LINES->26+22*extra
                ConsoleStyle.MIXER->169+48*extra
                ConsoleStyle.SAMPLER->40+28*extra
                ConsoleStyle.DASH->82+22*extra
                ConsoleStyle.TAPE->44+30*extra
            }
            setMeasuredDimension(MeasureSpec.getSize(w),resolveSize((density*extent).roundToInt(),h))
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
        private var direction=0
        private var startPage=mode
        private var previousAngle=0.0
        private var turn=0.0
        private var fine=false
        private val amount=skin.n("padStep",5,1,10)
        private val turnRange=skin.n("turn",270,180,360)
        private fun angle(e:MotionEvent)=Math.toDegrees(kotlin.math.atan2(
            (e.y-gaugeY()).toDouble(),(e.x-width*.5).toDouble()))
        private fun gaugeY()=minOf(42*density,height*.40f)
        private val pulse=object:Runnable{
            override fun run(){
                if(!isPressed || direction==0 || cancelled || mode!=startPage || !isAttachedToWindow)return
                dragging=true
                preview(value+direction*amount)
                postDelayed(this,115)
            }
        }
        private fun preview(n:Int){
            val next=n.coerceIn(0,maximum[index])
            if(value!=next) update(next,if(index==3)next>0 else active)
        }
        override fun onDetachedFromWindow(){
            removeCallbacks(pulse)
            super.onDetachedFromWindow()
        }
        override fun onTouchEvent(e:MotionEvent):Boolean {
            val vertical=deck==ConsoleStyle.MIXER
            val rotary=deck==ConsoleStyle.DASH
            val pad=deck==ConsoleStyle.SAMPLER
            val tape=deck==ConsoleStyle.TAPE
            val w=width.coerceAtLeast(1).toFloat()
            fun padSide(x:Float)=when{ x<w*.29f->-1;x>w*.71f->1;else->0 }
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startPage=mode
                    start=value;downX=e.x;downY=e.y;dragging=false;cancelled=false;isPressed=true
                    fine=false;turn=0.0;previousAngle=angle(e)
                    direction=if(pad)padSide(e.x) else 0
                    if(direction!=0)postDelayed(pulse,ViewConfiguration.getLongPressTimeout().toLong())
                    if(vertical || rotary)parent?.requestDisallowInterceptTouchEvent(true)
                    invalidate()
                }
                MotionEvent.ACTION_POINTER_DOWN -> {cancelled=true;removeCallbacks(pulse)}
                MotionEvent.ACTION_MOVE -> {
                    if(mode!=startPage)cancelled=true
                    val dx=e.x-downX
                    val dy=e.y-downY
                    if(pad && (padSide(e.x)!=direction || abs(dy)>slop))cancelled=true
                    if(!dragging && !vertical && !rotary && abs(dy)>slop && abs(dy)>abs(dx))cancelled=true
                    if(!pad && !cancelled && !dragging && (abs(dx)>slop || ((vertical || rotary) && abs(dy)>slop))){
                        dragging=true;parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if(dragging && !cancelled && !pad) {
                        val travel=skin.n("travel",150,90,260)*density
                        val limit=maximum[index]
                        when {
                            vertical -> preview((start-dy*limit/(height-82*density).coerceAtLeast(1f)).roundToInt())
                            rotary -> {
                                val now=angle(e)
                                if(kotlin.math.hypot(e.x-w/2,e.y-gaugeY())>8*density){
                                    turn+=(now-previousAngle+540.0)%360.0-180.0
                                    preview((start+turn*limit/turnRange).roundToInt())
                                }
                                previousAngle=now
                            }
                            tape -> {
                                val nextFine=dy < -22*density
                                if(nextFine!=fine){fine=nextFine;start=value;downX=e.x;invalidate()}
                                preview((start+(e.x-downX)*limit/travel/(if(fine)5f else 1f)).roundToInt())
                            }
                            deck==ConsoleStyle.LINES->preview(((e.x/w-.29f)/.48f*limit).roundToInt())
                            else->preview((start+dx*limit/travel).roundToInt())
                        }
                    }
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                    removeCallbacks(pulse)
                    isPressed=false;parent?.requestDisallowInterceptTouchEvent(false)
                    if(cancelled || mode!=startPage || e.actionMasked==MotionEvent.ACTION_CANCEL ||
                        (pad && padSide(e.x)!=direction))sync()
                    else if(dragging) { WorkflowTouch.action(this);save(index,value) }
                    else if(pad && direction!=0){WorkflowTouch.action(this);save(index,start+direction*amount)}
                    else performClick()
                    dragging=false;fine=false;direction=0;invalidate()
                }
            }
            return true
        }
        private val shortName=listOf("Detail","Smooth","Rate","WAV vol")[index]
        private val instrument by lazy {ConsoleArt(deck)}
        private val dialTint=when(skin.knob){"Brass"->0xffffb75c.toInt();"Silver"->0xffe2e5ea.toInt();else->skin.accent}
        override fun onDraw(c:Canvas) {
            val w=width.toFloat()
            val h=height.toFloat()
            val cx=w*.5f
            val cy=31*density
            val r=minOf(w*.34f,28*density)
            val tint=if(active) skin.accent else ColorUtils.blendARGB(skin.ink,skin.panel,.32f)
            val percent=value.toFloat()/maximum[index]
            if(isFocused) {
                ink.style=Paint.Style.STROKE;ink.color=tint;ink.strokeWidth=density
                c.drawRoundRect(1f,1f,w-1f,h-1f,density*8,density*8,ink)
            }
            if(deck!=ConsoleStyle.CERAMIC){
                c.save();c.scale(density,density)
                instrument.channel(c,w/density,h/density,percent,
                    if(deck==ConsoleStyle.MIXER || deck==ConsoleStyle.DASH)shortName else names[index],
                    if(active)"$value%" else if(index==3)"MUTE" else "Off $value%",
                    active,skin.ink,if(deck==ConsoleStyle.LINES)skin.accent else dialTint,
                    isPressed,direction,fine,raised,index)
                c.restore()
                return
            }
            c.save()
            c.translate(cx,cy)
            c.scale(r/50f,r/50f)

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
            if(raised){
                rim.setBounds(-38,-38,38,38);rim.draw(c)
                face.setBounds(-35,-35,35,35);face.draw(c)
            }else{ink.color=skin.panel;c.drawCircle(0f,0f,37f,ink)}
            c.rotate(-135f+270f*percent)
            ink.color=if(silver)skin.page else tint
            ink.strokeWidth=4.7f;c.drawLine(0f,-29f,0f,-15f,ink)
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
