package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.hardware.camera2.TotalCaptureResult
import android.os.Build
import android.os.SystemClock
import android.util.Log
import java.io.BufferedWriter
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** One evidence row per repeating result, never a prediction from preview pixels. */
internal data class ExposureFrame(
    val n:Long, val time:Long?, val lens:String?, val mode:Int?, val ae:Int?, val locked:Boolean?,
    val wbMode:Int?, val awb:Int?, val whiteLocked:Boolean?, val af:Int?, val ev:Int?, val iso:Int?,
    val shutter:Long?, val period:Long?, val requestLock:Boolean?, val requestWhite:Boolean?,
    val requestMode:Int?, val requestEv:Int?, val requestIso:Int?, val requestShutter:Long?,
    val requestPeriod:Long?, val at:Long = SystemClock.elapsedRealtime(),
    val afMode:Int?=null, val diopters:Float?=null, val lensState:Int?=null, val noise:Int?=null,
    val edge:Int?=null, val noiseRequest:Int?=null, val edgeRequest:Int?=null,
    val tone:Int?=null, val ois:Int?=null, val eis:Int?=null, val requestedTone:Int?=null,
    val red29:Float?=null,val blue29:Float?=null,val boost29:Int?=null
) {
    val aeHeld get() = locked==true || ae==F.CONTROL_AE_STATE_LOCKED
    val wbHeld get() = whiteLocked==true || awb==F.CONTROL_AWB_STATE_LOCKED
    val manual get() = mode==R.CONTROL_AE_MODE_OFF
    val focus get() = if(afMode==F.CONTROL_AF_MODE_OFF)"AF off" else if(lensState==F.LENS_STATE_MOVING)"Lens moving" else when(af) {
        F.CONTROL_AF_STATE_FOCUSED_LOCKED -> "AF locked"
        F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED -> "AF missed"
        F.CONTROL_AF_STATE_PASSIVE_FOCUSED -> "AF focused"
        F.CONTROL_AF_STATE_ACTIVE_SCAN, F.CONTROL_AF_STATE_PASSIVE_SCAN -> "AF seeking"
        F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED -> "AF soft"
        else -> "AF —"
    }
    companion object {
        fun read(r:R, f:TotalCaptureResult) = ExposureFrame(
            f.frameNumber,f[F.SENSOR_TIMESTAMP],
            if(Build.VERSION.SDK_INT>=29) f[F.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID] else null,
            f[F.CONTROL_AE_MODE],f[F.CONTROL_AE_STATE],f[F.CONTROL_AE_LOCK],f[F.CONTROL_AWB_MODE],
            f[F.CONTROL_AWB_STATE],f[F.CONTROL_AWB_LOCK],f[F.CONTROL_AF_STATE],f[F.CONTROL_AE_EXPOSURE_COMPENSATION],
            f[F.SENSOR_SENSITIVITY],f[F.SENSOR_EXPOSURE_TIME],f[F.SENSOR_FRAME_DURATION],
            r[R.CONTROL_AE_LOCK],r[R.CONTROL_AWB_LOCK],r[R.CONTROL_AE_MODE],r[R.CONTROL_AE_EXPOSURE_COMPENSATION],
            r[R.SENSOR_SENSITIVITY],r[R.SENSOR_EXPOSURE_TIME],r[R.SENSOR_FRAME_DURATION],
            afMode=f[F.CONTROL_AF_MODE],diopters=f[F.LENS_FOCUS_DISTANCE],lensState=f[F.LENS_STATE],
            noise=f[F.NOISE_REDUCTION_MODE],edge=f[F.EDGE_MODE],
            noiseRequest=r[R.NOISE_REDUCTION_MODE],edgeRequest=r[R.EDGE_MODE],
            tone=f[F.TONEMAP_MODE],ois=f[F.LENS_OPTICAL_STABILIZATION_MODE],
            eis=f[F.CONTROL_VIDEO_STABILIZATION_MODE],requestedTone=r[R.TONEMAP_MODE],
            red29=f[F.COLOR_CORRECTION_GAINS]?.red,blue29=f[F.COLOR_CORRECTION_GAINS]?.blue,
            boost29=f[F.CONTROL_POST_RAW_SENSITIVITY_BOOST])
    }
}

/** Serial writer, bounded backlog. A failed or incomplete diagnostic cannot stop the recorder. */
internal class ExposureTrace(context:Context, private val take:String, private val cameraId:String) {
    private val directory=File(context.cacheDir,"camera-reports")
    private var stream:BufferedWriter?=null
    private val dropped=AtomicInteger()
    private val start=SystemClock.elapsedRealtime()
    private var count=0
    @Volatile var error=false
        private set
    private val file=File(directory,"Exposure-"+System.currentTimeMillis()+".csv")
    init {
        latest=null
        io.execute {
            runCatching {
                directory.mkdirs()
                directory.listFiles()?.filter{it.name.startsWith("Exposure-") && it.extension=="csv"}
                    ?.sortedByDescending {it.lastModified()}?.drop(4)?.forEach {it.delete()}
                check(directory.usableSpace>2_000_000L)
                stream=file.bufferedWriter()
                stream!!.appendLine("# ${context.packageName},build=${BuildConfig.VERSION_NAME}")
                stream!!.appendLine("# ${Build.MANUFACTURER} ${Build.MODEL},camera=$cameraId,take=$take")
                stream!!.appendLine("elapsed_ms,frame,sensor_ns,physical_id,ae_mode,ae_state,ae_lock,awb_mode,awb_state,awb_lock,af_state,ev_index,iso,exposure_ns,frame_duration_ns,requested_ae_lock,requested_awb_lock,requested_ae_mode,requested_ev,requested_iso,requested_exposure_ns,requested_frame_duration_ns,operator_edits,segment,tone_mode,ois,eis,requested_tone,af_mode,lens_focus_distance,lens_state,noise_reduction,edge,requested_noise_reduction,requested_edge")
            }.onFailure(::fail)
        }
    }
    private fun fail(t:Throwable) {
        error=true
        Log.w("DU_Exposure","Incomplete exposure log",t)
        runCatching { stream?.close() };stream=null
    }
    fun append(f:ExposureFrame, edits:Int,segment:Int) {
        if(error || f.at<start) return
        if(queue.incrementAndGet()>300) { queue.decrementAndGet(); dropped.incrementAndGet();return }
        io.execute {
            try {
                val out=stream ?: return@execute
                with(f) {
                    out.appendLine(listOf(at-start,n,time,lens,mode,ae,locked,wbMode,awb,whiteLocked,af,ev,iso,shutter,
                        period,requestLock,requestWhite,requestMode,requestEv,requestIso,requestShutter,requestPeriod,edits,segment,tone,ois,eis,requestedTone,
                        afMode,diopters,lensState,noise,edge,noiseRequest,edgeRequest)
                        .joinToString(","){ it?.toString().orEmpty() })
                }
                if(++count%90==0) {
                    out.flush()
                    check(directory.usableSpace>1_000_000L)
                }
            } catch(t:Exception) {fail(t)} finally { queue.decrementAndGet() }
        }
    }
    fun segment(index:Int,name:String,ns:Long) {
        io.execute {
            runCatching {
                stream?.appendLine("# segment=$index,file=$name.mp4,duration_ns=$ns")
                stream?.flush()
            }.onFailure(::fail)
        }
    }
    fun close(durationNs:Long,failed:Boolean) {
        io.execute {
            runCatching {
                stream?.use {
                    it.appendLine("# recorded_ns=$durationNs,rows=$count,omitted=${dropped.get()},record_error=$failed")
                }
                stream=null
                if(!error && count>0) latest=file else file.delete()
            }.onFailure(::fail)
        }
    }
    companion object {
        private val queue=AtomicInteger()
        private val io=Executors.newSingleThreadExecutor()
        @Volatile var latest:File?=null
            private set
        fun previous(context:Context)=latest ?: File(context.cacheDir,"camera-reports").listFiles()
            ?.filter{it.name.startsWith("Exposure-") && it.extension=="csv" && it.length()>0}
            ?.maxByOrNull{it.lastModified()}
    }
}
