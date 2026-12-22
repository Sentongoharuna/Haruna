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
    val ready=CountDownLatch(1)
    val restartSdp=CountDownLatch(1)
    val again=CountDownLatch(1)
    lateinit var first:DuRtcLeg
    lateinit var second:DuRtcLeg
    fun onMain(fn:()->Unit){
        var error:Throwable?=null
        test.runOnMainSync{try{fn()}catch(t:Throwable){error=t}}
        error?.let{throw it}
    }
    fun stateChange(leg:DuRtcLeg){
        if(leg.open && first.open && second.open)ready.countDown()
    }
    try{
        onMain{
            check(activity.window.decorView.findViewWithTag<View>("du75_setup").isShown)
            check(activity.window.decorView.findViewWithTag<View>("du75_captions").visibility==View.GONE)
            check(!activity.liveChannel())
            val composer=activity.window.decorView.findViewWithTag<EditText>("du74_composer")
            check(composer!=null)
            val panel=composer.parent.parent as LinearLayout
            val host=panel.parent as LinearLayout
            host.visibility=View.VISIBLE
            for(wide in listOf(false,true,false)){
                val c=android.content.res.Configuration(activity.resources.configuration)
                c.screenWidthDp=if(wide)760 else 360;c.screenHeightDp=720
                activity.onConfigurationChanged(c)
                check(host.orientation==(if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL)){"Unexpected call layout for "+c.screenWidthDp}
                val w=if(wide)1800 else 840
                host.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1400,View.MeasureSpec.EXACTLY))
                host.layout(0,0,w,1400)
                check(composer.width>0 && composer.height>0){"Composer not measured"}
                check(panel.height>composer.height){"No room for live text"}
                check((composer.parent as View).bottom<=panel.height){"Composer overflows the panel"}
            }
            first=DuRtcLeg("test","two",factory,null,{second.accept(it)},{_,_->},::stateChange,{})
            second=DuRtcLeg("test","one",factory,null,{
                first.accept(it)
                if(it.optString("kind")=="restart_answer")restartSdp.countDown()
            },{_,message->
                if(message.optString("check")=="after_ice")again.countDown()
                if(message.optString("check")=="delivery")arrived.countDown()
            },::stateChange,{})
            first.offer()
        }
        check(ready.await(30,TimeUnit.SECONDS)){"Data channels did not open"}
        onMain{check(first.post(JSONObject().put("check","delivery")))}
        check(arrived.await(10,TimeUnit.SECONDS)){"No loopback WebRTC message"}
        onMain{check(first.restart77(emptyList()))}
        check(restartSdp.await(15,TimeUnit.SECONDS)){"No ICE restart answer"}
        var sent=false
        for(n in 0..60){
            Thread.sleep(200)
            onMain{sent=first.open && second.open && first.post(JSONObject().put("check","after_ice"))}
            if(sent)break
        }
        check(again.await(10,TimeUnit.SECONDS)){"No message after ICE restart"}
        onMain{
            check(first.pairingCode().isNotBlank() && first.pairingCode()==second.pairingCode())
            first.close();second.close()
        }
    }finally{test.runOnMainSync{activity.finish()};factory.dispose()}
}
