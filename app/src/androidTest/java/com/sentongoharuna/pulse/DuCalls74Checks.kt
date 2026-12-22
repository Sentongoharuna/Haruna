package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import org.json.JSONObject
import org.webrtc.PeerConnectionFactory
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal fun verifyDuCalls74(test:Instrumentation,app:Context){
    val activity=test.startActivitySync(Intent(app,IslandLanCallActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandLanCallActivity
    test.waitForIdleSync()
    val factory=run {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(app).createInitializationOptions())
        PeerConnectionFactory.builder().createPeerConnectionFactory()
    }
    val arrived=CountDownLatch(1)
    lateinit var first:DuRtcLeg
    lateinit var second:DuRtcLeg
    try{
        test.runOnMainSync{
            val composer=activity.window.decorView.findViewWithTag<EditText>("du74_composer")
            check(composer!=null)
            val panel=composer.parent.parent as LinearLayout
            val host=panel.parent as LinearLayout
            for(wide in listOf(false,true)){
                val c=android.content.res.Configuration(activity.resources.configuration)
                c.screenWidthDp=if(wide)760 else 360;c.screenHeightDp=720
                activity.onConfigurationChanged(c)
                check(host.orientation==if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL)
                val w=if(wide)1800 else 840
                host.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1400,View.MeasureSpec.EXACTLY))
                host.layout(0,0,w,1400)
                check(composer.width>0 && composer.height>0)
                check(panel.height>composer.height)
            }
            first=DuRtcLeg("test","two",factory,null,{second.accept(it)},{_,_->},{leg->
                if(leg.open)leg.post(JSONObject().put("check","delivery"))
            },{})
            second=DuRtcLeg("test","one",factory,null,{first.accept(it)},{_,message->
                if(message.optString("check")=="delivery")arrived.countDown()
            },{},{})
            first.offer()
        }
        check(arrived.await(25,TimeUnit.SECONDS)){"No loopback WebRTC message"}
        test.runOnMainSync{
            check(first.pairingCode().isNotBlank() && first.pairingCode()==second.pairingCode())
            first.close();second.close()
        }
    }finally{test.runOnMainSync{activity.finish()};factory.dispose()}
}
