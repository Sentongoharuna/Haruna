package com.sentongoharuna.pulse

import android.app.Activity
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import java.util.Locale

/** Choose once at bind time. Do not chase ISO, shake or frame brightness mid-take. */
internal class NaturalDetail(
    private val a:Activity, info:Camera2CameraInfo, page:DevelopUgandaCameraPage, mode:ShootMode
) {
    private val key="texture4.$page.$mode."+info.cameraId
    private val prefs=WorkflowSetup.prefs(a)
    private val lens=CameraDeviceProbe.latest?.lens(info.cameraId)?.characteristics
    private fun supported(i:Camera2CameraInfo,key:R.Key<Int>,modes:C.Key<IntArray>):IntArray {
        if(lens!=null && key !in lens.availableCaptureRequestKeys.orEmpty())return intArrayOf()
        return lens?.get(modes) ?: i.getCameraCharacteristic(modes) ?: intArrayOf()
    }
    private val nr=supported(info,R.NOISE_REDUCTION_MODE,C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
    private val edge=supported(info,R.EDGE_MODE,C.EDGE_AVAILABLE_EDGE_MODES)
    private val still=mode.still
    private val lowLight=(a as? DevelopUgandaCameraActivity)?.v247DetailProfile()=="LOW LIGHT"
    private val defaults=ClearBase.read(a,page)
    private val defaultFine=defaults.texture && !lowLight
    private val aberration=supported(info,R.COLOR_CORRECTION_ABERRATION_MODE,C.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)
    private val correct=when {
        !defaults.colour || mode.pro -> null
        still && R.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY in aberration -> R.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
        R.COLOR_CORRECTION_ABERRATION_MODE_FAST in aberration -> R.COLOR_CORRECTION_ABERRATION_MODE_FAST
        else -> null
    }
    private val edgeKey="$key.edge10"
    val inheritedEdge get()=!prefs.contains(edgeKey)
    val canTuneEdge get()=manual?.edge==null && R.EDGE_MODE_OFF in edge && preferredEdge(edge,still)!=null
    val canTuneTexture get()=manual?.noise==null && eligible && !fastFilter
    val sharpening get()=prefs.getBoolean(edgeKey,defaults.sharp)
    fun sharpen(on:Boolean?){
        val edit=prefs.edit()
        if(on==null)edit.remove(edgeKey) else edit.putBoolean(edgeKey,on)
        edit.apply()
    }
    fun restoreTexture(){prefs.edit().remove(key).apply()}
    val fine get()=prefs.getBoolean(key,defaultFine)
    private val street=StreetDetail.read(a,page)
    private val standardVideo=mode==ShootMode.VIDEO && !lowLight
    private var plannedIso:Int?=null
    private var cleanShadows=false
    private val balance29=if(standardVideo && a is DevelopUgandaCameraActivity) Colour29.video(a,page) else Colour29.off
    // Freeze denoise for the take. Explicit texture and operator NR always win.
    fun prepare(iso:Int?,night:Boolean){
        plannedIso=if(night)null else iso
        cleanShadows=(defaults.clean(iso,night) || (defaults.denoise && balance29.enabled && balance29.shadows &&
            (iso ?: 0)>=320)) && !prefs.contains(key) && !lowLight
    }
    private val normal get()=street.noise(nr,plannedIso,noiseFor(nr,fine,cleanShadows),
        standardVideo && fine && !cleanShadows && !prefs.contains(key) && manual?.noise==null)
    val fastAvailable get()=R.NOISE_REDUCTION_MODE_FAST in nr && manual?.noise==null && normal!=null
    val fastFilter get()=fastAvailable && prefs.getBoolean("$key.fast6",false)
    fun fast(enabled:Boolean){prefs.edit().putBoolean("$key.fast6",enabled).apply()}
    val noise get()=if(fastFilter) R.NOISE_REDUCTION_MODE_FAST else normal
    val eligible=noise!=null && pick(nr,true)!=null && pick(nr,false)!=null && pick(nr,true)!=pick(nr,false)
    private val boundary get()=if(!sharpening && R.EDGE_MODE_OFF in edge) R.EDGE_MODE_OFF else preferredEdge(edge,still)
    private val manual get()=(a as? DevelopUgandaCameraActivity)?.detailOverrides()
    val noiseLabel get()="NR "+nrName(manual?.noise ?: noise)
    val edgeLabel get()="Edge "+edgeName(manual?.edge ?: boundary)
    fun choose(v:Boolean){prefs.edit().putBoolean(key,v).apply()}
    fun overlay(b:CaptureRequestOptions.Builder){
        val overrides=manual
        if(overrides==null)correct?.let{b.setCaptureRequestOption(R.COLOR_CORRECTION_ABERRATION_MODE,it)}
        (overrides?.noise ?: noise)?.let{b.setCaptureRequestOption(R.NOISE_REDUCTION_MODE,it)}
        (overrides?.edge ?: boundary)?.let{b.setCaptureRequestOption(R.EDGE_MODE,it)}
    }
    companion object {
        // Leave unsupported keys to the device. Never force the slower still mode on video.
        fun preferredEdge(modes:IntArray,still:Boolean):Int?=when{
            still && R.EDGE_MODE_HIGH_QUALITY in modes -> R.EDGE_MODE_HIGH_QUALITY
            R.EDGE_MODE_FAST in modes -> R.EDGE_MODE_FAST
            else -> null
        }
        fun noiseFor(modes:IntArray,fine:Boolean,clean:Boolean):Int? =
            if(clean && R.NOISE_REDUCTION_MODE_FAST in modes) R.NOISE_REDUCTION_MODE_FAST else pick(modes,fine)
        fun pick(modes:IntArray,fine:Boolean):Int? {
            val light=R.NOISE_REDUCTION_MODE_MINIMAL
            val fast=R.NOISE_REDUCTION_MODE_FAST
            val hq=R.NOISE_REDUCTION_MODE_HIGH_QUALITY
            return (if(fine)listOf(light,fast,R.NOISE_REDUCTION_MODE_OFF) else listOf(hq,fast,light)).firstOrNull{it in modes}
        }
        fun nrName(n:Int?)=when(n){null->"device";0->"off";1->"fast";2->"high quality";3->"minimal";4->"ZSL";else->n.toString()}
        fun edgeName(n:Int?)=when(n){null->"device";0->"off";1->"fast";2->"high quality";3->"ZSL";else->n.toString()}
        fun image(r:F):String{
            val af=if(r[F.CONTROL_AF_MODE]==F.CONTROL_AF_MODE_OFF)"AF off"
            else if(r[F.LENS_STATE]==F.LENS_STATE_MOVING)"Lens moving at capture" else when(r[F.CONTROL_AF_STATE]){
                F.CONTROL_AF_STATE_ACTIVE_SCAN,F.CONTROL_AF_STATE_PASSIVE_SCAN->"AF scanning"
                F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED->"AF unconfirmed"
                F.CONTROL_AF_STATE_PASSIVE_FOCUSED,F.CONTROL_AF_STATE_FOCUSED_LOCKED->"AF focused"
                else->"AF unknown"
            }
            val nr=r[F.NOISE_REDUCTION_MODE]?.let{nrName(it)} ?: "unknown"
            val edge=r[F.EDGE_MODE]?.let{edgeName(it)} ?: "unknown"
            return af+"  ·  "+exposure(r[F.SENSOR_SENSITIVITY],r[F.SENSOR_EXPOSURE_TIME])+"\nNR "+nr+"  ·  Edge "+edge
        }
        fun exposure(iso:Int?,ns:Long?):String{
            val speed=ns?.takeIf{it>0}?.let{if(it<500_000_000)String.format(Locale.US,"1/%.0f s",1e9/it) else String.format(Locale.US,"%.2f s",it/1e9)}
            return "ISO "+(iso ?: "—")+"   ·   "+(speed ?: "Shutter —")
        }
    }
}

/** Camera results are separate from requested settings. No inference of optical resolution. */
internal class DetailReadings {
    private var focused=0
    private var scanning=0
    private var missed=0
    private var slow=0
    private var crisp=0
    private var swift=0
    private var action=0
    private var streetFrames=0
    private var fastFrames=0
    private var known=0
    private var minIso=Int.MAX_VALUE
    private var maxIso=0
    private var shortest=Long.MAX_VALUE
    private var longest=0L
    private var movingLens=0
    private var knownLens=0
    private var closeDistance:Float?=null
    private var farDistance:Float?=null
    private var lastTone:Int?=null
    private var lastNr:Int?=null
    private var lastEdge:Int?=null
    private var count=0
    @Volatile var hint=""
        private set
    fun frame(r:F){
        val moving=r[F.LENS_STATE]?.let { knownLens++; it==F.LENS_STATE_MOVING }==true
        if(moving)movingLens++
        r[F.LENS_FOCUS_DISTANCE]?.takeIf { it.isFinite() && it>=0f }?.let {
            closeDistance=maxOf(it,closeDistance ?: it)
            farDistance=minOf(it,farDistance ?: it)
        }
        r[F.SENSOR_SENSITIVITY]?.takeIf {it>0}?.let {minIso=minOf(minIso,it);maxIso=maxOf(maxIso,it)}
        val state=if(r[F.CONTROL_AF_MODE]==F.CONTROL_AF_MODE_OFF)"AF off" else if(moving) {
            scanning++;"Lens moving"
        } else when(r[F.CONTROL_AF_STATE]){
            F.CONTROL_AF_STATE_ACTIVE_SCAN,F.CONTROL_AF_STATE_PASSIVE_SCAN->{scanning++;"AF seeking"}
            F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED->{missed++;"Check focus"}
            F.CONTROL_AF_STATE_PASSIVE_FOCUSED,F.CONTROL_AF_STATE_FOCUSED_LOCKED->{focused++;"AF focused"}
            else->"AF —"
        }
        val ns=r[F.SENSOR_EXPOSURE_TIME]
        val risk=ns!=null && ns>16_666_667L
        if(ns!=null && ns>0){
            known++
            if(ns<=10_100_000L)crisp++
            if(ns<=6_312_500L)swift++
            if(ns<=4_040_000L)action++
            if(ns<=3_156_250L)streetFrames++
            if(ns<=2_020_000L)fastFrames++
            shortest=minOf(shortest,ns);longest=maxOf(longest,ns)
        }
        if(risk)slow++
        if(count++%8==0){
            hint=state+"  ·  "+NaturalDetail.exposure(r[F.SENSOR_SENSITIVITY],ns)+if(risk)"  ·  Motion risk" else ""
        }
        lastTone=r[F.TONEMAP_MODE]
        lastNr=r[F.NOISE_REDUCTION_MODE];lastEdge=r[F.EDGE_MODE]
    }
    fun report()=listOf("Subject detail  /  camera readings",
        "Noise reduction "+(lastNr?.let{NaturalDetail.nrName(it)} ?: "unknown")+"  ·  Edge "+(lastEdge?.let{NaturalDetail.edgeName(it)} ?: "unknown"),
        "Tone map  ·  "+when(lastTone){F.TONEMAP_MODE_CONTRAST_CURVE->"custom curve";null->"unknown";else->"device mode "+lastTone},
        "AF callbacks  ·  $focused focused  /  $scanning scanning  /  $missed unfocused",
        if(known>0)"1/100 s or faster (±1%)  ·  $crisp of $known shutter readings" else "No shutter readings",
        "1/160 s or faster   ·   $swift of $known   /   1/250 s or faster   ·   $action of $known",
        "1/320 s or faster   ·   $streetFrames of $known   /   1/500 s or faster   ·   $fastFrames of $known",
        "Slower than 1/60 s  ·  $slow of $known shutter readings",
        if(known>0)String.format(Locale.US,"Measured shutter  ·  %.2f to %.2f ms",shortest/1e6,longest/1e6) else "Shutter unavailable",
        if(maxIso>0)"Measured ISO  ·  $minIso to $maxIso" else "ISO unavailable",
        if(knownLens>0)"Lens moving  ·  $movingLens of $knownLens readings" else "Lens movement unavailable",
        if(farDistance!=null)String.format(Locale.US,"Focus setting  ·  %.2f to %.2f lens units",farDistance,closeDistance) else "Focus distance unavailable",
        "A slow shutter can blur movement. AF readings cannot verify which subject was in focus.").joinToString("\n")
}
