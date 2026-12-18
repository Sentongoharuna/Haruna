package com.sentongoharuna.pulse

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

internal object DevelopUgandaCaptureFeedback {
    fun recordingStarted(control: View) {
        pulse(control, HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun recordingFinished(control: View, verified: Boolean) {
        val prefs = control.context.duSharedPreferences(
            "develop_uganda_v257_record_core_motion",
            Context.MODE_PRIVATE,
        )
        if (!prefs.getBoolean("clip_safe_feedback", true)) return
        val pattern = if (Build.VERSION.SDK_INT >= 30) {
            if (verified) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
        } else {
            if (verified) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
        }
        pulse(control, pattern)
    }

    private fun pulse(control: View, pattern: Int) {
        // The finder observes actual state transitions and applies the per-event policy.
        val finder=control.rootView.findViewWithTag<Finder52>("finder52")
        if(finder?.isShown==true || Touch52.quiet(control))return
        if (control.isAttachedToWindow && control.hasWindowFocus()) control.performHapticFeedback(pattern)
    }
}
