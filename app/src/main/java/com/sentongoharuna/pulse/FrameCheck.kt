package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import androidx.camera.view.PreviewView
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.ln
import kotlin.math.roundToInt

internal object FrameCheck {
    const val OPEN = "open_frame_check"
    private val analysis = Executors.newSingleThreadExecutor()
    fun key(page: DevelopUgandaCameraPage) = CameraFraming.key(page,"frameCheck")
    fun cameraStyle(c: Context,page: DevelopUgandaCameraPage) =
        FrameSettings.decode(WorkflowSetup.prefs(c).getString(key(page),null)) ?: FrameSettings()
    private fun reviewPrefs(c: Context) = c.duSharedPreferences("du_frame_check",Context.MODE_PRIVATE)
    fun recorded(c: Context,uri: Uri) = FrameSettings.decode(ResolutionReceipt.read(c,uri)?.frameCheck)
    fun reviewStyle(c: Context,uri: Uri) = FrameSettings.decode(reviewPrefs(c).getString(uri.toString(),null))
        ?: recorded(c,uri) ?: FrameSettings()

    fun launch(a: Activity,page: DevelopUgandaCameraPage = DevelopUgandaModeProfiles.selected(a).page) {
        a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(page).destination).putExtra(OPEN,true))
    }

    fun openWhenReady(a: Activity,page: DevelopUgandaCameraPage,preview: PreviewView,
                      open:(Bitmap?)->Unit = { camera(a,page,preview,it) }) {
        val start=android.os.SystemClock.uptimeMillis()
        preview.post(object:Runnable {
            override fun run() {
                if (a.isDestroyed || a.isFinishing) return
                val first=SpotColour.liveFrame(preview,true)
                val timeout=if (page==DevelopUgandaCameraPage.LIVE) 8500L else 4000L
                if (first!=null || android.os.SystemClock.uptimeMillis()-start>=timeout) {
                    open(first)
                } else preview.postDelayed(this,180L)
            }
        })
    }

    fun camera(a: Activity,page: DevelopUgandaCameraPage,preview: PreviewView,first: Bitmap? = null) {
        val prefs=WorkflowSetup.prefs(a)
        val panel=Panel(a,DevelopUgandaModeProfiles.forPage(page).displayName,cameraStyle(a,page),
            FrameSettings(), { value ->
                val edit=prefs.edit()
                if (value==null) edit.remove(key(page)) else edit.putString(key(page),value.encode())
                edit.apply()
            })
        if (first!=null) panel.display(first)
        panel.show(preview,null,0L,"Restore camera defaults","Check a saved take") {
            ReviewSource.open(a,inspectFrame=true)
        }
    }

    fun review(a: Activity,uri: Uri,at: Long,changed: (FrameSettings)->Unit) {
        val original=recorded(a,uri)
        val inherited=original ?: FrameSettings()
        val mode=ResolutionReceipt.read(a,uri)?.page?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
        val source=if (original==null) "Review · manual setup" else "Review · ${mode?.name ?: "camera"}"
        val panel=Panel(a,source,reviewStyle(a,uri),inherited) { value ->
            val edit=reviewPrefs(a).edit()
            if (value==null) edit.remove(uri.toString()) else edit.putString(uri.toString(),value.encode())
            edit.apply()
            changed(value ?: inherited)
        }
        panel.show(null,uri,at,if (original==null) "Restore review defaults" else "Restore recorded settings","Open camera check") {
            launch(a,mode ?: DevelopUgandaModeProfiles.selected(a).page)
        }
    }

    private class Panel(val a: Activity,val source: String,var style: FrameSettings,
                        val defaults: FrameSettings,val save: (FrameSettings?)->Unit) {
        val body=WorkflowSetup.column(a)
        val rows=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        val state=WorkflowSetup.title(a,"Loading frame…").apply { tag="frame_status" }
        val sample=ScopeView(a)
        var closed=false
        var generation=0
        var busy=false
        fun display(image: Bitmap?) {
            if (closed || a.isDestroyed || a.isFinishing) return
            if (image==null) {
                state.text=if(sample.frame==null) "$source · Waiting for camera…" else "Last sample · refresh unavailable"
                return
            }
            sample.frame=image
            sample.invalidate()
            compute()
        }
        fun compute() {
            val bmp=sample.frame ?: return
            val current=style
            val id=++generation
            val selection=if (current.safeOnly) "Safe area" else "Full frame"
            if (!current.histogram && !current.clipping) {
                busy=false
                state.text="$source · $selection"
                return
            }
            busy=true
            analysis.execute {
                val result=runCatching { FrameAnalysis.measure(bmp,current) }.getOrNull()
                a.runOnUiThread {
                    if (!closed && generation==id) {
                        busy=false
                        sample.levels=result
                        state.text=if (result==null) "Frame readings unavailable" else "$source · $selection · ${result.count} px"
                        sample.invalidate()
                    }
                }
            }
        }
        fun change(next: FrameSettings,restore: Boolean=false) {
            style=next
            save(if (restore) null else next)
            sample.style=next
            sample.invalidate()
            compute()
        }
        fun toggle(id:String,label:String,read:()->Boolean,write:(Boolean)->FrameSettings) {
            WorkflowSetup.toggle(a,rows,label,"frame_"+id,read) { change(write(it)) }
        }
        fun choice(id:String,label:String,values:List<Int>,value:()->Int,update:(Int)->FrameSettings) {
            val button=WorkflowSetup.button(a,"","frame_"+id) {}
            fun sync() { button.text="$label · ${value()}%" }
            button.setOnClickListener {
                WorkflowTouch.action(it)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(label)
                    .setSingleChoiceItems(values.map { "$it%" }.toTypedArray(),values.indexOf(value())) { dialog,i ->
                        change(update(values[i]))
                        dialog.dismiss()
                        sync()
                    }.setNegativeButton("Cancel",null).show()
            }
            sync()
            rows.addView(button)
        }
        fun controls(live:Boolean) {
            rows.removeAllViews()
            toggle("zones","Show safe zones",{style.zones}) { style.copy(zones=it) }
            toggle("histogram","RGB histogram",{style.histogram}) { style.copy(histogram=it) }
            toggle("clipping","Channel clipping at 0 and 255",{style.clipping}) { style.copy(clipping=it) }
            toggle("safe_only","Measure safe area only",{style.safeOnly}) { style.copy(safeOnly=it) }
            if(live) toggle("auto","Refresh every 2 seconds",{style.auto}) { style.copy(auto=it) }
            toggle("header","Reserve header space",{style.header}) { style.copy(header=it) }
            toggle("captions","Reserve caption space",{style.captions}) { style.copy(captions=it) }
            toggle("controls","Reserve space for side buttons",{style.controls}) { style.copy(controls=it) }
            toggle("left","Buttons on the left",{style.left}) { style.copy(left=it) }
            toggle("shade","Shade reserved areas",{style.shade}) { style.copy(shade=it) }
            choice("margin","Minimum edge margin",(0..20).toList(),{style.margin}) { style.copy(margin=it) }
            choice("top","Header height",(0..35).toList(),{style.top}) { style.copy(top=it) }
            choice("bottom","Caption height",(0..45).toList(),{style.bottom}) { style.copy(bottom=it) }
            choice("side","Side button width",(0..35).toList(),{style.side}) { style.copy(side=it) }
            toggle("red","Red channel",{style.red}) { style.copy(red=it) }
            toggle("green","Green channel",{style.green}) { style.copy(green=it) }
            toggle("blue","Blue channel",{style.blue}) { style.copy(blue=it) }
        }
        fun show(preview:PreviewView?,uri:Uri?,at:Long,reset:String,link:String,follow:()->Unit) {
            val live=preview!=null
            sample.style=style
            body.addView(state)
            body.addView(sample,LinearLayout.LayoutParams(-1,(186*a.resources.displayMetrics.density).roundToInt()))
            val actions=LinearLayout(a)
            fun button(name:String,id:String,action:()->Unit) {
                actions.addView(WorkflowSetup.button(a,name,id,action),LinearLayout.LayoutParams(0,-2,1f))
            }
            if(preview!=null) button("Refresh frame","frame_refresh") { display(SpotColour.liveFrame(preview,true)) }
            button("Layout presets","frame_presets") {
                val titles=arrayOf("Vertical video","Interview lower third","Centred 90%","Centred 80%")
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Safe zone starting points")
                    .setItems(titles) { _,i ->
                        val next=when(i) {
                            0 -> style.copy(zones=true,header=true,captions=true,controls=true,left=false,margin=5,top=10,bottom=25,side=15)
                            1 -> style.copy(zones=true,header=false,captions=true,controls=false,margin=5,bottom=33)
                            else -> style.copy(zones=true,header=false,captions=false,controls=false,margin=if(i==2) 5 else 10)
                        }
                        change(next)
                        controls(live)
                    }.setNegativeButton("Cancel",null).show()
            }
            body.addView(actions)
            body.addView(rows)
            controls(live)
            body.addView(WorkflowSetup.button(a,reset,"frame_reset") { change(defaults,true); controls(live) })
            body.addView(WorkflowSetup.button(a,link,"frame_link",follow))
            body.addView(WorkflowSetup.title(a,"Percentages are measured on the scaled 8-bit frame. Adjust margins to match your destination."))
            val dialog=WorkflowSetup.sheet(a,"Frame check",body)
            val tick=object : Runnable {
                override fun run() {
                    if (closed || a.isDestroyed || a.isFinishing || preview==null) return
                    if (!busy && sample.isShown && (sample.frame==null || (style.auto && sample.hasWindowFocus()))) {
                        display(SpotColour.liveFrame(preview,true))
                    }
                    sample.postDelayed(this,if(sample.frame==null) 450L else 2000L)
                }
            }
            dialog.setOnDismissListener {
                closed=true
                sample.removeCallbacks(tick)
            }
            if (live) sample.post(tick)
            if (uri!=null) {
                state.text="Reading saved frame…"
                SpotColour.readFrame(a,uri,at.coerceAtLeast(0)) { image ->
                    if(image==null) state.text="Frame unavailable at this position" else display(image)
                }
            }
        }
    }

    private class ScopeView(a:Activity) : View(a) {
        val d = resources.displayMetrics.density
        val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val graph=Path()
        val colours=intArrayOf(Color.rgb(255,105,115),Color.rgb(75,229,158),Color.rgb(104,183,255))
        var frame:Bitmap?=null
        var levels:FrameAnalysis.Levels?=null
        var style=FrameSettings()
        init { tag="frame_scope"; contentDescription="Frame preview and channel readings" }

        override fun onDraw(c:Canvas) {
            super.onDraw(c)
            c.drawColor(Color.rgb(9,22,36))
            val bmp=frame ?: return
            val showData=style.histogram || style.clipping
            val widthPx=width.toFloat()
            val heightPx=height.toFloat()
            val imageWidth=if(showData) widthPx*.39f else widthPx
            val bounds=CameraFraming.frame(RectF(0f,0f,imageWidth,heightPx),bmp.width.toFloat()/bmp.height)
            pen.color=Color.WHITE
            pen.style=Paint.Style.FILL
            c.drawBitmap(bmp,null,bounds,pen)
            FrameAnalysis.guides(c,bounds,style,d,pen)
            val result=levels ?: return
            if(!showData) return
            val enabled=listOf(style.red,style.green,style.blue)
            val left=imageWidth+8*d
            val right=widthPx-8*d
            val top=12*d
            val bottom=heightPx-(if(style.clipping) 80 else 20)*d
            pen.textAlign=Paint.Align.LEFT
            pen.textSize=minOf(12*d,(right-left)/14)
            if(enabled.none { it }) {
                pen.color=Color.WHITE
                c.drawText("Channels off",left,heightPx/2,pen)
                return
            }
            if(style.histogram) {
                pen.color=Color.rgb(53,79,101)
                pen.strokeWidth=d
                for (i in 0..4) {
                    val x=left+(right-left)*i/4
                    c.drawLine(x,top,x,bottom,pen)
                }
                c.drawLine(left,bottom,right,bottom,pen)
                var maximum=1
                for (channel in 0..2) if(enabled[channel]) maximum=maxOf(maximum,result.bins[channel].maxOrNull() ?: 1)
                for (channel in 0..2) if(enabled[channel]) {
                    val bins=result.bins[channel]
                    pen.style=Paint.Style.STROKE
                    pen.strokeWidth=1.6f*d
                    pen.color=colours[channel]
                    graph.reset()
                    for (i in bins.indices) {
                        val x=left+i*(right-left)/255
                        val y=bottom-(bottom-top)*ln(1f+bins[i])/ln(1f+maximum)
                        if(i==0) graph.moveTo(x,y) else graph.lineTo(x,y)
                    }
                    c.drawPath(graph,pen)
                }
            }
            pen.style=Paint.Style.FILL
            pen.color=Color.WHITE
            val baseline=if(style.histogram) bottom+15*d else 28*d
            c.drawText("0",left,baseline,pen)
            pen.textAlign=Paint.Align.RIGHT
            c.drawText("255",right,baseline,pen)
            if(style.clipping) {
                for(i in 0..2) if(enabled[i]) {
                    val bins=result.bins[i]
                    val y=baseline+(i+1)*18*d
                    pen.color=colours[i]
                    pen.textAlign=Paint.Align.LEFT
                    c.drawText(String.format(Locale.US,"%c  %.1f%%","RGB"[i],100.0*bins[0]/result.count),left,y,pen)
                    pen.textAlign=Paint.Align.RIGHT
                    c.drawText(String.format(Locale.US,"%.1f%%",100.0*bins[255]/result.count),right,y,pen)
                }
            }
        }
    }
}
