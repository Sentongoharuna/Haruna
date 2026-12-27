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
    recovery13(detail)
}

internal fun Activity.recovery13(detail:String,example:Boolean=false):android.app.Dialog{
    val d=android.app.Dialog(this)
    d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
    val px=resources.displayMetrics.density
    fun dp(i:Int)=(px*i).toInt()
    val box=android.widget.LinearLayout(this).apply{
        orientation=android.widget.LinearLayout.VERTICAL
        background=android.graphics.drawable.GradientDrawable().apply{
            setColor(0xf4101c29.toInt());cornerRadius=dp(22).toFloat();setStroke(dp(1),0xff547185.toInt())
        }
        setPadding(dp(18),dp(14),dp(18),dp(12))
    }
    fun text(s:String,n:Int,col:Int)=android.widget.TextView(this).apply{
        text=s;textSize=n.toFloat();setTextColor(col)
        setPadding(0,dp(4),0,dp(5))
    }
    val mint=0xff85ead4.toInt()
    val white=0xfff1f5fc.toInt()
    val grey=0xffc0d2e6.toInt()
    val first=detail.lineSequence().firstOrNull{it.contains("playable segment")}?.substringAfter("salvaged ")
    box.addView(text(if(example)"RECOVERY    /    EXAMPLE" else "RECOVERY CHECK",14,mint))
    box.addView(text(first?:"A previous take needs review",18,white))
    box.addView(text(if(detail.contains(".wav",true))"Check the video and safety audio separately. Keep the raw files until you’ve checked playback." else "Check playback before removing any original files. Later keeps the notice.",14,grey))
    val scroll=android.widget.ScrollView(this)
    scroll.addView(text(detail,13,grey).apply{setTextIsSelectable(true);setHorizontallyScrolling(false)})
    box.addView(scroll,-1,minOf(dp(134),resources.displayMetrics.heightPixels/5))
    val buttons=android.widget.LinearLayout(this)
    fun action(label:String,weight:Float,color:Int,go:()->Unit){
        buttons.addView(text(label,14,color).apply{
            isFocusable=true;gravity=android.view.Gravity.CENTER;minHeight=dp(48)
            setOnClickListener{d.dismiss();go()}
        },android.widget.LinearLayout.LayoutParams(0,-2,weight))
    }
    action("Later",1f,white){}
    action("Open Recovery Center",2.6f,mint){startActivity(Intent(this,DevelopUgandaV276RecoveryCenterActivity::class.java))}
    box.addView(buttons,-1,-2)
    d.setContentView(box)
    d.window?.apply{
        setBackgroundDrawableResource(android.R.color.transparent)
        setDimAmount(.08f)
        setLayout(minOf(dp(426),resources.displayMetrics.widthPixels-dp(24)),-2)
        setGravity(android.view.Gravity.CENTER)
    }
    d.show()
    return d
}
