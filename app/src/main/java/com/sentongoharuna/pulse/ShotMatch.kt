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
import android.widget.SeekBar
import android.widget.Toast
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.roundToInt

internal object ShotMatch {
    const val OPEN="open_shot_match"
    fun key(page:DevelopUgandaCameraPage)="shotMatch."+page.name
    fun cameraStyle(c:Context,p:DevelopUgandaCameraPage)=
        MatchStyle.decode(WorkflowSetup.prefs(c).getString(key(p),null)) ?: MatchStyle()
    fun reviewPrefs(c:Context)=c.duSharedPreferences("shot_match_review",Context.MODE_PRIVATE)
    fun recorded(c:Context,uri:Uri)=MatchStyle.decode(ResolutionReceipt.read(c,uri)?.match)
    fun reviewStyle(c:Context,uri:Uri)=MatchStyle.decode(reviewPrefs(c).getString(uri.toString(),null))
        ?: recorded(c,uri) ?: MatchStyle()
    fun launch(a:Activity,page:DevelopUgandaCameraPage=DevelopUgandaModeProfiles.selected(a).page) {
        a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(page).destination).putExtra(OPEN,true))
    }
    fun camera(a:Activity,p:DevelopUgandaCameraPage,preview:PreviewView,first:Bitmap?=null) {
        Panel(a,p,preview,null,0L).show(first)
    }
    fun review(a:Activity,uri:Uri,position:Long) {
        val page=ResolutionReceipt.read(a,uri)?.page?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
        Panel(a,page ?: DevelopUgandaModeProfiles.selected(a).page,null,uri,position.coerceAtLeast(0)).show(null)
    }
    fun direct(a:Activity) {
        val list=WorkflowSetup.column(a)
        list.addView(WorkflowSetup.title(a,"Choose a camera to pin a reference. A guide needs a saved reference and comparison switched on."))
        for(mode in DevelopUgandaModeProfiles.all()) {
            val p=mode.page
            list.addView(WorkflowSetup.button(a,mode.displayName+" · Shot match","direct_match_"+p.name) { launch(a,p) })
            WorkflowSetup.toggle(a,list,"Show blend guide","direct_match_guide_"+p.name,{cameraStyle(a,p).guide}) { on ->
                val current=cameraStyle(a,p)
                WorkflowSetup.prefs(a).edit().putString(key(p),current.copy(guide=on).encode()).apply()
            }
        }
        list.addView(WorkflowSetup.button(a,"Choose a saved take","match_choose_take") { ReviewSource.open(a,inspectMatch=true) })
        WorkflowSetup.sheet(a,"Shot match · Direct",list)
    }
    private class Panel(val host:Activity,val p:DevelopUgandaCameraPage,val preview:PreviewView?,val uri:Uri?,var at:Long) {
        val app=host.applicationContext
        val live=preview!=null
        val mode=DevelopUgandaModeProfiles.forPage(p)
        val defaults=if(uri==null) MatchStyle() else recorded(host,uri) ?: MatchStyle()
        var style=if(uri==null) cameraStyle(host,p) else reviewStyle(host,uri)
        val area=if(uri==null) FrameCheck.cameraStyle(host,p) else FrameCheck.reviewStyle(host,uri)
        val box=WorkflowSetup.column(host)
        val panel=ShotComparison(host,area)
        val status=WorkflowSetup.title(host,"Reading frame…").apply { tag="match_status" }
        val metrics=WorkflowSetup.title(host,"").apply {
            tag="match_stats"
            setTextColor(Color.rgb(126,239,212))
        }
        val rows=LinearLayout(host).apply { orientation=LinearLayout.VERTICAL }
        val slider=SeekBar(host).apply { tag="match_slider"; max=100 }
        val caption=WorkflowSetup.title(host,"")
        val modes=mutableMapOf<MatchView,Button>()
        var closed=false
        var loading=true
        var writing=false
        var local=false
        var version=0
        var reading=false
        var computing=false
        var error=""
        fun alive()=!closed && !host.isDestroyed && !host.isFinishing
        fun notifyUser(s:String) { if(alive()) Toast.makeText(host,s,Toast.LENGTH_SHORT).show() }
        fun save(next:MatchStyle,reset:Boolean=false) {
            val old=style
            style=next
            val edit=if(uri==null) WorkflowSetup.prefs(host).edit() else reviewPrefs(host).edit()
            val k=uri?.toString() ?: key(p)
            if(reset) edit.remove(k) else edit.putString(k,style.encode())
            edit.apply()
            val same=old.copy(cut=next.cut,opacity=next.opacity,guide=next.guide,swap=next.swap,
                labels=next.labels,auto=next.auto)==next
            sync(!same)
        }
        fun statusText() {
            val source=if(live) mode.displayName else String.format(Locale.US,"Review · %.2f s",at/1000.0)
            val state=when {
                writing -> "Saving reference…"
                reading -> "Reading video…"
                error.isNotEmpty() -> error
                panel.b==null -> "Waiting for frame…"
                loading -> "Loading reference…"
                !style.enabled -> "Comparison off"
                panel.a==null -> "Pin a reference to compare"
                local -> "A from this take"
                else -> "A from ${mode.shortName}"
            }
            status.text="$source · $state"
            val result=panel.result
            metrics.visibility=if(style.stats && style.enabled && panel.a!=null && panel.b!=null) View.VISIBLE else View.GONE
            metrics.text=when {
                result==null -> "Measuring…"
                else -> String.format(Locale.US,"%s · %.1f%% changed · Luma %+.1f",
                    if(style.safe) "Safe area" else "Full frame",100.0*result.different/maxOf(1,result.count),result.drift)
            }
        }
        fun measure() {
            val a=panel.a
            val b=panel.b
            val s=style
            val request=++version
            panel.result=null
            computing=false
            if(!style.enabled || a==null || b==null || (!s.stats && s.view!=MatchView.DELTA)) return
            computing=true
            MatchStills.worker.execute {
                val result=runCatching { MatchStills.measure(a,b,s,area) }.getOrNull()
                host.runOnUiThread {
                    if(alive() && version==request) {
                        computing=false
                        panel.result=result
                        if(result==null) error="Reading unavailable"
                        statusText()
                        panel.invalidate()
                    }
                }
            }
        }
        fun sync(recalculate:Boolean=true) {
            panel.style=style
            if(recalculate) measure()
            panel.invalidate()
            statusText()
            for ((v,button) in modes) {
                button.isSelected=v==style.view
                button.setTextColor(if(button.isSelected) Color.rgb(119,245,211) else Color.WHITE)
                button.paint.isUnderlineText=button.isSelected
            }
            val blend=style.view==MatchView.BLEND
            val split=style.view==MatchView.SPLIT || style.view==MatchView.STACK
            slider.visibility=if(blend || split) View.VISIBLE else View.GONE
            slider.progress=if(blend) style.opacity else style.cut
            caption.text=when(style.view) {
                MatchView.PAIR -> "A and B · Original proportions"
                MatchView.BLEND -> "Reference opacity · ${style.opacity}%"
                MatchView.DELTA -> "Black within tolerance · ${style.tolerance}/255"
                else -> "Drag the divider · ${style.cut}%"
            }
            slider.contentDescription=caption.text
        }
        fun readStill() {
            if(local || writing) return
            loading=true
            MatchStills.worker.execute {
                val still=MatchStills.read(app,p)
                host.runOnUiThread {
                    if(alive() && !local && !writing) {
                        panel.a=still
                        loading=false
                        sync()
                    }
                }
            }
        }
        fun alterStill(target:DevelopUgandaCameraPage,image:Bitmap?) {
            if(writing) return
            writing=true
            statusText()
            MatchStills.worker.execute {
                val ok=MatchStills.write(app,target,image)
                host.runOnUiThread {
                    if(!alive()) return@runOnUiThread
                    writing=false
                    loading=false
                    if(ok) {
                        if(p==target) {
                            panel.a=image
                            local=false
                        }
                        error=""
                        if(!live) notifyUser("Saved to ${target.name}")
                    } else error="Could not update reference"
                    sync()
                }
            }
        }
        fun pin() {
            val b=panel.b
            if(b==null || reading || error.isNotEmpty()) { notifyUser("Wait for a readable frame"); return }
            if(live) alterStill(p,b)
            else {
                local=true
                loading=false
                panel.a=b
                sync()
            }
        }
        fun refresh() {
            if(preview==null || writing) return
            val sample=SpotColour.liveFrame(preview,true)
            if(sample==null) {
                if(panel.b!=null) error="Last sample · retry refresh"
                statusText()
                return
            }
            panel.b=sample
            error=""
            sync()
        }
        fun seek(next:Long) {
            if(uri==null || reading) return
            reading=true
            error=""
            statusText()
            val target=next.coerceAtLeast(0L)
            SpotColour.readMoment(host,uri,target) { frame,position ->
                if(!alive()) return@readMoment
                reading=false
                if(frame==null) error="Frame unavailable"
                else {
                    at=position
                    panel.b=frame
                }
                sync()
            }
        }
        fun row():LinearLayout=LinearLayout(host).also { box.addView(it) }
        fun action(row:LinearLayout,text:String,id:String,run:()->Unit):Button {
            val b=WorkflowSetup.button(host,text,"match_"+id,run)
            b.setPadding(2,0,2,0)
            row.addView(b,LinearLayout.LayoutParams(0,-2,1f))
            return b
        }
        fun toggle(id:String,label:String,read:()->Boolean,update:(Boolean)->MatchStyle) {
            WorkflowSetup.toggle(host,rows,label,"match_"+id,read) { save(update(it)) }
        }
        fun choice(id:String,label:String,values:List<Int>,suffix:String,current:()->Int,change:(Int)->MatchStyle) {
            val b=WorkflowSetup.button(host,"","match_"+id) {}
            fun refreshValue() { b.text=label+" · "+current()+suffix }
            refreshValue()
            b.setOnClickListener {
                WorkflowTouch.action(it)
                DevelopUgandaDialogStyler.PageBuilder(host).setTitle(label)
                    .setSingleChoiceItems(values.map { "$it$suffix" }.toTypedArray(),values.indexOf(current())) { dialog,i ->
                        save(change(values[i]))
                        refreshValue()
                        dialog.dismiss()
                    }.setNegativeButton("Cancel",null).show()
            }
            rows.addView(b)
        }
        fun controls() {
            rows.removeAllViews()
            toggle("enabled","Compare A and B",{style.enabled}) { style.copy(enabled=it) }
            if(live) toggle("guide","Blend guide on camera",{style.guide}) { style.copy(guide=it) }
            if(live) toggle("auto","Refresh B every second",{style.auto}) { style.copy(auto=it) }
            toggle("safe","Measure safe area only",{style.safe}) { style.copy(safe=it) }
            toggle("swap","Swap sides in Pair, Split and Stack",{style.swap}) { style.copy(swap=it) }
            toggle("flip","Mirror reference A",{style.flip}) { style.copy(flip=it) }
            toggle("stats","Show pixel changes and luma",{style.stats}) { style.copy(stats=it) }
            toggle("labels","Show A and B labels",{style.labels}) { style.copy(labels=it) }
            toggle("mono","Monochrome difference",{style.mono}) { style.copy(mono=it) }
            choice("threshold","Change tolerance",listOf(0,2,4,8,12,16,24,32,48,64,96,128),"/255",{style.tolerance}) { style.copy(tolerance=it) }
            choice("gain","Difference gain",listOf(1,2,3,4,6,8),"×",{style.gain}) { style.copy(gain=it) }
            if(live) rows.addView(WorkflowSetup.button(host,"Adjust guide opacity","match_opacity") { save(style.copy(view=MatchView.BLEND)); (box.parent as? android.widget.ScrollView)?.smoothScrollTo(0,0) })
        }
        fun show(first:Bitmap?) {
            panel.b=first
            box.addView(status)
            box.addView(panel,LinearLayout.LayoutParams(-1,(178*host.resources.displayMetrics.density).roundToInt()))
            box.addView(metrics)
            val views=row()
            for(v in MatchView.values()) modes[v]=action(views,v.title,v.name) { save(style.copy(view=v)) }
            box.addView(caption)
            box.addView(slider,LinearLayout.LayoutParams(-1,(38*host.resources.displayMetrics.density).roundToInt()))
            panel.onMove={ save(style.copy(cut=it)) }
            slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar:SeekBar,value:Int,fromUser:Boolean) {
                    if(fromUser) save(if(style.view==MatchView.BLEND) style.copy(opacity=value) else style.copy(cut=value))
                }
                override fun onStartTrackingTouch(b:SeekBar) {}
                override fun onStopTrackingTouch(b:SeekBar) {}
            })
            val actions=row()
            if(live) {
                action(actions,"Pin B as A","pin",::pin)
                action(actions,"Refresh B","refresh",::refresh)
                action(actions,"Review take","review") { ReviewSource.open(host,inspectMatch=true) }
            } else {
                action(actions,"−1 s","earlier") { seek(at-1000) }
                action(actions,"Use B as A","pin",::pin)
                action(actions,"+1 s","later") { seek(at+1000) }
            }
            box.addView(rows)
            controls()
            if(live) {
                box.addView(WorkflowSetup.button(host,"Clear camera reference","match_clear") {
                    DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Clear ${mode.shortName} reference?")
                        .setMessage("The original recording will stay on your device.")
                        .setPositiveButton("Clear") { _,_ -> alterStill(p,null) }.setNegativeButton("Keep",null).show()
                })
            } else {
                box.addView(WorkflowSetup.button(host,"Send current B to a camera","match_send") {
                    val b=panel.b
                    if(b!=null && !reading && error.isEmpty()) {
                        val all=DevelopUgandaModeProfiles.all()
                        DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Replace the camera’s pinned reference")
                            .setItems(all.map { it.displayName }.toTypedArray()) { _,i -> alterStill(all[i].page,b) }
                            .setNegativeButton("Cancel",null).show()
                    } else notifyUser("Choose a readable frame first")
                })
                box.addView(WorkflowSetup.button(host,"Use pinned camera reference","match_reload") { local=false; readStill() })
                box.addView(WorkflowSetup.button(host,"Return to ${mode.shortName} camera","match_return") { launch(host,p) })
            }
            val label=if(live) "Reset comparison settings" else "Restore take settings"
            box.addView(WorkflowSetup.button(host,label,"match_reset") {
                save(defaults,true)
                controls()
                if(!live) { local=false; readStill() }
            })
            box.addView(WorkflowSetup.title(host,if(live)
                "A is one private still per camera. Pin B to replace it. The guide appears on screen only. Blend sets its opacity."
                else "A is the current camera reference. Use B as A to compare two moments in this take. Send replaces the selected camera’s still."))
            box.addView(WorkflowSetup.title(host,"Split, Stack, Blend and Delta centre-crop A to fit B. A pixel changes when any 8-bit channel exceeds tolerance. Luma shows the mean shift from A to B."))
            sync()
            val dialog=WorkflowSetup.sheet(host,"Shot match",box)
            val tick=object:Runnable {
                override fun run() {
                    if(!alive() || !live) return
                    if(panel.isShown && !computing && (panel.b==null || (style.auto && panel.hasWindowFocus()))) refresh()
                    panel.postDelayed(this,if(panel.b==null) 450L else 1000L)
                }
            }
            val changes=android.content.SharedPreferences.OnSharedPreferenceChangeListener { _,k ->
                if(alive() && !writing && !local && k==MatchStills.signal(p)) readStill()
            }
            WorkflowSetup.prefs(host).registerOnSharedPreferenceChangeListener(changes)
            dialog.setOnDismissListener {
                closed=true
                panel.removeCallbacks(tick)
                WorkflowSetup.prefs(host).unregisterOnSharedPreferenceChangeListener(changes)
            }
            readStill()
            if(live) panel.post(tick) else seek(at)
        }
    }
}
