package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Pre-take controls only. The meter has no path to set an exposure on its own. */
internal object SteadyPanel {
    private val worker=Executors.newSingleThreadExecutor()
    fun show(a:Activity,e:ExposureController){
        val caps=e.limits ?:return e.tell("Waiting for camera readings")
        if(!e.steadyAvailable)return e.tell("Open a video preview before recording")
        val preview=when(a){
            is DevelopUgandaCameraActivity->a.studioPreview()
            is DevelopUgandaLiveActivity->a.detailPreview()
            else->null
        }
        val skin=InterfaceSkin.active(a)
        fun dp(x:Int)=(x*a.resources.displayMetrics.density).roundToInt()
        val root=WorkflowSetup.column(a).apply {
            setBackgroundColor(skin.page)
            setPadding(dp(10),dp(10),dp(10),dp(16))
        }
        fun label(parent:LinearLayout,value:String,heading:Boolean=false)=WorkflowSetup.title(a,value).apply {
            textSize=if(heading)13f else 14f
            setTextColor(if(heading) skin.accent else skin.ink)
            setPadding(dp(4),dp(if(heading)12 else 6),dp(4),dp(6))
            parent.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        fun grid(parent:LinearLayout,columns:Int)=StudioTileGrid(a,if(columns==3)90 else 124,columns).also{
            parent.addView(it,LinearLayout.LayoutParams(-1,-2))
        }
        fun key(row:StudioTileGrid,title:String,id:String,action:()->Unit)=
            WorkflowSetup.button(a,title,"s6_"+id,action).apply{
                minWidth=0;minimumWidth=0;minHeight=dp(48)
                setPadding(dp(5),dp(6),dp(5),dp(6))
                row.addView(this)
            }
        fun Button.mark(on:Boolean){
            isSelected=on
            setTextColor(if(!isEnabled)skin.border else if(on)skin.accent else skin.ink)
        }
        fun TextView.read(value:String){if(text.toString()!=value)text=value}
        val readout=label(root,"Waiting for sensor").apply {
            tag="s6_reading"
            setPadding(dp(12),dp(10),dp(12),dp(10))
            background=GradientDrawable().apply{
                setColor(skin.panel);cornerRadius=dp(12).toFloat()
                setStroke(dp(1),skin.border)
            }
        }
        val tabs=grid(root,2).apply{setPadding(0,dp(9),0,0)}
        val move=WorkflowSetup.column(a)
        val light=WorkflowSetup.column(a)
        root.addView(move);root.addView(light)
        val tabMove=key(tabs,"Motion & focus","move"){move.visibility=View.VISIBLE;light.visibility=View.GONE}
        val tabLight=key(tabs,"Light & grain","light"){move.visibility=View.GONE;light.visibility=View.VISIBLE}
        light.visibility=View.GONE
        label(move,"SHUTTER TARGET",true)
        val speeds=grid(move,2)
        val controls=MotionExposure.entries.filter{it.available(caps)}.associateWith {m->
            val rate=if(m==MotionExposure.BALANCED)"Metered" else if(m==MotionExposure.NIGHT)"1/100–1/250 s" else "1/"+(1_000_000_000L/m.limitNs)+" s"
            key(speeds,m.title+"\n"+rate,m.name){
                if(!e.setMotion(m))e.tell("Keep manual exposure or return to automatic metering")
            }
        }
        val plan=label(move,"").apply{tag="s6_plan"}
        val pin=key(grid(move,1),"Hold focus","pin"){
            if(e.pinned)e.resumeFocus() else if(!e.holdFocus())e.tell("Wait for steady focus")
        }
        val focus=label(move,"").apply{tag="s6_focus"}
        label(move,"Faster shutters can add noise. Set an ISO limit under Light & grain. Targets are saved for this camera, lens and mode.")
        label(light,"EXTRA ISO FOR MOTION",true)
        val gains=grid(light,3)
        val budgets=GainBudget.entries.associateWith {g->key(gains,g.label,"gain_"+g.name){e.setGain(g)}}
        val gainNote=label(light,"")
        val filter=key(grid(light,1),"Fast noise reduction","filter"){
            e.setFilter(e.detail?.fastFilter!=true)
        }
        val noise=label(light,"")
        label(light,"BRIGHT AREAS IN PREVIEW",true)
        val meter=label(light,"Measuring…").apply{tag="s6_meter"}
        var sample:HighlightMap.Reading?=null
        var measured=0L
        var processing=false
        var next=0L
        var first:Int?=null
        var last:Int?=null
        var before:String?=null
        var revision=0
        fun suggestion():Int{
            val reading=sample ?: return 0
            val range=caps.ev ?:return 0
            if(!e.steadyAvailable || e.limits!==caps || !e.canSetEv || !e.held || !e.wantAe ||
                e.fresh==null || SystemClock.elapsedRealtime()-measured !in 0L..2200L)return 0
            return minOf(highlightSteps(reading,caps.step),e.ev-range.lower).coerceAtLeast(0)
        }
        fun clearMeter(){revision++;sample=null;next=SystemClock.elapsedRealtime()+650}
        val actions=grid(light,2)
        val protect=key(actions,"Reduce EV","protect"){
            val n=suggestion()
            val old=e.ev
            if(n>0 && e.setEv(old-n)){
                if(first==null || last!=old){
                    first=old
                    before=sample?.let {it.percent(it.bright)}
                }
                last=e.ev
                clearMeter()
            }
        }
        val undo=key(actions,"Restore EV","restore"){
            first?.let{if(e.steadyAvailable && e.limits===caps && e.ev==last && e.setEv(it)){
                first=null;last=null;before=null;clearMeter()
            }}
        }
        label(light,"Each tap lowers exposure once. Check the preview before recording. Lost highlight detail may be unrecoverable.")
        val dialog=WorkflowSetup.sheet(a,"Steady capture",root)
        val tick=object:Runnable {
            override fun run(){
                if(!dialog.isShowing)return
                if(a.isFinishing || a.isDestroyed || !e.steadyAvailable || e.limits!==caps){dialog.dismiss();return}
                val f=e.fresh
                val now=SystemClock.elapsedRealtime()
                val moving=move.visibility==View.VISIBLE
                tabMove.mark(moving);tabLight.mark(!moving)
                readout.read(e.badge()+"\n"+NaturalDetail.exposure(f?.iso,f?.shutter))
                for((m,k) in controls){k.requires953("Wait for motion analysis to initialise.").isEnabled=e.motionReady;k.mark(m==e.motion)}
                val setting=e.planned
                plan.read(when {
                    !caps.manual->"Manual shutter unavailable on this lens"
                    else->e.motionReading()+(if(setting==null)"" else "\nRequested   "+NaturalDetail.exposure(setting.iso,setting.shutter))
                })
                pin.requires953("Wait until the current reading can be pinned.").isEnabled=e.pinned || e.canPin
                pin.mark(e.pinned)
                pin.read(if(e.pinned)"Release focus" else "Hold current focus")
                focus.read(when{
                    e.pinned && e.focus.confirmed(f)->"Focus held for this lens. Release to track a moving subject."
                    e.pinned->"Lens hold unconfirmed. Release if the lens or target changes."
                    !e.focus.supported->"This lens does not support a focus hold by distance."
                    e.otherFocus->"Manual focus or tracking is in control."
                    e.canPin->"Focus steady. Hold this distance until you release it or switch lenses."
                    else->"Tap the subject in the viewfinder first. Wait for three stable focus readings."
                })
                if(!moving){
                    for((g,k) in budgets){k.requires953("Wait for motion analysis to initialise.").isEnabled=e.motionReady;k.mark(e.gain==g)}
                    gainNote.read(when {
                        !e.motionReady->"Manual exposure or sensor limits take priority."
                        e.gain==GainBudget.FULL->"The camera can use its full ISO range."
                        e.motion==MotionExposure.BALANCED->"Limit saved. Choose a shutter target to use it."
                        else->"Aim for ISO "+(e.budgetLimit?.toString() ?: "—")+" or below. A slower shutter may be needed. Frame rate and exposure take priority."
                    })
                    val d=e.detail
                    filter.requires953("Choose a device mode supporting the fast filter.").isEnabled=d?.fastAvailable==true
                    filter.mark(d?.fastFilter==true)
                    filter.read(if(!filter.isEnabled)"Fast filter unavailable" else if(d?.fastFilter==true)"Fast noise reduction   ·   On" else "Fast noise reduction   ·   Off")
                    noise.read("Requested   "+(d?.noiseLabel ?: "Device")+"    /    Reported   "+(f?.noise?.let{NaturalDetail.nrName(it)} ?: "—"))
                    val read=sample
                    val level=if(e.canSetEv)String.format(Locale.US,"   ·   %+.2f EV",caps.step*e.ev) else ""
                    meter.read(if(read==null || now-measured>2200)"Waiting for preview" else
                        "Near white   "+read.percent(read.bright)+level+"\nRGB near limit   "+read.percent(read.channel)+
                            (before?.let{"   ·   Before   "+it} ?: ""))
                    val steps=suggestion()
                    protect.requires953("This adjustment needs at least one remaining exposure step.").isEnabled=steps>0
                    protect.read(if(steps>0)String.format(Locale.US,"Reduce %.2f EV",steps*caps.step) else if(!e.canSetEv)"EV locked" else "No reduction")
                    undo.requires953("Undo requires an unchanged previous exposure correction.").isEnabled=e.canSetEv && first!=null && e.ev==last
                    if(now>=next && !processing && preview!=null && preview.isShown &&
                        preview.previewStreamState.value==PreviewView.StreamState.STREAMING) {
                        next=now+900
                        val bmp=runCatching{preview.bitmap}.getOrNull()
                        if(bmp!=null){
                            processing=true
                            val ticket=revision
                            worker.execute {
                                val r=try { runCatching{HighlightMap().measure(bmp,98)}.getOrNull() } finally {bmp.recycle()}
                                a.runOnUiThread {
                                    processing=false
                                    if(dialog.isShowing && ticket==revision && e.limits===caps && r!=null){
                                        sample=r;measured=now
                                    }
                                }
                            }
                        }
                    }
                }
                root.postDelayed(this,240)
            }
        }
        dialog.setOnDismissListener{root.removeCallbacks(tick)}
        tick.run()
    }
}
