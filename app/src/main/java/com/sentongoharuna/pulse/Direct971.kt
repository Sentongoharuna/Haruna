package com.sentongoharuna.pulse

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.MediaRecorder
import android.os.*
import android.util.Range
import android.view.*
import java.io.File
import org.json.JSONObject
import kotlin.math.*

/** Optional clean SDR capture for sizes outside CameraX QualitySelector.
 * Owns the camera only while the standard rig is parked. Main-thread callbacks
 * share an idempotent close path, including a late onOpened after cancellation. */
@Suppress("DEPRECATION")
internal class Direct971(private val ctx:Context,private val mode:Engine971.Direct,
    private val mic:Boolean,private val rotation:Int,private val ready:()->Unit,
    private val end:(String)->Unit) {
    private val main=Handler(Looper.getMainLooper())
    private var device:CameraDevice?=null
    private var session:CameraCaptureSession?=null
    private var screen:Surface?=null
    private var encoder:Surface?=null
    private var recorder:MediaRecorder?=null
    private val file=File(CineMedia94.dir(ctx),"DU_"+java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS",java.util.Locale.US).format(java.util.Date())+".mp4")
    private val meta=JSONObject()
    private var closed=false
    var since=0L
        private set
    private val watts=ctx.getSystemService(PowerManager::class.java)
    private fun heat()=if(Build.VERSION.SDK_INT>=29)watts.currentThermalStatus else -1
    private fun charge()=ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    private fun safe()=heat()<3&&file.parentFile!!.usableSpace>Engine971.guard(mode.mbps*1000000L)
    private var peak=-1
    private var crops=0
    private var cropped=0
    private var reported=0
    private var firstPhysical:String?=null
    private var changed=false
    private var failures=0
    private var lost=0
    private var encoderLost=0
    private var lastFrame=0L
    private var lastWrite=0L
    private var bytes=0L
    private val opened=SystemClock.elapsedRealtime()
    private var configured=false
    private val timing=Timeline9711(mode.fps.toDouble())
    fun check(){
        if(closed)return
        val now=SystemClock.elapsedRealtime()
        if(!configured&&now-opened>15000L)return finish("Camera opening timed out")
        if(since>0){
            val size=file.length()
            if(size>bytes){bytes=size;lastWrite=now}
            if(Safety9712.progressExpired(now,since,lastFrame))return finish("No sensor progress")
            if(Safety9712.progressExpired(now,since,lastWrite))return finish("No recorder progress")
        }
        peak=max(peak,heat())
        if(IslandAppCallState.current84()?.active()==true)return finish("Call interrupted recording")
        if(!safe())finish(if(heat()>=3)"Thermal protection" else "Storage reserve")
    }
    @SuppressLint("MissingPermission")
    fun open(tex:SurfaceTexture){
        if(closed)return
        val mgr=ctx.getSystemService(CameraManager::class.java)
        runCatching{
            require(safe()&&Stability9711.blocked(ctx)==null)
            val c=mgr.getCameraCharacteristics(mode.id)
            val orient=c[CameraCharacteristics.SENSOR_ORIENTATION]?:0
            val front=c[CameraCharacteristics.LENS_FACING]==CameraCharacteristics.LENS_FACING_FRONT
            val hint=(orient+(if(front)rotation else -rotation)+360)%360
            val sizes=c[CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP]!!.getOutputSizes(SurfaceTexture::class.java)
            val preview=sizes.filter{it.width<=1280}.minByOrNull{
                abs(it.width.toDouble()/it.height-mode.size.width.toDouble()/mode.size.height)+abs(it.width-640)/100000.0
            }?:sizes.minBy{it.width}
            tex.setDefaultBufferSize(preview.width,preview.height)
            screen=Surface(tex)
            meta.put("state","pending").put("lens","Direct "+mode.id).put("created",System.currentTimeMillis())
                .put("profile","SDR").put("codec",mode.codec).put("audio",mic)
                .put("fps",mode.fps).put("shortEdge",mode.size.height).put("requestedWidth971",mode.size.width)
                .put("requestedHeight971",mode.size.height).put("gateRatio971",mode.gate).put("direct971",true)
                .put("bitrateMbps",mode.mbps).put("grade","clean camera output").put("masterTransform","none")
            CineMedia94.write(file,meta)
            val r=MediaRecorder()
            recorder=r
            if(mic)r.setAudioSource(MediaRecorder.AudioSource.CAMCORDER)
            r.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setVideoEncoder(if(mode.av1&&Build.VERSION.SDK_INT>=34)MediaRecorder.VideoEncoder.AV1 else if(mode.hevc)MediaRecorder.VideoEncoder.HEVC else MediaRecorder.VideoEncoder.H264)
            r.setVideoSize(mode.size.width,mode.size.height)
            r.setVideoFrameRate(mode.fps)
            r.setVideoEncodingBitRate(mode.mbps*1000000)
            if(mic){
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setAudioSamplingRate(48000)
                r.setAudioEncodingBitRate(128000)
            }
            r.setOrientationHint(hint)
            r.setOutputFile(file.absolutePath)
            r.setOnErrorListener{_,_,_->finish("Encoder error")}
            r.setOnInfoListener{_,what,_->
                if(what==MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED)finish("File size limit")
            }
            r.prepare()
            encoder=r.surface
            mgr.openCamera(mode.id,object:CameraDevice.StateCallback(){
                override fun onOpened(cam:CameraDevice){
                    if(closed){cam.close();return}
                    device=cam
                    runCatching{
                        val surfaces=listOf(screen!!,encoder!!)
                        cam.createCaptureSession(surfaces,object:CameraCaptureSession.StateCallback(){
                            override fun onConfigured(s:CameraCaptureSession){
                                if(closed){s.close();return}
                                session=s
                                runCatching{
                                    val req=cam.createCaptureRequest(CameraDevice.TEMPLATE_RECORD)
                                    surfaces.forEach{req.addTarget(it)}
                                    req.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,Range(mode.fps,mode.fps))
                                    val active=c[CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE]
                                    if(mode.gate&&active!=null){
                                        req.set(CaptureRequest.SCALER_CROP_REGION,active)
                                        req.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,0)
                                    }
                                    s.setRepeatingRequest(req.build(),object:CameraCaptureSession.CaptureCallback(){
                                        override fun onCaptureBufferLost(session:CameraCaptureSession,request:CaptureRequest,target:Surface,frameNumber:Long){
                                            if(!closed&&since>0){lost++;if(target===encoder)encoderLost++}
                                        }
                                        override fun onCaptureFailed(session:CameraCaptureSession,request:CaptureRequest,failure:CaptureFailure){
                                            if(!closed&&since>0)failures++
                                        }
                                        override fun onCaptureCompleted(session:CameraCaptureSession,request:CaptureRequest,result:TotalCaptureResult){
                                            if(closed||since==0L)return
                                            lastFrame=SystemClock.elapsedRealtime();reported++
                                            result[CaptureResult.SENSOR_TIMESTAMP]?.let{timing.add(it/1000)}
                                            val region=result[CaptureResult.SCALER_CROP_REGION]
                                            if(active!=null&&region!=null){
                                                crops++
                                                if(region!=active||result[CaptureResult.CONTROL_VIDEO_STABILIZATION_MODE]?.let{it!=0}==true||
                                                    (Build.VERSION.SDK_INT>=30&&result[CaptureResult.CONTROL_ZOOM_RATIO]?.let{abs(it-1f)>.001}==true))cropped++
                                            }
                                            if(Build.VERSION.SDK_INT>=28)result[CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID]?.let{
                                                if(firstPhysical==null)firstPhysical=it else if(firstPhysical!=it)changed=true
                                            }
                                        }
                                    },main)
                                    configured=true;ready()
                                }.onFailure{finish("Stream request declined")}
                            }
                            override fun onConfigureFailed(s:CameraCaptureSession){s.close();finish("Stream pair unavailable")}
                        },main)
                    }.onFailure{finish("Camera session unavailable")}
                }
                override fun onDisconnected(cam:CameraDevice){finish("Camera disconnected");cam.close()}
                override fun onError(cam:CameraDevice,error:Int){finish("Camera error $error");cam.close()}
            },main)
        }.onFailure{finish("Could not open this mode. Check heat, permissions, storage and encoder.")}
    }
    fun start(){
        if(closed||session==null||since!=0L)return
        check();if(closed)return
        peak=heat()
        meta.put("heatAtStart",peak).put("batteryStart",charge())
        runCatching{recorder!!.start();since=SystemClock.elapsedRealtime()}.onFailure{finish("Encoder rejected this mode")}
    }
    fun finish(reason:String){
        if(closed)return
        closed=true
        val began=since!=0L
        runCatching{session?.stopRepeating()}
        val saved=began&&runCatching{recorder!!.stop()}.isSuccess
        runCatching{session?.close()}
        runCatching{device?.close()}
        runCatching{recorder?.release()}
        encoder?.release();screen?.release()
        if(!began){
            // A prepared recorder has no user frames until start().
            file.delete();CineMedia94.meta(file).delete()
            end(reason)
            return
        }
        timing.finish()
        val coverage=when{
            !mode.gate->"Standard framing"
            cropped>0->"Crop or stabilisation reported"
            reported<2||crops!=reported->"Crop metadata incomplete"
            else->"Full active rectangle reported · verify field of view"
        }
        meta.put("coverage9711",coverage).put("physical",firstPhysical).put("lensChanged",changed)
            .put("sensorFps",timing.measured).put("gaps",timing.gaps).put("cropSamples9711",crops)
        meta.put("captureFailures9712",failures).put("lostBuffers9712",lost)
            .put("encoderBufferLoss9712",encoderLost).put("sensorMissing9711",timing.omitted)
            .put("sensorN9711",timing.count).put("captureInterrupted9712",reason !in listOf("Stopped","Closed"))
        meta.put("stopReason",reason).put("state",if(saved)"saved" else "interrupted")
            .put("heatPeak",max(peak,heat())).put("batteryEnd",charge()).put("finalizeError",if(saved)0 else 1)
        CineMedia94.worker.execute{
            val text=runCatching{
                CineMedia94.write(file,meta)
                val data=CineMedia94.review(ctx,file)
                data.getString("dimensions971")+" · "+data.optString("result")
            }.getOrDefault("Interrupted · inspect in Performance lab")
            main.post{android.widget.Toast.makeText(ctx,text,android.widget.Toast.LENGTH_LONG).show()}
        }
        end(if(saved)"$reason · checking file" else "Interrupted · keep the original")
    }
}
