package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object Clarity {
    const val OPEN="open_clarity"
    private val work=Executors.newSingleThreadExecutor()
    fun key(p:DevelopUgandaCameraPage)="clarity."+p.name
    fun cameraStyle(c:Context,p:DevelopUgandaCameraPage)=
        ClarityStyle.decode(WorkflowSetup.prefs(c).getString(key(p),null)) ?: ClarityStyle()
    fun reviewPrefs(c:Context)=c.duSharedPreferences("clarity_review",Context.MODE_PRIVATE)
    fun recorded(c:Context,u:Uri)=ClarityStyle.decode(ResolutionReceipt.read(c,u)?.clarity)
    fun reviewStyle(c:Context,u:Uri)=ClarityStyle.decode(reviewPrefs(c).getString(u.toString(),null))
        ?: recorded(c,u) ?: ClarityStyle()
    fun launch(a:Activity,p:DevelopUgandaCameraPage=DevelopUgandaModeProfiles.selected(a).page) {
        a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(p).destination).putExtra(OPEN,true))
    }
    fun camera(a:Activity,p:DevelopUgandaCameraPage,view:PreviewView,first:Bitmap?,summary:String,
               recording:()->Boolean,rebind:()->Unit) {
        Panel(a,p,view,null,0L,recording,rebind).show(first,summary)
    }
    fun review(a:Activity,u:Uri,at:Long) = reviewCrop(a,u,at,null)
    fun reviewCrop(a:Activity,u:Uri,at:Long,x:Int?) {
        val p=ResolutionReceipt.read(a,u)?.page?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
        val panel=Panel(a,p ?: DevelopUgandaModeProfiles.selected(a).page,null,u,at,{false},{})
        if(x!=null)panel.style=panel.style.copy(x=x.coerceIn(0,100),y=50)
        panel.show(null,"Reading video…")
    }
    fun prepare(a:Activity,direct:Boolean=false) {
        val body=WorkflowSetup.column(a)
        body.addView(WorkflowSetup.title(a,if(direct) "Set comparison view for the next inspection in each camera." else
            "Higher bitrate can retain fine detail in motion. It uses more storage. Manual rates and Safe mode take priority."))
        for(mode in DevelopUgandaModeProfiles.all()) {
            val page=mode.page
            body.addView(WorkflowSetup.button(a,mode.displayName+" · Clarity","clarity_open_"+page.name) { launch(a,page) })
            val label=if(direct) "Compare original and clarity" else "Higher master bitrate"
            WorkflowSetup.toggle(a,body,label,"clarity_setup_"+page.name,{
                val s=cameraStyle(a,page)
                if(direct) s.compare else s.richer
            }) { on ->
                val s=cameraStyle(a,page)
                val next=if(direct) s.copy(compare=on) else s.copy(richer=on)
                WorkflowSetup.prefs(a).edit().putString(key(page),next.encode()).apply()
            }
        }
        WorkflowSetup.sheet(a,if(direct) "Clarity · Direct" else "Clarity · Prepare",body)
    }

    private class Panel(val host:Activity,val page:DevelopUgandaCameraPage,val preview:PreviewView?,
                        val uri:Uri?,val time:Long,val recording:()->Boolean,val rebind:()->Unit) {
        val live=preview!=null
        val original=if(uri==null) ClarityStyle() else recorded(host,uri) ?: ClarityStyle()
        var style=if(uri==null) cameraStyle(host,page) else reviewStyle(host,uri)
        val initial=style
        val box=WorkflowSetup.column(host)
        val loupe=ClarityLoupe(host)
        val title=WorkflowSetup.title(host,"").apply { tag="clarity_summary" }
        val status=WorkflowSetup.title(host,"Waiting for a frame…").apply { tag="clarity_status"; setTextColor(Color.rgb(112,239,208)) }
        val rows=LinearLayout(host).apply { orientation=LinearLayout.VERTICAL }
        val source=if(live) DevelopUgandaModeProfiles.forPage(page).displayName else String.format(Locale.US,"Review · %.2f s",time/1000.0)
        val saveButton=WorkflowSetup.button(host,"Save clarity copy","clarity_export") { startCopy() }
        val openButton=WorkflowSetup.button(host,"Play saved copy","clarity_play") { saved?.let { ReviewSource.play(host,it,"Clarity copy") } }
        val report=WorkflowSetup.title(host,"").apply { tag="clarity_report"; visibility=View.GONE }
        var saved:Uri?=null
        var task:ClarityExport.Task?=null
        lateinit var zoomButton:Button
        var busy=false
        var revision=0
        var closed=false
        fun alive()=!closed && !host.isDestroyed && !host.isFinishing
        val progress=object:Runnable {
            override fun run() {
                val current=task ?: return
                if(!alive()) return
                report.text=if(current.publishing) "Verifying the saved copy…" else current.progress()?.let { "Rendering · $it%" } ?: "Preparing video…"
                saveButton.requires953("Select an image and a visible adjustment. Wait if a copy is being published.").isEnabled=!current.publishing
                report.postDelayed(this,600L)
            }
        }
        fun startCopy() {
            val u=uri ?: return
            val old=task
            if(old!=null) {
                if(!old.publishing) {
                    old.cancel()
                    task=null
                    report.removeCallbacks(progress)
                    report.text="Export cancelled"
                    buttonState()
                }
                return
            }
            if(!style.applies) return
            saved=null
            openButton.visibility=View.GONE
            report.visibility=View.VISIBLE
            val used=style
            task=ClarityExport.Task(host,u,used) { outcome ->
                task=null
                report.removeCallbacks(progress)
                if(alive()) {
                    saved=outcome.getOrNull()
                    openButton.visibility=if(saved!=null) View.VISIBLE else View.GONE
                    report.text=if(saved!=null) "Saved · ${if(android.os.Build.VERSION.SDK_INT>=29) "Movies/develop.uganda" else "App movies"}"
                        else "Copy failed · "+(outcome.exceptionOrNull()?.message ?: "Check encoder and storage")
                    buttonState()
                }
            }
            buttonState()
            task?.start()
            report.post(progress)
        }
        fun buttonState() {
            saveButton.text=if(task==null) "Save clarity copy" else "Cancel export"
            saveButton.requires953("Select an image and a visible adjustment. Wait if a copy is being published.").isEnabled=task?.let { !it.publishing } ?: (style.applies && loupe.source!=null)
        }
        fun update(next:ClarityStyle,reset:Boolean=false) {
            style=next
            val prefs=if(uri==null) WorkflowSetup.prefs(host) else reviewPrefs(host)
            val k=uri?.toString() ?: key(page)
            if(reset) prefs.edit().remove(k).apply() else prefs.edit().putString(k,style.encode()).apply()
            render()
        }
        fun render() {
            zoomButton.text="Zoom · ${style.zoom}×"
            buttonState()
            val image=loupe.source ?: return
            val s=style
            val id=++revision
            busy=true
            work.execute {
                val output=runCatching { ClarityImage.sample(image,s) }.getOrNull()
                host.runOnUiThread {
                    if(!alive() || id!=revision) return@runOnUiThread
                    busy=false
                    loupe.result=output
                    loupe.style=s
                    loupe.invalidate()
                    val hint=when {
                        output==null -> "Details unavailable"
                        !s.applies -> "Original only"
                        else -> "${output.crop.width()} px crop · ${s.zoom}×"
                    }
                    status.text="$source · $hint"
                }
            }
        }
        fun accept(image:Bitmap?) {
            if(!alive()) return
            if(image==null) {
                status.text=if(loupe.source!=null) "Last sample · cannot refresh" else "Waiting for frame…"
                return
            }
            loupe.source=image
            render()
        }
        fun toggle(id:String,label:String,read:()->Boolean,action:(Boolean)->ClarityStyle) {
            WorkflowSetup.toggle(host,rows,label,"clarity_"+id,read) { update(action(it)) }
        }
        fun select(label:String,values:List<Int>,suffix:String,current:Int,change:(Int)->Unit) {
            DevelopUgandaDialogStyler.PageBuilder(host).setTitle(label)
                .setSingleChoiceItems(values.map { "$it$suffix" }.toTypedArray(),values.indexOf(current)) { dialog,i ->
                    change(values[i]); dialog.dismiss()
                }.setNegativeButton("Cancel",null).show()
        }
        fun choice(id:String,label:String,values:List<Int>,suffix:String,current:()->Int,change:(Int)->ClarityStyle) {
            val b=WorkflowSetup.button(host,"","clarity_"+id) {}
            fun sync() { b.text=label+" · "+current()+suffix }
            sync()
            b.setOnClickListener {
                WorkflowTouch.action(it)
                select(label,values,suffix,current()) { value -> update(change(value));sync() }
            }
            rows.addView(b)
        }
        fun controls() {
            rows.removeAllViews()
            toggle("enabled","Clarity filter",{style.enabled}) { style.copy(enabled=it) }
            toggle("compare","Compare original and clarity",{style.compare}) { style.copy(compare=it) }
            toggle("peak","Highlight sharp edges in mint",{style.peaking}) { style.copy(peaking=it) }
            toggle("zebra","Stripe highlights at 95% luma",{style.zebra}) { style.copy(zebra=it) }
            if(live && !recording()) {
                toggle("richer","Higher master bitrate",{style.richer}) { style.copy(richer=it) }
                toggle("motion_rate","Extra 10 bitrate points above 40 fps with higher bitrate",{style.motionRate}) { style.copy(motionRate=it) }
                toggle("uhd","Prefer 4K in Auto",{style.uhd}) { style.copy(uhd=it) }
            }
            toggle("sharpen","Sharpen fine detail",{style.sharpen}) { style.copy(sharpen=it) }
            toggle("smooth","Smooth flat areas",{style.smooth}) { style.copy(smooth=it) }
            toggle("colour","Clean colour noise in shadows",{style.colourClean}) { style.copy(colourClean=it) }
            choice("colour_amount","Shadow colour cleanup",(0..100).toList(),"%",{style.colourStrength}) { style.copy(colourStrength=it) }
            toggle("diagonals","Include diagonal detail",{style.diagonals}) { style.copy(diagonals=it) }
            toggle("noise_guard","Avoid sharpening isolated noise",{style.noiseGuard}) { style.copy(noiseGuard=it) }
            toggle("texture","Boost fine textures",{style.texture}) { style.copy(texture=it) }
            choice("balance","Edge balance · dark − / light +",(-50..50 step 10).toList(),"%",{style.balance}) { style.copy(balance=it) }
            toggle("halo","Limit edge halos",{style.halo}) { style.copy(halo=it) }
            toggle("protect","Protect deep shadows and whites",{style.protect}) { style.copy(protect=it) }
            toggle("location","Show inspection box",{style.location}) { style.copy(location=it) }
            if(live) toggle("refresh","Refresh every 2 seconds",{style.refresh}) { style.copy(refresh=it) }
            choice("strength","Detail strength",((0..150 step 5).toList()+38).sorted(),"%",{style.strength}) { style.copy(strength=it) }
            choice("radius","Detail radius",(1..4).toList()," px",{style.radius}) { style.copy(radius=it) }
            choice("threshold","Edge threshold",(0..40).toList(),"/255",{style.threshold}) { style.copy(threshold=it) }
            choice("smoothing","Flat area smoothing",(0..100).toList(),"%",{style.smoothing}) { style.copy(smoothing=it) }
            if(live && !recording()) choice("boost","Extra bitrate above profile floor",(0..60 step 5).toList(),"%",{style.boost}) { style.copy(boost=it) }
        }
        fun show(first:Bitmap?,summary:String) {
            title.text=summary
            box.addView(title)
            box.addView(loupe,LinearLayout.LayoutParams(-1,(207*host.resources.displayMetrics.density).roundToInt()))
            box.addView(status)
            val actions=LinearLayout(host)
            fun action(label:String,id:String,click:()->Unit):Button {
                val b=WorkflowSetup.button(host,label,"clarity_"+id,click)
                b.setPadding(3,0,3,0)
                actions.addView(b,LinearLayout.LayoutParams(0,-2,1f))
                return b
            }
            action("Presets","presets") {
                DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Clarity presets")
                    .setItems(ClarityStyle.names) { _,i -> update(style.preset(i));controls() }
                    .setNegativeButton("Cancel",null).show()
            }
            zoomButton=action("Zoom","zoom") {
                select("Magnification",(1..8).toList(),"×",style.zoom) { update(style.copy(zoom=it)) }
            }
            if(preview!=null) action("Refresh","refresh_now") { accept(SpotColour.liveFrame(preview,true,1440)) }
            else action("Centre","centre") { update(style.copy(x=50,y=50)) }
            box.addView(actions)
            box.addView(WorkflowSetup.title(host,"Drag the split to compare. Edge and highlight marks stay on screen only."))
            if(!live) {
                uri?.let { source->box.addView(WorkflowSetup.button(host,"Mixed light   /   Save a copy","clarity_mixed"){MixedPanel.review(host,source,time)}) }
                box.addView(saveButton)
                box.addView(report)
                openButton.visibility=View.GONE
                box.addView(openButton)
                box.addView(WorkflowSetup.title(host,"Full-frame SDR MP4 · HDR converts to SDR. Keep this panel open while exporting."))
            } else box.addView(WorkflowSetup.title(host,"Rate and 4K settings apply on Done. Save the filtered copy in Review."))
            box.addView(rows)
            controls()
            if(live) {
                box.addView(WorkflowSetup.button(host,"Centre inspection","clarity_centre") { update(style.copy(x=50,y=50)) })
                box.addView(WorkflowSetup.button(host,"Clarity in Review","clarity_review") { ReviewSource.open(host,inspectClarity=true) })
                box.addView(WorkflowSetup.title(host,"Higher bitrate uses more storage. Manual bitrate, Safe mode and explicit resolution take priority."))
            } else box.addView(WorkflowSetup.button(host,"Open ${page.name} camera","clarity_return") { launch(host,page) })
            box.addView(WorkflowSetup.button(host,if(live) "Restore camera defaults" else "Restore take settings","clarity_reset") {
                update(original,true)
                controls()
            })
            box.addView(WorkflowSetup.title(host,"Inspection uses a scaled frame. Zoom changes the inspection area only."))
            loupe.move={ x,y -> update(style.copy(x=x,y=y)) }
            val dialog=WorkflowSetup.sheet(host,"Clarity",box)
            val tick=object:Runnable {
                override fun run() {
                    if(!alive() || preview==null) return
                    if(!busy && loupe.isShown && (loupe.source==null || (style.refresh && loupe.hasWindowFocus()))) {
                        accept(SpotColour.liveFrame(preview,true,1440))
                    }
                    loupe.postDelayed(this,if(loupe.source==null) 500L else 2000L)
                }
            }
            dialog.setOnDismissListener {
                closed=true
                loupe.removeCallbacks(tick)
                report.removeCallbacks(progress)
                task?.cancel()
                if(live && style.captureChanged(initial) && !recording() && !host.isDestroyed && !host.isFinishing) rebind()
            }
            render()
            if(preview!=null) {
                accept(SpotColour.liveFrame(preview,true,1440) ?: first)
                loupe.post(tick)
            }
            if(uri!=null) {
                val rate=ResolutionReceipt.read(host,uri)?.encoderTarget ?: 0
                ClarityExport.read(host,uri) { info ->
                    if(alive()) title.text=(info?.summary ?: "File details unavailable")+
                        if(rate>0) String.format(Locale.US,"\nRecord target · %.1f Mbps",rate/1e6) else ""
                }
                SpotColour.readMoment(host,uri,time,1920) { bitmap,_ -> accept(bitmap) }
            }
        }
    }
}
