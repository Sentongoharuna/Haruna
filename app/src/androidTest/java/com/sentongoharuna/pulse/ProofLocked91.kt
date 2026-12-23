package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.os.PowerManager
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.json.JSONObject

/** A disposable API 35 emulator with radios off. This starts at the offer, not at Firebase. */
internal fun proofLocked91(test:Instrumentation, app:Context) {
    val keyguard=requireNotNull(app.getSystemService(KeyguardManager::class.java))
    val power=requireNotNull(app.getSystemService(PowerManager::class.java))
    val notices=requireNotNull(app.getSystemService(NotificationManager::class.java))
    Cloud84.init(app)
    check(Cloud84.me.isBlank() && android.os.Build.SUPPORTED_ABIS.contains("x86_64"))
    check(notices.areNotificationsEnabled() && android.os.Build.VERSION.SDK_INT>=34 && notices.canUseFullScreenIntent())
    check(keyguard.isKeyguardLocked && !power.isInteractive){"Test requires a sleeping, locked emulator"}
    val monitor=test.addMonitor(Incoming91::class.java.name,null,false)
    val prefs=app.duSharedPreferences("network84",0)
    val offer=JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("kind","offer")
        .put("type","rtc").put("from","d123456789").put("video78",true).put("until",System.currentTimeMillis()+40000)
    try {
        prefs.edit().putBoolean("listen",true).commit()
        test.runOnMainSync{CloudReceiver84.incoming(app,offer)}
        val activity=requireNotNull(test.waitForMonitorWithTimeout(monitor,12000)){"No full-screen call activity"}
        val labels=mutableListOf<String>()
        fun collect(v:View){
            if(v is TextView && v.isShown)labels.add(v.text.toString())
            if(v is ViewGroup)for(i in 0 until v.childCount)collect(v.getChildAt(i))
        }
        var focused=false
        for(attempt in 1..40){
            test.runOnMainSync{focused=activity.hasWindowFocus() && power.isInteractive}
            if(focused)break
            Thread.sleep(150)
        }
        check(focused && keyguard.isKeyguardLocked){"Missing focus while locked"}
        test.runOnMainSync{collect(activity.window.decorView)}
        check(labels.containsAll(listOf("Incoming DU call","Answer with voice","Decline","Silence")))
        check(labels.none{it.contains("123456789")})
        test.runOnMainSync{CloudReceiver84.incoming(app,offer.put("kind","bye"))}
        Thread.sleep(1300)
        check(activity.isFinishing || activity.isDestroyed){"Cancelled call still visible"}
    } finally {
        test.removeMonitor(monitor)
        test.runOnMainSync{CloudReceiver84.dismiss(app)}
        prefs.edit().remove("listen").commit()
    }
}
