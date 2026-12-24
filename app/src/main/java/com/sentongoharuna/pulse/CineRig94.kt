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
    val prefs=ctx.duSharedPreferences("du.cinema94",0)
    private val main=ContextCompat.getMainExecutor(a)
    private var owner:ProcessCameraProvider?=null
    private var camera:androidx.camera.core.Camera?=null
    private var preview:Preview?=null
    private var video:VideoCapture<Recorder>?=null
    private var active:Recording?=null
    private var generation=0
    var rolling=false;private set
    var stopping=false
    var started=0L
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
    var rates=listOf<Int>()
    var rate=0
    var meter:CineMath94.Meter?=null
    var lastFile:File?=null
    data class Mode(val info:CameraInfo,val lens:String,val label:String,val quality:Quality,val name:String,
                    val short:Int,val hdr:Boolean,val mime:String){
        val profile get()=if(hdr)"HLG10" else "SDR"
        val codec get()=if(mime==MediaFormat.MIMETYPE_VIDEO_HEVC)"HEVC" else "AVC"
        val range get()=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
        val key get()="$lens/$name/$profile/$codec"
    }
    data class Sample(val iso:Int=0,val ns:Long=0,val fps:Double=0.0,val gains:FloatArray?=null,
        val locked:Boolean=false,val balanced:Boolean=false,val physical:String?=null){
        val shutter get()=if(ns==0L)"—" else "1/"+(1e9/ns).roundToInt()
    }
    @Volatile var live=Sample()
    @Volatile private var frames=0
    @Volatile private var gaps=0
    @Volatile private var lastNs=0L
    private var applied=true
    val ready get()=video!=null&&frames>1&&applied&&issue.isBlank()&&!rolling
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
                            for((q,name,edge) in listOf(Triple(Quality.FHD,"1080p",1080),Triple(Quality.UHD,"4K",2160),Triple(Quality.HD,"720p",720),Triple(Quality.SD,"SD",0))){
                                if(q in sizes)options+=Mode(info,id,label,q,name,edge,hdr,mime)
                            }
                        }
                    }
                    report.append(options.filter{it.info===info}.joinToString("\n"){"  "+it.name+"  "+it.profile+"  "+it.codec}+"\n\n")
                }
                modes=options
                survey=report.toString()
                val saved=prefs.getString("mode",null)
                val m=options.firstOrNull{it.key==saved}?:options.firstOrNull()
                if(m==null){issue="No supported recorder";update()}
                else if(saved!=null&&saved!=m.key){mode=m;issue="Saved mode unavailable. Choose format to confirm.";update()}
                else select(m)
            }.onFailure{issue="Camera access failed. Retry";update()}
        },main)
    }
    fun select(m:Mode){
        if(rolling)return
        mode=m
        rate=0;fps=0
        reset(false)
        bind()
    }
    fun reset(commit:Boolean=true){
        manualGains=null;wbName="Auto";mains=0;iso=0;aeLock=false;wbLock=false;angle=180;tint=0;kelvin=5500;requested=0
        if(commit)apply()
    }
    fun detach(){
        generation++
        preview?.let{owner?.unbind(it)}
        video?.let{owner?.unbind(it)}
        preview=null;video=null;camera=null;frames=0;live=Sample();meter=null
    }
    fun bind(){
        if(rolling)return
        val p=owner?:return
        val m=mode?:return
        detach()
        val ticket=generation
        issue="Opening "+m.name
        val info=Camera2CameraInfo.from(m.info)
        runCatching{
            settings=ExposureCapabilities.read(info)
            wbControl=info.getCameraCharacteristic(C.REQUEST_AVAILABLE_CAPABILITIES)?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING)==true &&
                info.getCameraCharacteristic(C.CONTROL_AWB_AVAILABLE_MODES)?.contains(R.CONTROL_AWB_MODE_OFF)==true
            val selector=CameraSelector.Builder().addCameraFilter{list->list.filter{Camera2CameraInfo.from(it).cameraId==m.lens}}.build()
            val rec=Recorder.Builder().setVideoMimeType(m.mime).setQualitySelector(QualitySelector.from(m.quality))
                .setRequiredFreeStorageBytes(192_000_000L)
            if(rate>0)rec.setTargetVideoEncodingBitRate(rate*1000000)
            val b=Preview.Builder()
            Camera2Interop.Extender(b).setSessionCaptureCallback(object:CameraCaptureSession.CaptureCallback(){
                var stamp=0L;var count=0;var hz=0.0
                override fun onCaptureCompleted(session:CameraCaptureSession,request:android.hardware.camera2.CaptureRequest,result:TotalCaptureResult){
                    if(ticket!=generation)return
                    val t=result[F.SENSOR_TIMESTAMP]?:return
                    if(stamp==0L)stamp=t else count++
                    if(t-stamp>=400000000L){hz=count*1e9/(t-stamp);count=0;stamp=t}
                    if(rolling&&lastNs>0&&fps>0&&t-lastNs>1.6e9/fps)gaps++
                    lastNs=t
                    val g=result[F.COLOR_CORRECTION_GAINS]
                    live=Sample(result[F.SENSOR_SENSITIVITY]?:0,result[F.SENSOR_EXPOSURE_TIME]?:0,hz,
                        g?.let{floatArrayOf(it.red,it.greenEven,it.greenOdd,it.blue)},result[F.CONTROL_AE_LOCK]==true,
                        result[F.CONTROL_AWB_LOCK]==true,if(Build.VERSION.SDK_INT>=28)result[F.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID]else null)
                    if(++frames==2)main.execute{if(ticket==generation)update()}
                }
            })
            view.implementationMode=if(m.hdr)PreviewView.ImplementationMode.PERFORMANCE else PreviewView.ImplementationMode.COMPATIBLE
            val pv=b.build();preview=pv
            pv.setSurfaceProvider(view.surfaceProvider)
            val builder=VideoCapture.Builder(rec.build()).setDynamicRange(m.range)
            val probe=builder.build()
            val ranges=runCatching{m.info.getSupportedFrameRateRanges(SessionConfig.Builder(pv,probe).build())}.getOrDefault(emptySet())
            rates=ranges.filter{it.lower==it.upper&&it.upper in listOf(24,25,30,50,60)}.map{it.upper}.distinct().sorted()
            require(fps==0||fps in rates){"Frame rate unavailable"}
            val vc=if(fps==0)probe else builder.setTargetFrameRate(Range(fps,fps)).build()
            video=vc
            camera=p.bindToLifecycle(a,selector,pv,vc)
            issue=""
            prefs.edit().putString("mode",m.key).apply()
            apply()
        }.onFailure{detach();issue="Unavailable combination. Choose format or auto fps.";alert(it.message?.take(115)?:"Cannot start camera")}
        update()
    }
    fun apply(){
        val device=camera?:return
        if(rolling)return
        val c=settings?:return
        val b=CaptureRequestOptions.Builder()
        requested=0
        if(iso>0){
            val hz=if(fps>0)fps else project
            val ns=CineMath94.shutter(hz,angle)
            val plan=SensorSetting.fit(c,iso,ns,(1e9/hz).roundToLong())
            if(plan==null||plan.iso!=iso||abs(plan.shutter-ns)>1000){applied=false;alert("Outside this camera's manual range. Reset exposure.");update();return}
            requested=ns
            plan.apply(b)
        }else if(c.ae)b.setCaptureRequestOption(R.CONTROL_AE_LOCK,aeLock)
        val anti=when(mains){50->R.CONTROL_AE_ANTIBANDING_MODE_50HZ;60->R.CONTROL_AE_ANTIBANDING_MODE_60HZ;else->null}
        if(iso==0&&anti!=null)b.setCaptureRequestOption(R.CONTROL_AE_ANTIBANDING_MODE,anti)
        val gains=manualGains
        if(gains!=null&&wbControl){
            b.setCaptureRequestOption(R.CONTROL_AWB_MODE,R.CONTROL_AWB_MODE_OFF)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_MODE,R.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_GAINS,RggbChannelVector(gains[0],gains[1],gains[2],gains[3]))
        }else if(c.wb)b.setCaptureRequestOption(R.CONTROL_AWB_LOCK,wbLock)
        val ticket=++requestIndex
        applied=false
        val result=Camera2CameraControl.from(device.cameraControl).setCaptureRequestOptions(b.build())
        result.addListener({
            if(camera===device&&ticket==requestIndex){
                applied=runCatching{result.get()}.isSuccess
                if(!applied)alert("Camera rejected settings. Reset to Auto.")
                update()
            }
        },main)
    }
    private var requestIndex=0
    fun stop(){if(rolling&&!stopping){stopping=true;active?.stop();update()}}
    @Suppress("MissingPermission")
    fun record(){
        val vc=video?:return
        val m=mode?:return
        if(!ready)return
        val dir=CineMedia94.dir(a)
        if(dir.usableSpace<300000000){alert("Free storage before recording");return}
        val f=File(dir,"DU_"+java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(java.util.Date())+".mp4")
        val j=JSONObject().put("state","pending").put("lens",m.label).put("physical",live.physical).put("profile",m.profile)
            .put("codec",m.codec).put("shortEdge",m.short).put("fps",fps).put("projectFps",project).put("bitrateMbps",rate)
            .put("device",Build.MODEL).put("firmware",Build.DISPLAY).put("audio",audio).put("wb",wbName)
            .put("isoRequested",iso).put("shutterRequestedNs",requested).put("isoObserved",live.iso).put("shutterObservedNs",live.ns)
            .put("aeLock",live.locked).put("awbLock",live.balanced).put("mains",mains).put("created",System.currentTimeMillis())
            .put("gains",manualGains?.joinToString()).put("grade","clean camera output").put("masterTransform","none")
            .put("schema","DU.Cine.94.1").put("cameraGains",live.gains?.joinToString())
        runCatching{
            CineMedia94.write(f,j)
            val output=FileOutputOptions.Builder(f).build()
            val pending=vc.output.prepareRecording(a,output)
            if(audio)pending.withAudioEnabled()
            started=0;gaps=0;bps=0;rolling=true;stopping=false
            active=pending.start(main){e->
                val duration=e.recordingStats.recordedDurationNanos
                if(duration>0)bps=(e.recordingStats.numBytesRecorded*8e9/duration).toLong()
                if(e is VideoRecordEvent.Start){started=SystemClock.elapsedRealtime();update()}
                if(e is VideoRecordEvent.Finalize){
                    rolling=false;active=null;stopping=false;started=0
                    j.put("gaps",gaps).put("finalizeError",e.error).put("state",if(e.hasError())"interrupted" else "saved")
                    lastFile=f
                    val app=ctx
                    CineMedia94.worker.execute{
                        val state=runCatching{
                            CineMedia94.write(f,j)
                            require(f.length()>0)
                            CineMedia94.review(app,f).optString("result")
                        }.getOrDefault("Incomplete take · inspect in Takes")
                        main.execute{if(!a.isFinishing&&!a.isDestroyed){alert(if(e.hasError())"Interrupted · $state" else state);update()}}
                    }
                    if(!a.isFinishing&&!a.isDestroyed)update()
                }
            }
            update()
        }.onFailure{rolling=false;alert("Could not record. Check camera and microphone permissions.");update()}
    }
}
