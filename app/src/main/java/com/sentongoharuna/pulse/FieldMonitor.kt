package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

/** The visible dashboard owns the clock. No service, wakeup alarm or network access. */
internal class FieldMonitor(private val a:Activity):LinearLayout(a) {
    private val prefs=WorkflowSetup.prefs(a)
    private val d=resources.displayMetrics.density
    private fun px(n:Int)=(n*d).roundToInt()
    private val accent=WidgetStudio.copper
    private val mint=Color.rgb(89,231,181)
    private val sky=Color.rgb(103,206,255)
    private val red=Color.rgb(255,116,114)
    private val clock=SimpleDateFormat("HH:mm:ss",Locale.US)
    private data class Metric(val key:String,val figure:String,val color:Int,val target:Class<out Activity>)
    private var list=emptyList<Metric>()
    private var index=0
    private var next=0L
    private var measured=0L
    private var stamp=""
    private var busy=false
    private var held=false
    private var pulse=false
    private var failed=false
    private var auto=true
    private val canRotate get()=auto && !held && list.size>1
    private val face=object:View(a) {
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        val medium=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        override fun onDraw(c:Canvas) {
            super.onDraw(c)
            val item=list.getOrNull(index)
            val tint=item?.color ?: accent
            c.save()
            c.scale(d,d)
            val w=width/d
            val h=height/d
            val light=if(failed)red else if(busy)accent else if(held)sky else mint
            pen.color=ColorUtils.setAlphaComponent(light,if(pulse) 85 else 34)
            c.drawCircle(10f,14f,7f,pen)
            pen.color=light
            c.drawCircle(10f,14f,3.3f,pen)
            fun text(s:String,x:Float,y:Float,size:Float,ink:Int,font:Typeface) {
                pen.typeface=font;pen.color=ink;pen.textSize=size
                val width=pen.measureText(s)
                if(width>w-x-3)pen.textSize=size*((w-x-3)/width).coerceAtLeast(.35f)
                c.drawText(s,x,y,pen)
            }
            val title=when {
                failed -> "UNAVAILABLE"
                busy -> "UPDATING"
                item==null -> "READINGS OFF"
                else -> WidgetStudio.fields[item.key].orEmpty().uppercase(Locale.US)
            }
            text(title,22f,18f,12f,tint,medium)
            text(item?.figure ?: "—",4f,h-23f,28f,Color.WHITE,medium)
            val foot=if(item==null) "Widgets & switches" else
                (if(canRotate) "AUTO" else "HOLD")+ "  "+(index+1)+"/"+list.size+
                    if(prefs.getBoolean("widget.time",true)) "   "+stamp else ""
            text(foot,5f,h-7f,10f,Color.rgb(178,202,226),Typeface.MONOSPACE)
            if(item!=null && w>=140) {
                val available=(w-pen.measureText(item.figure)*2.9f-16f).coerceAtMost(70f)
                if(available>30)for(i in list.indices) {
                    val x=w-available-4f+i*available/list.size
                    pen.color=if(i==index)tint else Color.rgb(55,73,96)
                    c.drawRoundRect(x,h-37f,x+available/list.size-2f,h-30f,1.5f,1.5f,pen)
                }
            }
            c.restore()
        }
    }
    private var play:View
    private fun key(name:String,description:String,action:()->Unit):View {
        val v=object:View(a) {
            val pen=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c:Canvas) {
                super.onDraw(c)
                c.save()
                c.translate(width/2f,height/2f)
                c.scale(d,d)
                pen.color=if(name=="play")accent else Color.WHITE
                pen.strokeWidth=2f;pen.strokeCap=Paint.Cap.ROUND
                pen.style=Paint.Style.STROKE
                when(name) {
                    "prev","next" -> {
                        if(name=="prev") c.rotate(180f)
                        c.drawLine(-3f,-6f,3f,0f,pen);c.drawLine(-3f,6f,3f,0f,pen)
                    }
                    "play" -> if(canRotate) {
                        pen.strokeWidth=3.4f
                        for(x in listOf(-3.2f,3.2f))c.drawLine(x,-6f,x,6f,pen)
                    } else {
                        pen.style=Paint.Style.FILL
                        c.drawPath(Path().apply {moveTo(-5f,-8f);lineTo(7f,0f);lineTo(-5f,8f);close()},pen)
                    }
                    else -> {
                        c.drawArc(-8f,-8f,8f,8f,-12f,295f,false,pen)
                        c.drawLine(2f,-8f,-2f,-12f,pen);c.drawLine(2f,-8f,-2f,-4f,pen)
                    }
                }
                c.restore()
            }
        }
        v.tag="monitor_"+name
        v.contentDescription=description
        v.isFocusable=true
        v.setOnClickListener { WorkflowTouch.action(it);action() }
        StudioCardStyle.bind(v,StudioCardStyle.Role.READOUT,accent)
        return v
    }
    init {
        tag="home_monitor"
        orientation=HORIZONTAL;gravity=Gravity.CENTER_VERTICAL
        setPadding(px(8),px(2),px(6),px(2))
        background=StudioCardStyle.surface(a,Color.rgb(8,20,36))
        face.tag="monitor_value"
        face.isFocusable=true
        face.setOnClickListener {
            WorkflowTouch.action(it)
            val m=list.getOrNull(index)
            if(m==null) refresh() else a.startActivity(Intent(a,m.target))
        }
        addView(face,LayoutParams(0,px(80),1f))
        val keys=LinearLayout(a).apply { orientation=VERTICAL }
        val first=LinearLayout(a)
        val second=LinearLayout(a)
        play=key("play","Pause rotation") {
            if(canRotate) held=true else {
                held=false;auto=true;prefs.edit().putBoolean("monitor.auto",true).apply()
            }
            drawReading(false)
        }
        first.addView(key("prev","Previous reading") { advance(-1,true) },LayoutParams(px(48),px(48)))
        first.addView(key("next","Next reading") { advance(1,true) },LayoutParams(px(48),px(48)))
        second.addView(play,LayoutParams(px(48),px(48)))
        second.addView(key("refresh","Refresh readings") {
            refresh()
            FieldWidgets.refreshInstalled(a,FieldWidgetKind.READINESS)
        },LayoutParams(px(48),px(48)))
        keys.addView(first);keys.addView(second);addView(keys)
    }
    private fun advance(delta:Int,manual:Boolean) {
        if(list.isEmpty())return
        held=manual
        index=(index+delta+list.size)%list.size
        drawReading(true)
    }
    private fun drawReading(slide:Boolean) {
        val item=list.getOrNull(index)
        face.contentDescription=if(item!=null) WidgetStudio.fields[item.key]+" "+item.figure+". Open details" else "No readings. Refresh"
        play.contentDescription=if(canRotate)"Pause rotation" else "Play readings"
        play.requires953("Select at least two shots to play a sequence.").isEnabled=list.size>1
        play.alpha=if(play.isEnabled)1f else .48f
        play.invalidate()
        face.invalidate()
        next=SystemClock.elapsedRealtime()+1000L*SwitchDesign.rotate(a)
        if(slide && prefs.getBoolean("monitor.animate",true) && StudioCardStyle.motion(a)) {
            face.animate().cancel()
            face.translationY=5*d;face.alpha=.4f
            face.animate().translationY(0f).alpha(1f).setDuration(200).start()
        }
    }
    private var loaded=false
    fun reload() {
        if(loaded && busy)return
        loaded=true
        held=false
        auto=prefs.getBoolean("monitor.auto",true) &&
            (a.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled!=true)
        refresh()
    }
    private var ticket=0
    private fun refresh() {
        val token=++ticket
        busy=true;face.invalidate()
        FieldWidgets.worker.execute {
            val s=runCatching { DevelopUgandaV28012ProWorkflowConsole.snapshot(a.applicationContext) }.getOrNull()
            val values=mutableListOf<Metric>()
            fun put(id:String,text:String,color:Int,target:Class<out Activity> = DevelopUgandaCameraHealthActivity::class.java) {
                if(prefs.getBoolean("widget.$id",true))values+=Metric(id,text,color,target)
            }
            if(s!=null) {
                fun pct(x:Int)=if(x in 0..100)"$x%" else "—"
                put("ready",pct(s.readiness),if(s.readiness<75)accent else mint)
                put("battery",pct(s.battery),if(s.battery<20)red else sky)
                put("storage",if(s.freeGb<0)"—" else "${s.freeGb} GB",if(s.freeGb<2)red else accent)
                put("progress",pct(s.storyProgress),mint,DevelopUgandaV269SmartStoryDeskActivity::class.java)
                put("clips",s.clipCount.toString(),sky,DevelopUgandaV274MediaVaultActivity::class.java)
                put("queue",s.deliveryQueue.toString(),accent,DevelopUgandaDeliveryQueueActivity::class.java)
            }
            post {
                if(token!=ticket || a.isFinishing || a.isDestroyed)return@post
                val old=list.getOrNull(index)?.key
                index=values.indexOfFirst { it.key==old }.coerceAtLeast(0)
                list=values
                stamp=clock.format(Date())
                measured=SystemClock.elapsedRealtime()
                busy=false;failed=s==null
                drawReading(false)
            }
        }
    }
    private val ticker=object:Runnable {
        override fun run() {
            if(!isAttachedToWindow || windowVisibility!=VISIBLE)return
            tick()
            postDelayed(this,1000L)
        }
    }
    override fun onWindowVisibilityChanged(visibility:Int) {
        super.onWindowVisibilityChanged(visibility)
        removeCallbacks(ticker)
        if(visibility==VISIBLE && isAttachedToWindow)post(ticker)
    }
    private fun tick() {
        if(!isShown || !hasWindowFocus() || !getLocalVisibleRect(Rect()))return
        val now=SystemClock.elapsedRealtime()
        if(canRotate && now>=next)advance(1,false)
        if(!busy && now-measured>=30000L && prefs.getBoolean("monitor.refresh",true))refresh()
        pulse= !pulse && prefs.getBoolean("monitor.pulse",true) && StudioCardStyle.motion(a)
        face.invalidate()
    }
    override fun onDetachedFromWindow() { ticket++;removeCallbacks(ticker);busy=false;face.animate().cancel();super.onDetachedFromWindow() }
    override fun onAttachedToWindow() { super.onAttachedToWindow();removeCallbacks(ticker);post(ticker);reload() }
}
