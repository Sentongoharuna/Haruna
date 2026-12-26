package com.sentongoharuna.pulse

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.os.*
import android.provider.MediaStore
import java.util.concurrent.Executor

/** User-initiated JPEG only. Do not mix maximum pixel and regular preview surfaces. */
internal class Sensor100(private val a:Activity,private val id:String,private val size:Detail100.Size,
                        private val finished:(String)->Unit) {
    companion object {
        fun largest(a:Activity,id:String):Detail100.Size?=runCatching {
            val c=a.getSystemService(CameraManager::class.java).getCameraCharacteristics(id)
            val choices=mutableListOf<Detail100.Size>()
            fun add(map:android.hardware.camera2.params.StreamConfigurationMap?,maximum:Boolean){
                if(map==null)return
                (map.getOutputSizes(ImageFormat.JPEG).orEmpty().toList()+
                    map.getHighResolutionOutputSizes(ImageFormat.JPEG).orEmpty()).forEach{
                    choices.add(Detail100.Size(it.width,it.height,maximum))
                }
            }
            add(c.get(C.SCALER_STREAM_CONFIGURATION_MAP),false)
            if(Build.VERSION.SDK_INT>=31&&c.get(C.REQUEST_AVAILABLE_CAPABILITIES)?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR)==true)
                add(c.get(C.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION),true)
            Detail100.largest(choices)
        }.getOrNull()
        fun label(s:Detail100.Size)="%.1f MP   ·   %d × %d".format(java.util.Locale.US,s.pixels/1e6,s.w,s.h)
    }
    private val thread=HandlerThread("DU still capture")
    private lateinit var handler:Handler
    private var device:CameraDevice?=null
    private var reader:ImageReader?=null
    private var ended=false
    @Volatile private var cancelled=false
    private fun close(result:String){
        if(ended)return
        ended=true
        device?.close()
        reader?.close()
        thread.quitSafely()
        a.runOnUiThread{finished(result)}
    }
    fun cancel(){
        cancelled=true
        handler.post{close("Photo cancelled")}
    }
    @SuppressLint("MissingPermission","NewApi")
    fun start(){
        val rotation=a.windowManager.defaultDisplay.rotation*90
        thread.start()
        handler=Handler(thread.looper)
        val executor=Executor{handler.post(it)}
        handler.postDelayed({close("No JPEG received. Try regular Photo.")},14000)
        handler.postDelayed({
            if(ended||cancelled)return@postDelayed
            runCatching{
                val manager=a.getSystemService(CameraManager::class.java)
                val c=manager.getCameraCharacteristics(id)
                val front=c.get(C.LENS_FACING)==C.LENS_FACING_FRONT
                val degrees=((c.get(C.SENSOR_ORIENTATION)?:0)+(if(front)rotation else -rotation)+360)%360
                val queue=ImageReader.newInstance(size.w,size.h,ImageFormat.JPEG,1)
                reader=queue
                queue.setOnImageAvailableListener({q->
                    if(ended)return@setOnImageAvailableListener
                    val result=runCatching{
                        q.acquireNextImage().use{image->
                            val bytes=checkNotNull(image).planes[0].buffer
                            val resolver=a.contentResolver
                            val v=ContentValues().apply{
                                put(MediaStore.Images.Media.DISPLAY_NAME,"DU_"+System.currentTimeMillis()+".jpg")
                                put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg")
                                put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/DU Camera")
                                put(MediaStore.Images.Media.IS_PENDING,1)
                            }
                            val uri=checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v))
                            try{
                                checkNotNull(resolver.openOutputStream(uri)).use {output->
                                    val data=ByteArray(65536)
                                    while(bytes.hasRemaining()){
                                        check(!cancelled)
                                        val n=minOf(bytes.remaining(),data.size)
                                        bytes.get(data,0,n);output.write(data,0,n)
                                    }
                                }
                                val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                                resolver.openInputStream(uri).use{BitmapFactory.decodeStream(it,null,opts)}
                                check(opts.outWidth>0&&opts.outHeight>0&&!cancelled)
                                check(resolver.update(uri,ContentValues().apply{put(MediaStore.Images.Media.IS_PENDING,0)},null,null)>0)
                                "Saved in DCIM/DU Camera · "+label(Detail100.Size(opts.outWidth,opts.outHeight,size.maxMode))
                            }catch(e:Exception){resolver.delete(uri,null,null);throw e}
                        }
                    }.getOrElse{"Could not save JPEG. Check free storage and use Photo."}
                    close(result)
                },handler)
                manager.openCamera(id,object:CameraDevice.StateCallback(){
                    override fun onDisconnected(cam:CameraDevice){cam.close();close("Lens disconnected")}
                    override fun onError(cam:CameraDevice,error:Int){cam.close();close("Camera error $error. Try regular Photo.")}
                    override fun onOpened(cam:CameraDevice){
                        if(ended||cancelled){cam.close();return}
                        device=cam
                        runCatching{
                            val out=OutputConfiguration(queue.surface)
                            if(Build.VERSION.SDK_INT>=31&&size.maxMode)out.addSensorPixelModeUsed(CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION)
                            val state=object:CameraCaptureSession.StateCallback(){
                                override fun onConfigureFailed(s:CameraCaptureSession){close("Lens declined this JPEG size. Use Photo.")}
                                override fun onConfigured(s:CameraCaptureSession){
                                    if(ended||cancelled)return
                                    runCatching{
                                        val request=cam.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply{
                                            addTarget(queue.surface)
                                            if(Build.VERSION.SDK_INT>=31&&size.maxMode)set(CaptureRequest.SENSOR_PIXEL_MODE,CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION)
                                            set(CaptureRequest.JPEG_QUALITY,100.toByte())
                                            set(CaptureRequest.JPEG_ORIENTATION,degrees)
                                        }.build()
                                        s.capture(request,object:CameraCaptureSession.CaptureCallback(){
                                            override fun onCaptureFailed(s:CameraCaptureSession,r:CaptureRequest,f:CaptureFailure){close("JPEG failed · reason "+f.reason)}
                                        },handler)
                                    }.onFailure{close("Sensor rejected capture. Use regular Photo.")}
                                }
                            }
                            cam.createCaptureSession(SessionConfiguration(SessionConfiguration.SESSION_REGULAR,listOf(out),executor,state))
                        }.onFailure{close("Maximum JPEG unavailable for this lens")}
                    }
                },handler)
            }.onFailure{close("Camera unavailable. Reopen the lens and retry.")}
        },420)
    }
}
