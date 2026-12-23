package com.sentongoharuna.pulse

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.webrtc.*

/** Only an explicit local action may create a capturer. */
internal class VideoCamera78(
    private val ctx:Context,private val leg:VideoSender79,
    private val preview:Preview78,private val error:(String)->Unit,
    private val first:()->Unit
){
    private val main=Handler(Looper.getMainLooper())
    private val lock=Any()
    @Volatile private var open=false
    @Volatile private var revision=0
    @Volatile private var firstFrame=false
    @Volatile var effect=0
        private set
    var front=true
        private set
    private var capturer:CameraVideoCapturer?=null
    private var helper:SurfaceTextureHelper?=null
    private val mask=Mask78{fail("Effect unavailable · camera stopped")}
    private val cameras:CameraEnumerator by lazy{
        if(Camera2Enumerator.isSupported(ctx))Camera2Enumerator(ctx) else Camera1Enumerator(true)
    }
    private fun fail(message:String){main.post{if(open)error(message)}}
    private val events=object:CameraVideoCapturer.CameraEventsHandler{
        override fun onCameraError(s:String?){fail("Camera error · voice and text remain available")}
        override fun onCameraDisconnected(){fail("Camera disconnected")}
        override fun onCameraFreezed(s:String?){fail("Camera stalled · tap Camera to try again")}
        override fun onCameraOpening(name:String?){}
        override fun onFirstFrameAvailable(){}
        override fun onCameraClosed(){}
    }
    private fun forward(frame:VideoFrame,version:Int){
        synchronized(lock){
            if(!open || revision!=version)return
            val bright=if(prefs85.getBoolean("lift",false))Shadows85.light(frame)else null
            try{
                leg.input.onFrameCaptured(bright?:frame)
                preview.onFrame(bright?:frame)
            }finally{bright?.release()}
            if(!firstFrame){
                firstFrame=true
                main.post{if(open && firstFrame)first()}
            }
        }
    }
    private val prefs85=ctx.duSharedPreferences("media85",0)
    private val listener=object:CapturerObserver{
        override fun onCapturerStarted(success:Boolean){
            synchronized(lock){if(open)leg.input.onCapturerStarted(success)}
            if(!success)fail("Camera busy or unavailable")
        }
        override fun onCapturerStopped(){}
        override fun onFrameCaptured(frame:VideoFrame){
            if(!open)return
            val id=revision;val mode=effect
            if(mode==0)forward(frame,id)else mask.submit(frame,mode){forward(it,id)}
        }
    }
    fun start(wantFront:Boolean,filter:Int){
        open=true
        try{
            val devices=cameras.deviceNames
            val name=devices.firstOrNull{if(wantFront)cameras.isFrontFacing(it) else cameras.isBackFacing(it)}
                ?:if(wantFront)devices.firstOrNull() else null
            if(name==null){fail("This camera is unavailable");return}
            front=cameras.isFrontFacing(name)
            val camera=requireNotNull(cameras.createCapturer(name,events))
            val texture=requireNotNull(SurfaceTextureHelper.create("DU-Video-78",null))
            capturer=camera;helper=texture;effect=filter
            camera.initialize(texture,ctx.applicationContext,listener)
            preview.display(true);leg.enable(true)
            if(filter==0&&prefs85.getInt("quality",1)==3)camera.startCapture(1920,1080,30) else if(filter==0)camera.startCapture(1280,720,24) else camera.startCapture(640,360,15)
            main.postDelayed({if(open && !firstFrame)fail("No camera frames · sharing stopped")},12500L)
        }catch(ex:Exception){fail("Camera unavailable · close other camera apps")}
    }
    fun close(){
        synchronized(lock){
            open=false;revision++
            preview.display(false);leg.enable(false)
        }
        mask.close()
        main.removeCallbacksAndMessages(null)
        runCatching{capturer?.stopCapture()}
        runCatching{capturer?.dispose()}
        runCatching{helper?.dispose()}
        runCatching{leg.input.onCapturerStopped()}
        helper=null;capturer=null
    }
}
