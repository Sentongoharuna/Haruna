package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.util.Range
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import kotlin.math.abs
import kotlin.math.roundToInt

/** The limit is measured against the original meter reading, never the last preset. */
internal enum class GainBudget(val label:String, private val factor:Int) {
    FULL("Off",0), TWO("2× ISO",2), FOUR("4× ISO",4);
    fun ceiling(iso:Int,range:Range<Int>)=if(factor==0)range.upper else
        (iso.toLong()*factor).coerceIn(range.lower.toLong(),range.upper.toLong()).toInt()
}

/** A one-shot suggestion from the displayed picture. No loop writes exposure. */
internal fun highlightSteps(sample:HighlightMap.Reading,step:Double):Int {
    if(sample.count<=0 || !step.isFinite() || step<=0.0)return 0
    val fraction=sample.bright.toDouble()/sample.count
    val channel=sample.channel.toDouble()/sample.count
    val stops=when {
        fraction>=0.05 -> 1.0
        fraction>=0.01 -> 2.0/3
        fraction>=0.001 || channel>=0.01 -> 1.0/3
        else -> return 0
    }
    return (stops/step).roundToInt().coerceAtLeast(1)
}

/** Bind-scoped. Never save a subject distance for the next lens or session. */
internal class StillFocus(private val maximum:Float?) {
    private var lastFrame=-1L
    private var lastAt=0L
    private var physical:String?=null
    private var first:Float?=null
    private var count=0
    var candidate:Float?=null
        private set
    var held:Float?=null
        private set
    val supported get()=maximum!=null
    private fun near(a:Float,b:Float)=abs(a-b)<=maxOf(.025f,a*.02f)
    private fun reset(){first=null;count=0;candidate=null}
    fun observe(f:ExposureFrame){
        if(maximum==null || held!=null || f.n<=lastFrame)return
        if(physical!=f.lens || f.at-lastAt !in 0L..400L)reset()
        lastFrame=f.n
        lastAt=f.at
        physical=f.lens
        val d=f.diopters
        if(d==null || !d.isFinite() || d !in 0f..maximum || f.afMode==null || f.afMode==F.CONTROL_AF_MODE_OFF ||
            f.lensState==F.LENS_STATE_MOVING ||
            (f.af!=F.CONTROL_AF_STATE_PASSIVE_FOCUSED && f.af!=F.CONTROL_AF_STATE_FOCUSED_LOCKED)){
            reset()
            return
        }
        if(first?.let{near(it,d)}!=true){reset();first=d}
        if(++count>=3)candidate=d
    }
    fun take(f:ExposureFrame):Boolean {
        val d=candidate ?: return false
        if(f.n!=lastFrame || f.lens!=physical)return false
        held=d
        reset()
        return true
    }
    fun changedLens(f:ExposureFrame)=held!=null && f.lens!=null && f.lens!=physical
    fun release(){held=null;reset()}
    fun overlay(b:CaptureRequestOptions.Builder){
        val d=held ?: return
        b.setCaptureRequestOption(R.CONTROL_AF_MODE,R.CONTROL_AF_MODE_OFF)
        b.setCaptureRequestOption(R.LENS_FOCUS_DISTANCE,d)
    }
    fun confirmed(f:ExposureFrame?):Boolean {
        val d=held ?: return false
        return f!=null && f.lens==physical && f.afMode==F.CONTROL_AF_MODE_OFF &&
            f.lensState!=F.LENS_STATE_MOVING && f.diopters?.let{near(d,it)}==true
    }
    companion object {
        fun read(i:Camera2CameraInfo):StillFocus {
            val c=CameraDeviceProbe.latest?.lens(i.cameraId)?.characteristics
            if(c!=null && !c.availableCaptureRequestKeys.orEmpty().containsAll(listOf(R.CONTROL_AF_MODE,R.LENS_FOCUS_DISTANCE)))
                return StillFocus(null)
            val limit=i.getCameraCharacteristic(C.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            return StillFocus(limit?.takeIf {it.isFinite() && it>0f &&
                i.getCameraCharacteristic(C.REQUEST_AVAILABLE_CAPABILITIES)?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)==true &&
                i.getCameraCharacteristic(C.CONTROL_AF_AVAILABLE_MODES)?.contains(R.CONTROL_AF_MODE_OFF)==true})
        }
    }
}
