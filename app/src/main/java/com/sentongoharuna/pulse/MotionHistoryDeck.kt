package com.sentongoharuna.pulse

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

/** Most recent threshold crossing at each sampled position, using the camera's monotonic clock. */
internal class MotionHistory {
    data class Reading(val at: Long, val up: Int, val down: Int)
    val stamps = LongArray(CELLS) { -1L }
    val signs = ByteArray(CELLS)
    val timeline = ArrayDeque<Reading>()
    var latest = -1L
        private set
    var lastEvent = -1L
        private set

    fun clear() {
        stamps.fill(-1); signs.fill(0); timeline.clear(); latest = -1; lastEvent = -1
    }
    fun add(at: Long, changes: ByteArray) {
        require(changes.size == CELLS)
        if (latest >= 0 && (at < latest || at-latest > 1500L)) clear()
        var up = 0; var down = 0
        for (i in changes.indices) {
            val value = changes[i]
            if (value.toInt() == 0) continue
            signs[i] = value; stamps[i] = at
            if (value > 0) up++ else down++
        }
        if (up+down>0) lastEvent=at
        timeline.addLast(Reading(at,up,down))
        while (timeline.isNotEmpty() && at-timeline.first().at>WINDOW) timeline.removeFirst()
        latest=at
    }

    fun phase(now: Long, polarity: String): String {
        val sample = timeline.lastOrNull() ?: return "Waiting for frames"
        if (now-latest > 1500L) return "Waiting for frames"
        val up=if(polarity=="DARKER") 0 else sample.up
        val down=if(polarity=="BRIGHTER") 0 else sample.down
        // Keep a broad transition readable between sensor samples without prolonging its event count.
        val broad = timeline.any { now-it.at in 0L..650L &&
            ((polarity!="DARKER" && it.up>CELLS*.45f) || (polarity!="BRIGHTER" && it.down>CELLS*.45f)) }
        if (broad) return "Frame-wide change"
        if (up+down>0) return "Activity now"
        if (lastEvent>=0 && now-lastEvent<TRAIL && timeline.any { now-it.at < TRAIL &&
                ((it.up>0 && polarity!="DARKER") || (it.down>0 && polarity!="BRIGHTER")) }) return "Trail fading"
        return "Scene quiet"
    }

    companion object {
        const val COLS=64
        const val ROWS=48
        const val CELLS=COLS*ROWS
        const val TRAIL=1900L
        const val WINDOW=8000L
    }
}

internal class MotionPass {
    val history=MotionHistory()
    private val engine=DevelopUgandaContrastEvents(MotionHistory.CELLS)
    private val luma=IntArray(MotionHistory.CELLS)
    private val changes=ByteArray(luma.size)
    fun update(elapsed: Long, threshold: Float){
        // A moving bright panel, a pause, then a field-wide lighting change.
        val progress=((elapsed-500)/3200f).coerceIn(0f,1f)
        val x=(4+43*progress).roundToInt()
        val lift=if(elapsed in 6200L..6900L) 96 else 0
        for(i in luma.indices){
            val col=i%MotionHistory.COLS; val row=i/MotionHistory.COLS
            val base=37+(col*3+row*5)%14
            luma[i]= (if(col in x until x+10 && row in 14..34) 134+row%9 else base)+lift
        }
        engine.update(luma,threshold,changes)
        history.add(elapsed,changes)
    }
}
internal class MotionHistoryCanvas(context: Context): View(context) {
    private val d=resources.displayMetrics.density
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface=Typeface.MONOSPACE; strokeCap=Paint.Cap.ROUND }
    private val path=Path()
    private var history: MotionHistory?=null
    private var now=0L
    private var polarity="BOTH"
    private val cyan=0xff68e6ea.toInt()
    private val amber=0xfff4ad6d.toInt()
    private val dim=0xff9cbabd.toInt()
    init { tag="tool04_history_canvas"; importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES }
    fun bind(record: MotionHistory?, clock: Long, filter: String) {
        history=record; now=clock; polarity=filter
        contentDescription=record?.phase(clock,filter) ?: "No live motion samples"
        invalidate()
    }
    private fun label(c:Canvas,s:String,x:Float,y:Float,color:Int,right:Boolean=false){
        brush.style=Paint.Style.FILL;brush.color=color;brush.textSize=10.5f*resources.displayMetrics.scaledDensity
        brush.textAlign=if(right) Paint.Align.RIGHT else Paint.Align.LEFT
        c.drawText(s,x,y,brush)
    }
    override fun onDraw(c:Canvas){
        c.drawColor(0xff071923.toInt())
        val left=12*d;val right=width-12*d;val top=31*d;val base=height-74*d
        if(right<=left||base<=top)return
        label(c,"Contrast events",left,18*d,0xffe5eeea.toInt());label(c,"64 × 48 cells",right,18*d,dim,true)
        val dx=(right-left)/MotionHistory.COLS;val dy=(base-top)/MotionHistory.ROWS
        brush.style=Paint.Style.FILL;brush.color=0xff102b36.toInt();c.drawRect(left,top,right,base,brush)
        brush.color=0xff284550.toInt();brush.strokeWidth=d*.7f
        for(i in 0..8)c.drawLine(left+i*(right-left)/8,top,left+i*(right-left)/8,base,brush)
        for(i in 0..6)c.drawLine(left,top+i*(base-top)/6,right,top+i*(base-top)/6,brush)
        val h=history
        if(h!=null && h.latest>=0 && now-h.latest<=1500L){
            for(i in h.signs.indices){
                val age=now-h.stamps[i];val sign=h.signs[i].toInt()
                if(h.stamps[i]<0 || age !in 0 until MotionHistory.TRAIL || sign==0 ||
                    (sign>0 && polarity=="DARKER") || (sign<0 && polarity=="BRIGHTER"))continue
                val freshness=1f-age.toFloat()/MotionHistory.TRAIL
                val hue=if(sign>0)cyan else amber
                brush.color=hue;brush.alpha=(220*freshness*freshness+12*freshness).toInt()
                val x=left+(i%MotionHistory.COLS)*dx;val y=top+(i/MotionHistory.COLS)*dy
                c.drawRoundRect(x+.3f,y+.3f,x+dx-.3f,y+dy-.3f,dx*.2f,dy*.2f,brush)
                if(age<175 && dx>=4*d){
                    brush.color=0xffeffbf1.toInt();brush.alpha=(145*(1-age/175f)).toInt()
                    c.drawCircle(x+dx*.5f,y+dy*.5f,minOf(dx,dy)*.18f,brush)
                }
            }
        }
        label(c,"Event count",left,base+19*d,dim);label(c,"Last 8 s",right,base+19*d,dim,true)
        val zero=height-27*d
        brush.color=0xff365561.toInt();brush.strokeWidth=d;c.drawLine(left,zero,right,zero,brush)
        if(h==null || h.timeline.isEmpty())return
        val peak=maxOf(8,h.timeline.maxOf { maxOf(if(polarity!="DARKER")it.up else 0,if(polarity!="BRIGHTER")it.down else 0) })
        for(rising in listOf(true,false)){
            if((rising && polarity=="DARKER")||(!rising && polarity=="BRIGHTER"))continue
            path.reset();var began=false
            for(sample in h.timeline){
                val age=now-sample.at
                if(age !in 0..MotionHistory.WINDOW)continue
                val x=right-(right-left)*age/MotionHistory.WINDOW
                val value=if(rising)sample.up else -sample.down
                val y=zero-21*d*value/peak
                if(began)path.lineTo(x,y) else path.moveTo(x,y)
                began=true
            }
            brush.style=Paint.Style.STROKE;brush.strokeWidth=1.6f*d;brush.color=if(rising)cyan else amber
            c.drawPath(path,brush)
        }
    }
}

internal class MotionHistoryDeck(private val camera: DevelopUgandaCameraActivity, close:()->Unit):LinearLayout(camera) {
    private val d=resources.displayMetrics.density
    private val ink=0xff0a1b25.toInt()
    private val tint=0xffa4e6dd.toInt()
    private fun dp(v:Int)=(v*d).roundToInt()
    private fun line(size:Float, color:Int)=TextView(context).apply {textSize=size;setTextColor(color);setPadding(dp(3),dp(4),dp(3),dp(3))}
    private fun surface(selected:Boolean=false):RippleDrawable{
        val fill=GradientDrawable().apply {
            cornerRadius=dp(7).toFloat()
            setColor(if(selected) 0xff205052.toInt() else 0xff132e3a.toInt())
            setStroke(dp(1),if(selected) 0xff78c6b9.toInt() else 0xff42616c.toInt())
        }
        return RippleDrawable(ColorStateList.valueOf(0x4477d9c3),fill,null)
    }
    private fun action(title:String,id:String,run:()->Unit)=Button(context).apply{
        text=title;tag=id;isAllCaps=false;textSize=12f;minWidth=0;minimumWidth=0;minHeight=dp(44);minimumHeight=dp(44)
        setPadding(dp(8),0,dp(8),0)
        backgroundTintList=null;background=surface()
        setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled),intArrayOf()),
            intArrayOf(0xffa3bbc0.toInt(),0xffeef5ef.toInt())))
        setOnClickListener { CameraButtonSetup.feedback(this);run() }
    }
    private val graph=MotionHistoryCanvas(context)
    private val status=line(14f,tint).apply{tag="tool04_history_status"}
    private val counts=line(13f,Color.WHITE).apply{tag="tool04_event_counts"}
    private val explanation=line(12f,0xffb6cacc.toInt())
    private val legend=line(12f,0xffb6cacc.toInt()).apply{text="Cyan brightens  ·  Amber darkens  ·  Older marks fade"}
    private var started=0L
    private var pass:MotionPass?=null
    private var demoAt=-1L
    private val liveButton=action("Enable live","tool04_enable_live"){
        pass=null
        if(camera.motionSensitivity()=="OFF")camera.setMotionSensitivity("BALANCED")
        refresh()
    }
    private val demo=action("Play example","tool04_motion_demo"){
        if(pass==null){started=SystemClock.uptimeMillis();pass=MotionPass();demoAt=-1}else pass=null
        refresh()
    }
    private val filters=listOf("Both" to "BOTH","Brighter" to "BRIGHTER","Darker" to "DARKER").map { (name,mode) ->
        mode to action(name,"tool04_filter_"+mode.lowercase()){camera.setMotionPolarity(mode);refresh()}
    }
    private val cols=LinearLayout(context)
    private val information=LinearLayout(context).apply{orientation=VERTICAL}
    private val loop=object:Runnable{override fun run(){
        if(!isAttachedToWindow)return
        if(isShown)refresh()
        postDelayed(this,100L)
    }}
    init{
        orientation=VERTICAL;setPadding(dp(10),dp(7),dp(10),dp(8));setBackgroundColor(ink)
        val header=LinearLayout(context).apply{gravity=Gravity.CENTER_VERTICAL}
        header.addView(line(20f,Color.WHITE).apply{text="Motion history"},LayoutParams(0,-2,1f))
        header.addView(action("Done","tool04_history_done",close));addView(header);addView(status)
        val controls=LinearLayout(context)
        controls.addView(liveButton,LayoutParams(0,-2,1f).apply { marginEnd=dp(5) });controls.addView(demo,LayoutParams(0,-2,1f));addView(controls)
        information.addView(counts);information.addView(legend)
        val choices=LinearLayout(context)
        filters.forEachIndexed { index,(_,button)-> choices.addView(button,LayoutParams(0,-2,1f).apply { if(index>0)marginStart=dp(4) }) }
        information.addView(choices);information.addView(explanation)
        addView(cols);setWide(false)
    }
    fun setWide(wide:Boolean){
        if(cols.childCount>0 && (cols.orientation==HORIZONTAL)==wide)return
        cols.removeAllViews();cols.orientation=if(wide)HORIZONTAL else VERTICAL
        cols.addView(graph,if(wide)LayoutParams(0,dp(310),2.2f) else LayoutParams(-1,dp(300)))
        cols.addView(information,if(wide)LayoutParams(0,-2,1f) else LayoutParams(-1,-2))
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();loop.run()}
    override fun onDetachedFromWindow(){removeCallbacks(loop);pass=null;super.onDetachedFromWindow()}
    private fun refresh(){
        val wall=SystemClock.uptimeMillis()
        if(pass!=null && wall-started>=10000L)pass=null
        val currentPass=pass
        val now=if(currentPass==null)wall else wall-started
        val filter=camera.motionPolarity();val sens=camera.motionSensitivity()
        filters.forEach { (mode,button)->
            val selected=mode==filter
            if(button.isSelected!=selected){
                button.isSelected=selected
                button.background=surface(selected)
            }
        }
        if(currentPass!=null && (demoAt<0 || now-demoAt>=100)){
            currentPass.update(now,when(sens){"SUBTLE"->.16f;"LARGE"->.45f;else->.28f});demoAt=now
        }
        val liveCamera=camera.studioRoot().findViewWithTag<DevelopUgandaMotionEventsView>("tool04_event_overlay")
        val available=camera.motionEventsReading()
        val active=sens!="OFF" && !available.contains("PAUSED") && !available.contains("WAITING")
        val h=currentPass?.history ?: liveCamera?.history?.takeIf { active }
        val phase=h?.phase(now,filter) ?: if(sens=="OFF") "Off" else if(available.contains("PAUSED"))"Paused" else "Waiting for frames"
        status.text=(if(currentPass!=null)"Example" else "Live")+"  ·  "+phase
        val latest=h?.timeline?.lastOrNull()
        counts.text=if(latest==null) "No current event count" else
            "${if(filter=="DARKER") "—" else latest.up.toString()} brighter   ·   ${if(filter=="BRIGHTER") "—" else latest.down.toString()} darker"
        explanation.text=when{
            currentPass!=null -> "Simulated pass and lighting change · ${(now/1000)+1}/10 s"
            sens=="OFF" -> "Enable live to sample the camera, or play the 10-second example."
            phase=="Frame-wide change" -> "Much of the frame changed together. Camera movement or exposure can cause this."
            else -> "${sens.lowercase().replaceFirstChar { it.uppercase() }} sensitivity · ${filter.lowercase()} polarity"
        }
        liveButton.text=if(sens=="OFF")"Enable live" else "Live"
        liveButton.requires953("Complete a pass or turn motion sensitivity off.").isEnabled=sens=="OFF" || currentPass!=null
        demo.text=if(currentPass==null)"Play example" else "End example"
        graph.bind(h,now,filter)
    }
}
