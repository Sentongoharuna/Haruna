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
import java.lang.ref.WeakReference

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
    private var mode=ShootMode.VIDEO
    private val pan=PanSample(activity)
    private var targetNs=10_000_000L
    val tracksManually get()=pinned || tools?.manualFocus==true || main?.detailOverrides()?.focus!=null
    private val focusStart=StartFocus()
    private var street=StreetDetail()
    private var startGyro:Long?=null
    private fun motionTarget(iso:Int,ns:Long,gyro:Long):Long{
        val prior=baseSettings?.target(iso,gyro) ?: motion.limitNs
        // HD and Full HD keep AE lock for a steady start. Switch to manual
        // shutter only on a measured pan, as in the original Live recorder.
        if(movingOnly && gyro>=10_000_000L)return motion.limitNs
        val standard=if(mode==ShootMode.VIDEO)street.target(iso,ns,gyro,prior) else prior
        if(!pan46 || operatorHold29 || manual || !automaticMotion)return standard
        return Indoor46.pan(standard,iso,ns,gyro)
    }
    private var baseSettings:ClearBase?=null
    private var automaticMotion=false
    private var movingOnly=false
    private var colour=Colour29.off
    private val settle29=Settle29()
    private var initialHold29=false
    private var operatorHold29=false
    val protected53 get()=manual || operatorHold29
    private var heldAt29=0L
    private var meteredBoost29:Int?=null
    private var lastRetry29=-10000L
    private var continuous29=false
    private var lastTap29=-10000L
    fun touched29(){lastTap29=SystemClock.elapsedRealtime()}
    private fun retry29(f:ExposureFrame){
        if(!continuous29 || !colour.enabled || !colour.focus || !street.retry || !focusStart.missedRepeatedly ||
           !filming || betweenSegments || manual || pinned || otherFocus || f.at-lastTap29<2500L ||
           f.at-lastRetry29<(if(street.speed>=2)3200L else 4500L) || f.lensState==F.LENS_STATE_MOVING)return
        lastRetry29=f.at
        street.recover(cam)
    }
    private var gainInherited=true
    private val samplePan get()=motion==MotionExposure.NIGHT || (automaticMotion && motion==MotionExposure.MOTION)
    private fun watchMotion(){pan.watch(samplePan && !mode.still && !manual && !filming && cam!=null)}
    private var inheritedMotion=MotionExposure.BALANCED
    private var antiBand46=false
    private var pan46=false
    private var stableRate:Range<Int>?=null
    var motion=MotionExposure.BALANCED
        private set
    private data class Baseline(val iso:Int,val time:Long,val ev:Int)
    private var base:Baseline?=null
    private var shutterPlan:SensorSetting?=null
    private val fixedSensor get()=explicit ?: shutterPlan ?: fallback
    var mixed:MixedLens?=null
        private set

    /** Keep the same session and exposure pair while changing only image processing. */
    fun setMixed(value:MixedLook):Boolean{
        val camera=cam ?:return false
        val lens=mixed ?:return false
        if(!steadyAvailable)return false
        val old=lens.look
        if(value==old)return true
        val control=Camera2CameraControl.from(camera.cameraControl)
        val current=control.getCaptureRequestOptions()
        val saved=androidx.camera.core.impl.MutableOptionsBundle.from(current)
        val was=lens.effective(old)
        val next=lens.effective(value)
        fun remove(k:R.Key<*>) {
            saved.listOptions().firstOrNull{it.token==k}?.let{saved.removeOption(it)}
        }
        // Camera2CameraControl returns the existing entries with override priority.
        // Replace the owned keys atomically so an older HQ mode cannot mask the new curve.
        if(was.graded || next.graded){
            if(!was.graded)lens.previousMode=current.getCaptureRequestOption(R.TONEMAP_MODE)
            remove(R.TONEMAP_MODE)
            remove(R.TONEMAP_CURVE)
        }
        if(was.clean || next.clean)remove(R.NOISE_REDUCTION_MODE)
        if(was.optical || next.optical){
            remove(R.LENS_OPTICAL_STABILIZATION_MODE)
            remove(R.CONTROL_VIDEO_STABILIZATION_MODE)
        }
        val b=CaptureRequestOptions.Builder.from(saved)
        if(was.graded && !next.graded){
            lens.previousMode?.takeIf { it==R.TONEMAP_MODE_FAST || it==R.TONEMAP_MODE_HIGH_QUALITY }
                ?.let { b.setCaptureRequestOption(R.TONEMAP_MODE,it) }
        }
        if(was.optical && !next.optical){
            (activity as? DevelopUgandaCameraActivity)?.restoreStabilisation(b)
            (activity as? DevelopUgandaLiveActivity)?.restoreStabilisation(b)
        }
        val token=++revision
        lens.set(value)
        val request=runCatching {
            overlay(b)
            val options=b.build()
            if(next.graded)check(options.getCaptureRequestOption(R.TONEMAP_MODE)==R.TONEMAP_MODE_CONTRAST_CURVE)
            if(next.clean)check(options.getCaptureRequestOption(R.NOISE_REDUCTION_MODE)==R.NOISE_REDUCTION_MODE_FAST)
            control.setCaptureRequestOptions(options)
        }.getOrElse {lens.set(old);return false}
        request.addListener({
            if(token==revision && mixed===lens && runCatching{request.get()}.isFailure && !filming){
                lens.set(old)
                runCatching {control.setCaptureRequestOptions(current)}
                tell("Camera declined the change · previous settings restored")
            }
        },ContextCompat.getMainExecutor(activity))
        return true
    }
    var focus=StillFocus(null)
        private set
    val pinned get()=focus.held!=null
    private val main get()=activity as? DevelopUgandaCameraActivity
    val otherFocus get()=tools?.manualFocus==true || main?.detailOverrides()?.focus!=null ||
        main?.v255FocusPullEnabled()==true || (main?.v255SubjectTrackingMode() ?: "OFF")!="OFF"
    val steadyAvailable get()=cam!=null && !mode.still && !filming && !pending
    val canPin get()=steadyAvailable && !otherFocus && focus.candidate!=null && fresh?.let {
        SystemClock.elapsedRealtime()-it.at in 0L..400L
    }==true
    fun holdFocus():Boolean {
        if(!canPin || !focus.take(fresh ?:return false))return false
        submit()
        return true
    }
    fun resumeFocus():Boolean {
        val camera=cam ?:return false
        if(!steadyAvailable || !pinned)return false
        val control=Camera2CameraControl.from(camera.cameraControl)
        val saved=androidx.camera.core.impl.MutableOptionsBundle.from(control.getCaptureRequestOptions())
        // Release only the two entries we own. Retain tone curves, locked
        // exposure, white balance, stabilisation and app-specific controls.
        for(key in listOf(R.CONTROL_AF_MODE,R.LENS_FOCUS_DISTANCE))
            saved.listOptions().firstOrNull {it.token==key}?.let { saved.removeOption(it) }
        focus.release()
        val options=CaptureRequestOptions.Builder.from(saved)
        overlay(options)
        val ticket=++revision
        val future=control.setCaptureRequestOptions(options.build())
        camera.cameraControl.cancelFocusAndMetering()
        future.addListener({
            if(ticket==revision && runCatching {future.get()}.isFailure)tell("Check autofocus before recording")
        },ContextCompat.getMainExecutor(activity))
        return true
    }
    private val gainKey get()="steady6.$cameraPage.$mode.$cameraId.gain"
    var gain=GainBudget.FULL
        private set
    val budgetLimit get()=base?.let {shot->limits?.iso?.let{gain.ceiling(shot.iso,it)}}
    val planned get()=shutterPlan
    fun setGain(value:GainBudget):Boolean{
        if(!steadyAvailable || !motionReady)return false
        gain=value
        val edit=WorkflowSetup.prefs(activity).edit()
        gainInherited=false
        edit.putString(gainKey,value.name)
        edit.apply()
        if(shutterPlan!=null){makePlan();submit()}
        return true
    }
    fun setFilter(enabled:Boolean):Boolean{
        val filter=detail ?:return false
        if(!steadyAvailable || !filter.fastAvailable)return false
        filter.fast(enabled)
        submit()
        return true
    }
    val motionReady get()=cam!=null && !manual && !filming && !pending && limits?.manual==true
    val canEditDetail get()=cam!=null && !filming && !pending && detail!=null
    fun setDetail(edge:Boolean?=null,texture:Boolean?=null,reset:Boolean=false):Boolean{
        val profile=detail ?:return false
        if(!canEditDetail)return false
        if(reset){
            profile.sharpen(null)
            profile.restoreTexture()
        }else if(edge!=null && profile.canTuneEdge)profile.sharpen(edge)
        else if(texture!=null && profile.canTuneTexture && mixed?.look?.clean!=true)profile.choose(texture)
        else return false
        profile.prepare(shutterPlan?.iso ?: base?.iso,motion==MotionExposure.NIGHT && !manual)
        submit()
        return true
    }
    fun restoreMotion():Boolean{
        if(!motionReady)return false
        MotionExposure.clear(activity,cameraPage,mode,cameraId)
        automaticMotion=inheritedMotion==MotionExposure.MOTION
        return applyMotion(inheritedMotion)
    }
    fun setMotion(value:MotionExposure):Boolean {
        if(!motionReady || !value.available(limits))return false
        MotionExposure.save(activity,cameraPage,mode,cameraId,value)
        automaticMotion=false
        return applyMotion(value)
    }
    private fun applyMotion(value:MotionExposure):Boolean{
        if(motion==value){watchMotion();if(held && base!=null){targetNs=value.limitNs;makePlan();submit()};return true}
        motion=value
        targetNs=value.limitNs
        watchMotion()
        // Reuse the last measured subject. Switching between presets must
        // never multiply ISO or a highlight adjustment a second time.
        if(held && wantAe && base!=null && limits?.ae==true && motion!=MotionExposure.BALANCED){
            val previous=shutterPlan
            makePlan()
            submit(previous!=null && shutterPlan==null)
        } else if(wantAe)choose(true,remeter=true)
        return true
    }
    private fun makePlan(){
        shutterPlan=null
        detail?.prepare(base?.iso,motion==MotionExposure.NIGHT && !manual)
        val c=limits ?:return
        val shot=base ?:return
        if(manual || motion==MotionExposure.BALANCED || !wantAe)return
        // If Record was pressed before metering completed, use the first
        // stable exposure with the same pre-record gyro reading.
        if(automaticMotion && !filming && startGyro!=null){
            targetNs=motionTarget(shot.iso,shot.time,requireNotNull(startGyro))
        }
        if(automaticMotion && colour.usePhone(shot.iso,shot.time,startGyro,
            (main?.mixedSdr() ?: (activity as? DevelopUgandaLiveActivity)?.mixedSdr())==false,meteredBoost29))return
        if(automaticMotion && movingOnly && targetNs==motion.limitNs)return
        val budget=if(automaticMotion && gainInherited && shot.iso>=400)GainBudget.TWO else gain
        shutterPlan=motion.plan(c,shot.iso,shot.time,period,(ev-shot.ev)*c.step,budget,targetNs)
        if(automaticMotion && colour.enabled && colour.match){
            // Decline gain-limited or marginal adjustments. Leave the metered pair untouched.
            shutterPlan=shutterPlan?.takeIf { pair->
                pair.shutter<shot.time && pair.iso<=maxOf(640,shot.iso) &&
                    pair.iso.toDouble()*pair.shutter>=shot.iso.toDouble()*shot.time*.97
            }
        }
        detail?.prepare(shutterPlan?.iso ?: shot.iso,motion==MotionExposure.NIGHT)
    }
    fun motionReading():String{
        if(manual)return "Manual ISO and shutter take priority"
        if(!motion.available(limits))return "Manual sensor unavailable"
        if(motion==MotionExposure.BALANCED)return motion.title+"  ·  "+motion.describe()
        val f=fresh
        val planned=shutterPlan
        val status=when{
            !wantAe->"Auto preview · lock to apply"
            !held->"Metering"
            planned==null && automaticMotion && colour.enabled && colour.match->"Phone exposure held"
            planned==null->"No sensor pair · regular hold"
            f==null || !f.manual || !matchesRequest()->"Waiting for sensor"
            f.shutter==null->"Shutter unknown"
            f.shutter>targetNs*1.03 && gain!=GainBudget.FULL &&
                planned.iso>=(budgetLimit ?: Int.MAX_VALUE)->"ISO limit · slower shutter"
            f.shutter>targetNs*1.03->"Target missed · add light"
            else->"Target met"
        }
        val target=if(motion==MotionExposure.NIGHT || automaticMotion)"  ·  1/"+(1_000_000_000L/targetNs)+" s" else ""
        return motion.title+target+"  ·  "+status
    }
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
        pan.watch(false)
        focus=StillFocus(null)
        mixed=null
        tools=null;detail=null;cam=null;frame=null;limits=null;held=false;stable=0
        explicit=null;fallback=null;shutterPlan=null;base=null;manual=false;fixedWhite=false
        warning=""
    }
    @Volatile var skew43:Float?=null
    @Volatile var dioptres42:Float?=null
        private set
    // CameraX can keep its last repeating request after unbind. Both the
    // controller and the delegate are fields of the active camera Activity.
    // The session must not own either of them once that Activity is gone.
    fun callback(existing: CameraCaptureSession.CaptureCallback): CameraCaptureSession.CaptureCallback =
        SessionBridge(this, existing, generation)

    private class SessionBridge(
        owner: ExposureController,
        delegate: CameraCaptureSession.CaptureCallback,
        private val ticket: Long
    ) : CameraCaptureSession.CaptureCallback() {
        private val controller = WeakReference(owner)
        private val downstream = WeakReference(delegate)

        override fun onCaptureCompleted(s: CameraCaptureSession, r: R, f: TotalCaptureResult) {
            val active = controller.get() ?: return
            if (ticket != active.generation) return
            downstream.get()?.onCaptureCompleted(s, r, f)
            if (r[R.CONTROL_CAPTURE_INTENT] == R.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) return
            val id = s.device.id
            active.skew43 = f[F.SENSOR_ROLLING_SHUTTER_SKEW]?.let { it / 1e9f }
            active.dioptres42 = f[F.LENS_FOCUS_DISTANCE]
            EngineTrace.readout(f)
            val sample = ExposureFrame.read(r, f)
            active.handler.post {
                val current = controller.get() ?: return@post
                if (ticket == current.generation && id == current.cameraId && current.cam != null) {
                    current.accept(sample)
                }
            }
        }
    }

    fun bind(camera:Camera,fps:Int,still:Boolean=false,videoSize:android.util.Size?=null) {
        dioptres42=null
        cam=camera
        val info=Camera2CameraInfo.from(camera.cameraInfo)
        cameraId=info.cameraId
        limits=runCatching{ExposureCapabilities.read(info)}.getOrNull()
        mode=ModeManager.current(activity,still)
        focus=runCatching{StillFocus.read(info)}.getOrElse{StillFocus(null)}
        val savedGain=WorkflowSetup.prefs(activity).getString(gainKey,null)
        gain=GainBudget.entries.firstOrNull{!mode.still && it.name==savedGain} ?:GainBudget.FULL
        val shortSide=videoSize?.let { minOf(it.width,it.height) } ?:0
        focusStart.reset()
        val defaults=ClearBase.read(activity,cameraPage)
        baseSettings=defaults
        street=StreetDetail.read(activity,cameraPage)
        startGyro=null
        gainInherited=savedGain==null
        val basePreset=MotionExposure.defaultFor(mode,shortSide,fps)
        inheritedMotion=defaults.motionPreset(mode,shortSide,fps,basePreset)
            .takeIf{it.available(limits)} ?: MotionExposure.BALANCED
        motion=MotionExposure.read(activity,cameraPage,mode,cameraId,inheritedMotion)
            .takeIf {it.available(limits)} ?: MotionExposure.BALANCED
        colour=if(mode==ShootMode.VIDEO)Colour29.video(activity,cameraPage) else Colour29.off
        continuous29=runCatching{info.getCameraCharacteristic(C.CONTROL_AF_AVAILABLE_MODES)
            ?.contains(R.CONTROL_AF_MODE_CONTINUOUS_VIDEO)==true}.getOrDefault(false)
        operatorHold29=false
        initialHold29=colour.enabled && colour.refresh
        lastRetry29=-10000L;lastTap29=-10000L
        movingOnly=shortSide<2160
        automaticMotion=motion==MotionExposure.MOTION && !MotionExposure.saved(activity,cameraPage,mode,cameraId)
        targetNs=motion.limitNs
        // Request only advertised fixed rates on supported streams.
        val video46=!still && mode==ShootMode.VIDEO
        antiBand46=video46 && Studio41.on(activity,cameraPage,104) &&
            info.getCameraCharacteristic(C.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES)?.contains(R.CONTROL_AE_ANTIBANDING_MODE_50HZ)==true
        pan46=video46 && Studio41.on(activity,cameraPage,105)
        val full46=video46 && shortSide in 1080..2159 && fps==30 && Studio41.on(activity,cameraPage,103)
        stableRate=if(!still && (fps==30 || fps==60) && (shortSide>=2160 || full46))
            info.getCameraCharacteristic(C.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                ?.firstOrNull{it.lower==fps && it.upper==fps} else null
        detail=runCatching{NaturalDetail(activity,info,cameraPage,mode)}.getOrNull()
        mixed=if(mode.still)null else runCatching{MixedLens(activity,this,info,cameraPage,mode)}.getOrNull()
        period=1_000_000_000L / (fps.takeIf{it>0} ?: 30)
        val selected=ModeManager.explicit(activity)
        tools=if(selected?.pro==true)CameraDeviceProbe.latest?.lens(cameraId)?.let {ModeTools(activity,cameraPage,selected,it)} else null
        tools?.let {
            explicit=it.manual(limits,period)
            manual=explicit!=null
            fixedWhite=it.fixed
        }
        if(tools==null && !manual && Studio41.on(activity,cameraPage,14)){
            val m=Detail28.prefs(activity,cameraPage).getString("manual41",null)?.split("|")
            if(m!=null && m.size==4 && m[0]==cameraId && m[1]==mode.name){
                val iso=m[2].toIntOrNull();val ns=m[3].toLongOrNull()
                if(iso!=null && ns!=null)limits?.let{SensorSetting.fit(it,iso,ns,period,still)}?.let{
                    if(it.iso==iso && it.shutter==ns){explicit=it;manual=true;setProgram?.invoke(it)}
                }
            }
        }
        ev=limits?.ev?.clamp(tools?.ev() ?: ev) ?: 0
        wantAe=true;wantWb=true
        watchMotion()
        resetMeter()
        submit()
    }
    private fun resetMeter(){
        held=false;stable=0;fallback=null;base=null;shutterPlan=null;warning=""
        settle29.reset()
        meteredBoost29=null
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
        watchMotion()
        overlay(b)
    }
    fun overlay(b:CaptureRequestOptions.Builder) {
        detail?.overlay(b)
        stableRate?.let { b.setCaptureRequestOption(R.CONTROL_AE_TARGET_FPS_RANGE,it) }
        val c=limits ?: return
        val fixed=fixedSensor
        tools?.overlay(b)
        mixed?.overlay(b)
        if(otherFocus && pinned)focus.release()
        focus.overlay(b)
        fixed?.apply(b)
        if(antiBand46 && fixed==null && !manual && !operatorHold29)
            b.setCaptureRequestOption(R.CONTROL_AE_ANTIBANDING_MODE,R.CONTROL_AE_ANTIBANDING_MODE_50HZ)
        if(c.ae) b.setCaptureRequestOption(R.CONTROL_AE_LOCK,fixed==null && wantAe && held)
        if(c.wb) b.setCaptureRequestOption(R.CONTROL_AWB_LOCK,!fixedWhite && wantWb && held)
        if(fixed==null && c.ev!=null) b.setCaptureRequestOption(R.CONTROL_AE_EXPOSURE_COMPENSATION,ev)
    }
    fun previewOptics(){
        if(cam==null || filming || pending)return
        fixedWhite=tools?.fixed==true
        submit()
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
        val setting=fixedSensor
        val exposure=if(setting!=null) f.requestMode==R.CONTROL_AE_MODE_OFF && f.requestIso==setting.iso &&
            f.requestShutter==setting.shutter && f.requestPeriod==setting.period
            else (!c.ae || f.requestLock==(held && wantAe)) && (c.ev==null || f.requestEv==ev)
        return exposure && (!c.wb || fixedWhite || f.requestWhite==(held && wantWb))
    }

    private fun accept(f:ExposureFrame) {
        val previous=frame
        if(previous?.time!=null && f.time!=null && f.time<=previous.time) return
        frame=f
        // A logical camera can hand over to a different physical lens without a rebind.
        if(steadyAvailable && focus.changedLens(f)){
            resumeFocus()
            tell("Lens changed · focus hold released")
        }
        if(!mode.still){focus.observe(f);focusStart.observe(f);retry29(f)}
        if(warning==rejected && matchesRequest()) warning=""
        trace?.append(f,edits,if(segmentName.isBlank()) 0 else segmentNumber)
        if(filming || held || (!wantAe && !wantWb)) return
        val c=limits ?: return
        if(f.at<after || !matchesRequest() || (!manual && (f.manual || f.aeHeld)) || (!fixedWhite && f.wbHeld)) {
            stable=0;settle29.reset()
            return
        }
        val aeReady=manual || !wantAe || f.ae==F.CONTROL_AE_STATE_CONVERGED || f.ae==F.CONTROL_AE_STATE_FLASH_REQUIRED
        val wbReady=fixedWhite || !wantWb || !c.wb || f.awb==F.CONTROL_AWB_STATE_CONVERGED
        val steady=f.iso!=null && f.shutter!=null && previous?.iso==f.iso && previous?.shutter==f.shutter
        // Some HALs omit 3A state. Wait for repeated stable sensor readings in that case.
        stable=if((aeReady || (f.ae==null && steady)) && (wbReady || f.awb==null)) stable+1 else 0
        if(colour.enabled && colour.settle && !manual) {
            val settled=settle29.observe(f.at,f.lens,stable>0,f.iso,f.shutter,
                if(wantWb && !fixedWhite)f.red29 else null,if(wantWb && !fixedWhite)f.blue29 else null)
            if(!settled || f.at-after<420L){
                // A device with missing metadata can use a stable exposure after a delay.
                if(f.at-after<2650L || !steady || (wantWb && !fixedWhite && c.wb &&
                    f.awb==F.CONTROL_AWB_STATE_SEARCHING))return
                warning="Metering incomplete · check colour"
            }
        }else{
            if(stable<3 && (f.at-after<2500 || !steady))return
            if(stable<3) warning="Held steady readings · metering state incomplete"
        }
        heldAt29=f.at
        meteredBoost29=f.boost29
        if(wantAe && !manual && f.iso!=null && f.shutter!=null){
            base=Baseline(f.iso,f.shutter,ev)
            makePlan()
            if(!c.ae)fallback=SensorSetting.fit(c,f.iso,f.shutter,f.period ?: period)
        }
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
    fun meterAt40(px:Float,py:Float,preview:android.view.View,focusToo:Boolean):Boolean {
        val camera=cam ?:return false
        if(preview !is androidx.camera.view.PreviewView || preview.width<2 || preview.height<2 ||
            manual || filming || pending || limits?.ae!=true || !steadyAvailable)return false
        return runCatching {
            val point=preview.meteringPointFactory.createPoint(px*preview.width,py*preview.height,.19f)
            val af=focusToo && !tracksManually && !otherFocus
            val flags=androidx.camera.core.FocusMeteringAction.FLAG_AE or
                (if(af)androidx.camera.core.FocusMeteringAction.FLAG_AF else 0)
            val request=androidx.camera.core.FocusMeteringAction.Builder(point,flags)
                .setAutoCancelDuration(5,java.util.concurrent.TimeUnit.SECONDS).build()
            if(!camera.cameraInfo.isFocusMeteringSupported(request))return false
            val token=generation
            val result=camera.cameraControl.startFocusAndMetering(request)
            choose(true,wantWb,true)
            after=SystemClock.elapsedRealtime()+250
            result.addListener({
                if(generation==token && runCatching{result.get()}.isFailure)tell("Region unavailable · check the exposure reading")
            },ContextCompat.getMainExecutor(activity))
            true
        }.getOrDefault(false)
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
        operatorHold29=lock
        initialHold29=false
        val exitManual=manual && !lock
        wantAe=lock;wantWb=white
        val restore=exitManual || fallback!=null || shutterPlan!=null
        if(exitManual) { Detail28.prefs(activity,cameraPage).edit().remove("manual41").apply();tools?.save(null);manual=false;explicit=null;setProgram?.invoke(null) }
        watchMotion()
        resetMeter()
        val f=fresh
        if(!remeter && (lock || white) && !restore && f!=null && (c.ae || manual)){
            if(lock && !manual && f.iso!=null && f.shutter!=null && !f.manual){
                base=Baseline(f.iso,f.shutter,ev)
                makePlan()
            }
            held=true
        }
        submit(restore)
    }
    fun whiteBalance(lock:Boolean) {
        if(filming || pending) return
        initialHold29=false;operatorHold29=lock
        wantWb=lock
        submit()
    }
    fun manual(setting:SensorSetting) {
        if(filming || pending || limits?.manual!=true) return
        initialHold29=false
        if(Studio41.on(activity,cameraPage,14))Detail28.prefs(activity,cameraPage).edit()
            .putString("manual41",listOf(cameraId,mode.name,setting.iso,setting.shutter).joinToString("|")).apply()
        tools?.save(setting)
        manual=true;watchMotion();explicit=setting;fallback=null;shutterPlan=null;base=null
        wantAe=true;wantWb=true;held=true
        setProgram?.invoke(setting)
        submit()
    }
    fun previewIso(value:Int,continuous:Boolean=false) { if(continuous || !filming && !held) explicit=explicit?.copy(iso=value) }
    fun setEv(index:Int):Boolean {
        val range=limits?.ev ?: return false
        if(!canSetEv || !range.contains(index) || cam==null) return false
        if(index!=ev) {
            initialHold29=false;operatorHold29=true
            edits++;tools?.ev(index);ev=index;changeEv(index)
            if(shutterPlan!=null)makePlan()
            else if(!manual)base=null
            submit()
        }
        return true
    }

    /** Auto is a preview choice. Hold first, then enter the existing recorder start path once. */
    fun beforeRecord(start:()->Unit):Boolean {
        if(pending) return false
        if(initialHold29 && !filming && !betweenSegments && !manual && !fixedWhite && held &&
            wantAe && wantWb && SystemClock.elapsedRealtime()-heldAt29>=1800L){
            // Refresh only the automatic preview lock. Never override an operator hold.
            choose(true,remeter=true)
            operatorHold29=false
        }
        // Sample once, just before recording. Never re-sample on a continuation,
        // an EV edit, or while waiting for the camera to acknowledge the request.
        if(!manual && !filming && !betweenSegments && samplePan){
            val gyro=pan.target()
            startGyro=gyro
            val target=if(automaticMotion)base?.let{motionTarget(it.iso,it.time,gyro)} ?: motion.limitNs else gyro
            if(targetNs!=target || (automaticMotion && colour.enabled && colour.match && base!=null)){
                targetNs=target
                if(wantAe && held && base!=null){
                    val previous=shutterPlan
                    makePlan()
                    if(previous!=shutterPlan)submit(previous!=null && shutterPlan==null)
                }
            }
        }
        if(!wantAe || !wantWb) {
            if(!wantAe && !manual) resetMeter()
            wantAe=true;wantWb=true
            submit()
        }
        // A just-tapped lens can still be scanning when the exposure lock completes.
        // Retry only a sustained failure of passive continuous video AF.
        // Never take over touch focus, locked focus, tracking or a manual lens.
        val settle=baseSettings?.settle==true
        val retry=settle && mode==ShootMode.VIDEO && !manual && !filming && !betweenSegments &&
            continuous29 && SystemClock.elapsedRealtime()-lastTap29>=2500L && (!colour.enabled || colour.focus) &&
            !pinned && !otherFocus && focusStart.missedRepeatedly && fresh!=null && street.recover(cam)
        val focusUntil=SystemClock.elapsedRealtime()+if(retry)920L else if(settle)520L else 340L
        fun ready():Boolean {
            val f=fresh ?: return false
            val c=limits ?: return false
            if(!held || !matchesRequest()) return false
            if(pinned && !focus.confirmed(f))return false
            if(!pinned && !otherFocus && !betweenSegments && SystemClock.elapsedRealtime()<focusUntil &&
                (if(settle)focusStart.waiting(f) else SubjectFocus.inTransit(f.afMode,f.af,f.lensState)))return false
            val aeReady=if(fixedSensor!=null) f.manual else !c.ae || f.aeHeld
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
                startGyro=null
                if(betweenSegments) end()
                tell(if(pinned && !focus.confirmed(fresh))"Focus hold unconfirmed · release it in Steady capture"
                    else "Hold unconfirmed · check exposure and tap Re-meter")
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
        startGyro=null
        pan.watch(false)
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
        if(!failed && colour.enabled && colour.refresh && !operatorHold29)initialHold29=true
        watchMotion()
    }
    fun badge():String {
        val f=fresh ?: return "AE —   ·   AF —"
        val c=limits ?: return "AE unavailable"
        val ae=when {
            f.manual && shutterPlan!=null -> motion.title+" held"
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
        val status=if(!pinned)f.focus else if(focus.confirmed(f))"Focus held" else "Check focus hold"
        return "$ae   ·   $status   ·   $wb"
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
        val preset=if(motion!=MotionExposure.BALANCED)"\n"+motionReading() else ""
        return badge()+preset+"\n"+iso+"   ·   "+speed+value+if(note.isEmpty()) "" else "\n"+note
    }
}
