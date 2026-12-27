package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CaptureResult as CR
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.camera.camera2.interop.*
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.video.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

/** Coordinates the existing camera owner and Recorder. Never takes a second camera surface. */
@OptIn(ExperimentalCamera2Interop::class)
internal class VideoRecorder(private val host:Activity, private val page:DevelopUgandaCameraPage) {
    private val app=host.applicationContext
    private val power=app.getSystemService(PowerManager::class.java)
    private var token=0
    private var inFlight:String?=null
    private var ready:String?=null
    private var cached:MasterFormat?=null
    var format:MasterFormat?=null
        private set
    var plan=MoviePlan()
        private set
    var route:DuMicInput.Route?=null
    val clean get()=plan.on && plan.clean
    val single get()=plan.on && plan.continuous && page!=DevelopUgandaCameraPage.STATUS
    private var banner:TextView?=null
    private var notice=""
    private val ride43=Ride43(host,page)
    private var features43=emptySet<Int>()
    private var line41=""
    private var initialHeat44=0
    private var lastUpdate=0L
    private var storageAt=-5000L
    @Volatile private var free=-1L
    @Volatile private var running=false
    @Volatile var gaps=0L
        private set
    @Volatile private var frames=0
    @Volatile private var readOis:Int?=null
    @Volatile private var readEis:Int?=null
    private var detail=DetailReadings()
    private var previous=0L
    @Volatile private var target=0
    private var start=0L
    @Volatile private var actualFps=0.0
    private var wanted46=0
    @Volatile private var slow46=0
    private var samples=0
    fun prepare(info:CameraInfo?,resolution:RecordingResolution,enabled:Boolean,proHz:Int?,again:()->Unit):Boolean{
        wanted46=if(enabled)resolution.fps ?: proHz ?: 0 else 0
        plan=if(enabled)MoviePlan.read(host,page) else MoviePlan()
        if(wanted46==0 && plan.on)wanted46=MoviePlan.speeds[plan.fps].toIntOrNull() ?: 0
        if(plan.on && Studio41.on(app,page,53)){
            val lens=info?.let{Camera2CameraInfo.from(it).cameraId}
            val report=lens?.let{CameraDeviceProbe.latest?.lens(it)}
            val best=listOf(4,3,2).firstOrNull{VideoEngine.supports(report,it)}
            if(best!=null)plan=plan.copy(steady=best)
        }
        val tier=Picture31.rateTier(host,page,plan)
        val look44=Picture31.read(host,page).look
        val budget44=if(tier<plan.rate)0 else if(Studio41.on(host,page,66))20+Studio41.value(host,page,66,55) else 0
        val multiplier44=if(!Studio41.on(host,page,67))1f else when(look44){
            Look31.STREET,Look31.SITE,Look31.LANDSCAPE->1.18f
            Look31.INTERIOR,Look31.NIGHT->.9f
            else->1f
        }
        val adjusted=tier!=plan.rate
        if(adjusted)plan=plan.copy(rate=tier)
        format=null;route=null;notice=if(adjusted)"Heat or storage · "+MoviePlan.rates[tier] else ""
        if(!plan.on || info==null){
            ++token;inFlight=null
            return true
        }
        val finder=FinderPlan.read(app,page)
        val hz=resolution.fps ?: proHz
        val q=RecordingResolution.profiles[resolution.wanted]
        val mbps44=if(tier<plan.rate)0 else when{
            budget44>0->(budget44*multiplier44).roundToInt()
            multiplier44!=1f && plan.rate==1->(VideoEngine.bitrate(if(resolution.wanted=="4K")2160 else 1080,hz ?: 30,1,1,150000000)/1e6*multiplier44).roundToInt()
            else->0}
        val hold30=Studio41.on(app,page,102)
        val efficient=Studio41.on(app,page,106) && mbps44==0
        val key=listOf(hold30,efficient,mbps44,Camera2CameraInfo.from(info).cameraId,plan,q,hz,finder,CameraDeviceProbe.latest?.measuredAt).joinToString("/")
        if(ready==key) {format=cached;return true}
        if(inFlight!=key){
            inFlight=key
            val id=++token
            VideoEngine.compute(host,info,plan,q,hz,finder,mbps44,hold30,efficient) {result->
                if(token==id){
                    ready=key;inFlight=null;cached=result
                    if(host.window.decorView.isAttachedToWindow)again()
                }
            }
        }
        return false
    }
    fun fallBack(){
        format=null;route=null
        notice="Camera declined combination · device SDR"
    }
    private var pcm33:Meter33?=null
    private var failures33=0
    private var lost33=0
    @Synchronized fun captureFault33(lost:Boolean){
        if(running){if(lost)lost33++ else failures33++}
    }
    fun observe33(b:Recorder.Builder){
        pcm33=Meter33.attach(b)
        route=DuMicInput.attach(b,app,Vault98.selected(app),checkNotNull(pcm33).timing98)
    }
    fun configure(b:Recorder.Builder){
        observe33(b)
        val reserve44=Studio41.on(app,page,78)
        val selected=if(plan.input<0)plan.copy(input=Vault98.selected(app)) else plan
        route=VideoEngine.configure(app,b,selected,format,checkNotNull(pcm33).timing98)
        if(reserve44)b.setRequiredFreeStorageBytes(384_000_000L)
    }
    fun bound(cam:Camera?,size:android.util.Size?) {
        IslandFeed.forHost(host).apply{
            dimensions=size?.toString()
            targetBits=format?.bitrate ?: 0
            format40=format?.let{(if(it.hdr)"HLG10" else "SDR")+"  "+(if(it.mime=="video/hevc")"HEVC" else "AVC")}.orEmpty()
        }
        if(!plan.on)return
        val f=format
        val warning=when {
            f==null->notice.ifEmpty {"Camera profile · check file"}
            plan.range==2 && !f.hdr->"HLG unavailable · SDR"
            wanted46>0 && wanted46!=f.hz->"Requested $wanted46 fps · bound ${f.hz} fps"
            plan.codec==0 && f.mime!="video/hevc"->"HEVC unavailable · H.264"
            plan.steady>0 && f.stab!=plan.steady->"Stabilisation fallback"
            else->notice
        }
        Detail28.prefs(app,page).edit().putString("bound41",
            "Requested "+MoviePlan.ranges[plan.range]+" · Bound "+(f?.text ?: "system profile")+
            (if(warning.isNotBlank())" · "+warning else "")).apply()
        notice=warning
        if(warning.isNotEmpty()) android.widget.Toast.makeText(host,warning,android.widget.Toast.LENGTH_LONG).show()
        if(f!=null && cam!=null)runCatching {
            val b=CaptureRequestOptions.Builder()
            f.applyStab(b)
            host.exposureEngine()?.mixed?.optical(b)
            Camera2CameraControl.from(cam.cameraControl).addCaptureRequestOptions(b.build())
        }
        WorkflowSetup.prefs(app).edit().putString("master3.signal."+page.name,
            "Bound  ·  "+RecordingResolution.dimensions(size)+"\nTarget  ·  "+(f?.text ?: "Device profile")+
                if(warning.isEmpty())"" else "\n"+warning).apply()
    }
    @Synchronized fun frame(result:CR){
        if(!running)return
        detail.frame(result)
        readOis=result[CR.LENS_OPTICAL_STABILIZATION_MODE];readEis=result[CR.CONTROL_VIDEO_STABILIZATION_MODE]
        val now=result[CR.SENSOR_TIMESTAMP] ?: return
        if(previous>0 && now>previous && target>0){
            val intervals=(now-previous)*target/1e9
            if(intervals>1.55)gaps+=intervals.roundToLong()-1
        }
        previous=now;frames++
        if(start==0L){start=now;samples=0}
        samples++
        if(now-start>=700_000_000L){
            actualFps=(samples-1)*1e9/(now-start)
            slow46=if(target>0 && actualFps<target*.91 && now-start<1_400_000_000L)slow46+1 else 0
            start=now;samples=1
        }
    }
    private var overlay32:FieldOverlay9732?=null
    val priority98 get()=pcm33?.session?.let{it.priority&&it.congested}==true
    fun stopCopies98(){pcm33?.session?.cutSound=true}
    val session13 get()=pcm33?.session
    val written13 get()=pcm33?.receipt?.count?:0
    fun prepare98(pre:Int=0){pcm33?.prepare98(app,page.name,pre)}
    @Synchronized fun begin(root:FrameLayout) {
        overlay32=root.findViewWithTag("field9732_overlay")
        IslandFeed.forHost(host).page=page
        initialHeat44=if(Build.VERSION.SDK_INT>=29)power.currentThermalStatus else 0
        features43=Studio41.options(app,page)
        ride43.begin()
        failures33=0;lost33=0
        if(pcm33?.session==null)prepare98()
        IslandFeed.forHost(host).apply{pcm33=this@VideoRecorder.pcm33;begin()}
        IslandFeed.forHost(host).picture31=Picture31.snapshot(host,page)
        IslandFeed.forHost(host).picture31?.let{
            Detail28.prefs(host,page).edit().putFloat("lens42",it.focus42).putFloat("zoom42",it.zoom42).apply()
        }
        previous=0L;gaps=0;frames=0;start=0;samples=0;actualFps=0.0;lastUpdate=0
        detail=DetailReadings()
        slow46=0;readOis=null;readEis=null;target=format?.hz ?: wanted46;running=true
        line41=if(Studio41.on(app,page,17) && plan.on)"Target · "+(format?.text ?: "device profile") else ""
        if(Studio41.on(app,page,18) && notice.isNotEmpty())line41=notice
        if((!plan.on || !plan.monitor) && line41.isEmpty() && 57 !in features43 && (107 !in features43 || target==0))return
        val d=host.resources.displayMetrics.density
        val meter=TextView(host).apply {
            tag="v3_meter";setTextColor(Color.rgb(167,248,223));textSize=12f;gravity=Gravity.CENTER
            setPadding((d*9).toInt(),(d*5).toInt(),(d*9).toInt(),(d*5).toInt())
            background=GradientDrawable().apply {cornerRadius=d*10;setColor(0xd0081822.toInt());setStroke(max(1,d.toInt()),0xff62899c.toInt())}
            text="REC   ·   Reading camera"
            isClickable=false
        }
        banner?.let{(it.parent as? FrameLayout)?.removeView(it)}
        banner=meter
        root.addView(meter,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply {
            topMargin=(root.height*.27f).toInt();leftMargin=(8*d).toInt();rightMargin=leftMargin
        })
    }
    fun progress(stats:RecordingStats){
        IslandFeed.forHost(host).also{
            it.sample(stats)
            overlay32?.tick()
            it.fps=actualFps.takeIf{v->v>0}
            it.gaps=gaps.takeIf{target>0 && frames>1}
        }
        if(!running)return
        val slow=107 in features43 && slow46>=2
        if(!plan.on){
            banner?.apply{
                visibility=if(slow)View.VISIBLE else View.GONE
                text="Sensor below $target fps · check saved video"
            }
            return
        }
        val now=SystemClock.elapsedRealtime()
        if(now-lastUpdate<250)return
        lastUpdate=now
        if(now-storageAt>3000){
            storageAt=now
            storage.execute { free=runCatching {(app.getExternalFilesDir(null) ?: app.filesDir).usableSpace}.getOrDefault(-1) }
        }
        val sec=stats.recordedDurationNanos/1e9
        val mbps=if(sec>0)stats.numBytesRecorded*8e-6/sec else 0.0
        val low=free>=0 && free<max(Engine971.guard((mbps*1e6).toLong()),(mbps*1e6/8*60).toLong())
        val hot=Build.VERSION.SDK_INT>=29 && power.currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE
        val amp=stats.audioStats.audioAmplitude
        val db=if(amp>0)(20*log10(amp)).coerceIn(-60.0,0.0) else -60.0
        val bars=((db+60)/6).toInt()
        val audio=if(!stats.audioStats.hasAudio())"No audio" else "Mic  "+"▰".repeat(bars)+"▱".repeat(10-bars)+"  "+(if(amp>0)db.roundToInt().toString()+" dBFS" else "quiet")
        val gap=if(57 !in features43)"" else if(target==0)"Auto fps" else "Est. drops "+gaps
        live[page]=now to String.format(Locale.US,"REC  %02d:%02d  ·  %.1f fps  ·  %.1f Mbps\n",sec.toInt()/60,sec.toInt()%60,actualFps,mbps)+gap+"   /   "+audio
        banner?.let {v->
            v.setTextColor(if(slow || low || hot)0xffffc17c.toInt() else 0xffa7f8df.toInt())
            v.text=String.format(Locale.US,"%02d:%02d   %.1f fps   %.1f Mbps   %s\n",sec.toInt()/60,sec.toInt()%60,actualFps,mbps,gap)+audio+
                (if(low)"\nLow storage" else "")+(if(hot)"\nPhone warming" else "")+
                (if(detail.hint.isNotEmpty())"\n"+detail.hint else "")+
                if(route?.label?.startsWith("Rerouted")==true)"\nInput changed" else ""
            if(line41.isNotEmpty())v.text=if(plan.monitor)v.text.toString()+"\n"+line41 else line41
            if(slow)v.text=v.text.toString()+"\nSensor below $target fps · check saved video"
            if(77 in features43 && Build.VERSION.SDK_INT>=29 && power.currentThermalStatus>initialHeat44)
                v.text=v.text.toString()+"\nThermal status rising · "+initialHeat44+" → "+power.currentThermalStatus
            (v.parent as? FrameLayout)?.let { parent->
                if(parent.getChildAt(parent.childCount-1)!==v) v.bringToFront()
            }
        }
    }
    @Synchronized fun finish(event:VideoRecordEvent.Finalize,file32:android.net.Uri?=null){
        val discarded=session13?.armed==true
        val rawRide=ride43.finish()
        val savedUs=session13?.writtenUs13?:0L
        val ride=if(savedUs>0&&rawRide.isNotEmpty()){
            val offset=(rawRide.last()[0]-savedUs).coerceAtLeast(0f)
            rawRide.filter{it[0]>=offset}.onEach{it[0]-=offset}
        }else rawRide
        val feed43=IslandFeed.forHost(host)
        Meter33.write(feed43.slate32,pcm33?.end().orEmpty(),failures33,lost33)
        val flow35=pcm33?.receipt?.flow?.finish().orEmpty()
        feed43.slate32?.put("flow35",flow35)
        feed43.slate32?.put("written34",pcm33?.receipt?.count?:0)
        feed43.pcm33=null
        feed43.picture31=feed43.picture31?.copy(ride43=ride)
        if(!discarded&&!event.hasError())Ride43.keep(page,event.outputResults.outputUri.toString(),ride)
        if(!discarded && feed43.recording && !event.hasError()){
            feed43.finalStats32(event.recordingStats)
            if(target>0&&frames>1)feed43.slate32?.put("captureGaps",gaps)
            val label=runCatching{(host as? DevelopUgandaCameraActivity)?.studioReadings()?.values?.take(6)?.joinToString("   ")}.getOrNull()
            if(label!=null)feed43.slate32?.put("settings",label)
        }
        IslandFeed.forHost(host).video(event.outputResults.outputUri.takeUnless {discarded||event.hasError()},file32?.takeUnless{event.hasError()})
        // tick() skips rendering after the PCM session is detached. Clear
        // the last cached recording overlay even with slate and meter off.
        overlay32?.postInvalidateOnAnimation()
        overlay32=null
        running=false
        live.remove(page)
        banner?.let{(it.parent as? FrameLayout)?.removeView(it)};banner=null
        if(discarded || event.hasError() || event.outputResults.outputUri==android.net.Uri.EMPTY)return
        Detail28.prefs(host,page).edit().putString("last31",event.outputResults.outputUri.toString()).remove("copy31").apply()
        val details41=Detail28.prefs(host,page)
        details41.edit().remove("hdr41").apply()
        if(16 in features43 || 109 in features43){
            val verify46=109 in features43
            val uri=event.outputResults.outputUri
            val requested=plan.on && plan.range==2
            storage.execute{
                val description=Studio41.verify(HdrRecordingFile.inspect(app,uri,verify46),requested)
                if(details41.getString("last31",null)==uri.toString())
                    details41.edit().putString("hdr41",description).apply()
            }
        }
        val body=buildString {
            appendLine("Requested recording   /   "+Build.MANUFACTURER+" "+Build.MODEL)
            val look=Picture31.read(host,page)
            if(look.on)appendLine("Picture ${Studio41.stage}   ·   "+look.look.title+"   ·   "+if(look.follow && look.adapt)"Changing light" else "Steady")
            appendLine("Control   ·   "+(host.exposureEngine()?.readings() ?: "System"))
            appendLine(format?.text ?: "Device profile")
            if(notice.isNotBlank())appendLine(notice)
            appendLine(route?.label ?: "System input")
            host.exposureEngine()?.let { e-> appendLine("Shutter profile  ·  "+e.motionReading()) }
            appendLine(detail.report())
            if(60 in features43){
                appendLine("Camera timing · "+frames+" samples · "+gaps+" estimated gaps")
                appendLine("Inertial correction samples · "+ride.size)
                if(ride.isNotEmpty())appendLine("Peak correction · "+(ride.maxOf{kotlin.math.abs(it[3])}*57.296f*10).roundToInt()/10f+"°")
            }
            appendLine("Camera callbacks  ·  "+frames)
            if(target>0)appendLine("Estimated camera gaps  ·  "+gaps)
            fun mode(v:Int?)=when(v){null->"unknown";0->"off";1->"on";2->"preview";else->v.toString()}
            appendLine("Last camera reading  ·  OIS "+mode(readOis)+" / EIS "+mode(readEis))
        }
        VideoReport.queue(app,page,event.outputResults.outputUri,target,body,features43,if(plan.on && plan.codec==0)"HEVC" else if(plan.on)"H.264" else "",wanted46)
    }
    companion object {
        private val storage=Executors.newSingleThreadExecutor()
        private val live=java.util.concurrent.ConcurrentHashMap<DevelopUgandaCameraPage,Pair<Long,String>>()
        fun reading(page:DevelopUgandaCameraPage)=live[page]?.takeIf {SystemClock.elapsedRealtime()-it.first<2200}?.second
    }
}
