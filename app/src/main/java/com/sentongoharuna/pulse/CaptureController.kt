package com.sentongoharuna.pulse

import android.app.Activity
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

/** One bounded, serial CameraX still sequence. Acquire, restore preview controls, then process on a worker. */
internal class CaptureController(
    private val host:Activity,private val cam:Camera,private val capture:ImageCapture,
    private val preview:PreviewView,private val plan:PhotoSettings,private val page:DevelopUgandaCameraPage,
    private val count:Int,private val focusX:Float,private val focusY:Float,private val skipFocus:Boolean,
    private val active:()->Boolean,private val lens:()->String?,private val startLens:()->CaptureLens.Ticket?,
    private val finishLens:(CaptureLens.Ticket)->CaptureLens.Shot,private val notice:(String)->Unit,
    private val acquired:()->Unit,private val done:(List<Uri>,String)->Unit
) {
    private val main=ContextCompat.getMainExecutor(host)
    private val handler=Handler(Looper.getMainLooper())
    private val app=host.applicationContext
    private val root=File(host.cacheDir,"still-"+UUID.randomUUID())
    private val frames=mutableListOf<File>()
    private val lenses=mutableMapOf<File,CaptureLens.Shot>()
    private val physical=lens()
    private val zoom=cam.cameraInfo.zoomState.value?.zoomRatio
    private val rotation=capture.targetRotation
    private var previous:CaptureRequestOptions?=null
    private var ownsAf=false
    private var ended=false
    private var serial=0
    private var warn=""
    private fun valid()=active() && !host.isDestroyed && !host.isFinishing && capture.targetRotation==rotation &&
        (physical==null || lens()==null || lens()==physical) && cam.cameraInfo.zoomState.value?.zoomRatio==zoom

    private val island=IslandFeed.forHost(host)
    private var sequence=0
    fun begin() {
        sequence=island.photoStart()
        notice("Checking photo storage")
        io.execute {
            val error=runCatching {
                check(root.mkdirs()) {"Cannot open temporary storage"}
                check(root.usableSpace>80_000_000L) {"Low storage"}
                check(!StackingPipeline.hot(app)) {"Let the phone cool before another burst"}
            }.exceptionOrNull()
            main.execute {
                if(error!=null || !valid())finish(error?.message ?: "Camera changed") else prepare()
            }
        }
    }
    private fun prepare() {
        if(plan.vendor){focus();return}
        val token=++serial
        fun proceed(accepted:Boolean) {
            if(ended || serial!=token)return
            ++serial
            if(!accepted)warn=" · ISP settings unconfirmed"
            if(valid())focus() else finish("Camera changed")
        }
        runCatching {
            val ctrl=Camera2CameraControl.from(cam.cameraControl)
            previous=ctrl.getCaptureRequestOptions()
            // A Camera2 continuous AF override takes precedence over CameraX's
            // single-scan trigger. Leave manual and operator-held focus alone.
            val opts=androidx.camera.core.impl.MutableOptionsBundle.from(ctrl.getCaptureRequestOptions())
            if(!skipFocus) {
                for(key in listOf(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.LENS_FOCUS_DISTANCE)) {
                    opts.listOptions().firstOrNull {it.token==key}?.let {opts.removeOption(it)}
                }
            }
            val f=ctrl.setCaptureRequestOptions(StillCapabilities.quality(cam.cameraInfo,CaptureRequestOptions.Builder.from(opts),host.exposureEngine()?.detail))
            f.addListener({proceed(runCatching {f.get()}.isSuccess)},main)
            handler.postDelayed({proceed(false)},2200)
        }.onFailure {proceed(false)}
    }
    private fun focus(retry:Boolean=false) {
        if(skipFocus || plan.vendor){shoot();return}
        val token=++serial
        runCatching {
            val distance=Camera2CameraInfo.from(cam.cameraInfo).getCameraCharacteristic(C.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            if(distance==0f){shoot();return}
            val point=(host as? DevelopUgandaCameraActivity)?.subjectPoint()
                ?:preview.meteringPointFactory.createPoint(focusX*preview.width,focusY*preview.height)
            val request=FocusMeteringAction.Builder(point,FocusMeteringAction.FLAG_AF).disableAutoCancel().build()
            if(!cam.cameraInfo.isFocusMeteringSupported(request)){warn+=" · device focus";shoot();return}
            notice(if(retry)"Retrying focus" else "Holding focus")
            val result=cam.cameraControl.startFocusAndMetering(request)
            ownsAf=true
            result.addListener({
                fun resolve(success:Boolean){
                    if(serial!=token || ended)return
                    if(!valid()) finish("Camera changed")
                    else if(success)shoot()
                    else if(!retry) {
                        // Retry at the same subject once. Never unlock AE or AWB,
                        // move the focus point or capture an unconfirmed scan.
                        val again=++serial
                        runCatching {cam.cameraControl.cancelFocusAndMetering()}
                        handler.postDelayed({
                            if(!ended && serial==again) {
                                if(valid())focus(true) else finish("Camera changed")
                            }
                        },300)
                    } else finish("Focus missed · tap the subject and retry")
                }
                if(serial==token && !ended && runCatching {result.get().isFocusSuccessful}.getOrDefault(false))
                    SubjectFocus.settle(host.exposureEngine(),{serial==token && !ended && valid()},::resolve)
                else resolve(false)
            },main)
            handler.postDelayed({if(serial==token && !ended)finish("Focus timed out · tap to retry")},5500)
        }.onFailure {finish("Could not confirm focus")}
    }
    private fun shoot() {
        if(ended)return
        if(!valid()){finish("Camera changed");return}
        val token=++serial
        val file=File(root,"shot-"+frames.size+".jpg")
        val dng=File(root,file.nameWithoutExtension+".dng")
        val ticket=startLens()
        var waiting=if(plan.raw)2 else 1
        island.photoStep(sequence,"Capture "+(frames.size+1)+"/"+count,frames.size,count)
        notice(plan.title+" · "+(frames.size+1)+" / "+count)
        val cb=object:ImageCapture.OnImageSavedCallback {
            override fun onError(exc:ImageCaptureException) {
                if(!ended && token==serial)finish(exc.message ?: "Capture interrupted")
            }
            override fun onImageSaved(out:ImageCapture.OutputFileResults) {
                if(ended || serial!=token || --waiting>0)return
                ++serial
                val shot=ticket?.let { finishLens(it) }
                io.execute {
                    val validFile=file.length()>0
                    val hasRaw=!plan.raw || dng.length()>0
                    val storage=root.usableSpace>maxOf(70_000_000L,2*(file.length()+dng.length()))
                    val hot=StackingPipeline.hot(app)
                    main.execute {
                        if(!ended) {
                            if(validFile) {
                                frames.add(file)
                                if(shot!=null)lenses[file]=shot
                            }
                            when {
                                !validFile -> finish("No JPEG received")
                                !hasRaw -> finish("DNG unavailable")
                                shot?.ambiguous==true || lenses.values.mapNotNull {it.physical}.distinct().size>1 -> finish("Lens changed · original only")
                                !valid() -> finish("Camera changed")
                                frames.size>=count -> finish("")
                                !storage -> finish("Low storage")
                                hot -> finish("Phone too warm")
                                else -> shoot()
                            }
                        }
                    }
                }
            }
        }
        try {
            val jpg=ImageCapture.OutputFileOptions.Builder(file).build()
            // CameraX pairs RAW_SENSOR with the exact capture result and writes it through
            // DngCreator. The paired overload delivers a separate callback for each file.
            if(plan.raw)capture.takePicture(ImageCapture.OutputFileOptions.Builder(dng).build(),jpg,main,cb)
            else capture.takePicture(jpg,main,cb)
            handler.postDelayed({if(serial==token && !ended)finish("Photo timed out")},if(plan.vendor)60000L else 25000L)
        }catch(t:RuntimeException){finish(t.message ?: "Camera unavailable")}
    }
    private fun finish(reason:String) {
        if(ended)return
        ended=true
        handler.removeCallbacksAndMessages(null)
        if(active()) {
            if(ownsAf)runCatching {cam.cameraControl.cancelFocusAndMetering()}
            previous?.let {opts->runCatching { Camera2CameraControl.from(cam.cameraControl).setCaptureRequestOptions(opts) }}
            if(frames.isNotEmpty())notice(if(plan.stacked)"Selecting the sharpest frame" else "Saving photo")
        }
        island.photoStep(sequence,if(plan.stacked)"Selecting frame" else "Saving photo")
        acquired()
        io.execute {
            val uris=mutableListOf<Uri>()
            val message=try {
                check(frames.isNotEmpty()){reason.ifBlank {"No frame saved"}}
                val name="DU_"+page.name+"_"+System.currentTimeMillis()
                val best=frames.maxByOrNull {runCatching{ZoomBurst.detailScore(it)}.getOrDefault(-1.0)}!!
                val original=ZoomBurst.publish(app,name+"_Original.jpg",best)
                uris.add(original)
                val raw=File(root,best.nameWithoutExtension+".dng")
                val rawUri=if(plan.raw && raw.length()>0) runCatching {ZoomBurst.publish(app,name+".dng",raw)}.getOrNull() else null
                var summary=plan.title+" · frame "+(frames.indexOf(best)+1)+" of "+frames.size+
                    (if(rawUri!=null)" · DNG saved" else if(plan.raw)" · DNG unavailable" else "")+warn
                var combined:Uri?=null
                var used=1
                if(reason.isNotEmpty())summary+=" · "+reason
                else if(plan.stacked || plan.look!=0) {
                    runCatching {
                        val dst=File(root,"copy.jpg")
                        main.execute {
                            island.photoStep(sequence,"Aligning frames")
                            if(active())notice("Aligning and checking motion")
                        }
                        val result=StackingPipeline.combine(app,best,frames.filter {it!=best},dst,plan.look)
                        val uri=ZoomBurst.publish(app,name+"_"+PhotoSettings.looks[plan.look]+(if(plan.stacked)"_Stack" else "")+".jpg",dst)
                        combined=uri;uris.add(uri);used=result.contributors
                        summary+=" · "+result.width+" × "+result.height+" · "+PhotoSettings.looks[plan.look]
                        if(plan.stacked)summary+=" · "+used+" frames used · "+result.coverage+"% of candidate pixels accepted"
                    }.onFailure {summary+=" · original only · "+(it.message ?: "merge unavailable")}
                }
                if(rawUri!=null)uris.add(rawUri)
                lenses[best]?.let {shot->runCatching {
                    CaptureLens.save(app,original,name+"_Original.jpg",shot)
                    combined?.let {CaptureLens.save(app,it,name+"_Stack.jpg",shot,used)}
                }}
                PhotoLab.remember(app,page,original,combined,summary+(lenses[best]?.detail?.let{"\nOriginal  ·  "+it} ?: ""))
                summary
            }catch(e:Throwable){e.message ?: "Could not save photo"}finally{root.deleteRecursively()}
            main.execute {island.photoDone(sequence,uris.firstOrNull());done(uris,message)}
        }
    }
    companion object {private val io=Executors.newSingleThreadExecutor()}
}
