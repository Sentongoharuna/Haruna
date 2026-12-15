package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.camera2.CaptureResult as F

/** Inherited preferences only. Saved sensor, lens, look and per-mode controls take priority. */
internal data class ClearBase(
    val motion:Boolean, val settle:Boolean, val texture:Boolean, val sharp:Boolean,
    val denoise:Boolean, val optical:Boolean, val tone:Boolean, val colour:Boolean
) {
    fun motionPreset(mode:ShootMode,side:Int,fps:Int,inherited:MotionExposure=MotionExposure.defaultFor(mode,side,fps)):MotionExposure {
        if (!motion) return MotionExposure.BALANCED
        return if(mode==ShootMode.VIDEO && side>=720 && fps in 25..60) MotionExposure.MOTION
            else inherited
    }
    // A pan gets a faster target in good light. Limit amplification from the original
    // meter reading in dim rooms. Never trade away the metered brightness to hit a target.
    fun target(iso:Int,gyro:Long):Long = when {
        iso>400 -> 10_000_000L
        gyro<=4_000_000L && iso<=160 -> 5_000_000L
        gyro<10_000_000L -> 8_333_333L
        else -> 10_000_000L
    }
    fun clean(iso:Int?,night:Boolean)=denoise && (night || (iso ?: 0)>=640)
    fun look(video:Boolean,stabilise:Boolean):MixedLook =
        if(!video) MixedLook.plain else MixedLook(lift=if(tone)1 else 0,shoulder=if(tone)1 else 0,
            optical=optical && stabilise)
    companion object {
        val labels=linkedMapOf(
            "motion" to "Limit movement blur in video",
            "settle" to "Wait briefly for stable focus",
            "texture" to "Preserve fine texture",
            "sharp" to "Natural edge detail",
            "denoise" to "Reduce noise in dim light",
            "optical" to "Prefer optical stabilisation",
            "tone" to "Lift shadows and soften bright areas · SDR",
            "colour" to "Correct lens colour fringes"
        )
        fun key(p:DevelopUgandaCameraPage,id:String)="clear15.$p.$id"
        fun read(c:Context,p:DevelopUgandaCameraPage):ClearBase {
            val s=WorkflowSetup.prefs(c)
            fun yes(id:String)=s.getBoolean(key(p,id),true)
            return ClearBase(yes("motion"),yes("settle"),yes("texture"),yes("sharp"),
                yes("denoise"),yes("optical"),yes("tone"),yes("colour"))
        }
    }
}

/** Only delay a live auto scan. Never restart AF or make a recording depend on optional HAL fields. */
internal class StartFocus {
    private var missed=0
    val missedRepeatedly get()=missed>=3
    private var frames=0
    private var lens:String?=null
    private var recent=0L
    fun reset(){frames=0;missed=0;lens=null;recent=0L}
    fun observe(f:ExposureFrame) {
        if(f.at-recent !in 0L..250L || f.lens!=lens){frames=0;missed=0}
        missed=if(StreetDetail.lost(f.afMode,f.af,f.lensState))minOf(3,missed+1) else 0
        recent=f.at
        lens=f.lens
        val ok=f.lensState!=F.LENS_STATE_MOVING && (f.af==F.CONTROL_AF_STATE_PASSIVE_FOCUSED ||
            f.af==F.CONTROL_AF_STATE_FOCUSED_LOCKED)
        frames=if(ok)(frames+1).coerceAtMost(3) else 0
    }
    fun waiting(f:ExposureFrame):Boolean {
        if(f.afMode==F.CONTROL_AF_MODE_OFF)return false
        if(SubjectFocus.inTransit(f.afMode,f.af,f.lensState))return true
        return when(f.af){
            F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED -> true
            F.CONTROL_AF_STATE_PASSIVE_FOCUSED, F.CONTROL_AF_STATE_FOCUSED_LOCKED -> frames<2
            else -> false
        }
    }
}
