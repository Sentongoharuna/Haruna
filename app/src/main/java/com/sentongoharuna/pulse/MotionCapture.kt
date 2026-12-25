package com.sentongoharuna.pulse

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.media.MediaRecorder
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import java.io.File

/** Own a pending movie until the recorder has written its trailer. A failed start never publishes a blank take. */
internal class MotionOutput(private val app:Context,mode:ShootMode) {
    private val resolver=app.contentResolver
    private val name="DU_"+mode.name+"_"+System.currentTimeMillis()+".mp4"
    private var pending:Uri?=null
    private var fd:ParcelFileDescriptor?=null
    private var local:File?=null
    fun attach(rec:MediaRecorder){
        if(Build.VERSION.SDK_INT>=29){
            val fields=ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME,name)
                put(MediaStore.Video.Media.MIME_TYPE,"video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/develop.uganda")
                put(MediaStore.Video.Media.IS_PENDING,1)
            }
            val u=requireNotNull(resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,fields))
            pending=u
            val handle=requireNotNull(resolver.openFileDescriptor(u,"rw"))
            fd=handle
            rec.setOutputFile(handle.fileDescriptor)
        }else{
            val file=File(app.filesDir,"motion/$name")
            file.parentFile?.mkdirs()
            local=file
            rec.setOutputFile(file.path)
        }
    }
    fun publish():Uri{
        fd?.close();fd=null
        pending?.let { u->
            val done=ContentValues().apply {put(MediaStore.Video.Media.IS_PENDING,0)}
            check(resolver.update(u,done,null,null)==1)
            pending=null
            return u
        }
        val u=FileProvider.getUriForFile(app,app.packageName+".camera.report",requireNotNull(local))
        local=null
        return u
    }
    fun abort(){
        runCatching {fd?.close()};fd=null
        pending?.let { runCatching {resolver.delete(it,null,null)} };pending=null
        local?.delete();local=null
    }
}

/** Both special modes write a single silent MP4 directly from the camera.
 * This runs after the ordinary camera has released its surfaces. All access is serialised by worker. */
@Suppress("DEPRECATION")
internal class MotionCapture(
    private val app:Context, private val worker:Handler, private val mode:ShootMode,
    private val lens:LensReport, private val texture:SurfaceTexture, private val rotation:Int,
    private val multiplier:Int, private val stabilise:Boolean,
    private val update:(String,MotionFormat?,Boolean)->Unit,
    private val saved:(Uri,String)->Unit,
    private val slow44:Int=0,private val lapse44:Int=0
){
    private val slow=mode==ShootMode.SLOW
    private var device:CameraDevice?=null
    private var session:CameraCaptureSession?=null
    private var preview:Surface?=null
    private var target:Surface?=null
    private var recorder:MediaRecorder?=null
    private var output:MotionOutput?=null
    private var closed=false
    private var recording=false
    private var ready=false
    private var options=emptyList<MotionFormat>()
    private var choice=-1
    private var locked=false
    private var steady="Off"
    private var at=0L
    private var meterFrames=0
    private var firstNs=0L
    private var lastNs=0L
    private var frameCount=0L
    private val current get()=options.getOrNull(choice)
    private val recovery9721 by lazy {
        RecordRecovery9721(worker,
            {RecordPressure9721.read(app)},
            {ready&&!closed&&!recording && Safety9712.guard(app,space())==null}
        ){announce(it)}
    }
    private fun announce(text:String){if(!closed)update(text,current,ready)}
    private fun fail(message:String){
        if(closed)return
        ready=false
        announce(message)
        close()
    }
    @SuppressLint("MissingPermission")
    fun open(){
        if(closed)return
        runCatching {
            options=MotionFormats.choices(lens,slow).sortedByDescending{slow && it.rate.upper==slow44}
            if(options.isEmpty())return fail("No compatible encoder on lens "+lens.id)
            val manager=app.getSystemService(CameraManager::class.java)
            manager.openCamera(lens.id,object:CameraDevice.StateCallback(){
                override fun onOpened(camera:CameraDevice){
                    if(closed){camera.close();return}
                    device=camera
                    next()
                }
                override fun onDisconnected(camera:CameraDevice){camera.close();fail("Lens disconnected. Return to the mode dial.")}
                override fun onError(camera:CameraDevice,error:Int){camera.close();fail("Camera unavailable ($error). Reopen this mode.")}
            },worker)
        }.onFailure {fail("Camera unavailable. Check camera access.")}
    }
    private fun clearSession(){
        ready=false
        runCatching {session?.stopRepeating()}
        runCatching {session?.close()};session=null
        runCatching {recorder?.release()};recorder=null
        target?.release();target=null
        preview?.release();preview=null
        output?.abort();output=null
    }
    private fun next(){
        if(closed || recording)return
        clearSession()
        choice++
        val f=current ?:return fail("This lens declined the available recording formats.")
        val camera=device ?:return
        locked=false;meterFrames=0;steady="Off"
        announce("Preparing "+f.summary)
        try{
            val c=requireNotNull(lens.characteristics)
            val sensor=c[C.SENSOR_ORIENTATION] ?: 0
            val heading=(sensor+(if(c[C.LENS_FACING]==C.LENS_FACING_FRONT)rotation else -rotation)+360)%360
            texture.setDefaultBufferSize(f.size.width,f.size.height)
            val view=Surface(texture);preview=view
            val rec=if(Build.VERSION.SDK_INT>=31)MediaRecorder(app) else MediaRecorder()
            recorder=rec
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setVideoEncodingBitRate(f.bits)
            rec.setVideoFrameRate(MotionFormats.playback)
            rec.setCaptureRate(if(slow) f.rate.upper.toDouble() else MotionFormats.playback.toDouble()/multiplier)
            rec.setVideoSize(f.size.width,f.size.height)
            rec.setVideoEncoder(f.encoder)
            rec.setOrientationHint(heading)
            val dest=MotionOutput(app,mode);output=dest;dest.attach(rec)
            rec.setOnErrorListener { _,_,_ ->worker.post {if(rec===recorder)fail("Recording interrupted. Check storage and lens.")} }
            rec.prepare()
            val movie=rec.surface;target=movie
            val pair=listOf(view,movie)
            val listener=object:CameraCaptureSession.StateCallback(){
                override fun onConfigureFailed(s:CameraCaptureSession){
                    s.close()
                    if(!closed && rec===recorder)next()
                }
                override fun onConfigured(s:CameraCaptureSession){
                    if(closed || rec!==recorder){s.close();return}
                    session=s
                    try { repeatRequest(false) }
                    catch(_:Exception){next()}
                }
            }
            if(slow)camera.createConstrainedHighSpeedCaptureSession(pair,listener,worker)
            else camera.createCaptureSession(pair,listener,worker)
        }catch(_:Exception){worker.post {next()}}
    }
    private val callback=object:CameraCaptureSession.CaptureCallback(){
        override fun onCaptureCompleted(s:CameraCaptureSession,r:R,result:TotalCaptureResult){
            if(closed || session!==s)return
            if(recording){
                val t=result[CaptureResult.SENSOR_TIMESTAMP] ?:return
                if(firstNs==0L)firstNs=t
                lastNs=t;frameCount++
            }else if(!ready){
                meterFrames++
                val ae=result[CaptureResult.CONTROL_AE_STATE]
                val wb=result[CaptureResult.CONTROL_AWB_STATE]
                val converged=(ae==null || ae==CaptureResult.CONTROL_AE_STATE_CONVERGED || ae==CaptureResult.CONTROL_AE_STATE_FLASH_REQUIRED) &&
                    (wb==null || wb==CaptureResult.CONTROL_AWB_STATE_CONVERGED)
                if(meterFrames>=8 && (converged || meterFrames>=60)){
                    val c=lens.characteristics
                    locked= !slow && c?.get(C.CONTROL_AE_LOCK_AVAILABLE)==true
                    try {if(!slow)repeatRequest(false)}
                    catch(_:Exception){next();return}
                    ready=true
                    announce(if(slow)"Ready  ·  high-speed camera metering" else "Ready  ·  "+steady+if(locked)"  ·  AE hold requested" else "  ·  Auto exposure")
                }
            }
        }
    }
    private fun repeatRequest(movie:Boolean){
        val camera=requireNotNull(device)
        val s=requireNotNull(session)
        val f=requireNotNull(current)
        val c=requireNotNull(lens.characteristics)
        val builder=camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply{
            addTarget(requireNotNull(preview))
            if(movie)addTarget(requireNotNull(target))
            set(R.CONTROL_AE_TARGET_FPS_RANGE,f.rate)
            if(!slow){
                if(locked)set(R.CONTROL_AE_LOCK,true)
                if(c[C.CONTROL_AWB_LOCK_AVAILABLE]==true && meterFrames>=8)set(R.CONTROL_AWB_LOCK,true)
                val keys=c.availableCaptureRequestKeys.orEmpty()
                if(R.EDGE_MODE in keys && c[C.EDGE_AVAILABLE_EDGE_MODES]?.contains(R.EDGE_MODE_OFF)==true)
                    set(R.EDGE_MODE,R.EDGE_MODE_OFF)
                if(R.NOISE_REDUCTION_MODE in keys)NaturalDetail.pick(c[C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES] ?:intArrayOf(),true)?.let {
                    set(R.NOISE_REDUCTION_MODE,it)
                }
                val eis=stabilise && VideoEngine.supports(lens,3) && R.CONTROL_VIDEO_STABILIZATION_MODE in keys
                val ois=stabilise && !eis && VideoEngine.supports(lens,2) && R.LENS_OPTICAL_STABILIZATION_MODE in keys
                if(R.CONTROL_VIDEO_STABILIZATION_MODE in keys)set(R.CONTROL_VIDEO_STABILIZATION_MODE,if(eis)R.CONTROL_VIDEO_STABILIZATION_MODE_ON else R.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                if(R.LENS_OPTICAL_STABILIZATION_MODE in keys)set(R.LENS_OPTICAL_STABILIZATION_MODE,if(ois)R.LENS_OPTICAL_STABILIZATION_MODE_ON else R.LENS_OPTICAL_STABILIZATION_MODE_OFF)
                steady=when{eis->"EIS requested";ois->"OIS requested";stabilise->"No stabilisation";else->"Stabilisation off"}
            }
        }
        val request=builder.build()
        if(slow){
            val hs=s as CameraConstrainedHighSpeedCaptureSession
            hs.setRepeatingBurst(hs.createHighSpeedRequestList(request),callback,worker)
        }else if(movie && multiplier>1){
            // Surface input can retime every frame instead of sampling. Keep preview at
            // sensor cadence but send only every Nth request to the recording surface.
            builder.removeTarget(requireNotNull(target))
            val viewOnly=builder.build()
            s.setRepeatingBurst(List(multiplier){if(it==0)request else viewOnly},callback,worker)
        }else s.setRepeatingRequest(request,callback,worker)
    }
    private fun space()=runCatching {(app.getExternalFilesDir(null) ?:app.filesDir).usableSpace}.getOrDefault(-1)
    private val monitor=object:Runnable{
        override fun run(){
            if(closed || !recording)return
            val free=space()
            val heat=if(Build.VERSION.SDK_INT>=29)app.getSystemService(PowerManager::class.java).currentThermalStatus else 0
            Safety9712.guard(app,free)?.let{stop(it);return}
            val seconds=(SystemClock.elapsedRealtime()-at)/1000
            val output=if(slow)seconds*(current?.rate?.upper ?: 30)/30 else seconds/multiplier.coerceAtLeast(1)
            if(!slow && lapse44>0 && seconds>=lapse44*multiplier){stop("Timed hyperlapse complete");return}
            announce(String.format(java.util.Locale.US,"REC  %02d:%02d  /  Play ≈ %02d:%02d",seconds/60,seconds%60,output/60,output%60)+when{
                heat>=2->"  ·  Phone warming"
                free in 0..512000000L->"  ·  Low storage"
                else->"  ·  Silent"
            })
            worker.postDelayed(this,1000L)
        }
    }
    fun start(){
        if(!ready || closed || recording)return
        if(!recovery9721.mayStart{Safety9712.guard(app,space())})return
        try{
            repeatRequest(true)
            requireNotNull(recorder).start()
            at=SystemClock.elapsedRealtime();firstNs=0L;lastNs=0L;frameCount=0
            recording=true
            monitor.run()
        }catch(_:Exception){fail("Could not start this recording. Check camera and storage.")}
    }
    fun stop(reason:String="Saved"){
        if(!recording)return
        recording=false;ready=false
        worker.removeCallbacks(monitor)
        runCatching{session?.stopRepeating()}
        try {
            requireNotNull(recorder).stop()
            val uri=requireNotNull(output).publish()
            val actual=if(frameCount>1 && lastNs>firstNs)String.format(java.util.Locale.US,"%.2f",(frameCount-1)*1e9/(lastNs-firstNs)) else "unknown"
            val title=if(slow)"Slow Motion" else "Hyperlapse "+multiplier+"×"
            saved(uri,"$title  ·  "+current?.summary+" requested\nSensor callbacks  ·  $actual fps\n$steady  ·  Silent\n$reason")
            announce(reason)
        }catch(_:Exception){announce("Clip too short or interrupted. Try a longer take.")}
        clearSession()
        if(!closed){choice--;next()}
    }
    fun close(){
        recovery9721.cancel()
        if(closed)return
        closed=true
        worker.removeCallbacks(monitor)
        stop()
        clearSession()
        runCatching{device?.close()};device=null
    }
}
