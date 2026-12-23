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
internal fun continuity87(test:Instrumentation,app:Context){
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
    val report=File(app.filesDir,"extra87.txt")
    fun mark(s:String){report.appendText(s+"\n")}
    fun command(s:String){android.os.ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(s)).use{it.readBytes()}}
    fun shot(v:View,name:String){
        val bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        File(app.filesDir,name+"-87.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
        bmp.recycle()
    }
    // Complete the one-time introduction before testing the everyday launcher, as in the entry suite.
    val everyday=GuideChecks(test,app)
    everyday.isolated{
    val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
    app.startActivity(requireNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    val camera=requireNotNull(test.waitForMonitorWithTimeout(monitor,20000))
    test.removeMonitor(monitor)
    val finder=camera.window.decorView
    until("viewfinder question mark"){everyday.find("cam62_Coach")?.isShown==true&&everyday.find("cam62_Monitor")?.isShown==true&&camera.hasWindowFocus()}
    Thread.sleep(1100)
    ui{check(requireNotNull(everyday.find("cam62_Coach")).performClick())}
    until("finder coach"){Coach87.current.get()?.isShowing==true}
    Thread.sleep(1000)
    ui{
        val dialog=requireNotNull(Coach87.current.get())
        val window=requireNotNull(dialog.window).decorView
        check(window.findViewWithTag<android.widget.TextView>("topic87").text.toString()=="Steady the camera")
        shot(window,"FinderCoach")
        dialog.dismiss()
        mark("PASS   Main camera question mark opens the focus lesson")
        Cloud84.listen(true)
    }
    until("listener"){Cloud84.me.isNotEmpty()&&Cloud84.listener}
    ui{camera.finish()}
    test.waitForIdleSync()
    }
    val c=start()
    until("DU connected"){c.internet84&&DuDirectory.online&&Cloud84.number!=peer}
    val root=c.window.decorView
    ui{
        root.findViewWithTag<EditText>("du77_target").setText(peer.takeLast(9))
        check(root.findViewWithTag<View>("du77_call").performClick())
    }
    val packets=IslandLanCallActivity::class.java.getDeclaredField("audioReady").apply{isAccessible=true}
    until("audio",210){c.active()&&packets.getBoolean(c)}
    val begun=IslandAppCallState.startedAt
    check(begun>0L)
    for(wide in listOf(true,false)){
        command("wm size "+if(wide)"1768x2208" else "1080x1920")
        until("same active session"){(c.resources.configuration.screenWidthDp>=600)==wide&&c.active()&&packets.getBoolean(c)&&begun==IslandAppCallState.startedAt}
        Thread.sleep(2200)
        ui{
            check(c.active()&&packets.getBoolean(c)&&begun==IslandAppCallState.startedAt)
            shot(c.findViewById<View>(android.R.id.content),if(wide)"CallWide" else "CallNarrow")
        }
        mark("PASS   Same active call and Android media state after resize to "+if(wide)"wide" else "narrow")
    }
    ui{check(IslandAppCallState.end())}
    until("hang up"){!c.active()&&!Cloud84.finishing84()}
    ui{Cloud84.listen(true);c.finish()}
    test.waitForIdleSync()
    until("listener running after activity closes"){Cloud84.listener}
    command("input keyevent KEYCODE_HOME")
    command("input keyevent KEYCODE_SLEEP")
    val guard=requireNotNull(app.getSystemService(android.app.KeyguardManager::class.java))
    until("lock screen",45){guard.isKeyguardLocked}
    mark("PASS   Android keyguard locked with opt-in listener running")
    until("posted incoming alert on locked emulator",175){Pulse87.records(app).contains("Alert posted · locked")}
    mark("PASS   Incoming DU notification posted with keyguard locked")
    val nm=requireNotNull(app.getSystemService(android.app.NotificationManager::class.java))
    val action=nm.activeNotifications.firstOrNull{it.id==8481}?.notification?.actions?.firstOrNull{it.title.toString().contains("decline",true)}
    if(action!=null)action.actionIntent.send() else {
        val active=requireNotNull(IslandAppCallState.current84())
        ui{check(active.window.decorView.findViewWithTag<View>("du85_decline").performClick())}
    }
    until("decline"){!Cloud84.finishing84()}
    mark("PASS   Decline dispatched")
    command("input keyevent KEYCODE_WAKEUP")
    command("wm dismiss-keyguard")
    ui{Cloud84.listen(false)}
}
