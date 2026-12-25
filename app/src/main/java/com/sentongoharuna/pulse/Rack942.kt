package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.os.*
import androidx.camera.camera2.interop.*
import androidx.camera.core.*
import androidx.camera.view.PreviewView
import kotlin.math.*

@OptIn(ExperimentalCamera2Interop::class)
internal class Rack942(private val rig:CineRig94,private val note:(String)->Unit) {
    var closest=0f
    var calibrated=false
    var request:Float?=null
    var requestedPhysical:String?=null
    var physical=listOf<String>()
    var stabilization="Auto"
    var eis=false
    var ois=false
    var kelvinRange:android.util.Range<Int>?=null
    var analog=0
    var led=false
    var time=2
    var smooth=true
    var compensation=0
    var pulling=false;private set
    private var turn=0
    private val handler=Handler(Looper.getMainLooper())
    fun configure(c:Camera2CameraInfo){
        val manual=c.getCameraCharacteristic(C.CONTROL_AF_AVAILABLE_MODES)?.contains(R.CONTROL_AF_MODE_OFF)==true
        closest=if(manual)c.getCameraCharacteristic(C.LENS_INFO_MINIMUM_FOCUS_DISTANCE)?:0f else 0f
        calibrated=c.getCameraCharacteristic(C.LENS_INFO_FOCUS_DISTANCE_CALIBRATION)==C.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_CALIBRATED
        val id=c.cameraId
        physical=if(Build.VERSION.SDK_INT>=28)runCatching{
            rig.a.getSystemService(android.hardware.camera2.CameraManager::class.java).getCameraCharacteristics(id).physicalCameraIds.sorted()
        }.getOrDefault(emptyList()) else emptyList()
        analog=c.getCameraCharacteristic(C.SENSOR_MAX_ANALOG_SENSITIVITY)?:0
        eis=c.getCameraCharacteristic(C.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.contains(R.CONTROL_VIDEO_STABILIZATION_MODE_ON)==true
        ois=c.getCameraCharacteristic(C.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.contains(R.LENS_OPTICAL_STABILIZATION_MODE_ON)==true
        kelvinRange=if(Build.VERSION.SDK_INT>=36&&c.getCameraCharacteristic(C.COLOR_CORRECTION_AVAILABLE_MODES)?.contains(R.COLOR_CORRECTION_MODE_CCT)==true)
            c.getCameraCharacteristic(C.COLOR_CORRECTION_COLOR_TEMPERATURE_RANGE) else null
        compensation=rig.prefs.getInt(key("breath"),0)
    }
    private fun key(id:String)="mark."+rig.mode?.lens+"."+(requestedPhysical?:rig.live.physical?:"group")+"."+id
    fun mark(id:String)=rig.prefs.getFloat(key(id),-1f).takeIf{it in 0f..closest}
    fun label(v:Float?)=when{
        v==null->"—"
        v==0f->"Infinity"
        calibrated->CineMath94.text(1.0/v,2)+" m"
        else->CineMath94.text(v.toDouble(),2)+" units"
    }
    fun restore32(a:Double,b:Double){
        val edit=rig.prefs.edit()
        for((id,v) in listOf("A" to a,"B" to b)){
            if(v>=0 && v<=closest)edit.putFloat(key(id),v.toFloat())
            else if(v<0)edit.remove(key(id))
        }
        edit.apply()
    }
    fun remember(id:String){
        val measured=rig.live.distance?:request
        if(closest<=0||measured==null)return note("Manual lens readback unavailable")
        rig.prefs.edit().putFloat(key(id),measured.coerceIn(0f,closest)).apply()
        note("$id saved   ·   "+label(measured))
    }
    fun calibrate(n:Int){
        compensation=n;rig.prefs.edit().putInt(key("breath"),n).apply()
        rig.zoom(1f)
    }
    fun cancel(){turn++;pulling=false;handler.removeCallbacksAndMessages(null)}
    fun focus(v:Float?){
        if(v!=null&&closest<=0)return note("Manual focus unavailable")
        cancel()
        request=v?.coerceIn(0f,closest)
        rig.apply(true)
    }
    fun pull(reverse:Boolean){
        val a=mark(if(reverse)"B" else "A")
        val b=mark(if(reverse)"A" else "B")
        if(closest<=0||a==null||b==null||abs(a-b)<.001)return note("Save two different positions on this lens first")
        cancel()
        val k=turn
        val start=SystemClock.elapsedRealtime()
        pulling=true
        fun next(){
            if(turn!=k)return
            val t=(SystemClock.elapsedRealtime()-start)/(time*1000.0)
            val pos=Prism942.progress(t,smooth).toFloat()
            request=a+(b-a)*pos
            if(compensation!=0){
                val f=if(reverse)1-pos else pos
                rig.zoom(1f+abs(compensation)*.01f*if(compensation>0)f else 1f-f)
            }
            pulling=t<1.0
            rig.apply(true)
            if(pulling)handler.postDelayed({next()},55L)
        }
        next()
    }
    fun options(b:CaptureRequestOptions.Builder){
        request?.let{
            b.setCaptureRequestOption(R.CONTROL_AF_MODE,R.CONTROL_AF_MODE_OFF)
            b.setCaptureRequestOption(R.LENS_FOCUS_DISTANCE,it)
        }
        if(stabilization!="Auto"){
            if(eis)b.setCaptureRequestOption(R.CONTROL_VIDEO_STABILIZATION_MODE,
                if(stabilization=="Walk")R.CONTROL_VIDEO_STABILIZATION_MODE_ON else R.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
            if(ois)b.setCaptureRequestOption(R.LENS_OPTICAL_STABILIZATION_MODE,
                if(stabilization=="Handheld")R.LENS_OPTICAL_STABILIZATION_MODE_ON else R.LENS_OPTICAL_STABILIZATION_MODE_OFF)
        }
    }
    fun subject(camera:Camera?,view:PreviewView,x:Float,y:Float){
        if(camera==null)return
        val point=view.meteringPointFactory.createPoint(x,y,.14f)
        val act=FocusMeteringAction.Builder(point,FocusMeteringAction.FLAG_AF).disableAutoCancel().build()
        if(!camera.cameraInfo.isFocusMeteringSupported(act))return note("Tap focus unavailable")
        cancel();request=null;rig.apply(true)
        val result=camera.cameraControl.startFocusAndMetering(act)
        result.addListener({
            if(!rig.a.isDestroyed&&runCatching{!result.get().isFocusSuccessful}.getOrDefault(false))note("Focus unconfirmed. Tap a higher contrast edge.")
        },androidx.core.content.ContextCompat.getMainExecutor(rig.a))
    }
}
