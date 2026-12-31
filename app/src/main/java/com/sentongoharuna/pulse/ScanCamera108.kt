package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.*

/** Own only scanner use cases. Never detach a different CameraX owner. */
internal class ScanCamera108(private val a:Scanner108Activity,private val view:PreviewView){
    private val main=ContextCompat.getMainExecutor(a)
    private val worker=Executors.newSingleThreadExecutor()
    private var provider:ProcessCameraProvider?=null
    private var camera:Camera?=null
    private var shot:ImageCapture?=null
    private var owned=listOf<UseCase>()
    @Volatile private var generation=0
    private var retryAt=0L
    @Volatile var gesture=false
    @Volatile var taking=false
        private set
    private var lastTime=0L
    private var lastHand=0L
    private var lastMeter=0L
    private var lastExposure=0L
    private var hand:HandLandmarker?=null
    private var light=false
    private var bias=0
    private fun palm(proxy:ImageProxy):Boolean{
        val detector=hand?:HandLandmarker.createFromOptions(a.applicationContext,HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("interview-hand.task").build())
            .setNumHands(1).setMinHandDetectionConfidence(.65f).build()).also{hand=it}
        val raw=proxy.toBitmap()
        val rotated=Bitmap.createBitmap(raw,0,0,raw.width,raw.height,Matrix().apply{setRotate(proxy.imageInfo.rotationDegrees.toFloat())},true)
        val image=BitmapImageBuilder(rotated).build()
        try{
            val p=detector.detect(image).landmarks().firstOrNull()?:return false
            fun dist(i:Int,j:Int)=hypot(p[i].x()-p[j].x(),p[i].y()-p[j].y())
            return (8..20 step 4).all{dist(it,0)>dist(it-2,0)*1.1f} && dist(8,20)>dist(5,17)
        }finally{image.close();rotated.recycle();if(raw!==rotated)raw.recycle()}
    }
    @Suppress("DEPRECATION")
    fun open(){
        if(!a.canPreview() || camera!=null || SystemClock.elapsedRealtime()<retryAt)return
        val token=++generation
        val future=ProcessCameraProvider.getInstance(a)
        future.addListener({
            if(token!=generation || !a.canPreview())return@addListener
            runCatching{
                val p=future.get()
                provider=p
                val rotation=view.display?.rotation?:0
                val preview=Preview.Builder().setTargetAspectRatio(AspectRatio.RATIO_4_3).setTargetRotation(rotation).build()
                preview.setSurfaceProvider(view.surfaceProvider)
                val image=ImageCapture.Builder().setTargetResolution(android.util.Size(1600,2133))
                    .setTargetRotation(rotation).setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                val analysis=ImageAnalysis.Builder().setTargetResolution(android.util.Size(480,640)).setTargetRotation(rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(worker){proxy->
                    try{
                        val now=SystemClock.elapsedRealtime()
                        if(!analyzing || token!=generation || taking || now-lastTime<145 || ScanPixels108.busy())return@setAnalyzer
                        lastTime=now
                        val f=ScanPixels108.preview(proxy)
                        val ratio=if(proxy.imageInfo.rotationDegrees%180==0)proxy.width.toFloat()/proxy.height else proxy.height.toFloat()/proxy.width
                        val raised=if(gesture && now-lastHand>550){
                            lastHand=now
                            runCatching{palm(proxy)}.getOrElse{
                                gesture=false
                                main.execute{if(token==generation)a.gestureUnavailable()}
                                false
                            }
                        }else false
                        main.execute{if(token==generation && a.available() && !taking)a.analyzed(f,ratio,raised)}
                    }catch(_:Exception){main.execute{if(token==generation)a.message("Preview analysis paused · use shutter")}}
                    finally{proxy.close()}
                }
                owned=listOf(preview,analysis,image)
                camera=p.bindToLifecycle(a,CameraSelector.DEFAULT_BACK_CAMERA,preview,analysis,image)
                shot=image
            }.onFailure{close();retryAt=SystemClock.elapsedRealtime()+4000L;a.message("Camera unavailable · retrying")}
        },main)
    }
    fun focus(x:Float,y:Float){
        val point=view.meteringPointFactory.createPoint(x,y)
        runCatching{camera?.cameraControl?.startFocusAndMetering(FocusMeteringAction.Builder(point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE).setAutoCancelDuration(4,TimeUnit.SECONDS).build())}
        lastMeter=SystemClock.elapsedRealtime()
    }
    fun adjust(frame:Sheet108.Frame,torch:Int,meter:Boolean){
        val cam=camera?:return
        val now=SystemClock.elapsedRealtime()
        val on=cam.cameraInfo.hasFlashUnit() && (torch==2 || torch==1 && (frame.mean<58 || light && frame.mean<138))
        if(on!=light){cam.cameraControl.enableTorch(on);light=on}
        val page=frame.main
        if(meter && page!=null && now-lastMeter>3500){
            val x=page.q.map{it.x}.average().toFloat();val y=page.q.map{it.y}.average().toFloat()
            val w=a.surface.liveWidth(view.width,view.height)
            focus(view.width/2+(x-.5f)*w,view.height/2+(y-.5f)*w/a.surface.ratio)
        }
        val state=cam.cameraInfo.exposureState
        if(state.isExposureCompensationSupported && now-lastExposure>1100){
            val target=when{
                page==null || !meter->0
                page.tone<176->min(3,bias+1)
                page.tone>245->max(-3,bias-1)
                else->bias
            }.coerceIn(state.exposureCompensationRange.lower,state.exposureCompensationRange.upper)
            if(bias!=target){bias=target;cam.cameraControl.setExposureCompensationIndex(target);lastExposure=now}
        }
    }
    @Volatile var analyzing=true
    fun restLight(){
        if(light){camera?.cameraControl?.enableTorch(false);light=false}
    }
    fun hasFlash()=camera?.cameraInfo?.hasFlashUnit()==true
    fun burst(count:Int,done:(List<File>)->Unit){
        val token=generation
        val result=mutableListOf<File>()
        taking=true
        fun next(){
            val cameraShot=shot
            if(!a.available() || token!=generation || cameraShot==null || count==result.size){
                if(token==generation && a.available()){taking=false;done(result)}else result.forEach{it.delete()}
                return
            }
            val file=File(a.cacheDir,"capture108-"+java.util.UUID.randomUUID()+".jpg")
            cameraShot.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),main,object:ImageCapture.OnImageSavedCallback{
                override fun onImageSaved(r:ImageCapture.OutputFileResults){result+=file;next()}
                override fun onError(e:ImageCaptureException){
                    file.delete()
                    if(token==generation && a.available()){taking=false;done(result)}else result.forEach{it.delete()}
                }
            })
        }
        next()
    }
    fun close(){
        generation++;taking=false
        camera?.cameraControl?.enableTorch(false)
        camera=null;shot=null;bias=0;light=false
        owned.filterIsInstance<ImageAnalysis>().forEach{it.clearAnalyzer()}
        if(owned.isNotEmpty())provider?.unbind(*owned.toTypedArray())
        owned=emptyList()
        if(!worker.isShutdown)worker.execute{hand?.close();hand=null}
    }
    fun destroy(){close();worker.shutdown()}
}
