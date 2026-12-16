package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.GradientDrawable.Orientation.*
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.*
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class SwitchFace(val title:String) {
    GRIP("Ribbed"), PIANO("Polished"), ROCKER("Rocker"), DIAL("Dial"),
    KEYS("Twin keys"), BRASS("Brass latch"), GUARD("Guarded"), PILL("Graphite slider")
}

internal object SwitchDesign {
    val stages = listOf("Home")+WorkflowSetup.stages
    fun stage(id:String):String {
        val key=id.removePrefix("desk_")
        return when {
            key.startsWith("path_switch_") -> stages.getOrNull(key.substringAfterLast('_').toIntOrNull() ?: 0) ?: "Home"
            key.startsWith("tools.direct.") -> when(key.substringAfterLast('.').toIntOrNull()) {
                1,2,3,10 -> "Prepare"
                4,5,6,7 -> "Direct"
                else -> "Shoot"
            }
            key.startsWith("frame") || key.startsWith("resolution") || key.startsWith("framing") -> "Prepare"
            key.startsWith("spot") || key.startsWith("direct") -> "Direct"
            key.startsWith("composition") || key.startsWith("focus") -> "Shoot"
            key.startsWith("match") || key.startsWith("shot_match") || key.startsWith("review") -> "Review"
            key.startsWith("delivery") || key.startsWith("export") -> "Deliver"
            key.startsWith("tool") || key.startsWith("advanced") -> "Advanced"
            else -> stages.firstOrNull { key.startsWith(it+".") } ?: "Home"
        }
    }
    fun face(c:Context,stage:String):SwitchFace {
        val stored=WorkflowSetup.prefs(c).getString("switch.face.$stage",null)
        return SwitchFace.entries.firstOrNull { it.name==stored }
            ?: if (graphite(c)) SwitchFace.PILL else SwitchFace.entries[stages.indexOf(stage).coerceAtLeast(0)]
    }
    fun graphite(c:Context):Boolean {
        val look=InterfaceSkin.active(c)
        return look.string("track",if(look.graphite)"Graphite" else "Standard")=="Graphite"
    }
    fun speed(c:Context)=WorkflowSetup.prefs(c).getInt("switch.speed",220).coerceIn(100,500)
    fun travelLeft(c:Context)=WorkflowSetup.prefs(c).getBoolean("switch.left",!graphite(c))
    fun raised(c:Context):Boolean{
        val s=InterfaceSkin.active(c)
        return if(s.flag("unified21",false))s.depth>0 else WorkflowSetup.prefs(c).getBoolean("switch.raised",true)
    }
    fun rotate(c:Context)=WorkflowSetup.prefs(c).getInt("monitor.seconds",4).coerceIn(2,15)
}

/** A passive face. Click, checked state and accessibility stay on the enclosing switch.
 * Horizontal drags use the same performClick path as taps, including trigger safeguards. */
internal class TactileSwitch(c:Context,private val stage:String) : View(c) {
    // Rasterize only the small moving mechanism. No off-screen layer for the panel.
    init { setLayerType(LAYER_TYPE_SOFTWARE,null) }
    private val d=resources.displayMetrics.density
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    private val font=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    private val slop=ViewConfiguration.get(c).scaledTouchSlop
    private var on=false
    private var leftWhenOn=true
    private var initialized=false
    private var position=0f
    private var animator:ValueAnimator?=null
    var face=SwitchDesign.face(c,stage)
        private set
    private var live=Color.rgb(7,148,66)
    private var idle=Color.rgb(203,33,42)
    private var widthDp=88
    private fun metal(vararg colours:Int)=GradientDrawable(TL_BR,colours)
    private val rim=metal(0xff737981.toInt(),0xff13171e.toInt(),0xff050608.toInt(),0xff525761.toInt())
    private val well=metal(0xff030509.toInt(),0xff11151c.toInt(),0xff43474c.toInt())
    private val ring=metal(0xffe5e7e6.toInt(),0xff6c6f70.toInt(),0xff050608.toInt(),0xff25292e.toInt())
    private val brass=metal(0xffffdfa5.toInt(),0xffcc7a45.toInt(),0xff55280f.toInt(),0xffd79253.toInt())
    private val design=InterfaceSkin.active(c)
    private var metalEnabled=false
    private var flat=false
    private var darkWell=false
    private val ceramicCap=GradientDrawable(TOP_BOTTOM,intArrayOf(0xff8399ad.toInt(),0xff405369.toInt(),
        0xff233347.toInt(),0xff111c2a.toInt(),0xff41526a.toInt()))
    private val graphiteCap=GradientDrawable(TOP_BOTTOM,intArrayOf(0xff515156.toInt(),0xff38383d.toInt(),0xff2a2a2e.toInt()))
    private val custom=design.deck.takeIf{it.hardware && design.string("track","")=="Interface"}?.let{ConsoleArt(it)}
    private val pilot=StudioHardware.accent(design,design.accent)
    private val cap=if(design.knob=="Silver") GradientDrawable(TOP_BOTTOM,intArrayOf(0xffffffff.toInt(),0xffbdc8d1.toInt(),0xff61717e.toInt())) else GradientDrawable(TOP_BOTTOM,intArrayOf(0xff66676a.toInt(),0xff26272a.toInt(),0xff0a0b0f.toInt()))
    private val gloss=GradientDrawable(TOP_BOTTOM,intArrayOf(0x38ffffff,0x00ffffff,0x24000000))
    private val recess=GradientDrawable(TOP_BOTTOM,intArrayOf(0x84000000.toInt(),0x00000000,0x38000000))
    private fun layer(c:Canvas,g:GradientDrawable,x:Float,y:Float,r:Float,b:Float,radius:Float) {
        g.setBounds(x.roundToInt(),y.roundToInt(),r.roundToInt(),b.roundToInt())
        if(g.cornerRadius!=radius) g.cornerRadius=radius
        g.draw(c)
    }
    fun show(checked:Boolean,motion:Boolean) {
        val p=WorkflowSetup.prefs(context)
        val contrast=p.getBoolean("switch.alt",false)
        live=if(contrast) Color.rgb(0,105,173) else Color.rgb(5,143,62)
        idle=if(contrast) Color.rgb(150,74,8) else Color.rgb(207,35,42)
        if(!contrast)when(design.string("track","Standard")) {
            "Aqua" -> { live=Color.rgb(0,108,109);idle=Color.rgb(131,57,42) }
            "Copper" -> { live=Color.rgb(165,68,17);idle=Color.rgb(63,68,84) }
            "Violet" -> { live=Color.rgb(96,66,176);idle=Color.rgb(79,64,78) }
        }
        flat=!StudioHardware.on(design) || !SwitchDesign.raised(context) || !design.flag("switchMetal")
        metalEnabled=!contrast && !flat
        darkWell=!contrast && SwitchDesign.graphite(context)
        // Cap lights follow the finish. The well keeps the operator's ON/OFF colour scheme.
        leftWhenOn=SwitchDesign.travelLeft(context)
        face=SwitchDesign.face(context,stage)
        val size=p.getInt("switch.size",88).coerceIn(72,92)
        if(size!=widthDp) { widthDp=size;requestLayout() }
        val moving=initialized && on!=checked
        on=checked
        initialized=true
        settle(motion && moving)
    }
    override fun onMeasure(w:Int,h:Int) {
        setMeasuredDimension(resolveSize((widthDp*d).roundToInt(),w),resolveSize((widthDp*.465f*d).roundToInt(),h))
    }
    private fun settle(animate:Boolean) {
        animator?.cancel()
        val end=if(on==leftWhenOn) 0f else 1f
        if(!animate || position==end || !isShown || !StudioCardStyle.motion(context)) {
            position=end;invalidate();return
        }
        animator=ValueAnimator.ofFloat(position,end).apply {
            duration=SwitchDesign.speed(context).toLong()
            interpolator=when(face) {
                SwitchFace.GRIP,SwitchFace.BRASS -> OvershootInterpolator(1.35f)
                SwitchFace.DIAL,SwitchFace.PIANO,SwitchFace.PILL -> AccelerateDecelerateInterpolator()
                SwitchFace.ROCKER,SwitchFace.GUARD -> AccelerateInterpolator(.78f)
                SwitchFace.KEYS -> DecelerateInterpolator(2f)
            }
            addUpdateListener { position=it.animatedValue as Float;invalidate() }
            start()
        }
    }
    override fun onDetachedFromWindow() {
        animator?.cancel();animator=null
        position=if(on==leftWhenOn) 0f else 1f
        super.onDetachedFromWindow()
    }
    fun attachTo(row:View) {
        var x=0f
        var y=0f
        var start=0f
        var dragging=false
        var cancelled=false
        // Let Android's scroll container intercept vertical swipes.
        row.setOnTouchListener { host,event ->
            if(!isShown || !host.isEnabled || !WorkflowSetup.prefs(context).getBoolean("switch.drag",true)) return@setOnTouchListener false
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x=event.x;y=event.y;start=if(on==leftWhenOn) 0f else 1f
                    dragging=false;cancelled=false
                }
                MotionEvent.ACTION_POINTER_DOWN -> { cancelled=true;settle(false) }
                MotionEvent.ACTION_MOVE -> {
                    val dx=event.x-x
                    val dy=abs(event.y-y)
                    if(!dragging && dy>slop && dy>abs(dx)) cancelled=true
                    if(!cancelled && !dragging && abs(dx)>slop && abs(dx)>dy) {
                        dragging=true
                        host.parent?.requestDisallowInterceptTouchEvent(true)
                        animator?.cancel()
                        host.cancelLongPress()
                    }
                    if(dragging && !cancelled) {
                        position=(start+dx/(width-height).coerceAtLeast(1)).coerceIn(0f,1f)
                        invalidate()
                    }
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                    host.parent?.requestDisallowInterceptTouchEvent(false)
                    val commit=!cancelled && event.actionMasked==MotionEvent.ACTION_UP &&
                        (!dragging || ((position<.5f)==leftWhenOn)!=on)
                    val before=on
                    if(commit) host.performClick()
                    if(!commit || before==on) settle(dragging)
                    dragging=false;cancelled=false
                }
            }
            host.isPressed= !cancelled && (event.actionMasked==MotionEvent.ACTION_DOWN || event.actionMasked==MotionEvent.ACTION_MOVE)
            true
        }
    }
    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        if(width==0 || height==0)return
        val scale=minOf(width/90f,height/42f)
        canvas.save()
        canvas.translate((width-90f*scale)/2f,(height-42f*scale)/2f)
        canvas.scale(scale,scale)
        val round=when(face) { SwitchFace.GUARD -> 6f;SwitchFace.ROCKER,SwitchFace.KEYS -> 11f;else -> 21f }
        val f=position.coerceIn(0f,1f)
        val x=21f+48f*position.coerceIn(-.018f,1.018f)
        val lit=if(leftWhenOn) 1f-f else f
        val hue=if(darkWell)0xff19191b.toInt() else ColorUtils.blendARGB(idle,live,lit)
        if(custom!=null && metalEnabled){
            custom.switch(canvas,f,leftWhenOn,pilot)
            canvas.restore()
            return
        }
        if(flat || face==SwitchFace.PILL){
            // The word and the sliding cap occupy opposite ends in either travel direction.
            ink.style=Paint.Style.FILL
            if(!flat)layer(canvas,well,0f,1f,90f,42f,21f)
            ink.color=if(flat)design.border else 0xff08080a.toInt()
            canvas.drawRoundRect(0f,1f,90f,41f,20f,20f,ink)
            ink.color=hue
            canvas.drawRoundRect(2f,3f,88f,39f,18f,18f,ink)
            if(!flat)layer(canvas,recess,2f,3f,88f,39f,18f)
            ink.color=Color.WHITE
            ink.textSize=13.5f;ink.typeface=font;ink.textAlign=Paint.Align.CENTER
            val base=21f-(ink.ascent()+ink.descent())*.5f
            ink.alpha=(255*f*f).roundToInt()
            canvas.drawText(if(leftWhenOn)"OFF" else "ON",21f,base,ink)
            ink.alpha=(255*(1f-f)*(1f-f)).roundToInt()
            canvas.drawText(if(leftWhenOn)"ON" else "OFF",69f,base,ink)
            ink.alpha=255
            val center=26f+38f*f
            if(flat){
                ink.color=if(darkWell)ColorUtils.blendARGB(0xff88898e.toInt(),pilot,lit) else Color.WHITE
                canvas.drawCircle(center,21f,12f,ink)
            }else{
                ink.color=0xb0000000.toInt()
                canvas.drawRoundRect(center-25f,3f,center+25f,41f,19f,19f,ink)
                layer(canvas,ring,center-24f,2.5f,center+24f,38f,18f)
                val ceramic=design.ceramic && metalEnabled
                layer(canvas,if(ceramic)ceramicCap else graphiteCap,center-23f,3.7f,center+23f,37f,17f)
                if(ceramic && design.glaze){
                    ink.color=0x54e9f6ff
                    canvas.drawRoundRect(center-13f,6.2f,center+8f,8f,1f,1f,ink)
                }
                val signal=if(metalEnabled)pilot else Color.WHITE
                ink.color=if(ceramic)0xff0c1520.toInt() else ColorUtils.setAlphaComponent(signal,(lit*37).toInt())
                canvas.drawRoundRect(center-11f,16f,center+11f,25f,5f,5f,ink)
                ink.color=ColorUtils.blendARGB(0xffa2a3a6.toInt(),signal,lit)
                canvas.drawRoundRect(center-7.5f,18.5f,center+7.5f,22.5f,2f,2f,ink)
            }
            canvas.restore()
            return
        }
        layer(canvas,rim,0f,0f,90f,42f,round)
        layer(canvas,well,1.3f,1.3f,88.7f,40.7f,round-1.3f)
        ink.style=Paint.Style.FILL
        ink.color=hue
        canvas.drawRoundRect(4.5f,4.5f,85.5f,37.5f,round-4f,round-4f,ink)
        layer(canvas,recess,4.5f,4.5f,85.5f,37.5f,round-4f)
        fun word(str:String,at:Float,opacity:Float) {
            ink.color=Color.WHITE
            ink.alpha=(opacity*255).roundToInt()
            ink.textSize=14f
            ink.typeface=font;ink.textAlign=Paint.Align.CENTER
            canvas.drawText(str,at,21f-(ink.ascent()+ink.descent())/2f,ink)
        }
        if(face==SwitchFace.KEYS) {
            layer(canvas,cap,x-17f,4f,x+17f,38f,7f)
            layer(canvas,gloss,5f,5f,85f,37f,6f)
            word(if(leftWhenOn)"OFF" else "ON",23f,.48f+.52f*f)
            word(if(leftWhenOn)"ON" else "OFF",67f,1f-.52f*f)
        } else {
            word(if(leftWhenOn)"OFF" else "ON",25f,f*f)
            word(if(leftWhenOn)"ON" else "OFF",65f,(1f-f)*(1f-f))
            val radius=when(face) { SwitchFace.GUARD -> 4f;SwitchFace.ROCKER -> 8f;else -> 18f }
            ink.color=0x66000000
            canvas.drawRoundRect(x-19.8f,2.8f,x+19.8f,41f,radius+2f,radius+2f,ink)
            layer(canvas,if(face==SwitchFace.BRASS || design.knob=="Brass")brass else ring,x-18f,3f,x+18f,39f,radius)
            val r=if(face==SwitchFace.BRASS) 15f else 16.5f
            layer(canvas,cap,x-r,21f-r,x+r,21f+r,radius)
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=1.1f
            ink.color=0x90ffffff.toInt()
            if(radius==18f)canvas.drawArc(x-r+1,22f-r,x+r-1,20f+r,202f,65f,false,ink)
            if(face==SwitchFace.GRIP || face==SwitchFace.GUARD || face==SwitchFace.ROCKER) {
                val mid=if(face==SwitchFace.GRIP) x+5 else x
                for(i in -2..2) {
                    val line=mid+i*2.45f
                    val half=if(face==SwitchFace.ROCKER) 11f else 7f-abs(i)*.45f
                    ink.color=0xff101116.toInt();canvas.drawLine(line,21f-half,line,21f+half,ink)
                    ink.color=0x627f858a;canvas.drawLine(line+1f,21f-half,line+1f,21f+half,ink)
                }
            }
            if(face==SwitchFace.DIAL || face==SwitchFace.BRASS) {
                canvas.save()
                canvas.rotate(110f*f-55f,x,21f)
                ink.color=if(face==SwitchFace.BRASS) 0xfffed195.toInt() else Color.WHITE
                ink.strokeWidth=2.4f;canvas.drawLine(x,7.5f,x,16f,ink)
                canvas.restore()
                if(face==SwitchFace.DIAL) {
                    ink.strokeWidth=1f;ink.color=0xbbadc7d8.toInt()
                    canvas.save();canvas.rotate(-90f,x,21f)
                    repeat(11) { canvas.drawLine(x,6f,x,8f,ink);canvas.rotate(18f,x,21f) }
                    canvas.restore()
                }
            }
            if(face==SwitchFace.GUARD) {
                ink.color=Color.LTGRAY
                for(i in listOf(-13f,13f))for(j in listOf(10f,32f))canvas.drawCircle(x+i,j,1f,ink)
            }
        }
        if(metalEnabled && face!=SwitchFace.KEYS){
            val y=if(face==SwitchFace.DIAL || face==SwitchFace.BRASS)30f else 21f
            ink.style=Paint.Style.FILL
            ink.color=0xff04080e.toInt()
            canvas.drawRoundRect(x-9f,y-3.6f,x+9f,y+3.6f,3f,3f,ink)
            ink.color=ColorUtils.blendARGB(0xff949da4.toInt(),pilot,lit)
            canvas.drawRoundRect(x-7.6f,y-2f,x+7.6f,y+2f,2f,2f,ink)
            if(lit>.7f){
                ink.color=0xaaffffff.toInt();canvas.drawRoundRect(x-6f,y-1.4f,x+6f,y-.4f,1f,1f,ink)
            }
        }
        canvas.restore()
    }
}
