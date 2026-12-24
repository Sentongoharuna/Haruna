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
        val shoulder=e.mixed?.takeIf{it.available}
        val lights=shoulder?.let {lens->
            WorkflowSetup.button(a,"Streetlights","night_lights"){
                if(e.limits===caps && e.steadyAvailable && lens.available){
                    val before=lens.look
                    if(!e.setMixed(before.copy(shoulder=if(before.shoulder==4)0 else 4)))e.tell("Tone change unavailable")
                }
            }.also {body.addView(it)}
        }
        if(lights!=null)title("Streetlights softens bright highlights in SDR. It leaves mid-grey and the exposure lock unchanged.")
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
            if(MotionExposure.PAN in keys)title("Planned pan targets 1/200 s even when you start still. Watch for bands under indoor lighting. Use Motion if they appear.")
            if(MotionExposure.NIGHT in keys)title(if(e.steadyAvailable)
                "Night motion samples phone movement when you press Record, then holds the shutter. Without a gyro it aims for 1/100 s."
                else "Night motion aims for 1/100 s for photos.")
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
        title("Lens detail")
        val detailGrid=StudioTileGrid(a,126,2)
        val sharpen=WorkflowSetup.button(a,"Edge detail","detail_edges"){
            e.detail?.let{ if(e.limits===caps)e.setDetail(edge=!it.sharpening) }
        }
        val fine=WorkflowSetup.button(a,"Fine texture","detail_texture"){
            e.detail?.let{ if(e.limits===caps)e.setDetail(texture=!it.fine) }
        }
        detailGrid.addView(sharpen);detailGrid.addView(fine);body.addView(detailGrid)
        val texture=title("")
        title("Fine texture uses lighter noise reduction. On supported lenses high ISO and Night motion favour fast noise reduction until you choose a texture setting.")
        val reset=WorkflowSetup.button(a,"Restore lens detail defaults","detail_defaults"){
            if(e.limits===caps)e.setDetail(reset=true)
        }
        body.addView(reset)
        if(caps.manual){
            body.addView(WorkflowSetup.button(a,"Restore motion default","detail_motion_reset"){
                if(e.limits===caps && !e.restoreMotion())e.tell("Manual settings or a recording are active")
            })
            title("Standard 4K at 30 fps starts in Motion on supported lenses. Select Balanced for the metered shutter.")
        }
        body.addView(WorkflowSetup.button(a,"Exposure and log","d5_log"){ExposurePanel.show(a,e)})
        val dialog=WorkflowSetup.sheet(a,"Subject detail",body)
        val visibleArea=android.graphics.Rect()
        fun TextView.replaceReading(s:String){ if(text.toString()!=s)text=s }
        var processing=false
        var measured=0L
        var next=0L
        val tick=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                if(a.isFinishing || a.isDestroyed || e.limits!==caps || e.filming){dialog.dismiss();return}
                val f=e.fresh
                info.replaceReading(e.readings()+"\n"+NaturalDetail.exposure(f?.iso,f?.shutter))
                if(lights!=null && shoulder!=null){
                    val n=shoulder.look.shoulder
                    lights.requires953("Use a lens with steady preview and highlight control available.").isEnabled=e.steadyAvailable && shoulder.available
                    lights.isSelected=n==4
                    val label="Streetlights   ·   "+when(n){0->"Off";4->"On";else->"Custom $n/4"}
                    if(lights.text.toString()!=label)lights.text=label
                }
                for((m,b) in keys){
                    val selected=m==e.motion
                    b.requires953("Wait for the motion analyser to be ready.").isEnabled=e.motionReady
                    b.isSelected=selected
                    val tint=if(selected)skin.accent else skin.ink
                    if(b.currentTextColor!=tint)b.setTextColor(tint)
                    b.replaceReading((if(selected)"✓   " else "")+m.title+"    /    "+m.describe())
                }
                val now=SystemClock.elapsedRealtime()
                if(measured==0L || now-measured>2200)light.replaceReading("Waiting for a fresh preview")
                reduce.requires953("Hold the measurement and select a lens that can still lower exposure.").isEnabled=e.canSetEv && ev!=null && e.ev>ev.lower && e.held
                restore.requires953("Only the previous adjustment can be restored. Changing exposure separately clears the match.").isEnabled=e.canSetEv && original!=null && e.ev==last
                val evText=if(!e.canSetEv)"" else String.format(Locale.US,"   ·   %+.2f EV",e.ev*caps.step)
                reduce.replaceReading("Protect highlights"+evText)
                val t=e.detail
                val editable=e.canEditDetail
                sharpen.requires953("Choose an editable profile with edge controls.").isEnabled=editable && t?.canTuneEdge==true
                fine.requires953("Choose an editable texture profile with Clean turned off.").isEnabled=editable && t?.canTuneTexture==true && e.mixed?.look?.clean!=true
                reset.requires953("Select an editable profile first.").isEnabled=editable
                fun refresh(button:Button,name:String,on:Boolean){
                    button.isSelected=button.isEnabled && on
                    val state=if(!button.isEnabled)"Unavailable" else if(on)"On" else "Off"
                    val label=name+"  ·  "+state
                    if(button.text.toString()!=label)button.text=label
                }
                refresh(sharpen,"Edge detail",t?.sharpening==true)
                refresh(fine,"Fine texture",t?.fine==true)
                texture.replaceReading("Requested   /   "+(t?.noiseLabel ?: "Device")+"  ·  "+(t?.edgeLabel ?: "Device")+
                    "\nReported   /   NR "+(f?.noise?.let {NaturalDetail.nrName(it)} ?: "—")+"  ·  Edge "+(f?.edge?.let {NaturalDetail.edgeName(it)} ?: "—"))
                // Reading a full preview frame is expensive. Sample once on entry, then pause while
                // the meter is scrolled outside the visible part of this dialog.
                if(!processing && now>=next && (measured==0L || light.getLocalVisibleRect(visibleArea)) &&
                    preview!=null && preview.isShown &&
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
