package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import java.util.concurrent.TimeUnit

/** Per-camera inherited settings. Read at bind, never sampled during an active take. */
internal data class StreetDetail(
    val daylight:Boolean=true, val pan:Boolean=true, val guard:Boolean=true,
    val weave:Boolean=true, val retry:Boolean=true, val speed:Int=1,
    val ceiling:Int=1, val size:Int=1
) {
    val ordinary get()=rates[speed]
    val moving get()=rates[minOf(speed+1,rates.lastIndex)]
    val budget get()=ceilings[ceiling]
    val spot get()=areas[size]

    // Preserve the metered exposure. If the preferred shutter would exceed the
    // ISO budget, spend the available light on a proportionately slower shutter.
    // Dark scenes and missing metadata stay on the existing motion policy.
    fun target(iso:Int,ns:Long,gyro:Long,prior:Long):Long {
        if(!daylight || iso !in 1..320 || ns<1 || iso.toDouble()*ns>2_400_000_000.0) return prior
        val rate=if(pan && gyro<10_000_000L)moving else ordinary
        val target=1_000_000_000L/rate
        val floor=if(guard) (iso.toLong()*ns+budget-1L)/budget else 0L
        return minOf(prior,maxOf(floor,target))
    }
    fun noise(modes:IntArray,iso:Int?,normal:Int?,auto:Boolean):Int? {
        if(!weave || !auto || iso==null || iso !in 1..320)return normal
        return when{
            R.NOISE_REDUCTION_MODE_MINIMAL in modes->R.NOISE_REDUCTION_MODE_MINIMAL
            R.NOISE_REDUCTION_MODE_OFF in modes->R.NOISE_REDUCTION_MODE_OFF
            else->normal
        }
    }
    fun recover(camera:Camera?):Boolean {
        if(camera==null || !retry)return false
        return runCatching{
            val point=SurfaceOrientedMeteringPointFactory(1f,1f).createPoint(.5f,.5f,spot/100f)
            val action=FocusMeteringAction.Builder(point,FocusMeteringAction.FLAG_AF)
                .setAutoCancelDuration(1200L,TimeUnit.MILLISECONDS).build()
            if(!camera.cameraInfo.isFocusMeteringSupported(action))return false
            camera.cameraControl.startFocusAndMetering(action)
            true
        }.getOrDefault(false)
    }
    companion object {
        val rates=listOf(200,320,500,800)
        val ceilings=listOf(200,400,640)
        val areas=listOf(10,18,28)
        val flags=listOf("daylight","pan","guard","weave","retry")
        val keys=flags+listOf("speed","ceiling","size","wide","five","marks")
        fun key(p:DevelopUgandaCameraPage,id:String)="focus16."+p+"."+id
        fun restore(c:Context,p:DevelopUgandaCameraPage) {
            val edit=WorkflowSetup.prefs(c).edit()
            keys.forEach{edit.remove(key(p,it))}
            edit.apply()
        }
        fun read(c:Context,p:DevelopUgandaCameraPage):StreetDetail {
            val s=WorkflowSetup.prefs(c)
            fun on(id:String)=s.getBoolean(key(p,id),true)
            fun index(id:String,limit:Int)=s.getInt(key(p,id),1).coerceIn(0,limit)
            return StreetDetail(on("daylight"),on("pan"),on("guard"),on("weave"),on("retry"),
                index("speed",2),index("ceiling",2),index("size",2))
        }
        fun lost(mode:Int?,state:Int?,lens:Int?)=mode==F.CONTROL_AF_MODE_CONTINUOUS_VIDEO &&
            state==F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED && lens!=F.LENS_STATE_MOVING
    }
}
