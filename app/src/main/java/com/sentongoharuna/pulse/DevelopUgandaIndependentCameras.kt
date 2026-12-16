package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent

class DevelopUgandaFocusAssistCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V205_FOCUS"
}

class DevelopUgandaMeteringLockCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V206_METER"
}

class DevelopUgandaHorizonCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V207_HORIZON"
}

class DevelopUgandaSteadyShotCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V208_STEADY"
}

class DevelopUgandaNightIntelligenceCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V209_NIGHT"
}

class DevelopUgandaAllProCameraActivity :
    DevelopUgandaCameraActivity() {
    companion object {
        internal const val RECOVERY_CHECK = "du.pendingTakeReview"
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && intent.getBooleanExtra(RECOVERY_CHECK, false)) {
            intent.removeExtra(RECOVERY_CHECK)
            showInterruptedTakeReview()
        }
    }

    override fun defaultCameraExperienceId(): String =
        "V210_ALL_PRO"
}

class DevelopUgandaAudioGuardCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V211_AUDIO"
}

class DevelopUgandaVerifiedCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V212_VERIFIED"
}

class DevelopUgandaThermalSafeCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V213_THERMAL"
}

class DevelopUgandaModeSignatureCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V214_SIGNATURE"
}

class DevelopUgandaAutoDirectorCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V215_AUTO"
}

class DevelopUgandaSocialMediaCameraActivity :
    DevelopUgandaCameraActivity() {
    override fun defaultCameraExperienceId(): String =
        "V222_SOCIAL"
}


/** Both an explicit visit to Workflow and the launcher retain interrupted-take recovery. */
internal fun Activity.showInterruptedTakeReview() {
    if (isFinishing || isDestroyed) return
    val detail = DevelopUgandaV276RecordingSafety.recoveryDetail(this)
        ?: "INTERRUPTED TAKE • RECOVERY DETAIL UNKNOWN • OPEN RECOVERY CENTER"
    val recoveryDialog = DevelopUgandaDialogStyler.PlatformPageBuilder(this)
        .setTitle("RECOVERY CHECK")
        .setMessage("$detail\n\nRAW FRAGMENTS ARE PRESERVED. NOTHING WAS OVERWRITTEN OR DELETED.")
        .setNegativeButton("KEEP NOTICE", null)
        .setPositiveButton("OPEN RECOVERY CENTER") { _, _ ->
            startActivity(Intent(this, DevelopUgandaV276RecoveryCenterActivity::class.java))
        }
        .create()
    DevelopUgandaDialogStyler.show(recoveryDialog)
}
