package com.sentongoharuna.pulse

import android.content.Context
import android.os.SystemClock
import android.content.pm.PackageManager
import android.Manifest
import androidx.camera.core.CameraState
import androidx.camera.video.VideoRecordEvent.Finalize

/** Sensor timestamps describe preview session cadence, never the encoded file's FPS. */
internal class Cadence973 {
    private var previous=0L
    private var baseline=0L
    private var late=0
    @Volatile var samples=0;private set
    @Volatile var gaps=0;private set
    @Volatile var seen=0L;private set
    @Volatile var interval=0L;private set
    @Volatile var until=0L;private set
    @Synchronized fun clear(){
        previous=0;baseline=0;late=0;samples=0;gaps=0;seen=0;interval=0;until=0
    }
    @Synchronized fun frame(stamp:Long,now:Long){
        if(stamp<=previous)return
        seen=now
        val dt=stamp-previous
        previous=stamp
        if(++samples==1)return
        interval=dt
        if(baseline==0L)baseline=dt.coerceIn(4_000_000L,250_000_000L)
        if(dt>baseline*17/10 && samples>8){
            gaps++
            if(++late>=2){until=now+4500;late=0}
        }else late=(late-1).coerceAtLeast(0)
        baseline=(baseline*9+dt.coerceIn(4_000_000L,baseline*2))/10
    }
    fun briefStall102(now:Long)=samples in 2..9&&seen>0L&&now-seen>9000L&&interval in 1..250_000_000L
    fun stalled(now:Long)=samples>=10 && now-seen>6500 && interval in 1..250_000_000L
}

/** Throttle non-critical writes only. Recovery and byte watchdogs run independently. */
internal class Checkpoint33 {
    private var last=-1L
    fun reset(){last=-1}
    fun due(ns:Long):Boolean {
        if(last>=0 && ns>=last && ns-last<500_000_000L)return false
        last=ns
        return true
    }
}

internal class Performance973 {
    val cadence=Cadence973()
    var fault:String?=null
    @Volatile private var memoryUntil=0L
    private val lastSample=LongArray(2)
    @Volatile var light=false
    @Volatile var rolling33=false
    fun trim(){memoryUntil=SystemClock.elapsedRealtime()+15000;trimFaces973()}
    @Volatile var pressure98=false
    fun busy()=pressure98 || light || SystemClock.elapsedRealtime()<maxOf(cadence.until,memoryUntil)
    fun sample(channel:Int):Boolean{
        val now=SystemClock.elapsedRealtime()
        val minMs=when{busy()->1100L;Routes102.busy()->if(channel==0)350L else 650L;rolling33->if(channel==0)240L else 420L;else->0L}
        if(lastSample[channel]>0 && now-lastSample[channel]<minMs)return false
        lastSample[channel]=now;return true
    }
    companion object{
        fun granted(c:Context,key:String)=androidx.core.content.ContextCompat.checkSelfPermission(c,key)==PackageManager.PERMISSION_GRANTED
        fun permissions(c:Context):String {
            fun state(key:String)=if(granted(c,key))"allowed" else "permission needed"
            return "Camera  ·  "+state(Manifest.permission.CAMERA)+"\nMicrophone  ·  "+state(Manifest.permission.RECORD_AUDIO)
        }
        fun cameraError(code:Int?)=when(code){
            null->null
            CameraState.ERROR_CAMERA_IN_USE,CameraState.ERROR_MAX_CAMERAS_IN_USE->"Camera busy · close other camera apps and retry"
            CameraState.ERROR_STREAM_CONFIG->"Unsupported stream combination · try a lower format"
            CameraState.ERROR_CAMERA_DISABLED->"Camera disabled · check Android privacy settings"
            CameraState.ERROR_CAMERA_FATAL_ERROR->"Camera service failed · restart the device if repeated"
            else->"Camera service error $code · reopen the lens"
        }
        fun opening(e:Throwable)=when(e){
            is SecurityException->"Check camera permission and privacy controls"
            is IllegalArgumentException->"Check the selected lens and capture format"
            else->"Camera start failed · close other camera apps and retry"
        }
        fun recording(code:Int)=when(code){
            Finalize.ERROR_INSUFFICIENT_STORAGE->"Storage full · free space before retrying"
            Finalize.ERROR_FILE_SIZE_LIMIT_REACHED->"File limit reached · check the saved segment"
            Finalize.ERROR_DURATION_LIMIT_REACHED->"Duration limit reached · check the saved segment"
            Finalize.ERROR_SOURCE_INACTIVE->"Camera interrupted · return to DU and retry"
            Finalize.ERROR_ENCODING_FAILED->"Encoder failed · try a lower resolution"
            Finalize.ERROR_INVALID_OUTPUT_OPTIONS->"Output unavailable · check the save location"
            Finalize.ERROR_NO_VALID_DATA->"No video frames received · wait for preview"
            Finalize.ERROR_RECORDER_ERROR->"Recorder failed · restart the preview"
            else->"Recording error $code · check the last take and retry"
        }
    }
}
