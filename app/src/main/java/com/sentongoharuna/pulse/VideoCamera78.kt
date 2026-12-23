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
    private val shadows92=Shadows85()
    private val correction93=CallFrame93()
    private val power93=ctx.getSystemService(android.os.PowerManager::class.java)
    private var retry93=0L
    private var constrained93=false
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
            val now=android.os.SystemClock.elapsedRealtime()
            if(now>=retry93){
                constrained93=power93?.isPowerSaveMode==true || (android.os.Build.VERSION.SDK_INT>=29 &&
                    (power93?.currentThermalStatus?:0)>=android.os.PowerManager.THERMAL_STATUS_MODERATE)
                retry93=now+2500
            }
            val adjusted=if(constrained93)null else runCatching{
                correction93.adjust(frame,prefs85.getBoolean("walk93",false),prefs85.getBoolean("back93",false))
            }.getOrNull()
            val bright=if(prefs85.getBoolean("lift",false))runCatching{shadows92.light(adjusted?:frame)}.getOrNull() else null
            try{
                leg.input.onFrameCaptured(bright?:adjusted?:frame)
                val local=bright?:adjusted?:frame
                val buffer=local.buffer
                if(buffer.width>640 && buffer.width*9==buffer.height*16){
                    val small=VideoFrame(buffer.cropAndScale(0,0,buffer.width,buffer.height,640,360),local.rotation,local.timestampNs)
                    try{preview.onFrame(small)}finally{small.release()}
                }else preview.onFrame(local)
            }finally{bright?.release();adjusted?.release()}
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
            val direct=leg is VideoLink78
            val adaptive=ctx.duSharedPreferences("du.private75",0).getBoolean("adaptive78",true)
            val tier=if(adaptive)4 else prefs85.getInt("tier90",listOf(0,1,3,4)[prefs85.getInt("quality",1).coerceIn(0,3)]).coerceIn(0,4)
            val width=if(direct)intArrayOf(320,640,960,1280,1920)[tier] else 1280
            val power=ctx.getSystemService(android.os.PowerManager::class.java)
            val hot=android.os.Build.VERSION.SDK_INT>=29 && (power?.currentThermalStatus?:0)>=android.os.PowerManager.THERMAL_STATUS_MODERATE
            val fullEffects=direct && !hot && power?.isPowerSaveMode!=true &&
                (ctx.getSystemService(android.app.ActivityManager::class.java)?.memoryClass?:0)>=256
            val cap=if(filter!=0&&!fullEffects)minOf(width,640) else if(hot&&adaptive)minOf(width,1280) else width
            val formats=runCatching{cameras.getSupportedFormats(name)}.getOrNull().orEmpty()
            val best=formats.filter{it.width<=cap && it.height<=1080 && it.width*9==it.height*16}
                .maxWithOrNull(compareBy<CameraEnumerationAndroid.CaptureFormat>{if(direct && filter==0 && it.framerate.max>=30000)1 else 0}.thenBy{it.width})
            val w=best?.width?:minOf(cap,1280)
            val effectsRate=if(fullEffects && prefs85.getBoolean("fastEffects93",false) &&
                (best?.framerate?.max?:0)>=30000)30 else 15
            camera.startCapture(w,w*9/16,if(filter!=0)effectsRate else if(direct)30 else 24)
            main.postDelayed({if(open && !firstFrame)fail("No camera frames · sharing stopped")},12500L)
        }catch(ex:Exception){fail("Camera unavailable · close other camera apps")}
    }
    fun close(){
        synchronized(lock){
            open=false;revision++;shadows92.reset();correction93.reset()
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
