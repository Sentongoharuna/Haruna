package com.sentongoharuna.pulse

import android.app.Activity
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.hardware.camera2.TotalCaptureResult
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Range
import android.widget.Toast
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.Camera
import androidx.core.content.ContextCompat
import java.util.Locale

/** Use Stage 0 readings for this camera only. A cold start reads the same keys on the bound lens. */
internal data class ExposureCapabilities(
    val ae:Boolean, val wb:Boolean, val iso:Range<Int>?, val shutter:Range<Long>?, val maxFrame:Long?,
    val ev:Range<Int>?, val step:Double
) {
    val manual get() = iso!=null && shutter!=null && maxFrame!=null && maxFrame>=shutter.lower
    companion object {
        fun read(info:Camera2CameraInfo):ExposureCapabilities {
            val saved=CameraDeviceProbe.latest?.lens(info.cameraId)?.characteristics
            fun <T:Any> key(k:C.Key<T>):T? = saved?.get(k) ?: info.getCameraCharacteristic(k)
            val manual=key(C.REQUEST_AVAILABLE_CAPABILITIES)?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)==true &&
                key(C.CONTROL_AE_AVAILABLE_MODES)?.contains(R.CONTROL_AE_MODE_OFF)==true &&
                (saved==null || listOf(R.SENSOR_SENSITIVITY,R.SENSOR_EXPOSURE_TIME,R.SENSOR_FRAME_DURATION).all{it in saved.availableCaptureRequestKeys.orEmpty()})
            val step=key(C.CONTROL_AE_COMPENSATION_STEP)?.toDouble() ?: 0.0
            return ExposureCapabilities(key(C.CONTROL_AE_LOCK_AVAILABLE)==true,key(C.CONTROL_AWB_LOCK_AVAILABLE)==true,
                key(C.SENSOR_INFO_SENSITIVITY_RANGE)?.takeIf{manual},key(C.SENSOR_INFO_EXPOSURE_TIME_RANGE)?.takeIf{manual},
                key(C.SENSOR_INFO_MAX_FRAME_DURATION)?.takeIf{manual},
                key(C.CONTROL_AE_COMPENSATION_RANGE)?.takeIf{it.upper>it.lower && step.isFinite() && step>0},step)
        }
    }
}

internal data class SensorSetting(val iso:Int,val shutter:Long,val period:Long) {
    fun apply(b:CaptureRequestOptions.Builder) {
        b.setCaptureRequestOption(R.CONTROL_AE_MODE,R.CONTROL_AE_MODE_OFF)
        b.setCaptureRequestOption(R.SENSOR_SENSITIVITY,iso)
        b.setCaptureRequestOption(R.SENSOR_EXPOSURE_TIME,shutter)
        b.setCaptureRequestOption(R.SENSOR_FRAME_DURATION,period)
    }
    companion object {
        fun fit(c:ExposureCapabilities,iso:Int,shutter:Long,frame:Long,photo:Boolean=false):SensorSetting? {
            if(!c.manual) return null
            val times=requireNotNull(c.shutter)
            val maximum=requireNotNull(c.maxFrame)
            val period=frame.coerceIn(times.lower,maximum)
            val ns=times.clamp(shutter).coerceAtMost(if(photo) maximum else period)
            return SensorSetting(requireNotNull(c.iso).clamp(iso),ns,maxOf(ns,period))
        }
    }
}

/** One owner for the repeating AE, AWB and EV options. State changes run on the main looper.
 * A new bind or Re-meter must see fresh unlocked results before it can hold anything. */
internal class ExposureController(
    private val activity:Activity,
    private val busy:()->Boolean,
    private val changeEv:(Int)->Unit={},
    private val setProgram:((SensorSetting?)->Unit)?=null
) {
    private val handler=Handler(Looper.getMainLooper())
    private var cam:Camera?=null
    var tools:ModeTools?=null
        private set
    var detail:NaturalDetail?=null
        private set
    private var cameraId=""
    private val cameraPage get()=ModeManager.identity(activity,when(activity){
        is DevelopUgandaLiveActivity -> DevelopUgandaCameraPage.LIVE
        is DevelopUgandaCameraActivity -> activity.part10CameraPage()
        else->DevelopUgandaCameraPage.MAIN
    })
    var limits:ExposureCapabilities?=null
        private set
    var frame:ExposureFrame?=null
        private set
    var ev=0
        private set
    var wantAe=true
        private set
    var wantWb=true
        private set
    var held=false
        private set
    var manual=false
        private set
    var fixedWhite=false
        private set
    var warning=""
        private set
    private var explicit:SensorSetting?=null
    private var fallback:SensorSetting?=null
    private var period=33_333_333L
    val framePeriod get()=period
    private var stable=0
    private var after=0L
    private var revision=0
    private var edits=0
    private var pending=false
    private var trace:ExposureTrace?=null
    private var segmentNumber=0
    private var segmentName=""
    private var completedNs=0L
    var recordedNs=0L
        private set
    val betweenSegments get()=trace!=null && segmentName.isEmpty()
    private val rejected="Camera declined the exposure request"
    @Volatile private var generation=0L
    val filming get()=busy() || trace!=null
    val autoPreview get()= !filming && !pending && !wantAe && !manual && !wantWb
    val canSetEv get()=limits?.ev!=null && !manual && fallback==null
    val fresh get()=frame?.takeIf{SystemClock.elapsedRealtime()-it.at in 0..1500}
    fun tell(s:String) {Toast.makeText(activity,s,Toast.LENGTH_SHORT).show()}

    fun detach() {
        if(trace!=null) end()
        generation++
        revision++
        pending=false
        tools=null;detail=null;cam=null;frame=null;limits=null;held=false;stable=0
        explicit=null;fallback=null;manual=false;fixedWhite=false
        warning=""
    }
    fun callback(existing:CameraCaptureSession.CaptureCallback):CameraCaptureSession.CaptureCallback {
        val ticket=generation
        return object:CameraCaptureSession.CaptureCallback(){
            override fun onCaptureCompleted(s:CameraCaptureSession,r:R,f:TotalCaptureResult) {
                if(ticket!=generation) return
                existing.onCaptureCompleted(s,r,f)
                if(r[R.CONTROL_CAPTURE_INTENT]==R.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) return
                val id=s.device.id
                val sample=ExposureFrame.read(r,f)
                handler.post { if(ticket==generation && id==cameraId && cam!=null) accept(sample) }
            }
        }
    }
    fun bind(camera:Camera,fps:Int,still:Boolean=false) {
        cam=camera
        val info=Camera2CameraInfo.from(camera.cameraInfo)
        cameraId=info.cameraId
        limits=runCatching{ExposureCapabilities.read(info)}.getOrNull()
        detail=runCatching{NaturalDetail(activity,info,cameraPage,ModeManager.current(activity,still))}.getOrNull()
        period=1_000_000_000L / (fps.takeIf{it>0} ?: 30)
        val selected=ModeManager.explicit(activity)
        tools=if(selected?.pro==true)CameraDeviceProbe.latest?.lens(cameraId)?.let {ModeTools(activity,cameraPage,selected,it)} else null
        tools?.let {
            explicit=it.manual(limits,period)
            manual=explicit!=null
            fixedWhite=it.fixed
        }
        ev=limits?.ev?.clamp(tools?.ev() ?: ev) ?: 0
        wantAe=true;wantWb=true
        resetMeter()
        submit()
    }
    private fun resetMeter(){
        held=false;stable=0;fallback=null;warning=""
        after=SystemClock.elapsedRealtime()
    }

    // Full profile changes must not erase an active hold. An explicit WB preset needs no AWB.
    fun profile(b:CaptureRequestOptions.Builder,fps:Int,photo:Boolean,manualIso:Int?,manualNs:Long?,preset:Boolean) {
        period=1_000_000_000L / fps.coerceAtLeast(1)
        val next=if(manualIso!=null && manualNs!=null)
            limits?.let{SensorSetting.fit(it,manualIso,manualNs,period,photo)} else null
        val chosen=tools?.manual(limits,period) ?: next
        val white=tools?.fixed==true || preset
        if((chosen!=null)!=manual || (fixedWhite && !white)) resetMeter()
        manual=chosen!=null
        fixedWhite=white
        explicit=chosen
        overlay(b)
    }
    fun overlay(b:CaptureRequestOptions.Builder) {
        detail?.overlay(b)
        val c=limits ?: return
        val fixed=explicit ?: fallback
        tools?.overlay(b)
        fixed?.apply(b)
        if(c.ae) b.setCaptureRequestOption(R.CONTROL_AE_LOCK,fixed==null && wantAe && held)
        if(c.wb) b.setCaptureRequestOption(R.CONTROL_AWB_LOCK,!fixedWhite && wantWb && held)
        if(fixed==null && c.ev!=null) b.setCaptureRequestOption(R.CONTROL_AE_EXPOSURE_COMPENSATION,ev)
    }
    private fun submit(program:Boolean=false) {
        val camera=cam ?: return
        if(warning==rejected) warning=""
        val token=++revision
        val b=CaptureRequestOptions.Builder()
        if(program) b.setCaptureRequestOption(R.CONTROL_AE_MODE,R.CONTROL_AE_MODE_ON)
        overlay(b)
        fun declined() {
            if(revision==token) warning=rejected
        }
        val future=runCatching {Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(b.build())}
            .getOrElse {declined();return}
        future.addListener({
            if(revision==token && runCatching{future.get()}.isFailure && !matchesRequest()) declined()
        },ContextCompat.getMainExecutor(activity))
    }

    private fun matchesRequest():Boolean {
        val f=fresh ?: return false
        val c=limits ?: return false
        val setting=explicit ?: fallback
        val exposure=if(setting!=null) f.requestMode==R.CONTROL_AE_MODE_OFF && f.requestIso==setting.iso &&
            f.requestShutter==setting.shutter && f.requestPeriod==setting.period
            else (!c.ae || f.requestLock==(held && wantAe)) && (c.ev==null || f.requestEv==ev)
        return exposure && (!c.wb || fixedWhite || f.requestWhite==(held && wantWb))
    }

    private fun accept(f:ExposureFrame) {
        val previous=frame
        if(previous?.time!=null && f.time!=null && f.time<=previous.time) return
        frame=f
        if(warning==rejected && matchesRequest()) warning=""
        trace?.append(f,edits,if(segmentName.isBlank()) 0 else segmentNumber)
        if(filming || held || (!wantAe && !wantWb)) return
        val c=limits ?: return
        if(f.at<after || !matchesRequest() || (!manual && (f.manual || f.aeHeld)) || (!fixedWhite && f.wbHeld)) {
            stable=0
            return
        }
        val aeReady=manual || !wantAe || f.ae==F.CONTROL_AE_STATE_CONVERGED || f.ae==F.CONTROL_AE_STATE_FLASH_REQUIRED
        val wbReady=fixedWhite || !wantWb || !c.wb || f.awb==F.CONTROL_AWB_STATE_CONVERGED
        val steady=f.iso!=null && f.shutter!=null && previous?.iso==f.iso && previous?.shutter==f.shutter
        // Some HALs omit 3A state. Wait for repeated stable sensor readings in that case.
        stable=if((aeReady || (f.ae==null && steady)) && (wbReady || f.awb==null)) stable+1 else 0
        if(stable<3 && (f.at-after<2500 || !steady)) return
        if(stable<3) warning="Held steady readings · metering state incomplete"
        if(!c.ae && wantAe && !manual && f.iso!=null && f.shutter!=null)
            fallback=SensorSetting.fit(c,f.iso,f.shutter,f.period ?: period)
        held=true
        submit()
    }

    private fun subjectRequest():androidx.camera.core.FocusMeteringAction? {
        if(filming || pending || manual || limits?.ae!=true)return null
        val host=activity as? DevelopUgandaCameraActivity ?:return null
        val point=host.subjectPoint() ?:return null
        val camera=cam ?:return null
        val metering=androidx.camera.core.FocusMeteringAction.FLAG_AE
        val request=androidx.camera.core.FocusMeteringAction.Builder(point,metering)
            .setAutoCancelDuration(6,java.util.concurrent.TimeUnit.SECONDS).build()
        return request.takeIf{camera.cameraInfo.isFocusMeteringSupported(it)}
    }
    fun canMeterPoint()=runCatching{subjectRequest()!=null}.getOrDefault(false)
    fun meterPoint(){
        val camera=cam ?:return
        val request=subjectRequest() ?:return tell("Subject metering unavailable")
        runCatching{
            val ticket=generation
            val future=camera.cameraControl.startFocusAndMetering(request)
            choose(true,remeter=true)
            // Ignore results already in flight before CameraX applied the new region.
            after=SystemClock.elapsedRealtime()+250
            future.addListener({
                if(ticket==generation && runCatching{future.get()}.isFailure)tell("Subject region not confirmed · check exposure")
            },ContextCompat.getMainExecutor(activity))
            tell("Metering subject · check the lock before recording")
        }.onFailure{tell("Subject metering unavailable")}
    }
    fun choose(lock:Boolean,white:Boolean=lock,remeter:Boolean=false) {
        if(filming || pending) { tell("Exposure stays fixed during recording");return }
        val c=limits ?: return
        if(remeter && manual) { tell("Select automatic exposure to meter again");return }
        val exitManual=manual && !lock
        wantAe=lock;wantWb=white
        val restore=exitManual || fallback!=null
        if(exitManual) { tools?.save(null);manual=false;explicit=null;setProgram?.invoke(null) }
        resetMeter()
        if(!remeter && (lock || white) && !restore && fresh!=null && (c.ae || manual)) held=true
        submit(restore)
    }
    fun whiteBalance(lock:Boolean) {
        if(filming || pending) return
        wantWb=lock
        submit()
    }
    fun manual(setting:SensorSetting) {
        if(filming || pending || limits?.manual!=true) return
        tools?.save(setting)
        manual=true;explicit=setting;fallback=null
        wantAe=true;wantWb=true;held=true
        setProgram?.invoke(setting)
        submit()
    }
    fun previewIso(value:Int) { if(!filming && !held) explicit=explicit?.copy(iso=value) }
    fun setEv(index:Int):Boolean {
        val range=limits?.ev ?: return false
        if(!canSetEv || !range.contains(index) || cam==null) return false
        if(index!=ev) { edits++;tools?.ev(index);ev=index;changeEv(index);submit() }
        return true
    }

    /** Auto is a preview choice. Hold first, then enter the existing recorder start path once. */
    fun beforeRecord(start:()->Unit):Boolean {
        if(pending) return false
        if(!wantAe || !wantWb) {
            if(!wantAe && !manual) resetMeter()
            wantAe=true;wantWb=true
            submit()
        }
        fun ready():Boolean {
            val f=fresh ?: return false
            val c=limits ?: return false
            if(!held || !matchesRequest()) return false
            val aeReady=if(explicit!=null || fallback!=null) f.manual else !c.ae || f.aeHeld
            return aeReady && (!c.wb || fixedWhite || f.wbHeld)
        }
        if(ready()) return true
        val ticket=generation
        val until=SystemClock.elapsedRealtime()+5000
        pending=true
        fun awaitHold() {
            if(ticket!=generation) return
            if(activity.isFinishing || activity.isDestroyed || busy()) {pending=false;return}
            if(ready()) {pending=false;start();return}
            if(SystemClock.elapsedRealtime()>=until) {
                pending=false
                if(betweenSegments) end()
                tell("Hold unconfirmed · check exposure and tap Re-meter")
                return
            }
            handler.postDelayed({awaitHold()},60L)
        }
        handler.postDelayed({awaitHold()},60L)
        return false
    }

    // A protected take may contain several MP4s. Keep one clock and mark restart
    // intervals as segment 0 so those samples are never counted as encoded frames.
    fun begin(name:String,root:String=name) {
        if(trace==null) {
            edits=0;segmentNumber=0;completedNs=0L;recordedNs=0L
            trace=ExposureTrace(activity.applicationContext,root,cameraId)
            PhotoWidget.recording(activity,true);ModeFaces.recording(activity,cameraPage,true)
        }
        segmentNumber++
        segmentName=name
    }
    fun progress(ns:Long) {recordedNs=completedNs+ns}
    fun end(duration:Long=0,failed:Boolean=true,continuing:Boolean=false) {
        val log=trace ?: return
        if(segmentName.isNotEmpty()) {
            log.segment(segmentNumber,segmentName,duration)
            completedNs+=duration
            recordedNs=completedNs
            segmentName=""
        }
        if(!failed && continuing) return
        log.close(completedNs,failed)
        PhotoWidget.recording(activity,false);ModeFaces.recording(activity,cameraPage,false)
        trace=null
    }
    fun badge():String {
        val f=fresh ?: return "AE —   ·   AF —"
        val c=limits ?: return "AE unavailable"
        val ae=when {
            f.manual -> if(fallback!=null) "ISO held" else "Manual"
            f.aeHeld -> "AE locked"
            !c.ae && !c.manual -> "AE auto only"
            !wantAe -> "AE auto"
            held -> "AE sent"
            else -> "Metering"
        }
        val wb=when {
            fixedWhite -> "WB preset"
            f.wbHeld -> "WB locked"
            !c.wb -> "WB auto only"
            held && wantWb -> "WB sent"
            else -> "WB auto"
        }
        return "$ae   ·   ${f.focus}   ·   $wb"
    }
    fun readings():String {
        val f=fresh ?: return "Waiting for camera readings"
        val iso=f.iso?.let{"ISO $it"} ?: "ISO —"
        val speed=f.shutter?.let{String.format(Locale.US,"%.2f ms",it/1e6)} ?: "Shutter —"
        val value=f.ev?.takeIf { !f.manual && limits?.ev!=null }?.let{String.format(Locale.US,"   ·   %+.2f EV",it*(limits?.step ?: 0.0))}.orEmpty()
        val note=when {
            filming && held && !f.manual && limits?.ae==true && !f.aeHeld -> "Exposure lock lost"
            trace?.error==true -> "Log interrupted · check storage"
            warning.isNotEmpty() -> warning
            else -> ""
        }
        return badge()+"\n"+iso+"   ·   "+speed+value+if(note.isEmpty()) "" else "\n"+note
    }
}
