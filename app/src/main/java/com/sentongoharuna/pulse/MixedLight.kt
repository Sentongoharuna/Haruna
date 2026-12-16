package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.hardware.camera2.params.TonemapCurve
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import kotlin.math.*

/** All changes act on tonal response, never on ISO, exposure duration or AWB locks. */
internal data class MixedLook(
    val lift:Int=0,val shoulder:Int=0,val warmth:Int=0,val tint:Int=0,
    val clean:Boolean=false,val optical:Boolean=false
) {
    val graded get()=lift!=0 || shoulder!=0 || warmth!=0 || tint!=0
    val active get()=graded || clean || optical
    val label get()=when(this){
        plain->"Original"
        room->"Interior"
        window->"Bright window"
        else->"Custom"
    }
    private fun encode()=listOf(lift,shoulder,warmth,tint,if(clean)1 else 0,if(optical)1 else 0).joinToString(",")
    fun save(c:Context,key:String){
        val edit=WorkflowSetup.prefs(c).edit()
        edit.putString(key,encode())
        edit.apply()
    }
    fun trim(channel:Int)=when(channel) {
        0->.012*warmth+.004*tint
        1->-.003*warmth-.007*tint
        else->-.014*warmth+.005*tint
    }
    // Anchor black and mid-grey. Leave headroom at the bright end.
    fun map(x:Double,channel:Int):Double {
        val low=(1.0-2.0*x).coerceAtLeast(0.0)
        val high=(2.0*x-1.0).coerceAtLeast(0.0)
        val tone=x+.014*lift*4*low*(1-low)-.016*shoulder*high*high
        return (tone+trim(channel)*4*x*(1-x)).coerceIn(0.0,1.0)
    }
    fun points(count:Int,channel:Int):FloatArray{
        require(count in 16..128)
        val result=FloatArray(2*count)
        var previous=0f
        for(i in 0 until count){
            val x=i.toDouble()/(count-1)
            result[2*i]=(if(x<=.04045)x/12.92 else ((x+.055)/1.055).pow(2.4)).toFloat()
            previous=map(x,channel).toFloat().coerceIn(previous,1f)
            result[2*i+1]=previous
        }
        return result
    }
    companion object {
        val plain=MixedLook()
        val room=MixedLook(3,2,1,0,true)
        val window=MixedLook(2,4,0,0,true)
        fun key(p:DevelopUgandaCameraPage,m:ShootMode,id:String)="light7.$p.$m.$id"
        fun read(c:Context,key:String):MixedLook {
            val x=WorkflowSetup.prefs(c).getString(key,null)?.split(",")?.mapNotNull{it.toIntOrNull()} ?:return plain
            if(x.size!=6)return plain
            return MixedLook(x[0].coerceIn(0,4),x[1].coerceIn(0,4),x[2].coerceIn(-4,4),x[3].coerceIn(-4,4),x[4]==1,x[5]==1)
        }
    }
}

/** Active Camera2 owner. Explicit manual controls and HDR have precedence. */
internal class MixedLens(
    private val host:Activity,private val e:ExposureController,private val info:Camera2CameraInfo,
    page:DevelopUgandaCameraPage,mode:ShootMode
) {
    private val key=MixedLook.key(page,mode,info.cameraId)
    private val sensor=CameraDeviceProbe.latest?.lens(info.cameraId)?.characteristics
    private val keys=sensor?.availableCaptureRequestKeys
    private fun <T:Any> read(k:C.Key<T>):T?=sensor?.get(k) ?: info.getCameraCharacteristic(k)
    private fun writable(k:R.Key<*>)=keys==null || k in keys
    private val size=(read(C.TONEMAP_MAX_CURVE_POINTS) ?: 0).coerceIn(0,96)
    private val curves=size>=16 && writable(R.TONEMAP_MODE) && writable(R.TONEMAP_CURVE) &&
        read(C.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.contains(R.TONEMAP_MODE_CONTRAST_CURVE)==true
    private val sdr=when(host){
        is DevelopUgandaCameraActivity->host.mixedSdr()
        is DevelopUgandaLiveActivity->host.mixedSdr()
        else->false
    }
    private val allowOptical=read(C.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.contains(R.LENS_OPTICAL_STABILIZATION_MODE_ON)==true &&
        read(C.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.contains(R.CONTROL_VIDEO_STABILIZATION_MODE_OFF)==true &&
        writable(R.LENS_OPTICAL_STABILIZATION_MODE) && writable(R.CONTROL_VIDEO_STABILIZATION_MODE)
    private val movie=MoviePlan.read(host,page)
    private val manual get()=(host as? DevelopUgandaCameraActivity)?.detailOverrides()
    private val custom get()=manual?.let{it.contrast!=0 || it.shadows!=0 || it.highs!=0 || it.gamma!=100}==true
    val opticalAvailable get()=allowOptical && !(movie.on && movie.steady!=0) && manual?.optical==null
    val reason get()=when{
        !sdr->"HDR active · adjust tone in Review"
        !curves->"Camera curve unavailable · use Review"
        custom || e.tools?.flag("flat")==true->"Manual or Flat curve active"
        else->null
    }
    val colourFixed get()=e.fixedWhite || e.tools?.fixed==true || manual?.kelvin!=null ||
        manual?.awb?.let{it!=R.CONTROL_AWB_MODE_AUTO}==true
    val available get()=reason==null
    private val base23=ClearBase.read(host,page)
    private val inherited=base23.look(mode==ShootMode.VIDEO,
        opticalAvailable && (host as? DevelopUgandaCameraActivity)?.v254StabilizationPolicy().let{it==null || it=="DEVICE"}).let{
        // The normal video profile uses a gentle shoulder and shadow lift. Keep colour neutral.
        val recipe=Detail28.regular(host,page)
        when{
            // Keep supported optical stabilisation. Leave the factory tone operator intact.
            mode==ShootMode.VIDEO && recipe?.nativeTone==true -> it.copy(lift=0,shoulder=0)
            mode==ShootMode.VIDEO && base23.tone -> it.copy(lift=2,shoulder=2)
            else -> it
        }
    }
    var look=if(WorkflowSetup.prefs(host).contains(key))MixedLook.read(host,key) else inherited
        private set
    fun effective(v:MixedLook):MixedLook {
        val tone=available
        val colour=tone && !colourFixed
        return MixedLook(if(tone)v.lift else 0,if(tone)v.shoulder else 0,
            if(colour)v.warmth else 0,if(colour)v.tint else 0,
            v.clean && e.detail?.fastAvailable==true,v.optical && opticalAvailable)
    }
    var previousMode:Int?=null
    private var last:MixedLook?=null
    private var curve:TonemapCurve?=null
    fun set(v:MixedLook){look=v;v.save(host,key)}
    fun overlay(b:CaptureRequestOptions.Builder){
        if(!look.active)return
        val v=effective(look)
        if(v.graded){
            if(v!=last){
                curve=TonemapCurve(v.points(size,0),v.points(size,1),v.points(size,2))
                last=v
            }
            b.setCaptureRequestOption(R.TONEMAP_MODE,R.TONEMAP_MODE_CONTRAST_CURVE)
            b.setCaptureRequestOption(R.TONEMAP_CURVE,requireNotNull(curve))
        }
        if(v.clean)b.setCaptureRequestOption(R.NOISE_REDUCTION_MODE,R.NOISE_REDUCTION_MODE_FAST)
        optical(b)
    }
    fun optical(b:CaptureRequestOptions.Builder){
        if(!look.optical || !opticalAvailable)return
        b.setCaptureRequestOption(R.CONTROL_VIDEO_STABILIZATION_MODE,R.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
        b.setCaptureRequestOption(R.LENS_OPTICAL_STABILIZATION_MODE,R.LENS_OPTICAL_STABILIZATION_MODE_ON)
    }
    fun reading(f:ExposureFrame?):String {
        if(f==null)return "Waiting for sensor"
        val v=effective(look)
        val tone=when {
            !v.graded->reason ?: "Camera tone"
            f.tone==F.TONEMAP_MODE_CONTRAST_CURVE->"Curve active"
            f.requestedTone==R.TONEMAP_MODE_CONTRAST_CURVE->"Curve requested · verify in Review"
            else->"Curve pending"
        }
        val stab=when{
            f.eis==F.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION->"Preview stabilised"
            f.eis==F.CONTROL_VIDEO_STABILIZATION_MODE_ON->"Electronic"
            f.ois==F.LENS_OPTICAL_STABILIZATION_MODE_ON->"Optical"
            f.ois==null && f.eis==null->"Stabilisation unknown"
            else->"Stabilisation off"
        }
        return tone+"   ·   "+stab+"   ·   NR "+(f.noise?.let {NaturalDetail.nrName(it)} ?: "—")
    }
}
