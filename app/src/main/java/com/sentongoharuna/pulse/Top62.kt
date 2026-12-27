package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*

/** Transparent sibling. Only the actual controls own touches, never the preview. */
internal class Top62(private val a:Activity,private val cam:Cam19,private val action:(String)->Unit,private val tick63:()->Unit):FrameLayout(a){
    private val prefs=WorkflowSetup.prefs(a)
    private val prefix="edge62.$cam."
    private val ids=listOf("AF","LUT","Mode","Monitor","Q","Coach")
    private val titles=listOf("Focus","LUT","Shooting mode","Monitor","QMAIN","Live Coach")
    private val widths=listOf(61,62,80,76,68,48)
    private val timeout=listOf(5,1,3,10,15,30,0)
    private val opacity=listOf(0,10,20,35,50,75,100)
    val lens=Lens63(a,cam,action,tick63).also{addView(it,LayoutParams(-2,-2,Gravity.TOP or Gravity.LEFT))}
    private fun px(n:Int)=a.px15(n)
    // Top controls stay beside the island by default; an operator may still choose an idle timeout.
    private fun value(k:String,count:Int)=prefs.getInt(prefix+k,if(k.endsWith(".time"))count-1 else 0).coerceIn(0,count-1)
    private fun shape()=(if(width>=px(600))"wide" else "cover")+(if(width>height)"L" else "P")
    private var wakeAt=SystemClock.elapsedRealtime()
    private val slots=linkedMapOf<String,Rect>()
    private var centre=Rect()
    private var lower=0
    private var safe=Rect()
    private var lastMode=""
    private var lastFocus=""
    private var open=false
    private val legacy=listOf("camera_mode_settings","du.live.coach","develop_uganda_v235_live_grade_panel","v287_main_q_button")
    private val old=mutableMapOf<String,View>()
    private val guide=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=px(1).toFloat();color=0x75f2f8ff}
    init{if(cam==Cam19.TIKTOK)setWillNotDraw(false)}
    override fun onDraw(c:Canvas){
        if(cam!=Cam19.TIKTOK || !Field58.on(a,cam,"guide62") || open)return
        val dy=listOf(.20f,.15f,.25f,.30f)[Field58.index(a,cam,"crop62",4)]
        val w=min(width.toFloat(),height*9f/16)
        val left=(width-w)/2+w*.06f;val right=(width+w)/2-w*.16f
        val top=max(height*.12f,(safe.top+px(52)).toFloat())
        val bottom=min(height*(1f-dy),lower.toFloat())
        val len=px(14)
        for(x in listOf(left,right))for(y in listOf(top,bottom)){
            c.drawLine(x,y,x+if(x==left)len else -len,y,guide)
            c.drawLine(x,y,x,y+if(y==top)len else -len,guide)
        }
    }
    private val access=a.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
    private val hideOld=ViewTreeObserver.OnPreDrawListener{
        if(isShown && windowVisibility==VISIBLE)for(k in legacy){
            val v=old[k]?.takeIf{it.isAttachedToWindow} ?: rootView.findViewWithTag<View>(k)?.also{old[k]=it}
            if(v is FinderKey && v.replacement62!==this)v.replacement62=this
            if(v?.visibility==VISIBLE)v.visibility=INVISIBLE
        }
        true
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();viewTreeObserver.addOnPreDrawListener(hideOld)}
    override fun onDetachedFromWindow(){
        if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(hideOld)
        for(v in old.values)if(v is FinderKey && v.replacement62===this)v.replacement62=null
        old.clear()
        super.onDetachedFromWindow()
    }
    fun reveal(){wakeAt=SystemClock.elapsedRealtime();lens.wake();display()}
    var suppressed63=false
    private var firstFrame=true
    private inner class Key(val keyName:String):View(a){
        val ink=android.text.TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply{
            typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            textAlign=Paint.Align.CENTER
            strokeJoin=Paint.Join.ROUND
        }
        var label=""
        override fun getAccessibilityClassName():CharSequence=Button::class.java.name
        val face=ToolFace60(this)
        val area=RectF()
        var faceHeight=32
        init{
            tag="cam62_$keyName";setWillNotDraw(false)
            isFocusable=true;isSoundEffectsEnabled=false
            contentDescription=titles[ids.indexOf(keyName)]
            setOnClickListener{CameraButtonSetup.feedback(this);reveal();Walk88.done(this);action(keyName)}
            setOnLongClickListener{
                tick63()
                if(keyName=="Coach")Coach87.open(a,"Camera · "+Field58.names[cam.ordinal],true)
                else edit(keyName)
                true
            }
        }
        override fun onDraw(c:Canvas){
            val h=px(faceHeight).toFloat()
            area.set(px(2).toFloat(),(height-h)/2,width-px(2).toFloat(),(height+h)/2)
            face.render(c,area,Field58.colour(a,cam))
            // Paint in the bounds of this key, independent of text scrolling or layout width.
            // The fine stroke follows the letters without a shadow or a second background.
            val caption=android.text.TextUtils.ellipsize(label,ink,(width-px(7)).coerceAtLeast(1).toFloat(),android.text.TextUtils.TruncateAt.END).toString()
            val y=(height-ink.ascent()-ink.descent())*.5f
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=resources.displayMetrics.density*1.08f
            ink.color=0xe6071420.toInt()
            c.drawText(caption,width*.5f,y,ink)
            ink.style=Paint.Style.FILL
            ink.color=if(isEnabled)Color.WHITE else 0xffb1c1d1.toInt()
            c.drawText(caption,width*.5f,y,ink)
            if(firstFrame){
                firstFrame=false
                wakeAt=SystemClock.elapsedRealtime()
            }
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(e.actionMasked==MotionEvent.ACTION_DOWN)reveal()
            if(SignalLights.motion(a))when(e.actionMasked){
                MotionEvent.ACTION_DOWN->animate().scaleX(.95f).scaleY(.95f).setDuration(65).start()
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            return super.onTouchEvent(e)
        }
        fun place(r:Rect){
            translationX=r.left.toFloat();translationY=r.top.toFloat()
            if(layoutParams.width!=r.width())layoutParams=LayoutParams(r.width(),px(48))
        }
    }
    private val buttons=ids.associateWith{Key(it).also{v->addView(v,LayoutParams(px(48),px(48)))}}
    private fun display(){
        val elapsed=SystemClock.elapsedRealtime()-wakeAt
        for((id,v)in buttons){
            val seconds=timeout[value("$id.time",timeout.size)]
            val r=slots[id]
            val visible=r!=null && (id=="Coach"||Camera65Layout.top(a,id)) && (!open || r.right<=centre.left || r.left>=centre.right) &&
                (firstFrame || access.isTouchExplorationEnabled || seconds==0 || elapsed<seconds*1000L || v.isPressed || v.isFocused)
            v.visibility=if(visible && (id!="Coach" || rootView.findViewWithTag<android.view.View>(Beacon95.tag)==null))VISIBLE else INVISIBLE
        }
    }
    fun arrange(left:Int,right:Int,y:Int,bottom:Int,island:Rect,expanded:Boolean,mode:String,focus:String,rolling:Boolean){
        if(width==0 || height==0)return
        if(lastMode!=mode || lastFocus!=focus && focus.contains("lock"))reveal()
        lastMode=mode;lastFocus=focus
        if(cam==Cam19.TIKTOK && (open!=expanded || lower!=bottom))invalidate()
        centre=island;open=expanded;lower=bottom
        safe=Rect(left,y,right,max(y+px(48),lower))
        slots.clear()
        val space=min(island.left-left,right-island.right)
        val studio=a.duSharedPreferences("du.workflow83",0)
        val profile85=if(resources.configuration.screenWidthDp>=600)"open." else "cover."
        val hand85=studio.getInt(profile85+"hand",0)
        val level85=studio.getInt(profile85+"level",1)
        val n=space/px(48)
        val plus=if(n>=3)listOf("AF","LUT","Mode") else if(n==2)listOf("AF","Mode") else listOf("AF")
        val minus=if(n>=3)listOf("Q","Monitor","Coach") else if(n>=2)listOf("Q","Monitor") else listOf("Q")
        for(group in listOf(plus,minus)){
            var used=0
            for((i,id)in group.withIndex()){
                val v=buttons.getValue(id)
                val label=when(id){
                    "AF"->when(focus){"AF focused"->"AF ✓";"AF locked"->"LOCK";"AF missed"->"AF !";"AF seeking"->"AF …";"AF off"->"MF";else->"AF"}
                    "Mode"->mode
                    "Q"->if(cam==Cam19.MAIN&&(a as? DevelopUgandaCameraActivity)?.mainVision101()?.quick?.unified103==true)"Controls" else "QMAIN"
                    "Coach"->"?"
                    "LUT"->(old[legacy[2]] as? TextView)?.text?.toString()?.let{Regex("[0-9]{1,3}%").find(it)?.value}?.let{"LUT $it"}?:"LUT"
                    else->id
                }
                val ideal=widths[ids.indexOf(id)]+listOf(0,-9,10,22)[value("$id.width",4)]
                val w=min(px(ideal),space-used-(group.size-i-1)*px(48))
                if(w<px(48))continue
                val x=if((group===plus) xor (hand85==2))left+used else right-used-w
                val r=Rect(x,y,x+w,y+px(48));used+=w;slots[id]=r
                v.invalidate()
                v.faceHeight=listOf(30,26,34,38)[value("$id.height",4)]
                v.face.radius62=listOf(10,5,14,18)[value("$id.radius",4)]
                v.face.alpha=(opacity[value("$id.opacity",opacity.size)]*255/100)
                val short=when(mode){"Pro Video"->"Pro V";"Pro Photo"->"Pro P";"Expert Video"->"Exp V";"Expert Photo"->"Exp P";"Slow motion","Slow Motion"->"Slow";"Hyperlapse"->"Hyper";else->mode}
                val shown=if(id=="Mode" && w<px(76))short else if(w<px(60) && id=="Monitor")"MON" else if(w<px(57) && id=="LUT")"LUT" else label
                val font=listOf(12,11,13,14)[value("$id.font",4)]+if(level85==0)2 else 0
                v.label=shown
                if(android.os.Build.VERSION.SDK_INT>=26)v.tooltipText=if(level85==0)titles[ids.indexOf(id)] else null
                val size=min(font.toFloat(),(w/resources.displayMetrics.density-7f)/(shown.length.coerceAtLeast(1)*.59f)).coerceAtLeast(10f)
                v.ink.textSize=(if(id=="Coach")20f else size)*resources.displayMetrics.scaledDensity
                v.isEnabled= !rolling || id!="Mode"
                v.contentDescription=titles[ids.indexOf(id)]+"  "+label
            }
        }
        // A two-slot edge belongs to Q and Monitor. Reserve a separate 48 dp hit area below.
        val secondRow="Coach" !in slots && !expanded && !rolling && y+px(101)<bottom
        if(secondRow){
            val x=if(hand85==2)left else right-px(48)
            slots["Coach"]=Rect(x,y+px(50),x+px(48),y+px(98))
            buttons.getValue("Coach").apply{
                label="?";ink.textSize=20f*resources.displayMetrics.scaledDensity
                contentDescription="Live Coach  ?";isEnabled=true
                if(android.os.Build.VERSION.SDK_INT>=26)tooltipText="Live Coach · Hold to speak"
                invalidate()
            }
        }
        for((id,k)in slots)buttons.getValue(id).place(k)
        val box=Rect(left,y+px(if(secondRow||n<2)101 else 55),right,bottom-px(8))
        lens.arrange(box,shape(),expanded || suppressed63 || rolling)
        display()
    }
    val speed get()=listOf(260L,0L,145L,420L,prefs.getInt(prefix+"duration",320).coerceIn(80,900).toLong())[value("speed",5)]
    val delay get()=listOf(0,3,5,10,15,30)[value("close",6)]*1000L
    fun edit(selected:String="Q"){
        val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        val dialog=WorkflowSetup.sheet(a,Field58.names[cam.ordinal]+"  /  Top controls",body)
        fun add(label:String,k:String,action:()->Unit){
            body.addView(WorkflowSetup.button(a,label,"edge62_$k"){action()},LinearLayout.LayoutParams(-1,-2))
        }
        fun cycle(title:String,k:String,labels:List<String>){
            var i=value(k,labels.size)
            lateinit var button:Button
            button=WorkflowSetup.button(a,title+"   ·   "+labels[i],"edge62_$k"){
                i=(i+1)%labels.size;prefs.edit().putInt(prefix+k,i).apply()
                button.text=title+"   ·   "+labels[i];reveal()
            }
            body.addView(button,LinearLayout.LayoutParams(-1,-2))
        }
        add("Control   ·   "+titles[ids.indexOf(selected)]+"   ›","next"){dialog.dismiss();edit(ids[(ids.indexOf(selected)+1)%ids.size])}
        cycle("Neutral tint","$selected.opacity",opacity.map{"$it%"})
        cycle("Hide","$selected.time",timeout.map{if(it==0)"Pinned" else "$it seconds"})
        cycle("Width","$selected.width",listOf("Standard","Narrow","Wide","Extra wide"))
        cycle("Height","$selected.height",listOf("30 dp","26 dp","34 dp","38 dp"))
        cycle("Type size","$selected.font",listOf("12","11","13","14"))
        cycle("Corner","$selected.radius",listOf("10 dp","5 dp","14 dp","18 dp"))
        cycle("Lens controls","Lens.place",Lens63.placement)
        cycle("Lens size","Lens.size",Lens63.measures)
        cycle("Hide lens controls","Lens.time",Lens63.clock)
        add("Reset lens position for this screen","reset"){lens.reset();dialog.dismiss();reveal()}
        val dockKey=Field58.pref(cam)+"pro59Fold"
        val presets=FoldDock63.choices
        var fold=Field58.index(a,cam,"pro59Fold",presets.size)
        lateinit var shortcut:Button
        shortcut=WorkflowSetup.button(a,"Unfolded icons   ·   "+presets[fold],"edge63_dock"){
            fold=(fold+1)%presets.size
            prefs.edit().putInt(dockKey,fold).apply()
            shortcut.text="Unfolded icons   ·   "+presets[fold]
            a.window.decorView.findViewWithTag<FoldDock63>("field58_dock")?.requestLayout()
        }
        body.addView(shortcut,LinearLayout.LayoutParams(-1,-2))
        cycle("Island motion","speed",listOf("Smooth","Instant","Fast","Soft","Custom"))
        val caption=TextView(a).apply{setTextColor(Color.WHITE);gravity=Gravity.CENTER}
        body.addView(caption)
        body.addView(SeekBar(a).apply{
            max=82;progress=(prefs.getInt(prefix+"duration",320)-80)/10
            caption.text="Custom  ·  "+(progress*10+80)+" ms"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(v:SeekBar,i:Int,user:Boolean){caption.text="Custom  ·  "+(i*10+80)+" ms"}
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){prefs.edit().putInt(prefix+"duration",v.progress*10+80).apply()}
            })
        })
        cycle("Island auto-close","close",listOf("Manual","3 s","5 s","10 s","15 s","30 s"))
        add("Layouts   ·   Save, copy or transfer","layouts"){dialog.dismiss();a.startActivity(Field58.open(a,cam).putExtra("layouts62",true))}
    }
}
