package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import java.io.File

/** A second, isolated test account answers with real ICE, DTLS and RTP. No host APK. */
internal fun verifyCloud84(test:Instrumentation,app:Context){
    fun ui(f:()->Unit){
        var failure:Throwable?=null
        test.runOnMainSync{try{f()}catch(t:Throwable){failure=t}}
        failure?.let{throw it}
    }
    fun until(what:String,steps:Int=150,condition:()->Boolean){
        repeat(steps){
            var ok=false
            Thread.sleep(200)
            ui{ok=condition()}
            if(ok)return
        }
        error("Timed out waiting for "+what+" at "+IslandAppCallState.stage)
    }
    fun start()=test.startActivitySync(Intent(app,IslandLanCallActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandLanCallActivity
    val peer=File(app.filesDir,"test-peer84").readText().trim()
    check(peer.matches(Regex("DU-[1-9][0-9]{8}")))
    val relay=File(app.filesDir,"relay85")
    val forceTurn=relay.exists()
    if(forceTurn){
        val password=relay.readText().trim()
        require(relay.delete())
        val server=org.webrtc.PeerConnection.IceServer.builder("turn:10.0.2.2:3478?transport=tcp")
            .setUsername("du85").setPassword(password).createIceServer()
        Relay85::class.java.getDeclaredField("proof").apply{isAccessible=true}.set(Relay85,server)
    }
    val a=start()
    until("first sign in"){a.internet84 && DuDirectory.online && a.ownHandle()==Cloud84.me && Cloud84.number!=peer}
    val mine=Cloud84.number
    ui{a.finish()}
    test.waitForIdleSync()
    val c=start()
    try{
        until("same identity after reopen"){DuDirectory.online && Cloud84.number==mine && c.ownHandle()==Cloud84.handle(mine)}
        val root=c.window.decorView
        ui{
            root.findViewWithTag<EditText>("du77_target").setText(if(forceTurn)"@field"+peer.takeLast(9) else peer.takeLast(9))
            check(root.findViewWithTag<View>("du77_call").performClick())
        }
        until("WebRTC media and the data channel",210){c.active()}
        val packets=IslandLanCallActivity::class.java.getDeclaredField("audioReady").apply{isAccessible=true}
        until("audio received",75){c.active()&&packets.getBoolean(c)}
        Thread.sleep(5000)
        val route=IslandLanCallActivity::class.java.getDeclaredField("trace77").apply{isAccessible=true}.get(c).toString()
        if(Relay85.servers().first().urls.first().startsWith("turn:"))check("TURN relay" in route){route}
        File(app.filesDir,"media85").writeText(route)
        lateinit var bmp:Bitmap
        ui{
            val v=c.findViewById<View>(android.R.id.content)
            check(c.active() && v.isShown)
            bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888);v.draw(Canvas(bmp))
        }
        File(app.filesDir,"LiveCall-85.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
        bmp.recycle()
        ui{check(IslandAppCallState.end())}
        until("hang up",45){!c.active()}
        until("cloud hang-up delivery",180){!Cloud84.finishing84()}
        until("incoming call",170){root.findViewWithTag<View>("du85_ring")?.isShown==true}
        Thread.sleep(900)
        ui{
            val v=c.findViewById<View>(android.R.id.content)
            check(IslandAppCallState.stage==IslandAppCallState.Stage.RINGING)
            bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888);v.draw(Canvas(bmp))
        }
        File(app.filesDir,"Incoming-85.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
        bmp.recycle()
        ui{check(root.findViewWithTag<View>("du85_decline").performClick())}
        until("decline delivery",160){!Cloud84.finishing84()&&IslandAppCallState.stage!=IslandAppCallState.Stage.RINGING}
        Thread.sleep(800)
    }finally{ui{c.finish()}}
    test.waitForIdleSync()
    val log=test.startActivitySync(Chat86Activity.open(app,"log").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Chat86Activity
    check(Cloud84.history().length()>=2)
    proofShot86(test,app,log,"Log")
    ui{log.finish()}
}
