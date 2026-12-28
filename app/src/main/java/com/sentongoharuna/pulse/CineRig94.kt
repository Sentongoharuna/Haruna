package com.sentongoharuna.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.RggbChannelVector
import android.media.MediaFormat
import android.os.*
import android.util.Range
import androidx.activity.ComponentActivity
import androidx.camera.camera2.interop.*
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.*

@OptIn(ExperimentalCamera2Interop::class,ExperimentalMimeTypeApi::class)
internal class CineRig94(val a:ComponentActivity,val view:PreviewView,val update:()->Unit,val alert:(String)->Unit){
    val ctx=a.applicationContext
    val run104=Run104(ctx)
    val prefs=ctx.duSharedPreferences("du.cinema94",0)
    private val main=ContextCompat.getMainExecutor(a)
    private var owner:ProcessCameraProvider?=null
    private var camera:androidx.camera.core.Camera?=null
    private var preview:Preview?=null
    private var video:VideoCapture<Recorder>?=null
    private var active:Recording?=null
    @Volatile private var generation=0
    @Volatile var rolling=false
        private set(v){field=v;Load104.cinema(this,v)}
    var stopping=false
    var started=0L
    var encodedMs104=0L;private set
    var bps=0L
    var issue="Connecting camera"
    var project=prefs.getInt("project",25)
    var audio=false
    var iso=0
    var angle=180
    var mains=0
    var aeLock=false
    var wbLock=false
    var kelvin=5500
    var tint=0
    var wbName="Auto"
    var manualGains:FloatArray?=null
    var settings:ExposureCapabilities?=null
    var wbControl=false
    var requested=0L
    var survey=""
    var modes=listOf<Mode>()
    var mode:Mode?=null
    var fps=0
    var fractional=false
    val rateText get()=if(fps==0)"Auto" else if(fractional)CineMath94.text(Film961.rate(fps,true),3) else fps.toString()
    fun shutter961(hz:Int,angle:Int)=Film961.exposure(hz,fractional,angle)
    var rates=listOf<Int>()
    val power971=Thermal971(ctx)
    val rack=Rack942(this,alert)
    var suspended=false
    val optics=Optics995(this,alert)
    var previewWidth=Detail995.DEFAULT
    val monitorSize get()=preview?.resolutionInfo?.resolution
    fun monitorText():String {
        val size=monitorSize?:return "Waiting for preview"
        return Detail995.display(size.width,size.height,previewWidth)+
            if(previewWidth<optics.preferred)" · reduced" else ""
    }
    @Volatile var recordedLens:String?=null
    @Volatile var lensChanged=false
    var lightingTrim=0
    var squeeze=1f
    var lookId=0
    var tone972:Map<String,Int>?=null
    var toneTable972:MonitorCube942?=null
    var pair972=false;private set
    private var videoFilm:FilmRecorder961?=null
    var recordDepth34=0;private set
    val depthStatus34 get()=videoFilm?.depth?.status().orEmpty()
    fun setDepth34(level:Int){
        if(rolling||stopping||suspended)return
        if(level!=0&&(!ready||mode?.hdr!=false||printFilm)){
            alert("Choose a ready SDR camera with film printing off");return
        }
        recordDepth34=level.coerceIn(0,3)
        bind()
    }
    internal val printFailure get()=videoFilm?.failure
    var printFilm=false;private set
    fun setPrintFilm(on:Boolean,pair:Boolean=false){
        if(rolling||on==printFilm)return
        if(on&&recordDepth34>0){alert("Turn off Record depth before printing a look");return}
        if(on && (!ready||mode?.hdr!=false||(!Film961.valid(lookId)&&toneTable972==null)||mix==0||monitorBypass||shoulder!=0)){
            alert("Select an SDR film stock with Mix above 0% and highlights off. Check bypass.");return
        }
        printFilm=on;pair972=on&&pair&&toneTable972!=null
        bind()
    }
    var mix=100
    var shoulder=0
    var guideRatio=0f
    var stopReason=""
    var limitSeconds=0
    var segments=false
    var lastProgress=0L
    private var lastBytes=0L
    private var sequence=0L
    var monitorBypass=false
    var part=1
    private var slow=false
    var rate=0
    var meter:CineMath94.Meter?=null
    var levels951=Levels951()
    var lastFile:File?=null
    data class Mode(val info:CameraInfo,val lens:String,val label:String,val quality:Quality,val name:String,
                    val short:Int,val hdr:Boolean,val mime:String){
        val profile get()=if(hdr)"HLG10" else "SDR"
        val codec get()=if(mime==MediaFormat.MIMETYPE_VIDEO_HEVC)"HEVC" else "AVC"
        val range get()=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
        val key get()="$lens/$name/$profile/$codec"
    }
    data class Sample(val iso:Int=0,val ns:Long=0,val fps:Double=0.0,val gains:FloatArray?=null,
        val locked:Boolean=false,val balanced:Boolean=false,val physical:String?=null,val distance:Float?=null,val skew:Long=0,
        val stabilizer:Int?=null,val optical:Int?=null,val focal:Float?=null,val aperture99:Float?=null){
        val shutter get()=if(ns==0L)"—" else "1/"+(1e9/ns).roundToInt()
    }
    @Volatile var flicker102=0
    @Volatile var crop102=0
    @Volatile var live=Sample()
    @Volatile private var frames=0
    @Volatile private var gaps=0
    private var timeline9711=Timeline9711(0.0)
    private var seenPeriods=0
    private var badPeriods=0
    private var lensUnknown=false
    var route98:androidx.camera.video.DuMicInput.Route?=null
    var pcm33:Meter33?=null;private set
    private var failures9712=0
    private var buffers9712=0
    var reducedView9712=false
    private var firstVideoNs9712=0L
    var load9711=Load9711();private set
    var after9711:((JSONObject?)->Unit)?=null
    private val samples963=ArrayList<Long>()
    private val periods966=ArrayList<Long>()
    @Volatile var appliedPeriod966=0L
        private set
    var checking966=0
        private set
    @Volatile private var lastNs=0L
    private var applied=true
    val ready get()=!suspended&&video!=null&&frames>1&&applied&&issue.isBlank()&&!rolling
    val expected get()=fps.takeIf{it>0}?:live.fps.roundToInt().coerceIn(1,120)
    fun start(){
        if(a.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){issue="Allow camera to begin";update();return}
        val ticket=++generation
        val f=ProcessCameraProvider.getInstance(a)
        f.addListener({
            if(ticket!=generation||a.isDestroyed||a.isFinishing)return@addListener
            runCatching{
                val p=f.get();owner=p
                val options=mutableListOf<Mode>()
                val report=StringBuilder()
                for(info in p.availableCameraInfos.sortedBy{if(it.lensFacing==CameraSelector.LENS_FACING_BACK)0 else 1}){
                    val cc=Camera2CameraInfo.from(info)
                    val id=cc.cameraId
                    val label=when(info.lensFacing){CameraSelector.LENS_FACING_BACK->"Rear";CameraSelector.LENS_FACING_FRONT->"Front";else->"External"}+" "+id
                    report.append(label+"  ·  "+cc.getCameraCharacteristic(C.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.joinToString()+" mm\n")
                    if(Build.VERSION.SDK_INT>=28){
                        val physical=runCatching{a.getSystemService(android.hardware.camera2.CameraManager::class.java).getCameraCharacteristics(id).physicalCameraIds}.getOrNull()
                        if(!physical.isNullOrEmpty())report.append("Grouped physical IDs: "+physical.joinToString()+"\n")
                    }
                    for(mime in listOf(MediaFormat.MIMETYPE_VIDEO_AVC,MediaFormat.MIMETYPE_VIDEO_HEVC)){
                        val caps=runCatching{Recorder.getVideoCapabilities(info,mime)}.getOrNull()?:continue
                        for(hdr in listOf(false,true)){
                            if(hdr && (mime!=MediaFormat.MIMETYPE_VIDEO_HEVC||Build.VERSION.SDK_INT<33))continue
                            val dyn=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
                            if(dyn !in caps.supportedDynamicRanges)continue
                            val sizes=caps.getSupportedQualities(dyn)
                            for((q,name,edge) in listOf(Triple(Quality.FHD,"1080p",1080),Triple(Quality.UHD,"4K",2160),Triple(Quality.HD,"720p",720),Triple(Quality.SD,"SD",0),Triple(Quality.QHD,"1440p",1440))){
                                if(q in sizes)options+=Mode(info,id,label,q,name,edge,hdr,mime)
                            }
                        }
                    }
                    report.append(options.filter{it.info===info}.joinToString("\n"){"  "+it.name+"  "+it.profile+"  "+it.codec}+"\n\n")
                }
                modes=options
                survey=report.toString()
                val saved=prefs.getString("mode",null)
                val primary=options.filter{!it.hdr}.groupBy{it.lens}.maxByOrNull{(_,modes)->
                    val info=modes.first().info
                    val c=Camera2CameraInfo.from(info)
                    val mm=c.getCameraCharacteristic(C.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
                    val width=c.getCameraCharacteristic(C.SENSOR_INFO_PHYSICAL_SIZE)?.width
                    val eq=if(mm!=null&&width!=null&&width>0)36.0*mm/width else null
                    val group=Build.VERSION.SDK_INT>=28&&c.getCameraCharacteristic(C.REQUEST_AVAILABLE_CAPABILITIES)
                        ?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA)==true
                    Detail995.lensScore(info.lensFacing==CameraSelector.LENS_FACING_BACK,eq,group,modes.maxOf{it.short})
                }?.key?:options.firstOrNull()?.lens
                val candidates=options.filter{it.lens==primary&&!it.hdr}
                    .sortedByDescending{PicturePolicy994.rank(it.short,it.mime==MediaFormat.MIMETYPE_VIDEO_AVC)}
                startup994=if(saved==null&&BestPicture994.detail(a))candidates else emptyList()
                val m=options.firstOrNull{it.key==saved}?:startup994.firstOrNull()?:options.firstOrNull()
                if(m==null){issue="No supported recorder";update()}
                else if(saved!=null&&saved!=m.key){mode=m;issue="Saved mode unavailable. Choose format to confirm.";update()}
                else select(m)
            }.onFailure{issue="Camera access failed. Retry";update()}
        },main)
    }
    private var validateSwitch20=false
    private var startup994=emptyList<Mode>()
    fun bestForLens(lens:String):Mode? {
        startup994=modes.filter{it.lens==lens&&!it.hdr}
            .sortedByDescending{PicturePolicy994.rank(it.short,it.mime==MediaFormat.MIMETYPE_VIDEO_AVC)}
        return startup994.firstOrNull()
    }
    fun select(m:Mode,lens:Boolean=false){
        validateSwitch20=false
        if(rolling)return
        printFilm=false;pair972=false;recordDepth34=0
        val before=mode
        val switch=before!=null && before.lens!=m.lens
        if(switch){rack.requestedPhysical=null;rack.stabilization="Auto"}
        if(before?.key!=m.key){
            optics.previewLimit=Int.MAX_VALUE
            previewWidth=optics.width(if(Build.VERSION.SDK_INT>=29)a.getSystemService(PowerManager::class.java).currentThermalStatus else 0)
        }
        mode=m
        if(!switch || before?.name!=m.name || before.mime!=m.mime || before.hdr!=m.hdr){
            rate=0;fps=0
            reset(false)
        }else{
            // Keep requests on compatible lenses. Never carry a physical focus lock across sensors.
            rack.cancel()
            validateSwitch20=true
        }
        bind(if(lens)Progress953.capture(a,Progress953.Event.Lens) else null)
    }
    private var pending953:Progress953.Ticket?=null
    fun rateCheck953(){
        if(ready && !fractional && fps>0 && project==fps)Progress953.complete(a,Progress953.capture(a,Progress953.Event.Rate))
    }
    private fun confirm953(){
        if(!ready)return
        val t=pending953?:return
        pending953=null
        Progress953.complete(a,t,t.event==Progress953.Event.Lens || !fractional&&fps>0&&fps==project)
    }
    fun reset(commit:Boolean=true){
        fractional=false;lightingTrim=0;manualGains=null;wbName="Auto";mains=0;iso=0;aeLock=false;wbLock=false;angle=180;tint=0;kelvin=5500;requested=0
        if(commit)apply()
    }
    fun detach(){
        pending953=null
        optics.clear();rack.cancel();rack.request=null
        generation++
        preview?.let{owner?.unbind(it)}
        video?.let{owner?.unbind(it)}
        videoFilm?.close();videoFilm=null
        preview=null;video=null;camera=null;frames=0;live=Sample();flicker102=0;crop102=0;meter=null
    }
    fun zoom99()=camera?.cameraInfo?.zoomState?.value?.let{Triple(it.minZoomRatio,it.maxZoomRatio,it.zoomRatio)}?:Triple(1f,1f,1f)
    fun valid993(iso:Int,angle:Int,hz:Int):Boolean{
        val c=settings?:return false
        val ns=shutter961(hz,angle)
        val period=Film961.period(hz,fractional)
        val fit=SensorSetting.fit(c,iso,ns,period)?:return false
        return fit.iso==iso&&fit.period==period&&abs(fit.shutter-ns)<=1000
    }
    fun ev993()=camera?.cameraInfo?.exposureState?.takeIf{it.isExposureCompensationSupported&&iso==0&&!aeLock}
    fun bias993(value:Int,done:(Boolean)->Unit){
        val device=camera?:return done(false)
        val state=ev993()?:return done(false)
        val target=state.exposureCompensationRange.clamp(value)
        val future=device.cameraControl.setExposureCompensationIndex(target)
        future.addListener({if(camera===device)done(runCatching{future.get()==target}.getOrDefault(false))},main)
    }
    fun lens993(m:Mode):String{
        fun optics(mode:Mode):Pair<String,Float?>{
            val info=Camera2CameraInfo.from(mode.info)
            val lens=info.getCameraCharacteristic(C.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.filter{it>0f}?:emptyList()
            val width=info.getCameraCharacteristic(C.SENSOR_INFO_PHYSICAL_SIZE)?.width
            return (if(lens.isEmpty())"Focal length unknown" else lens.joinToString("/")+" mm") to
                width?.takeIf{it>0}?.let{w->lens.minOrNull()?.div(w)}
        }
        val (length,angle)=optics(m)
        val current=mode?.let{optics(it).second}
        val relative=if(angle!=null&&current!=null)"   ≈"+CineMath94.text((angle/current).toDouble(),2)+"× current base" else ""
        val fit=modes.any{it.lens==m.lens&&it.name==mode?.name&&it.mime==mode?.mime&&it.hdr==mode?.hdr}
        return m.label+"   ·   "+length+relative+"\n"+if(fit)"Current format available" else "Switch to "+m.name+" "+m.profile
    }
    fun ev99():String{
        val e=camera?.cameraInfo?.exposureState?:return "EV —"
        return if(requested>0||!e.isExposureCompensationSupported)"EV —" else "EV "+CineMath94.text(e.exposureCompensationStep.toDouble()*e.exposureCompensationIndex)
    }
    fun zoom(value:Float){
        val device=camera?:return
        val range=device.cameraInfo.zoomState.value?:return
        device.cameraControl.setZoomRatio(value.coerceIn(range.minZoomRatio,range.maxZoomRatio))
    }
    fun tapFocus(x:Float,y:Float)=rack.subject(camera,view,x,y)
    fun autoFocus(){camera?.cameraControl?.cancelFocusAndMetering();rack.focus(null)}
    fun park(){
        suspended=true
        if(!rolling)detach()
    }
    fun resumeLens(){
        suspended=false
        if(mode!=null&&owner!=null)bind() else start()
    }
    fun bind(check953:Progress953.Ticket?=null){
        if(rolling||suspended)return
        val p=owner?:return
        val m=mode?:return
        detach()
        appliedPeriod966=0L
        pending953=check953
        val ticket=generation
        issue="Opening "+m.name
        run104.bound()
        val info=Camera2CameraInfo.from(m.info)
        runCatching{
            rack.configure(info)
            optics.configure(info)
            settings=ExposureCapabilities.read(info)
            wbControl=info.getCameraCharacteristic(C.REQUEST_AVAILABLE_CAPABILITIES)?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING)==true &&
                info.getCameraCharacteristic(C.CONTROL_AWB_AVAILABLE_MODES)?.contains(R.CONTROL_AWB_MODE_OFF)==true
            val selector=CameraSelector.Builder().addCameraFilter{list->list.filter{Camera2CameraInfo.from(it).cameraId==m.lens}}.apply {
                if(Build.VERSION.SDK_INT>=28)rack.requestedPhysical?.let{setPhysicalCameraId(it)}
            }.build()
            val rec=Recorder.Builder().setVideoMimeType(m.mime).setQualitySelector(QualitySelector.from(m.quality))
                .setRequiredFreeStorageBytes(Engine971.guard((rate.takeIf{it>0}?:Engine971.speed(m.short,fps,m.codec=="HEVC"))*1000000L))
            pcm33=Meter33.attach(rec)
            val meter=checkNotNull(pcm33)
            val packed=if(Vault98.value(ctx,"packed")==1)androidx.camera.video.DuMicInput.Packed{data,hz,n,ok->
                meter.session?.packed(data,hz,n,ok)
            }else null
            route98=androidx.camera.video.DuMicInput.attach(rec,ctx,Vault98.selected(ctx),meter.timing98,packed)
            if(rate>0)rec.setTargetVideoEncodingBitRate(rate*1000000)
            val b=Preview.Builder()
            // Cap only the monitoring stream. The recorder has its own QualitySelector.
            val strategy=androidx.camera.core.resolutionselector.ResolutionStrategy(android.util.Size(previewWidth,previewWidth*9/16),
                androidx.camera.core.resolutionselector.ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
            b.setResolutionSelector(androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
                .setAspectRatioStrategy(androidx.camera.core.resolutionselector.AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(strategy).build())
            Camera2Interop.Extender(b).setSessionCaptureCallback(object:CameraCaptureSession.CaptureCallback(){
                var stamp=0L;var count=0;var hz=0.0;var lastReading=0L;var lastOptics=0L
                override fun onCaptureFailed(session:CameraCaptureSession,request:R,failure:android.hardware.camera2.CaptureFailure){
                    synchronized(samples963){if(ticket==generation&&rolling)failures9712++}
                }
                override fun onCaptureBufferLost(session:CameraCaptureSession,request:R,target:android.view.Surface,frameNumber:Long){
                    synchronized(samples963){if(ticket==generation&&rolling)buffers9712++}
                }
                override fun onCaptureCompleted(session:CameraCaptureSession,request:android.hardware.camera2.CaptureRequest,result:TotalCaptureResult){
                    if(ticket!=generation)return
                    val t=result[F.SENSOR_TIMESTAMP]?:return
                    val stamp104=SystemClock.elapsedRealtime()
                    run104.seen=stamp104
                    run104.budget.sample(t,fps,stamp104)
                    val period=result[F.SENSOR_FRAME_DURATION]?:0L
                    appliedPeriod966=period
                    if(stamp==0L)stamp=t else count++
                    if(t-stamp>=400000000L){hz=count*1e9/(t-stamp);count=0;stamp=t}
                    if(rolling&&lastNs>0&&fps>0&&t-lastNs>1.6e9/fps)gaps++
                    val physical=if(Build.VERSION.SDK_INT>=28)result[F.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID] else null
                    if(rolling)synchronized(samples963){
                        if(ticket!=generation||!rolling)return
                        if(recordedLens==null)recordedLens=physical
                        if(firstVideoNs9712==0L)firstVideoNs9712=t
                        if(fps>0)timeline9711.add(t/1000)
                        if(period>0&&fps>0){
                            seenPeriods++
                            if(abs(1e9/period-timeline9711.hz)>timeline9711.hz*.00045)badPeriods++
                        }
                        if(rack.requestedPhysical!=null&&physical==null)lensUnknown=true
                        if(recordedLens!=null&&physical!=null&&recordedLens!=physical)lensChanged=true
                        if(fps>0&&samples963.size<36001){
                            samples963.add(t/1000)
                            if(period>0)periods966.add(period)
                        }
                    }
                    lastNs=t
                    // Keep sensor timing at full rate. Throttle allocations for the HUD only.
                    if(rolling&&recordedLens!=null&&physical!=null&&recordedLens!=physical)lensChanged=true
                    if(frames>=2&&!rack.pulling&&t-lastReading in 0L until (if(rolling)200000000L else 65000000L))return
                    lastReading=t
                    val g=result[F.COLOR_CORRECTION_GAINS]
                    flicker102=when(result[F.STATISTICS_SCENE_FLICKER]){
                        F.STATISTICS_SCENE_FLICKER_50HZ->50
                        F.STATISTICS_SCENE_FLICKER_60HZ->60
                        else->0
                    }
                    crop102=result[F.SCALER_CROP_REGION]?.width()?:0
                    live=Sample(result[F.SENSOR_SENSITIVITY]?:0,result[F.SENSOR_EXPOSURE_TIME]?:0,hz,
                        g?.let{floatArrayOf(it.red,it.greenEven,it.greenOdd,it.blue)},result[F.CONTROL_AE_LOCK]==true,
                        result[F.CONTROL_AWB_LOCK]==true,physical,
                        result[F.LENS_FOCUS_DISTANCE],result[F.SENSOR_ROLLING_SHUTTER_SKEW]?:0L,
                        result[F.CONTROL_VIDEO_STABILIZATION_MODE],result[F.LENS_OPTICAL_STABILIZATION_MODE],result[F.LENS_FOCAL_LENGTH],result[F.LENS_APERTURE])
                    if(rolling&&recordedLens!=null&&live.physical!=null&&recordedLens!=live.physical)lensChanged=true
                    if(frames==1||t-lastOptics>=300_000_000L){
                        lastOptics=t
                        main.execute{if(ticket==generation)optics.observe(result)}
                    }
                    if(++frames==2)main.execute{if(ticket==generation){confirm953();update()}}
                }
            })
            view.implementationMode=if(m.hdr)PreviewView.ImplementationMode.PERFORMANCE else PreviewView.ImplementationMode.COMPATIBLE
            val pv=b.build();preview=pv
            pv.setSurfaceProvider(view.surfaceProvider)
            val builder=VideoCapture.Builder(rec.build()).setDynamicRange(m.range)
            if(rack.stabilization!="Auto")builder.setVideoStabilizationEnabled(rack.stabilization=="Walk")
            val probe=builder.build()
            val ranges=runCatching{m.info.getSupportedFrameRateRanges(SessionConfig.Builder(pv,probe).build())}.getOrDefault(emptySet())
            rates=Film961.captureRates(ranges.filter{it.lower==it.upper}.map{it.upper})
            if(validateSwitch20){
                validateSwitch20=false
                val reset=mutableListOf<String>()
                if(fps!=0&&fps !in rates){fps=0;fractional=false;reset.add("frame rate")}
                if(manualGains!=null&&!wbControl){manualGains=null;wbName="Auto";reset.add("white balance")}
                settings?.let{c->
                    if(!c.ae)aeLock=false
                    if(!c.wb)wbLock=false
                    val hz=if(fps>0)fps else project
                    val ns=shutter961(hz,angle)*(1000L+lightingTrim)/1000
                    if(iso>0){
                        val plan=SensorSetting.fit(c,iso,ns,Film961.period(hz,fractional))
                        if(plan==null||plan.iso!=iso||plan.period!=Film961.period(hz,fractional)||abs(plan.shutter-ns)>1000){iso=0;fractional=false;reset.add("exposure")}
                    }
                }
                if(reset.isNotEmpty())alert("New lens uses Auto for "+reset.joinToString())
            }
            require(fps==0||fps in rates){"Frame rate unavailable"}
            val vc=if(fps==0)probe else builder.setTargetFrameRate(Range(fps,fps)).build()
            video=vc
            camera=if(!printFilm&&recordDepth34==0)p.bindToLifecycle(a,selector,pv,vc) else {
                require(!m.hdr&&(recordDepth34>0 || ((Film961.valid(lookId)||toneTable972!=null)&&mix>0&&shoulder==0)))
                val depth=if(recordDepth34>0)Depth34(recordDepth34,m.info.getSensorRotationDegrees(vc.targetRotation)) else null
                val processor=FilmRecorder961(lookId,mix,if(printFilm)toneTable972?.let{ToneOutput972(it,pair972)} else null,depth){
                    main.execute{
                        if(generation==ticket&&!a.isDestroyed){
                            issue=if(depth!=null)"Depth unavailable. Turn Record depth off." else "Film processor unavailable. Choose Clean master."
                            stop();alert(issue);update()
                        }
                    }
                }
                videoFilm=processor
                val group=androidx.camera.core.UseCaseGroup.Builder().addUseCase(pv).addUseCase(vc).addEffect(processor.effect).build()
                p.bindToLifecycle(a,selector,group)
            }
            issue=""
            startup994=emptyList()
            prefs.edit().putString("mode",m.key).apply()
            apply()
        }.onFailure{error->
            detach()
            val smaller=Detail995.next(previewWidth)
            if(smaller!=null&&!rolling&&!suspended){
                val restore=generation
                previewWidth=smaller;optics.previewLimit=smaller
                issue="Trying a lighter preview · "+m.name
                main.execute{
                    if(generation==restore&&!a.isDestroyed&&!a.isFinishing&&!rolling&&!suspended)bind(check953)
                }
                update();return
            }
            val next=if(startup994.firstOrNull()==m)startup994.drop(1) else emptyList()
            startup994=next
            if(next.isNotEmpty()&&!rolling&&!suspended){
                val restore=generation
                issue="Checking "+next.first().name
                main.execute{
                    if(generation==restore&&!a.isDestroyed&&!a.isFinishing&&!rolling&&!suspended)select(next.first())
                }
            }else{
                issue="Unavailable combination. Choose format or auto fps."
                alert(error.message?.take(115)?:"Cannot start camera")
            }
        }
        update()
    }
    fun apply(focusOnly:Boolean=false){
        val device=camera?:return
        if(rolling&&!focusOnly)return
        val c=settings?:return
        val b=CaptureRequestOptions.Builder()
        requested=0
        if(iso>0){
            val hz=if(fps>0)fps else project
            val ns=(shutter961(hz,angle)*(1000L+lightingTrim))/1000
            val plan=SensorSetting.fit(c,iso,ns,Film961.period(hz,fractional))
            if(plan==null||plan.iso!=iso||plan.period!=Film961.period(hz,fractional)||abs(plan.shutter-ns)>1000){applied=false;alert("Outside this camera's manual range. Reset exposure.");update();return}
            requested=ns
            plan.apply(b)
        }else if(c.ae)b.setCaptureRequestOption(R.CONTROL_AE_LOCK,aeLock)
        val anti=when(mains){50->R.CONTROL_AE_ANTIBANDING_MODE_50HZ;60->R.CONTROL_AE_ANTIBANDING_MODE_60HZ;else->null}
        if(iso==0&&anti!=null)b.setCaptureRequestOption(R.CONTROL_AE_ANTIBANDING_MODE,anti)
        val gains=manualGains
        rack.options(b)
        optics.options(b,rack.request!=null)
        if(Build.VERSION.SDK_INT>=36 && gains!=null && wbName.endsWith(" K") && rack.kelvinRange?.contains(kelvin)==true){
            b.setCaptureRequestOption(R.CONTROL_AWB_MODE,R.CONTROL_AWB_MODE_OFF)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_MODE,R.COLOR_CORRECTION_MODE_CCT)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_COLOR_TEMPERATURE,kelvin)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_COLOR_TINT,tint)
        }else if(gains!=null&&wbControl){
            b.setCaptureRequestOption(R.CONTROL_AWB_MODE,R.CONTROL_AWB_MODE_OFF)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_MODE,R.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_GAINS,RggbChannelVector(gains[0],gains[1],gains[2],gains[3]))
        }else if(c.wb)b.setCaptureRequestOption(R.CONTROL_AWB_LOCK,wbLock)
        val ticket=++requestIndex
        if(!focusOnly)applied=false
        val result=Camera2CameraControl.from(device.cameraControl).setCaptureRequestOptions(b.build())
        result.addListener({
            if(camera===device&&ticket==requestIndex){
                applied=runCatching{result.get()}.isSuccess
                if(applied)confirm953() else pending953=null
                if(!applied){
                    if(optics.recover())apply(focusOnly) else alert("Camera rejected settings. Reset to Auto.")
                }
                if(!rack.pulling)update()
            }
        },main)
    }
    private var requestIndex=0
    fun stop(){if(rolling&&!stopping){stopping=true;pcm33?.session?.cutSound=true;active?.stop();update()}}
    @Suppress("MissingPermission")
    private fun temp()=if(Build.VERSION.SDK_INT>=29)a.getSystemService(PowerManager::class.java).currentThermalStatus else -1
    private fun battery()=a.getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
    private var preparingDrive=false
    fun record(nextPart:Boolean=false,test965:Boolean=false,seconds966:Int=30,pre98:Int=0){
        if(preparingDrive||rolling)return
        if(!Drive9811.enabled(ctx)){beginTake(nextPart,test965,seconds966,pre98,null);return}
        if(Build.VERSION.SDK_INT<26||test965||pair972||pre98>0||segments||nextPart){
            alert("Drive only needs a single take. Turn off paired output, pre-roll and automatic restart. Use internal for timing checks.");return
        }
        val m=mode?:return
        val reserve=Engine971.guard((if(rate>0)rate else Engine971.speed(m.short,fps,m.codec=="HEVC"))*1000000L)
        val token=generation
        preparingDrive=true
        Vault98.io.execute{
            val drive=runCatching{Drive9811.open(ctx,reserve)}.getOrNull()
            main.execute driveReady@{
                preparingDrive=false
                if(token!=generation || !a.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) ||
                    !Drive9811.enabled(ctx)||rolling||pair972||segments){drive?.abandon(ctx);return@driveReady}
                if(drive==null){alert("Cannot open drive. Check removable folder, free space and permission.");return@driveReady}
                beginTake(false,false,seconds966,0,drive)
                if(!rolling)drive.abandon(ctx)
            }
        }
    }
    private fun beginTake(nextPart:Boolean,test965:Boolean,seconds966:Int,pre98:Int,drive:Drive9811?){
        require(Stability9711.rollingTest(seconds966))
        val limit965=if(test965)seconds966 else limitSeconds
        val vc=video?:return
        val m=mode?:return
        if(!ready)return
        Stability9711.callConflict()?.let{alert(it);return}
        if(ModeFaces.session()!=null){alert("Finish the active session first");return}
        if(rack.requestedPhysical!=null&&live.physical!=null&&rack.requestedPhysical!=live.physical){
            alert("Requested lens differs from active ID. Choose Automatic or retry the lens.");return
        }
        if(printFilm && (videoFilm?.stock!=lookId||videoFilm?.strength!=mix||monitorBypass)){
            alert("Film output paused. Check the stock and bypass.");return
        }
        if(!nextPart){sequence=System.currentTimeMillis();part=1}else part++
        slow=false;lastBytes=0;lastProgress=SystemClock.elapsedRealtime()
        recordedLens=live.physical;lensChanged=false;stopReason=""
        val dir=CineMedia94.dir(a)
        if(drive==null&&dir.usableSpace<Engine971.guard((if(rate>0)rate else Engine971.speed(m.short,fps,m.codec=="HEVC"))*1000000L)){alert("Free storage before recording");return}
        if(test965&&dir.usableSpace<Field966.estimate(seconds966,m.short,rate,fps)){
            alert("Free more storage for this timing check");return
        }
        val f=File(dir,"DU_"+java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(java.util.Date())+".mp4")
        val j=JSONObject().put("state","pending").put("lens",m.label).put("physical",live.physical).put("profile",m.profile)
            .put("codec",m.codec).put("shortEdge",m.short).put("fps",fps).put("projectFps",project).put("bitrateMbps",rate)
            .put("device",Build.MODEL).put("firmware",Build.DISPLAY).put("audio",audio).put("wb",wbName)
            .put("isoRequested",iso).put("shutterRequestedNs",requested).put("isoObserved",live.iso).put("shutterObservedNs",live.ns)
            .put("aeLock",live.locked).put("awbLock",live.balanced).put("mains",mains).put("created",System.currentTimeMillis())
            .put("gains",manualGains?.joinToString()).put("grade","clean camera output").put("masterTransform","none")
            .put("schema","DU.Cine.94.3").put("cameraGains",live.gains?.joinToString())
        val secondary=if(pair972&&printFilm)videoFilm else null
        if(secondary!=null&&dir.usableSpace<1200000000L){alert("Free at least 1.2 GB or select Clean master");return}
        if(!m.hdr&&(!printFilm||secondary!=null))tone972?.let{j.put("tone972",Tone972.encode(it))}
        if(fractional)j.put("fractionalFps",Film961.rate(fps,true)).put("framePeriodNs",Film961.period(fps,true))
        if(printFilm&&secondary==null)j.put("masterTransform","DU Film 1.0").put("grade",if(tone972!=null)"DU Tone · baked SDR" else Prism942.names[lookId]+" · "+mix+"% baked SDR")
        if(Film961.valid(lookId))j.put("filmStockId",lookId).put("filmVersion",1)
        if(printFilm && secondary==null && tone972?.get("m98.log")==1)
            j.put("duLog982",true).put("grade","DU Log 1 · software SDR")
        val dimensions=runCatching{QualitySelector.getResolution(m.info,m.quality)}.getOrNull()
        j.put("requestedWidth971",dimensions?.width).put("requestedHeight971",dimensions?.height)
            .put("mode9711",m.key).put("build971",Build.FINGERPRINT).put("power971",power971.names[power971.profile])
            .put("batteryC971",power971.batteryC).put("thermal971",power971.summary())
        power971.draws=0;power971.worstDraw=0;power971.slowDraws=0
        j.put("heatAtStart",temp()).put("batteryStart",battery())
        j.put("series",sequence).put("part",part).put("limitSeconds",limit965).put("test965",test965)
        j.put("monitorBypass",monitorBypass).put("transformVersion",Prism942.version).put("monitorLut",Prism942.names[lookId])
            .put("monitorMix",mix).put("shoulder",shoulder).put("squeeze",squeeze.toDouble())
            .put("frameGuide",guideRatio.toDouble()).put("skewNs",live.skew).put("stabilization",rack.stabilization)
            .put("lensLock",rack.requestedPhysical).put("focus",live.distance).put("previewWidth",previewWidth)
            .put("previewActual995",monitorText()).put("detail995",optics.observed).put("af995",optics.af)
            .put("stabilizerObserved",live.stabilizer).put("opticalObserved",live.optical).put("focalLength",live.focal)
            .put("temperatureK",kelvin.takeIf{wbName.endsWith(" K")}).put("tint",tint)
        runCatching{
            val pending=if(drive!=null && Build.VERSION.SDK_INT>=26){
                val fd=FileDescriptorOutputOptions.Builder(drive.fd)
                if(limit965>0)fd.setDurationLimitMillis(limit965*1000L)
                vc.output.prepareRecording(a,fd.build())
            }else{
                check(drive==null)
                CineMedia94.write(f,j)
                val output=FileOutputOptions.Builder(f).apply{
                    if(limit965>0)setDurationLimitMillis(limit965*1000L)
                }.build()
                vc.output.prepareRecording(a,output)
            }
            if(audio)pending.withAudioEnabled()
            load9711=Load9711()
            synchronized(samples963){
                samples963.clear();periods966.clear()
                timeline9711=Timeline9711(if(fps>0)Film961.rate(fps,fractional) else 0.0)
                seenPeriods=0;badPeriods=0;lensUnknown=false
                firstVideoNs9712=0;buffers9712=0;failures9712=0;reducedView9712=false
            }
            checking966=if(test965)limit965 else 0
            lastNs=0L;started=0;gaps=0;encodedMs104=0;bps=0;rolling=true;stopping=false
            val take953=Progress953.capture(a,Progress953.Event.Take)
            var peak965=j.optInt("heatAtStart",-1)
            var next965=0L
            val production32=FieldStore9732(ctx,Cam19.MAIN).takeIf{it.on("linkCinema") && !test965}
            val slate32=production32?.begin()?.put("camera","Cinematic   "+m.key+"   "+rateText+" fps   ISO "+live.iso+"   "+live.shutter+"   WB "+wbName)
            val readings32=SoundLog9732().also{meter->
                if(production32!=null){
                    meter.risk=production32.read("risk",-2)
                    meter.floor=production32.read("floor",-42)
                }
            }
            val depth34=videoFilm?.depth
            val sampled34=depth34?.samples?:0
            val blurred34=depth34?.applied?:0
            if(depth34!=null)j.put("masterTransform","DU depth SDR").put("depthStrength34",recordDepth34)
            val observed33=pcm33
            observed33?.prepare98(ctx,"Cinematic",pre98)
            j.put("session98",observed33?.session?.id).put("preRoll98",pre98)
            val sound951=Levels951()
            levels951=sound951
            var micBad104=0
            var lastCheckpoint104=0L
            val firstSpikes=run104.budget.spikes
            active=pending.start(main){e->
                when(e){
                    is VideoRecordEvent.Start->Routes102.start(ctx,"CINEMATIC")
                    is VideoRecordEvent.Status->Routes102.beat("CINEMATIC")
                    is VideoRecordEvent.Finalize->Routes102.finish(ctx,"CINEMATIC",e.recordingStats.recordedDurationNanos/1000000L,e.recordingStats.numBytesRecorded,!e.hasError())
                    else->Unit
                }
                if(j.optBoolean("audio"))sound951.feed(e.recordingStats.audioStats.audioAmplitude)
                val duration=e.recordingStats.recordedDurationNanos
                if(production32!=null&&j.optBoolean("audio"))readings32.add(e.recordingStats.audioStats.audioAmplitude,duration/1000000)
                if(duration>=next965){
                    peak965=maxOf(peak965,temp())
                    next965=duration+2_000_000_000L
                }
                val bytes=e.recordingStats.numBytesRecorded
                if(bytes>0)encodedMs104=duration/1000000
                if(j.optBoolean("audio")&&duration>1_000_000_000L&&e is VideoRecordEvent.Status){
                    if(e.recordingStats.audioStats.audioState!=AudioStats.AUDIO_STATE_ACTIVE){
                        if(++micBad104==3){
                            j.put("audioIssue104",true)
                            alert("Audio interrupted · keeping the video. Check your microphone.")
                        }
                    }else micBad104=0
                }
                if(drive==null&&pre98==0&&duration-lastCheckpoint104>=5_000_000_000L&&e is VideoRecordEvent.Status){
                    lastCheckpoint104=duration
                    j.put("checkpointMs104",duration/1000000).put("checkpointBytes104",bytes)
                    val snapshot=JSONObject(j.toString())
                    CineMedia94.worker.execute{runCatching{
                        if(CineMedia94.data(f).optString("state")=="pending")CineMedia94.write(f,snapshot)
                    }}
                }
                load9711.observe(duration/1000000,bytes,temp(),power971.batteryC,battery())
                power971.cpu=load9711.cpu
                if(SystemClock.elapsedRealtime()-lastProgress>3500&&started>0)slow=true
                if(bytes>lastBytes){lastBytes=bytes;lastProgress=SystemClock.elapsedRealtime()}
                if(duration>0)bps=(e.recordingStats.numBytesRecorded*8e9/duration).toLong()
                if(e is VideoRecordEvent.Start){
                    depth34?.enabled=true
                    started=SystemClock.elapsedRealtime()
                    if(secondary!=null&&dimensions!=null)secondary.startPair(f,dimensions.width,dimensions.height,fps.takeIf{it>0}?:30)
                    update()
                }
                if(e is VideoRecordEvent.Finalize){
                    if(depth34!=null){
                        depth34.enabled=false
                        j.put("depthCheck35",depth34.summary())
                        j.put("depthSamples34",depth34.samples-sampled34).put("depthFrames34",depth34.applied-blurred34)
                    }
                    secondary?.endPair(ctx){ok->main.execute{if(!a.isDestroyed)alert(if(ok)"Graded companion saved" else "Graded companion unavailable. Check the clean take.")}}
                    j.put("sound951",if(j.optBoolean("audio"))sound951.summary() else "Sound off")
                    val limit=e.error==VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED
                    val again=!test965&&limit&&segments&&!stopping&&stopReason.isBlank()&&part<60&&limitSeconds>0&&
                        a.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)&&
                        !a.isFinishing&&!a.isDestroyed&&dir.usableSpace>512000000L
                    if(limit&&stopReason.isBlank())stopReason="Duration limit"
                    j.put("heatPeak",maxOf(peak965,temp())).put("heatAtEnd",temp()).put("batteryEnd",battery())
                    load9711.write(j)
                    j.put("gpuMs9711",power971.gpuMs)
                    j.put("draws971",power971.draws).put("slowDraws971",power971.slowDraws)
                        .put("maxDrawMs971",power971.worstDraw/1000000.0).put("end971",power971.summary())
                    j.put("stalled",slow) .put("sensorSpikes104",maxOf(0,run104.budget.spikes-firstSpikes)).put("cameraFinalizeCode",e.error)
                    rolling=false;active=null;stopping=false;started=0;checking966=0
                    j.put("lensChanged",lensChanged).put("stopReason",stopReason)
                        .put("captureInterrupted9712",stopReason.isNotBlank()&&stopReason!="Duration limit")
                        .put("reducedView9712",reducedView9712)
                    j.put("gaps",gaps).put("finalizeError",if(limit)0 else e.error).put("state",if(e.hasError()&&!limit)"interrupted" else "saved")
                    observed33?.session?.event("Finalize ${e.error} · "+stopReason.ifBlank{"Stop"})
                    drive?.close()
                    val discarded98=observed33?.session?.armed==true
                    val summary33=observed33?.end().orEmpty()
                    if(discarded98){
                        observed33?.receipt?.flow?.finish()
                        f.delete();CineMedia94.meta(f).delete()
                        val done=after9711;after9711=null
                        update();done?.invoke(null)
                        if(!a.isDestroyed&&!a.isFinishing)alert("Pre-roll discarded")
                        return@start
                    }
                    Meter33.write(slate32,summary33,failures9712,buffers9712)
                    val flow35=observed33?.receipt?.flow?.finish().orEmpty()
                    j.put("flow35",flow35);slate32?.put("flow35",flow35)
                    val count34=observed33?.receipt?.count?:0
                    slate32?.put("written34",count34)
                    j.put("pcm33",summary33).put("written34",count34)
                    lastFile=if(drive==null)f else null
                    if(!test965&&(!e.hasError()||limit)&&bytes>0&&duration>0)Coach32.remember(ctx,"Cinematic   "+m.key+"   "+rateText+" fps")
                    if(production32!=null&&slate32!=null&&(!e.hasError()||limit)&&bytes>0&&duration>0){
                        runCatching{
                            slate32.put("captureGaps",gaps)
                            production32.commit(slate32,drive?.uri?:CineMedia94.uri(ctx,f),duration/1000000,bytes,readings32,emptyList())
                        }.onFailure{alert("Saved in Cinematic. Check the production journal.")}
                    }
                    val finished=after9711
                    after9711=null
                    val (sensorTimes,periods)=synchronized(samples963){
                        val all=timeline9711
                        all.finish()
                        j.put("captureFailures9712",failures9712).put("lostBuffers9712",buffers9712)
                            .put("physical",recordedLens).put("comparisonNs9712",maxOf(0L,lastNs-firstVideoNs9712))
                        j.put("sensorAll9711",all.measured).put("sensorMissing9711",all.omitted)
                            .put("sensorN9711",all.count).put("lensUnknown9711",lensUnknown)
                            .put("sensorClean9711",all.clean(limit965)&&seenPeriods>=all.count*.95&&badPeriods==0)
                            .put("sensorWorst9711",all.worst)
                        samples963.toList() to periods966.toList()
                    }
                    val app=ctx
                    CineMedia94.worker.execute{
                        if(sensorTimes.size>=2&&j.optInt("fps")>0){
                            val pace=Cadence962.inspect(sensorTimes,j.getInt("fps"),j.has("fractionalFps"),sensorTimes.size>36000)
                            if(j.optBoolean("test965")){
                                val target=Film961.rate(j.getInt("fps"),j.has("fractionalFps"))
                                val middle=periods.sorted().getOrNull(periods.size/2)?:0L
                                j.put("periodSamples966",periods.size)
                                    .put("periodHz966",if(middle>0&&periods.size>=sensorTimes.size*.95)1e9/middle else 0.0)
                                    .put("sensorWindow966",Field966.worst(sensorTimes,target))
                                    .put("fullCamera966",Field966.window(sensorTimes,limit965))
                            }
                            j.put("sensorTiming",pace.line).put("sensorSamples",sensorTimes.size).put("sensorFps",pace.rate)
                                .put("sensorStatus",pace.state).put("sensorDetail",Bench965.cadence(sensorTimes,
                                    Film961.rate(j.getInt("fps"),j.has("fractionalFps")),sensorTimes.size>36000))
                        }
                        if(limit965>120&&test965){
                            j.put("sensorFps",j.optDouble("sensorAll9711")).put("fullCamera966",j.optDouble("sensorAll9711"))
                                .put("sensorWindow966",j.optDouble("sensorWorst9711")).put("sensorSamples",j.optInt("sensorN9711"))
                                .put("sensorStatus",if(j.optBoolean("sensorClean9711"))"Requested rate measured" else "Review full take")
                        }
                        var inspected:JSONObject?=null
                        val state=if(drive!=null){
                            val info=runCatching{
                                val report=CineMedia94.inspect(app,drive.uri,bytes)
                                check(report.duration>0)
                                Vault98.note(app,"driveUri",drive.uri.toString())
                                report.summary+"\n"+Run104.scan(app,drive.uri,j)
                            }.getOrNull()
                            val status=if(info==null || (e.hasError()&&!limit))"Drive interrupted · check file on drive" else "Saved to removable drive"
                            Vault98.note(app,"driveReport",status+"\n"+info.orEmpty())
                            status
                        }else runCatching{
                            CineMedia94.write(f,j)
                            require(f.length()>0)
                            val report=CineMedia94.review(app,f)
                            inspected=report
                            if(report.optInt("timestamps")>1 && report.optBoolean("fileAudio") && (!e.hasError()||limit))main.execute{
                                if(!a.isDestroyed){Progress953.complete(a,take953);Progress953.record("record")}
                            }
                            report.optString("result")
                        }.onFailure{
                            android.util.Log.e("DU98","Take inspection failed, bytes="+f.length()+", recorder="+e.error,it)
                            // Leave an actionable integrity result even for a failed or unfinished file.
                            runCatching{
                                val latest=CineMedia94.data(f)
                                if(!latest.has("audit104")){
                                    val partial=if(f.length()==0L)"No media bytes saved. Check encoder startup and drive space."
                                        else Run104.scan(app,CineMedia94.uri(app,f),j)
                                    j.put("audit104","Inspection incomplete · recorder code "+e.error+"\n"+partial)
                                    CineMedia94.write(f,j)
                                }
                            }
                        }.getOrDefault("Incomplete take · inspect in Takes")
                        main.execute{if(!a.isFinishing&&!a.isDestroyed){finished?.invoke(inspected);if(!rolling){alert(if(e.hasError()&&!limit)"Interrupted · $state" else state);update()}}}
                    }
                    if(again&&ready)record(true)
                    if(!a.isFinishing&&!a.isDestroyed)update()
                }
            }
            update()
        }.onFailure{pcm33?.end();checking966=0;rolling=false;alert(if(drive==null)"Could not record. Check camera and microphone permissions." else "Drive recording unavailable. Check permission and space.");update()}
    }
}
