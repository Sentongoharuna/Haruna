package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import java.util.concurrent.Executors
import kotlin.math.*

/** Optional finishes for the existing controls. No change to finder graphics or camera output. */
internal object Relief {
    fun coat(s:InterfaceSkin)=s.string("keyFinish",if(s.graphite)"Graphite" else "Original")
    fun legend(s:InterfaceSkin)=if(s.depth==0)"Plain" else s.string("keyLegend","Plain")
    fun colors(s:InterfaceSkin):IntArray {
        val metal=when(coat(s)) {
            "Brass" -> 0xffe8ae61.toInt()
            "Titanium" -> 0xffbad1de.toInt()
            else -> 0xff708194.toInt()
        }
        return intArrayOf(ColorUtils.setAlphaComponent(metal,105),0x16ffffff,0x05000000,0x49000000)
    }
    fun decorate(v:View,s:InterfaceSkin,role:StudioCardStyle.Role?,radius:Float,stroke:Int,layer:android.graphics.drawable.RippleDrawable,machined:Boolean=false) {
        if(v !is TextView || role==null || !v.isClickable || CameraPreviewStyle.cameraContext(v.context))return
        val scale=v.resources.displayMetrics.density
        if(legend(s)!="Plain") {
            val raised=legend(s)=="Raised"
            v.setShadowLayer(.3f,0f,(if(raised)1f else -1f)*scale*(.55f+.2f*s.depth),
                if(ColorUtils.calculateLuminance(s.panel)<.48)0xca000000.toInt() else 0xcaffffff.toInt())
        }
        if(machined || coat(s)=="Original" || s.depth==0)return
        val thickness=(scale*.72f*s.depth).roundToInt().coerceAtLeast(1)
        fun rim(pressed:Boolean):GradientDrawable {
            val face=colors(s)
            return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,if(pressed)face.reversedArray() else face).apply {
                cornerRadius=radius
                setStroke((scale*.65f).roundToInt().coerceAtLeast(1),if(pressed)0x50000000 else 0x50ffffff)
            }
        }
        val drawable=android.graphics.drawable.StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed),rim(true))
            addState(intArrayOf(),rim(false))
        }
        val layerId=layer.addLayer(drawable)
        layer.setLayerInset(layerId,stroke,stroke,stroke,stroke+thickness)
    }
}

/** The photo editor and viewfinder share the same discrete input control. */
internal class PhotoDial(private val host:Activity,private val title:String,
    private val values:List<String>,private val select:(Int)->Unit,
    private val finder:Boolean,private val readout:((String)->Unit)?):View(host) {
    constructor(host:Activity,title:String,values:List<String>,select:(Int)->Unit):this(host,title,values,select,false,null)
    private val skin=InterfaceSkin.active(host).let{if(finder)it.forCamera() else it}
    private val deck=skin.deck
    private val renderChannel=deck.hardware || deck==ConsoleStyle.LINES
    private val art by lazy {ConsoleArt(deck)}
    private val raised=if(finder)StudioHardware.cameraRaised(host,skin) else StudioHardware.on(skin) && SwitchDesign.raised(host)
    private var side=0
    private var degrees=0.0
    private var angle=0.0
    private var fine=false
    private var fineValue=0
    private var fineX=0f
    private fun azimuth(e:MotionEvent)=Math.toDegrees(atan2((e.y-minOf(42*d,height*.4f)).toDouble(),e.x-width*.5))
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    private val slop=ViewConfiguration.get(host).scaledTouchSlop
    private var down=0f
    private var topY=0f
    private var original=0
    private var dragging=false
    private var cancelled=false
    private var index=0
    init {
        isFocusable=true;isClickable=true;contentDescription=title
        setOnClickListener {
            if(finder || readout!=null)commit((index+1).coerceAtMost(values.lastIndex))
            else commit((index+1)%values.size)
        }
    }
    fun display(i:Int) {
        index=i.coerceIn(0,values.lastIndex)
        ViewCompat.setStateDescription(this,values[index]);readout?.invoke(values[index]);invalidate()
    }
    private fun commit(i:Int) {
        display(i);WorkflowTouch.action(this);select(index)
    }
    override fun onMeasure(widthSpec:Int,heightSpec:Int) {
        val size=when(deck){
            ConsoleStyle.MIXER->if(finder)142 else 172
            ConsoleStyle.SAMPLER,ConsoleStyle.TAPE->76
            ConsoleStyle.LINES->54
            else->110
        }
        setMeasuredDimension(MeasureSpec.getSize(widthSpec),resolveSize((d*(size+34*(resources.configuration.fontScale-1).coerceIn(0f,.8f))).roundToInt(),heightSpec))
    }
    override fun onInitializeAccessibilityNodeInfo(n:android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(n);n.className="android.widget.SeekBar"
        n.rangeInfo=android.view.accessibility.AccessibilityNodeInfo.RangeInfo.obtain(0,0f,values.lastIndex.toFloat(),index.toFloat())
        if(index<values.lastIndex)n.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        if(index>0)n.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
    }
    override fun performAccessibilityAction(action:Int,args:android.os.Bundle?):Boolean {
        when(action) {
            android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD->commit(index+1)
            android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD->commit(index-1)
            else ->return super.performAccessibilityAction(action,args)
        }
        return true
    }
    override fun onKeyDown(k:Int,e:KeyEvent):Boolean {
        when(k) {
            KeyEvent.KEYCODE_DPAD_LEFT->commit(index-1)
            KeyEvent.KEYCODE_DPAD_RIGHT->commit(index+1)
            else->return super.onKeyDown(k,e)
        }
        return true
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val fader=deck==ConsoleStyle.MIXER
        val dash=deck==ConsoleStyle.DASH
        val keys=deck==ConsoleStyle.SAMPLER
        val w=width.toFloat().coerceAtLeast(1f)
        fun pad(x:Float)=when{x<w*.29f->-1;x>w*.71f->1;else->0}
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN->{
                down=e.x;topY=e.y;original=index;dragging=false;cancelled=false;isPressed=true
                fine=false;fineValue=index;fineX=down
                side=if(keys)pad(down) else 0
                degrees=0.0;angle=azimuth(e)
                if(dash || fader)parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_POINTER_DOWN->cancelled=true
            MotionEvent.ACTION_MOVE->{
                val dx=e.x-down;val dy=e.y-topY
                if(keys && (pad(e.x)!=side || abs(dy)>slop))cancelled=true
                if(!dragging && !dash && !fader && abs(dy)>slop && abs(dy)>abs(dx))cancelled=true
                if(!keys && !cancelled && (abs(dx)>slop || ((dash || fader) && abs(dy)>slop))){
                    dragging=true;parent?.requestDisallowInterceptTouchEvent(true)
                }
                if(dragging && !cancelled){
                    val steps=values.lastIndex
                    val span=skin.n("travel",150,90,260)*d
                    when{
                        fader -> display(original-(dy*steps/maxOf(d*48,height-82*d)).roundToInt())
                        dash -> {
                            val current=azimuth(e)
                            if(hypot(e.x-w/2,e.y-minOf(42*d,height*.4f))>7*d){
                                degrees+=(current-angle+540.0)%360.0-180.0
                                display(original+(degrees*steps/skin.n("turn",270,180,360)).roundToInt())
                            }
                            angle=current
                        }
                        deck==ConsoleStyle.TAPE -> {
                            val next=dy < -22*d
                            if(next!=fine){fine=next;fineX=e.x;fineValue=index}
                            display(fineValue+((e.x-fineX)*steps/span/(if(fine)5f else 1f)).roundToInt())
                        }
                        deck==ConsoleStyle.LINES -> display(((e.x/w-.29f)*steps/.48f).roundToInt())
                        else -> display(original+(dx*steps/span).roundToInt())
                    }
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                isPressed=false;parent?.requestDisallowInterceptTouchEvent(false)
                if(cancelled || e.actionMasked==MotionEvent.ACTION_CANCEL || (keys && pad(e.x)!=side))display(original)
                else if(keys && side!=0)commit(original+side)
                else if(dragging)commit(index) else performClick()
                fine=false;side=0;dragging=false
            }
        }
        invalidate()
        return true
    }
    override fun onDraw(c:Canvas) {
        if(renderChannel){
            c.save()
            c.scale(d,d)
            art.channel(c,width/d,height/d,index.toFloat()/values.lastIndex.coerceAtLeast(1),title,
                values[index],true,skin.ink,skin.accent,isPressed,side,fine,raised,0)
            c.restore()
            if(isFocused){
                ink.style=Paint.Style.STROKE;ink.color=skin.accent;ink.strokeWidth=d
                c.drawRoundRect(d,d,width-d,height-d,4*d,4*d,ink)
            }
            return
        }
        val x=width*.5f
        val r=min(width*.34f,32*d)
        val y=37*d
        c.save();c.translate(x,y);c.scale(r/50f,r/50f)
        run {
        ink.style=Paint.Style.STROKE;ink.strokeCap=Paint.Cap.ROUND
        for(i in 0..24){
            c.save();c.rotate(135f+270*i/24f)
            ink.strokeWidth=if(i%4==0)2.6f else 1.2f
            ink.color=if(i*values.lastIndex<=24*index)skin.accent else skin.border
            c.drawLine(45f,0f,if(i%4==0)50f else 48f,0f,ink);c.restore()
        }
        ink.style=Paint.Style.FILL
        if(StudioHardware.on(skin) && SwitchDesign.raised(context)){
            ink.color=Color.BLACK;c.drawCircle(0f,3f,40f,ink)
            val metal=when(skin.knob){"Silver"->0xffc6d2db.toInt();"Brass"->0xffc99959.toInt();else->0xff495967.toInt()}
            GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.WHITE,metal,Color.DKGRAY,metal)).apply {
                shape=GradientDrawable.OVAL;setBounds(-40,-40,40,40);draw(c)
            }
            val offset=if(isPressed)1 else -1
            GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(metal,ColorUtils.blendARGB(metal,Color.BLACK,.78f))).apply {
                shape=GradientDrawable.OVAL;setBounds(-36,-36+offset,36,36+offset);draw(c)
            }
        }else{
            ink.color=skin.border;c.drawCircle(0f,0f,40f,ink)
            ink.color=if(isPressed)skin.panel else skin.page;c.drawCircle(0f,0f,38f,ink)
        }
        c.save();c.rotate(135f+270f*index/values.lastIndex.coerceAtLeast(1))
        ink.color=Color.BLACK;ink.strokeWidth=6f;c.drawLine(20f,0f,33f,0f,ink)
        ink.color=skin.accent;ink.strokeWidth=3.2f;c.drawLine(20f,0f,33f,0f,ink);c.restore()
        }
        if(isFocused){ink.color=skin.accent;ink.style=Paint.Style.STROKE;c.drawCircle(0f,0f,54f,ink)}
        c.restore()
        fun label(text:String,base:Float,sz:Float,fg:Int) {
            ink.style=Paint.Style.FILL;ink.color=fg;ink.textAlign=Paint.Align.CENTER
            ink.textSize=sz*d*resources.configuration.fontScale
            ink.textSize*=min(1f,(width-4*d).coerceAtLeast(1f)/ink.measureText(text).coerceAtLeast(1f))
            if(Relief.legend(skin)!="Plain") {ink.color=Color.BLACK;c.drawText(text,x,base+(if(Relief.legend(skin)=="Raised") d else -d),ink);ink.color=fg}
            c.drawText(text,x,base,ink)
        }
        label(values[index],74*d+14*d*resources.configuration.fontScale,13f,skin.accent)
        label(title,height-6*d,11f,skin.ink)
    }
}

internal object PhotoControls {
    private val worker=Executors.newSingleThreadExecutor()
    fun probe(a:Activity,ready:(CameraInventory?)->Unit) {
        val found=CameraDeviceProbe.latest
        if(found!=null){ready(found);return}
        worker.execute {
            val result=runCatching {CameraDeviceProbe.latest ?: CameraDeviceProbe.scan(a.applicationContext)}.getOrNull()
            a.runOnUiThread {if(!a.isDestroyed && !a.isFinishing)ready(result)}
        }
    }
    fun show(a:Activity,page:DevelopUgandaCameraPage,onChange:()->Unit) {
        val skin=InterfaceSkin.active(a)
        val start=PhotoSettings.read(a,page)
        var choice=start
        val body=WorkflowSetup.column(a)
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(n*d).roundToInt()
        val summary=WorkflowSetup.title(a,"").apply {
            tag="still_summary";setTextColor(skin.accent);setPadding(0,0,0,px(7))
            accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val detail=WorkflowSetup.title(a,"").apply {setPadding(0,px(8),0,px(8))}
        val options=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        val vendor=StudioTileGrid(a,110,2)
        val devices=WorkflowSetup.title(a,"Checking available lenses…").apply {setPadding(0,px(6),0,px(6))}
        val extras=WorkflowSetup.column(a)
        val engines=StudioTileGrid(a,104,2)
        val looks=StudioTileGrid(a,80,3)
        val frames=StudioTileGrid(a,60,4)
        val numbers=listOf(0,6,9,12)
        val frameNames=listOf("Auto","6","9","12")
        var dialLook:PhotoDial?=null
        var dialCount:PhotoDial?=null
        var dialMode:PhotoDial?=null
        val buttons=mutableListOf<Pair<View,()->Boolean>>()
        var rawReady=false
        fun reflect(){
            summary.text=choice.title+"   /   "+PhotoSettings.looks[choice.look]+if(choice.raw)"   /   DNG" else ""
            detail.text=when {
                choice.stacked -> "Hold still for "+(if(choice.frames==0)"6–12 exposures" else choice.frames.toString()+" exposures")+". Keep the sharpest original and save a second full-size JPEG where frames match. Moving areas favour the original."
                choice.vendor -> "The lens manufacturer controls focus, exposure and processing. The result is saved separately from DU Stack."
                else -> "Standard uses the existing photo recipe. Selecting a colour look or RAW switches to a single clean capture and keeps the original."
            }
            frames.visibility=if(choice.stacked && dialCount==null)View.VISIBLE else View.GONE
            dialCount?.visibility=if(choice.stacked)View.VISIBLE else View.GONE
            dialCount?.display(numbers.indexOf(choice.frames).coerceAtLeast(0))
            dialLook?.display(choice.look);dialMode?.display(if(choice.stacked)1 else 0)
            for((v,state) in buttons) {v.isSelected=state();ViewCompat.setStateDescription(v,if(state())"Selected" else "Available")}
            extras.removeAllViews()
            if(rawReady && !choice.vendor)WorkflowSetup.toggleFor(a,extras,"Keep a matching RAW / DNG","still_raw","Shoot",{choice.raw}){
                choice=choice.copy(raw=it);choice.save(a,page)
                summary.post {reflect()}
            }
        }
        fun store(next:PhotoSettings){choice=next;choice.save(a,page);reflect()}
        fun selectEngine(i:Int)=store(choice.copy(engine=i,raw=choice.raw && i<2))
        fun key(parent:ViewGroup,s:String,tag:String,selected:()->Boolean,click:()->Unit){
            val button=WorkflowSetup.button(a,s,tag,click).apply {minHeight=px(50);setPadding(px(5),px(5),px(5),px(5))}
            buttons.add(button to selected)
            parent.addView(button)
        }
        body.addView(summary)
        for(i in 0..1)key(engines,PhotoSettings.engines[i],"still_engine_"+i,{choice.engine==i}){selectEngine(i)}
        body.addView(engines)
        body.addView(vendor)
        val useDials=skin.flag("photoDials",false)
        if(useDials) {
            val narrow=skin.deck==ConsoleStyle.SAMPLER || skin.deck==ConsoleStyle.TAPE || skin.basicLines
            val row=LinearLayout(a).apply{orientation=if(narrow)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL}
            fun dial(title:String,id:String,names:List<String>,select:(Int)->Unit)=PhotoDial(a,title,names,select).apply {
                tag=id;row.addView(this,if(narrow)LinearLayout.LayoutParams(-1,-2) else LinearLayout.LayoutParams(0,-2,1f))
            }
            dialMode=dial("Capture","dial_engine",listOf("Standard","DU Stack")){selectEngine(it)}
            dialCount=dial("Frames","dial_frames",frameNames){store(choice.copy(frames=numbers[it]))}
            dialLook=dial("Colour","dial_look",PhotoSettings.looks){store(choice.copy(look=it))}
            body.addView(row)
        }else{
            PhotoSettings.looks.forEachIndexed {i,name->key(looks,name,"still_look_"+i,{choice.look==i}){store(choice.copy(look=i))}}
            frameNames.forEachIndexed {i,name->key(frames,name,"still_count_"+i,{choice.frames==numbers[i]}){store(choice.copy(frames=numbers[i]))}}
            body.addView(looks);body.addView(frames)
        }
        body.addView(detail);body.addView(extras);body.addView(devices);body.addView(options)
        body.addView(WorkflowSetup.title(a,"For 3D photo dials, button finishes and label styles, open Interface → Controls. You can switch each one off."))
        body.addView(WorkflowSetup.button(a,"Restore previous setup","still_restore"){store(start)})
        reflect()
        val dialog=WorkflowSetup.sheet(a,studioName(page)+"   /   Photo engine",body)
        dialog.setOnDismissListener {if(start!=choice)onChange()}
        probe(a){info->
            if(!dialog.isShowing)return@probe
            val cameraId=(a as? DevelopUgandaCameraActivity)?.stillId()
            val lenses=info?.lenses.orEmpty().filter {it.publicId && (cameraId==null || it.id==cameraId)}
            val modes=mapOf(2 to lenses.filter {it.cameraX.night==true},3 to lenses.filter {it.cameraX.hdr==true})
            for((mode,list) in modes)if(list.isNotEmpty())key(vendor,PhotoSettings.engines[mode],"still_engine_"+mode,{choice.engine==mode}){selectEngine(mode)}
            rawReady=lenses.any {it.rawCandidate}
            devices.text=if(info==null)"Allow camera access and reopen this panel to check RAW, Night and HDR." else buildString {
                append(if(cameraId==null)"Available lens IDs" else "Camera "+cameraId)
                fun entry(s:String,items:List<LensReport>) {if(items.isNotEmpty())append("   ·   "+s+" "+items.joinToString {it.id})}
                entry("RAW",lenses.filter {it.rawCandidate})
                modes.forEach {(id,items)->entry(PhotoSettings.engines[id],items)}
                append("\nThe active lens must accept the selected combination. RAW bursts require more storage.")
            }
            reflect()
        }
    }
}
