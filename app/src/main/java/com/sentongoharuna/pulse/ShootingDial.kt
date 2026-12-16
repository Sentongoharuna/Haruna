package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.min

internal enum class ShootMode(val title:String,val still:Boolean=false,val pro:Boolean=false,val expert:Boolean=false) {
    PHOTO("Photo",true),
    PRO_PHOTO("Pro Photo",true,true),
    EXPERT_PHOTO("Expert Photo",true,true,true),
    VIDEO("Video"),
    PRO_VIDEO("Pro Video",false,true),
    EXPERT_VIDEO("Expert Video",false,true,true),
    SLOW("Slow Motion"),
    LAPSE("Hyperlapse");
    val motion get()=this==SLOW || this==LAPSE
    companion object {
        fun named(value:String?)=entries.firstOrNull{it.name==value}
    }
}

/** A small mechanical dial, the existing resolution readout and an optional strip.
 * Touches outside this view still go to the viewfinder. */
internal class ShootingDial(
    private val host:Activity, resolution:View?, private val current:()->ShootMode,
    private val available:()->List<ShootMode>, private val change:(ShootMode)->Unit,
    private val controls:()->Unit
):LinearLayout(host){
    private val skin=InterfaceSkin.active(host).forCamera()
    private val d=resources.displayMetrics.density
    private fun dp(n:Int)=(d*n+.5f).toInt()
    private val dial=Wheel(host,skin)
    private val line=LinearLayout(host).apply{gravity=Gravity.CENTER}
    private val rail=HorizontalScrollView(host).apply {
        isHorizontalScrollBarEnabled=false;overScrollMode=View.OVER_SCROLL_NEVER
        tag="m4_strip";visibility=GONE
        addView(line,FrameLayout.LayoutParams(-2,-2))
    }
    private fun frame(active:Boolean)=GradientDrawable().apply {
        setColor(if(active)ColorUtils.blendARGB(0xff0b1b26.toInt(),skin.accent,.15f) else 0xdd091922.toInt())
        cornerRadius=dp(14).toFloat()
        setStroke(dp(1).coerceAtLeast(1),if(active)skin.accent else skin.border)
    }
    private fun key(label:String,id:String,active:Boolean=false,action:()->Unit)=TextView(host).apply {
        text=label;tag=id;gravity=Gravity.CENTER
        setTextColor(if(active)skin.accent else Color.WHITE);textSize=13f
        isFocusable=true;minHeight=dp(48)
        background=if(StudioHardware.cameraRaised(host,skin) && skin.flag("cameraKeys")){
            android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x29ffffff),
                frame(active),null).also { layers ->
                val i=layers.addLayer(StudioHardware.plate(skin,StudioHardware.Part.KEY,d,dp(13).toFloat(),skin.accent,active))
                layers.setLayerInset(i,dp(1),dp(1),dp(1),dp(1))
            }
        }else frame(active)
        setPadding(dp(10),dp(3),dp(10),dp(3))
        setOnClickListener {WorkflowTouch.action(it);action()}
    }
    private val label=key("","m4_current"){expand()}
    private val tools=key("Set","m4_controls"){controls()}
    init{
        orientation=VERTICAL;tag="m4_console";gravity=Gravity.CENTER_HORIZONTAL
        // One translucent backing for the entire dial, preserving the clear individual controls.
        background=GradientDrawable().apply{
            cornerRadius=dp(16).toFloat()
            setColor(if(skin.graphite)0xa8161619.toInt() else 0xb8081520.toInt())
            setStroke(dp(1).coerceAtLeast(1),0x777d9fb5)
        }
        setPadding(dp(4),dp(2),dp(4),dp(2))
        val bar=LinearLayout(host).apply{gravity=Gravity.CENTER;orientation=HORIZONTAL}
        dial.apply {
            tag="m4_wheel";isFocusable=true;isClickable=true
            setOnClickListener {WorkflowTouch.action(it);expand()}
            step={dir->
                val choices=available()
                val i=choices.indexOf(current())
                if(i>=0)select(choices[(i+dir+choices.size)%choices.size])
            }
        }
        bar.addView(dial,LayoutParams(dp(52),dp(52)))
        bar.addView(key("Engine","engine20_open"){
            host.window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.engine?.show(0)
        },LayoutParams(-2,-2))
        bar.addView(label,LayoutParams(-2,-2).apply{marginEnd=dp(5)})
        if(resolution!=null)bar.addView(resolution,LayoutParams(-2,-2).apply{marginEnd=dp(5)})
        bar.addView(tools,LayoutParams(-2,-2))
        addView(rail,LayoutParams(-1,-2))
        val wrap=HorizontalScrollView(host).apply {isHorizontalScrollBarEnabled=false;isFillViewport=true;addView(bar)}
        addView(wrap,LayoutParams(-1,-2))
        refresh()
    }
    private fun select(m:ShootMode){
        rail.visibility=GONE
        if(m!=current())change(m)
        refresh()
    }
    private fun expand(){
        rail.visibility=if(rail.visibility==VISIBLE)GONE else VISIBLE
        refresh()
    }
    fun refresh(){
        val m=current()
        val open=rail.visibility==VISIBLE
        label.text=m.title+if(open)"  ▾" else "  ▴"
        label.contentDescription=m.title+if(open)", close modes" else ", show modes"
        tools.text=if(m.expert)"Expert" else if(m.pro)"Pro" else "Set"
        tools.contentDescription=m.title+" controls"
        dial.contentDescription=m.title+". Tap for shooting modes or swipe to switch"
        dial.position=m.ordinal
        line.removeAllViews()
        if(!open)return
        for(choice in available()){
            val k=key(choice.title,"m4_pick_"+choice.name,m==choice){select(choice)}
            k.isSelected=choice==m
            line.addView(k,LayoutParams(-2,-2).apply {marginEnd=dp(4)})
            if(choice==m)rail.post {if(k.parent===line)rail.scrollTo((k.left+k.width/2-rail.width/2).coerceAtLeast(0),0)}
        }
    }
    private class Wheel(a:Activity,skin:InterfaceSkin):View(a){
        private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        private val accent=skin.accent
        private val raised=StudioHardware.cameraRaised(a,skin) && skin.flag("cameraKeys")
        private val dark=skin.graphite
        private val steel=if(dark)0xff59595c.toInt() else when(skin.knob){"Silver"->0xffb1c8d6.toInt();"Brass"->0xffd2a865.toInt();else->0xff547281.toInt()}
        private val face=GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(steel,0xff1a2b38.toInt(),0xff07121f.toInt())).apply {shape=GradientDrawable.OVAL}
        private val rim=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.WHITE,steel,0xff0b1722.toInt(),steel)).apply {shape=GradientDrawable.OVAL}
        private var start=0f
        var step:(Int)->Unit={}
        var position=0
            set(value){field=value;invalidate()}
        override fun onTouchEvent(e:MotionEvent):Boolean {
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{start=e.x;parent.requestDisallowInterceptTouchEvent(true)}
                MotionEvent.ACTION_UP->{
                    parent.requestDisallowInterceptTouchEvent(false)
                    if(abs(e.x-start)>width*.36f){
                        isPressed=false;WorkflowTouch.action(this);step(if(e.x<start)1 else -1);return true
                    }
                }
                MotionEvent.ACTION_CANCEL->parent.requestDisallowInterceptTouchEvent(false)
            }
            return super.onTouchEvent(e)
        }
        override fun onDraw(c:Canvas){
            val unit=min(width,height)/110f
            c.save();c.translate(width/2f,height/2f);c.scale(unit,unit)
            if(raised){
                ink.shader=null;ink.color=0xb8000000.toInt();c.drawCircle(0f,3f,52f,ink)
                rim.setBounds(-48,-48,48,48);rim.draw(c)
                val dy=if(isPressed)2 else -1;face.setBounds(-43,-43+dy,43,43+dy);face.draw(c)
            }else{
                ink.color=0xff242427.toInt();c.drawCircle(0f,0f,47f,ink)
            }
            ink.shader=null;ink.strokeCap=Paint.Cap.ROUND
            for(i in 0..31){
                ink.strokeWidth=if(i%4==0)3.5f else 1.7f
                ink.color=if(i==position*4)accent else if(i%4==0)Color.WHITE else 0x998cabb8.toInt()
                c.drawLine(0f,-39f,0f,if(i%4==0)-31f else -36f,ink);c.rotate(11.25f)
            }
            c.rotate(45f*position);ink.color=accent;ink.strokeWidth=5f
            c.drawLine(0f,-10f,0f,-25f,ink);c.drawCircle(0f,0f,5f,ink)
            c.restore()
        }
    }
}
