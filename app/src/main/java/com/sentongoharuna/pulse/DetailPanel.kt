package com.sentongoharuna.pulse

import android.app.Activity

import android.graphics.drawable.GradientDrawable
import android.os.SystemClock

import android.widget.*
import androidx.camera.view.PreviewView
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** One explicit operation per exposure change. Preview samples can advise, never write EV. */
internal object DetailPanel {
    private val worker=Executors.newSingleThreadExecutor()
    fun show(a:Activity,e:ExposureController) {
        val caps=e.limits ?:return e.tell("Open a standard lens to check exposure")
        val preview=when(a){
            is DevelopUgandaCameraActivity->a.studioPreview()
            is DevelopUgandaLiveActivity->a.detailPreview()
            else->null
        }
        val body=WorkflowSetup.column(a)
        val density=a.resources.displayMetrics.density
        fun dp(n:Int)=(density*n).roundToInt()
        val skin=InterfaceSkin.active(a)
        fun title(s:String)=WorkflowSetup.title(a,s).apply {
            body.addView(this,LinearLayout.LayoutParams(-1,-2))
            setPaddingRelative(dp(6),dp(8),dp(6),dp(8))
        }
        val info=title(e.readings()).apply {
            tag="d5_readings"
            setPadding(dp(12),dp(11),dp(12),dp(11))
            setTextColor(0xffc4f8ed.toInt())
            background=GradientDrawable().apply {
                setColor(0xff0e2130.toInt());cornerRadius=dp(14).toFloat()
                setStroke(dp(1),0xff58798d.toInt())
            }
        }
        if(e.steadyAvailable)body.addView(WorkflowSetup.button(a,"Steady capture   /   Focus and grain","d5_steady"){SteadyPanel.show(a,e)})
        val keys=linkedMapOf<MotionExposure,Button>()
        if(caps.manual){
            title("Motion  /  Select before recording")
            for(m in MotionExposure.entries.filter {it.available(caps)}){
                val b=WorkflowSetup.button(a,m.title,"d5_"+m.name){
                    if(!e.setMotion(m))e.tell("Manual settings or a recording are active")
                }
                keys[m]=b
                b.minHeight=dp(50)
                body.addView(b,LinearLayout.LayoutParams(-1,-2))
            }
            title("Faster shutters can add grain and lighting bands. Add light if the target is missed. Settings stay separate by camera, lens and mode.")
        }else title("Manual shutter unavailable. Check the current reading and pan slowly.")
        val light=title("Checking bright areas…").apply {tag="d5_meter"}
        val ev=caps.ev
        var original:Int?=null
        var last:Int?=null
        val controls=StudioTileGrid(a,115,2)
        val reduce=WorkflowSetup.button(a,"Protect highlights","d5_protect"){
            if(e.limits===caps && !e.filming && ev!=null && e.canSetEv) {
                val before=e.ev
                val target=(before-maxOf(1,(.67/caps.step).roundToInt())).coerceAtLeast(ev.lower)
                if(before>target && e.setEv(target)){
                    if(last!=before)original=before
                    last=target
                }
            }
        }
        val restore=WorkflowSetup.button(a,"Restore EV","d5_restore"){
            original?.let{value->
                if(!e.filming && e.limits===caps && e.ev==last && e.setEv(value)){original=null;last=null}
            }
        }
        if(ev!=null){
            controls.addView(reduce);controls.addView(restore);body.addView(controls)
            title("Protect lowers exposure by about ⅔ EV per tap, within the lens limits. Restore returns to the starting EV. Manual exposure stays yours.")
        }
        val texture=title("")
        body.addView(WorkflowSetup.button(a,"Exposure and log","d5_log"){ExposurePanel.show(a,e)})
        val dialog=WorkflowSetup.sheet(a,"Subject detail",body)
        var processing=false
        var measured=0L
        var next=0L
        val tick=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                if(a.isFinishing || a.isDestroyed || e.limits!==caps || e.filming){dialog.dismiss();return}
                val f=e.fresh
                info.text=e.readings()+"\n"+NaturalDetail.exposure(f?.iso,f?.shutter)
                for((m,b) in keys){
                    val selected=m==e.motion
                    b.isEnabled=e.motionReady
                    b.isSelected=selected
                    b.setTextColor(if(selected)skin.accent else skin.ink)
                    b.text=(if(selected)"✓   " else "")+m.title+"    /    "+m.describe()
                }
                val now=SystemClock.elapsedRealtime()
                if(measured==0L || now-measured>2200)light.text="Waiting for a fresh preview"
                reduce.isEnabled=e.canSetEv && ev!=null && e.ev>ev.lower && e.held
                restore.isEnabled=e.canSetEv && original!=null && e.ev==last
                val evText=if(!e.canSetEv)"" else String.format(Locale.US,"   ·   %+.2f EV",e.ev*caps.step)
                reduce.text="Protect highlights"+evText
                val t=e.detail
                texture.text="Requested   /   "+(t?.noiseLabel ?: "Device")+"  ·  "+(t?.edgeLabel ?: "Device")+
                    "\nReported   /   NR "+(f?.noise?.let {NaturalDetail.nrName(it)} ?: "—")+"  ·  Edge "+(f?.edge?.let {NaturalDetail.edgeName(it)} ?: "—")
                if(!processing && now>=next && preview!=null && preview.isShown &&
                    preview.previewStreamState.value==PreviewView.StreamState.STREAMING){
                    next=now+850
                    val snap=runCatching {preview.bitmap}.getOrNull()
                    if(snap!=null){
                        processing=true
                        worker.execute{
                            val read=runCatching {HighlightMap().measure(snap,98)}.getOrNull()
                            light.post {
                                processing=false
                                if(dialog.isShowing && read!=null && e.limits===caps){
                                    measured=now
                                    light.text="Bright preview ≥98%   ·   "+read.percent(read.bright)+
                                        "\nAny RGB channel near max   ·   "+read.percent(read.channel)
                                }
                            }
                        }
                    }
                }
                info.postDelayed(this,300)
            }
        }
        dialog.setOnDismissListener{info.removeCallbacks(tick)}
        tick.run()
    }
}
