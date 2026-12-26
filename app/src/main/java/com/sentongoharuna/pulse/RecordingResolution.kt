package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Size
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.DynamicRange
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.appcompat.app.AlertDialog

@OptIn(ExperimentalCamera2Interop::class)
internal class RecordingResolution(
    private val host: Activity, private val page: DevelopUgandaCameraPage,
    private val recording: () -> Boolean, private val rebind: () -> Unit, private val preview: () -> androidx.camera.view.PreviewView
) {
    companion object {
        private val active23=java.util.WeakHashMap<Activity,java.lang.ref.WeakReference<RecordingResolution>>()
        fun owner23(a:Activity)=active23[a]?.get()
        val profiles = linkedMapOf("4K" to Quality.UHD, "1440p" to Quality.QHD, "1080p" to Quality.FHD, "720p" to Quality.HD)
        const val OPEN = "open_recording_resolution"
        fun launch(a: Activity, mode: DevelopUgandaCameraPage = DevelopUgandaModeProfiles.selected(a).page) {
            a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(mode).destination).putExtra(OPEN,true))
        }
        fun ordered(wanted: String, fallback: String, standard: List<Quality>): List<Quality> =
            if (wanted=="Auto") standard else (listOfNotNull(profiles[wanted],profiles[fallback])+standard).distinct()
        fun dimensions(size: Size?) = size?.let { "${it.width} × ${it.height}" } ?: "Unknown"
        fun sameSize(a: Size?, b: Size?): Boolean = a!=null && b!=null &&
            maxOf(a.width,a.height)==maxOf(b.width,b.height) && minOf(a.width,a.height)==minOf(b.width,b.height)
    }
    init{active23[host]=java.lang.ref.WeakReference(this)}
    fun possible31(hdr:Boolean,hz:Int,q:Quality=Quality.UHD):Boolean {
        val range=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
        return lens.isNotEmpty() && q in supported(range) && hz in rates(q,range)
    }
    fun apply31(hdr:Boolean,hz:Int,q:Quality=Quality.UHD):Boolean{
        if(recording() || hz !in listOf(30,60) || !possible31(hdr,hz,q))return false
        if(Studio41.on(host,page,61)){
            val saved=(if(q==Quality.FHD)"1080p" else "4K")+"/"+(if(hdr)"HLG" else "SDR")+"/"+hz
            Detail28.prefs(host,page).edit().putString(Studio41.panel44(host),saved).apply()
        }
        selectRate(hz);selectHdr(if(hdr)"HLG HDR" else "SDR")
        write("size",if(q==Quality.FHD)"1080p" else "4K")
        val v=MoviePlan.read(host,page)
        v.copy(on=true,codec=0,fps=if(hz==30)2 else 3,range=if(hdr)2 else 1,
            priority=if(hdr)1 else 0,clean=v.on && v.clean).save(host,page)
        rebind()
        return true
    }
    fun restart31(){if(!recording())rebind()}
    fun uhd29(hdr:Boolean):Boolean {
        val range=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
        return lens.isNotEmpty() && Quality.UHD in supported(range) &&
            (fps==null || fps in rates(Quality.UHD,range))
    }
    fun choose29(hdr:Boolean):Boolean{
        if(recording() || !uhd29(hdr))return false
        selectHdr(if(hdr)"HLG HDR" else "SDR")
        write("size","4K")
        return true
    }
    fun supports23()=lens.isNotEmpty() && supported(DynamicRange.HLG_10_BIT).isNotEmpty()
    fun wants23()=requestedHdr(nativeHdr)
    fun range23()=rangeLabel
    fun switch23(hdr:Boolean):Boolean{
        if(recording() || lens.isEmpty() || (hdr && !supports23()))return false
        selectHdr(if(hdr)"HLG HDR" else "SDR")
        rebind()
        return true
    }
    private val prefs = WorkflowSetup.prefs(host)
    private var info: CameraInfo? = null
    private var lens = ""
    private val prefix get() = "resolution.${page.name}.$lens"+ModeManager.suffix(host)+"."
    private val memoryKey get() = "resolution.${page.name}.remember"
    private val remember get() = prefs.getBoolean(memoryKey,true)
    private val temporary = mutableMapOf<String,String>()
    private fun read(key: String, default: String) = if(lens.isEmpty()) default else
        if (remember) prefs.getString(prefix+key,default) ?: default else temporary[prefix+key] ?: default
    private fun write(key: String, value: String) {
        if(remember) prefs.edit().putString(prefix+key,value).apply() else temporary[prefix+key]=value
    }
    val wanted get() = read("size","Auto")
    val fps get() = read("fps","Auto").toIntOrNull()
    val fallback get() = read("fallback","1080p")
    private var nativeHdr = false
    private var delivered: Size? = null
    private var rangeLabel = "Pending"
    private var fpsLabel = "Auto"
    private var bitrate = 0
    private var decision: String? = null
    private var menu: AlertDialog? = null
    private var redraw: (() -> Unit)? = null
    private var chip: Button? = null
    private val ratesCache = mutableMapOf<Pair<Quality,DynamicRange>,List<Int>>()
    private val sizes = mutableMapOf<Quality,Size?>()
    private var lastBudgetAt = -6000L
    private var lastBudget = ""
    private val fields = linkedMapOf("size" to "Active resolution","fps" to "Frame rate","range" to "Dynamic range","budget" to "Recording minutes")
    fun requestedHdr(inherited: Boolean) = when(read("hdr","Camera default")) { "HLG HDR" -> true; "SDR" -> false; else -> inherited }
    private val targetRange get() = if(requestedHdr(nativeHdr)) DynamicRange.HLG_10_BIT else DynamicRange.SDR
    private var viewSize:Size?=null
    fun signal(screen:Size?,output:Size?,bits:Int,photo:Boolean){
        viewSize=screen
        Footage.bound(host,page,screen,output,bits,photo)
    }
    fun order(standard: List<Quality>):List<Quality> {
        if(wanted=="Auto" && BestPicture994.detail(host) && standard.firstOrNull()!=Quality.HD){
            return (listOf(Quality.UHD,Quality.QHD,Quality.FHD,Quality.HD,Quality.SD)+standard).distinct()
        }
        val priorities=if(wanted=="Auto" && standard.firstOrNull()!=Quality.HD && Clarity.cameraStyle(host,page).uhd)
            (listOf(Quality.UHD,Quality.QHD)+standard).distinct() else standard
        return ordered(wanted,fallback,priorities)
    }
    fun captureRate(base:Int,quality:Quality,hz:Int,manual:Boolean=false)=
        Footage.masterRate(base,quality,hz,Clarity.cameraStyle(host,page),manual)
    private fun showClarity(first:android.graphics.Bitmap?=null) {
        val label=if(delivered==null) "Preview · video rate unavailable" else active()+" · "+
            if(bitrate>0) String.format(java.util.Locale.US,"%.1f Mbps target",bitrate/1e6) else "Device rate"
        Clarity.camera(host,page,preview(),first,label,recording,rebind)
    }
    fun attach(camera: CameraInfo?, inheritedHdr: Boolean) {
        val next=runCatching { camera?.let { Camera2CameraInfo.from(it).cameraId } }.getOrNull().orEmpty()
        if(camera !== info || lens!=next) { ratesCache.clear(); sizes.clear() }
        info=camera; lens=next; nativeHdr=inheritedHdr; delivered=null; viewSize=null;bitrate=0; decision=null
        refresh()
    }
    fun bound(size: Size?, range: String, rate: String, bits: Int) {
        delivered=size; rangeLabel=range; fpsLabel=rate; bitrate=bits
        refresh()
        if (host.intent.getBooleanExtra(Clarity.OPEN,false) && !host.isFinishing) {
            host.intent.removeExtra(Clarity.OPEN)
            FrameCheck.openWhenReady(host,page,preview()) { showClarity(it) }
        }
        if (host.intent.getBooleanExtra(ShotMatch.OPEN,false) && !host.isFinishing) {
            host.intent.removeExtra(ShotMatch.OPEN)
            val view=preview()
            FrameCheck.openWhenReady(host,page,view) { ShotMatch.camera(host,page,view,it) }
        }
        if (host.intent.getBooleanExtra(FrameCheck.OPEN,false) && !host.isFinishing) {
            host.intent.removeExtra(FrameCheck.OPEN)
            host.window.decorView.post { if (!host.isFinishing && !host.isDestroyed) FrameCheck.openWhenReady(host,page,preview()) }
        }
        if (host.intent.getBooleanExtra(CompositionGuides.OPEN,false) && !host.isFinishing) {
            host.intent.removeExtra(CompositionGuides.OPEN)
            host.window.decorView.post { if(!host.isFinishing && !host.isDestroyed) CompositionGuides.camera(host,page) }
        }
        if(host.intent.getBooleanExtra(OPEN,false) && info!=null && !host.isFinishing) {
            host.intent.removeExtra(OPEN); host.window.decorView.post { if(!host.isFinishing && !host.isDestroyed) show() }
        }
    }
    private fun supported(range: DynamicRange): List<Quality> = info?.let {
        runCatching { Recorder.getVideoCapabilities(it).getSupportedQualities(range) }.getOrDefault(emptyList())
    }.orEmpty()
    private fun size(q: Quality): Size? {
        if (!sizes.containsKey(q)) sizes[q]=info?.let { runCatching { QualitySelector.getResolution(it,q) }.getOrNull() }
        return sizes[q]
    }
    private fun rates(q: Quality, range: DynamicRange): List<Int> = ratesCache.getOrPut(q to range) {
        val camera=info ?: return@getOrPut emptyList()
        runCatching {
            val capture=VideoCapture.Builder(Recorder.Builder().setQualitySelector(QualitySelector.from(q)).build()).setDynamicRange(range).build()
            val finder=FinderPlan.read(host,page)
            val session=SessionConfig.Builder(finder.configure(Preview.Builder(),false).build(),capture).build()
            camera.getSupportedFrameRateRanges(session).filter { it.lower==it.upper }.map { it.lower }.distinct().sorted()
        }.getOrDefault(emptyList())
    }
    private fun chosenQuality() = profiles[wanted] ?: supported(targetRange).firstOrNull { sameSize(size(it),delivered) } ?: supported(targetRange).firstOrNull()
    fun matchingRate(q: Quality, range: DynamicRange) = fps?.takeIf { it in rates(q,range) }
    fun selectRate(value:Int?) { write("fps",value?.toString() ?: "Auto") }
    fun selectHdr(value:String) { write("hdr",value) }
    fun selectSize(value: String) { if (!recording() && lens.isNotEmpty()) { write("size",value); rebind() } }
    private fun active() = delivered?.let { dimensions(it) } ?: "Waiting for video"
    private fun tagOn(key: String) = prefs.getBoolean("resolution.${page.name}.tag.$key",key=="size")
    fun button(): Button = WorkflowSetup.button(host,"Resolution","camera_resolution") { show() }.also {
        chip=it; it.isAllCaps=false; refresh()
    }
    private fun refresh(redrawMenu:Boolean=true) {
        val parts=mutableListOf<String>()
        if(tagOn("size")) parts+=delivered?.let { dimensions(it) } ?: "Resolution"
        if(tagOn("fps")) parts+=fpsLabel
        if(tagOn("range")) parts+=rangeLabel
        if(tagOn("budget")) {
            val now=SystemClock.elapsedRealtime()
            if(now-lastBudgetAt>=5000) {
                val e=ProductionRunSheet.estimate(host,page)
                val rate=if(bitrate>0) (bitrate/1_000_000).coerceAtLeast(1) else e.target
                val m=ProductionRunSheet.minutes(e.bytes,e.reserve,if(e.manualRate>0)e.manualRate else rate,e.copies)
                lastBudget=m?.let { "~$it min" } ?: "Time unavailable"; lastBudgetAt=now
            }
            parts+=lastBudget
        }
        chip?.apply {
            visibility=if(parts.isEmpty()) View.GONE else View.VISIBLE
            val caption=parts.joinToString("  ·  ")
            if(text.toString()!=caption) text=caption
            contentDescription="Recording resolution. $caption"
        }
        if(redrawMenu) redraw?.invoke()
    }
    fun tick() { if(tagOn("budget") && SystemClock.elapsedRealtime()-lastBudgetAt>=5000) refresh(false) }
    private fun confirmKey(): String? {
        if(wanted=="Auto" || sameSize(profiles[wanted]?.let(::size),delivered)) return null
        return "$prefix$wanted/$delivered"
    }
    fun mayRecord(resume: () -> Unit): Boolean {
        val key=confirmKey() ?: return true
        if(read("policy","Ask me")!="Ask me") return true
        if(decision==key) { decision=null; return true }
        DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Use the active resolution?")
            .setMessage("Requested $wanted. Active video: ${active()}.")
            .setPositiveButton("Use for this take"){ _,_ -> decision=key; resume() }
            .setNeutralButton("Settings"){ _,_ -> show() }.setNegativeButton("Cancel",null).show()
        return false
    }
    fun snapshot() = ResolutionReceipt.Request(wanted,profiles[wanted]?.let(::size),delivered,page.name,lens,rangeLabel,fpsLabel,
        CompositionGuides.cameraStyle(host,page).encode(),FrameCheck.cameraStyle(host,page).encode(),
        ShotMatch.cameraStyle(host,page).encode(),Clarity.cameraStyle(host,page).encode(),bitrate)
    private fun choose(title:String,items:List<String>,value:String,stored:(String)->Unit) {
        DevelopUgandaDialogStyler.PageBuilder(host).setTitle(title)
            .setSingleChoiceItems(items.toTypedArray(),items.indexOf(value)) { dialog,i -> dialog.dismiss(); stored(items[i]); refresh() }
            .setNegativeButton("Cancel",null).show()
    }
    private fun tags() {
        val box=WorkflowSetup.column(host)
        for((key,name) in fields) WorkflowSetup.toggle(host,box,name,"resolution_tag_$key",{tagOn(key)}) {
            prefs.edit().putBoolean("resolution.${page.name}.tag.$key",it).apply(); refresh()
        }
        WorkflowSetup.sheet(host,"Viewfinder tags",box)
    }
    fun report62():String=if(lens.isBlank())"Waiting for camera" else
        "Camera "+lens+"    /    "+active()+"   "+fpsLabel+"   "+rangeLabel+
        (if(bitrate>0)"   "+Footage.rate(bitrate)+" target" else "")

    /** Local only. Re-enter through the capability-checked bind for the same camera, lens and mode. */
    fun profiles62(mode:ShootMode){
        if(recording() || lens.isEmpty())return
        val current=lens
        val body=WorkflowSetup.column(host)
        val sheet=WorkflowSetup.sheet(host,page.name+"   /   "+mode.title+"   /   "+lens,body)
        val plan="master3."+page.name+ModeManager.suffix(host)
        val sensor=host.exposureEngine()?.tools?.prefix
        val requests=listOf("size","fps","hdr","fallback","policy")
        val fields=mapOf("wb" to 0,"K" to 0,"tint" to 0,"ev" to 0,"iso" to 0,"ns" to 1,"focus" to 2)
        val store=host.duSharedPreferences("capture62",android.content.Context.MODE_PRIVATE)
        val activeSet="capture.$page.$mode.$lens."
        body.addView(WorkflowSetup.title(host,report62()))
        body.addView(WorkflowSetup.title(host,"Resolution, frame rate, HDR, bitrate, stabilisation and audio. Pro modes also save focus, ISO, shutter, EV and white balance."))
        for(bank in listOf("A","B","C")){
            val k=activeSet+bank+"."
            val line=android.widget.LinearLayout(host)
            val saved=store.contains(k+"present")
            val title=store.getString(k+"label",null)
            body.addView(WorkflowSetup.title(host,bank+"    ·    "+(title?:"Empty")))
            for(writeSlot in listOf(true,false)){
                val b=WorkflowSetup.button(host,if(writeSlot)"Save "+bank else "Apply "+bank,"profile62_"+bank+writeSlot){
                    if(lens==current && !recording()){
                        if(writeSlot){
                            val e=store.edit().putBoolean(k+"present",true).putString(k+"label",report62())
                            for(id in requests)e.putString(k+id,read(id,"").ifBlank{null})
                            e.putString(k+"plan",prefs.getString(plan,null))
                            if(sensor!=null)for(id in fields.keys)e.putString(k+id,prefs.all[sensor+id]?.toString())
                            e.apply();sheet.dismiss();profiles62(mode)
                        }else if(saved){
                            val e=prefs.edit().putString(plan,store.getString(k+"plan",null))
                            for(id in requests){
                                val v=store.getString(k+id,null)
                                if(remember)e.putString(prefix+id,v)
                                else if(v==null)temporary.remove(prefix+id) else temporary[prefix+id]=v
                            }
                            if(sensor!=null)for((id,type)in fields){
                                val v=store.getString(k+id,null)
                                if(v==null)e.remove(sensor+id)
                                else when(type){
                                    1->e.putLong(sensor+id,v.toLong())
                                    2->e.putFloat(sensor+id,v.toFloat())
                                    else->e.putInt(sensor+id,v.toInt())
                                }
                            }
                            e.apply();sheet.dismiss();rebind()
                        }
                    }
                }
                b.requires953("Save a preset in this slot before recalling it.").isEnabled=writeSlot || saved
                line.addView(b,android.widget.LinearLayout.LayoutParams(0,-2,1f))
            }
            body.addView(line)
        }
    }

    fun show() {
        if(menu?.isShowing==true) return
        val body=WorkflowSetup.column(host)
        val details=WorkflowSetup.title(host,"").apply { tag="resolution_summary" }; body.addView(details)
        val grid=StudioTileGrid(host,126,2); body.addView(grid)
        val rows=LinearLayout(host).apply { orientation=LinearLayout.VERTICAL }; body.addView(rows)
        fun control(name:String,id:String,enabled:Boolean=true,action:()->Unit) {
            grid.addView(WorkflowSetup.button(host,name,id,action).apply { isEnabled=enabled })
        }
        val render:()->Unit = {
            grid.removeAllViews(); rows.removeAllViews()
            val mode=DevelopUgandaModeProfiles.forPage(page).displayName
            val editable=lens.isNotEmpty() && !recording()
            details.text="$mode · Lens ${lens.ifBlank { "pending" }}\nRequested $wanted  ·  Active ${active()}\n$rangeLabel  ·  $fpsLabel"
            details.append("\nPreview "+dimensions(viewSize)+"  ·  "+Footage.rate(bitrate)+" target")
            control("Video quality","resolution_footage",editable) {
                Footage.panel(host,page,rebind={if(!recording()){ ratesCache.clear();rebind() }})
            }
            control("Open video","resolution_video_back",!recording()) {menu?.dismiss()}
            val avail=supported(targetRange)
            val hdrMode=read("hdr","Camera default")
            control("Dynamic range\n$hdrMode","resolution_hdr",editable) {
                val modes=listOf("Camera default","SDR")+if(supported(DynamicRange.HLG_10_BIT).isNotEmpty()) listOf("HLG HDR") else emptyList()
                choose("Recording dynamic range",modes,hdrMode) { write("hdr",it); rebind() }
            }
            control("Frame rate\n${fps?.let { "$it fps" } ?: "Camera default"}","resolution_fps",editable) {
                val options=chosenQuality()?.let { rates(it,targetRange) }.orEmpty()
                choose("Frame rate for this profile",listOf("Auto")+options.map { it.toString() },read("fps","Auto")) { write("fps",it); rebind() }
            }
            control("If unavailable\n"+read("policy","Ask me"),"resolution_policy",editable) {
                choose("If resolution is unavailable",listOf("Ask me","Use my fallback"),read("policy","Ask me")) { write("policy",it) }
            }
            control("Fallback\n$fallback","resolution_fallback",editable) {
                choose("Preferred fallback",profiles.keys.toList(),fallback) { write("fallback",it); rebind() }
            }
            control("Viewfinder tags","resolution_tags"){ tags() }
            control("Recording budget","resolution_budget"){ ProductionRunSheet.show(host,page) }
            control("Composition guides","camera_composition_guides") { CompositionGuides.camera(host,page) }
            control("Clarity","camera_clarity") { showClarity() }
            control("Shot match","camera_shot_match") { ShotMatch.camera(host,page,preview()) }
            control("Frame check","camera_frame_check") { FrameCheck.camera(host,page,preview()) }
            control("Spot colour","resolution_spot") { SpotColour.camera(host,page,preview()) }
            control("Verify a saved take","resolution_verify",!recording()) { ReviewSource.open(host,page,inspectSize=true) }
            WorkflowSetup.toggle(host,rows,"Remember for this camera and lens","resolution_remember",{remember}) { on ->
                if(!on) for(k in listOf("size","fps","hdr","fallback","policy")) prefs.getString(prefix+k,null)?.let { temporary[prefix+k]=it }
                else for((k,v) in temporary.filterKeys { it.startsWith(prefix) }) prefs.edit().putString(k,v).apply()
                prefs.edit().putBoolean(memoryKey,on).apply(); refresh()
            }
            rows.addView(WorkflowSetup.button(host,(if(wanted=="Auto") "✓ " else "")+"Auto · camera profile","resolution_auto") { selectSize("Auto") }.apply { isEnabled=editable })
            for((name,q) in profiles) {
                val native=q in avail
                val compatible=native && (fps==null || fps in rates(q,targetRange))
                val meta=when { !native -> "Unavailable for this lens and range"; !compatible -> "Unavailable at ${fps} fps"; else -> dimensions(size(q)) }
                rows.addView(WorkflowSetup.button(host,(if(name==wanted) "✓ " else "")+"$name  ·  $meta","resolution_pick_$name") { selectSize(name) }
                    .apply { isEnabled=editable && compatible })
            }
            rows.addView(WorkflowSetup.button(host,"Restore lens defaults","resolution_defaults") {
                val edit=prefs.edit()
                listOf("size","fps","hdr","policy","fallback").forEach { edit.remove(prefix+it); temporary.remove(prefix+it) }
                edit.apply(); rebind(); refresh()
            }.apply { isEnabled=editable })
        }
        redraw=render; render()
        menu=WorkflowSetup.sheet(host,"Recording resolution",body).also { it.setOnDismissListener { menu=null; redraw=null } }
    }
}
