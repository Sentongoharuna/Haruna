package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import java.io.File

internal fun proofShot86(test:Instrumentation, app:Context, a:Chat86Activity, name:String){
    Thread.sleep(850)
    lateinit var bmp:Bitmap
    test.runOnMainSync{
        val v=a.findViewById<View>(android.R.id.content)
        bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
    }
    File(app.filesDir,name+"-86.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
    bmp.recycle()
}
internal fun proof86(test:Instrumentation,app:Context){
    val peer=File(app.filesDir,"test-peer86").readText().trim()
    fun ui(f:()->Unit){
        var failure:Throwable?=null
        test.runOnMainSync{try{f()}catch(t:Throwable){failure=t}}
        failure?.let{throw it}
    }
    fun until(label:String,condition:()->Boolean){
        repeat(148){
            Thread.sleep(500)
            if(condition())return
            if(it%6==0)Mail86.kick()
        }
        error("Timed out for "+label+" · "+Mail86.state)
    }
    fun start(page:String)=test.startActivitySync(Chat86Activity.open(app,page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Chat86Activity
    val a=start("home")
    until("register"){Cloud84.me.isNotBlank()&&Mail86.state=="Connected"}
    val people=listOf(Cloud84.me,peer)
    val room=peerRoom86(people)
    val root=a.findViewById<View>(android.R.id.content)
    ui{
        a.thread(people)
        root.findViewWithTag<EditText>("draft86").setText("Can you check the plans before our call?")
        check(root.findViewWithTag<View>("send86").performClick())
    }
    until("reply and receipt"){val rows=Mail86.list(room);rows.any{it.str("from")==peer}&&rows.any{it.str("ack."+peer)=="read"}}
    val file=File(app.cacheDir,"send86-check.txt").apply{writeText("Kampala site plan\n".repeat(18000))}
    Mail86.send(compose86(people,kind="file").put("text","Kampala site plan.txt").put("mime","text/plain"),file)
    until("two-part file and receipt"){
        val rows=Mail86.list(room)
        rows.count{it.str("from")==peer}>=2&&rows.any{it.str("kind")=="file"&&it.str("ack."+peer)=="read"}
    }
    Thread.sleep(2200)
    proofShot86(test,app,a,"Thread")
    ui{a.onBackPressed()}
    proofShot86(test,app,a,"Connect")
    ui{a.finish()}
    test.waitForIdleSync()
    val widget=start("tools")
    proofShot86(test,app,widget,"Widget")
    ui{widget.finish()}
    test.waitForIdleSync()
    val again=test.startActivitySync(Chat86Activity.direct(app,peer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Chat86Activity
    check(Mail86.list(room).count{it.str("from")==peer}>=2)
    ui{again.finish()}
}
