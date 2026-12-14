package com.sentongoharuna.pulse

import android.hardware.camera2.CaptureResult as F
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/** Validate a CameraX scan against newer repeating results. Never start another
 * AF/AE operation here. Only the caller owns a metering point and its lifetime. */
internal class SubjectFocus {
    private var consecutive=0
    private var lastFrame=-1L
    var observed=false
        private set
    fun read(number:Long,state:Int?,lens:Int?):Boolean {
        if(number<=lastFrame)return false
        lastFrame=number
        if(state!=null && state!=F.CONTROL_AF_STATE_INACTIVE || lens==F.LENS_STATE_MOVING)observed=true
        val stable=lens!=F.LENS_STATE_MOVING &&
            (state==F.CONTROL_AF_STATE_FOCUSED_LOCKED || state==F.CONTROL_AF_STATE_PASSIVE_FOCUSED)
        consecutive=if(stable)consecutive+1 else 0
        return consecutive>=2
    }
    companion object {
        fun inTransit(mode:Int?,state:Int?,lens:Int?):Boolean =
            mode!=F.CONTROL_AF_MODE_OFF && (lens==F.LENS_STATE_MOVING ||
                state==F.CONTROL_AF_STATE_ACTIVE_SCAN || state==F.CONTROL_AF_STATE_PASSIVE_SCAN)
        fun settle(controller:ExposureController?,valid:()->Boolean,done:(Boolean)->Unit){
            // The preceding CameraX scan succeeded. Some cameras expose no AF state.
            if(controller==null){done(valid());return}
            val last=controller.frame?.n
            val state=SubjectFocus()
            val end=SystemClock.elapsedRealtime()+640L
            val handler=Handler(Looper.getMainLooper())
            fun poll(){
                if(!valid()){done(false);return}
                val f=controller.fresh
                if(f!=null && (last==null || f.n>last) && state.read(f.n,f.af,f.lensState)){
                    done(true);return
                }
                if(SystemClock.elapsedRealtime()>=end){
                    done(!state.observed && f!=null && (last==null || f.n>last) && f.afMode!=F.CONTROL_AF_MODE_OFF)
                }else handler.postDelayed({poll()},24L)
            }
            poll()
        }
    }
}
