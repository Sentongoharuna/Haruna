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
    val began=android.os.SystemClock.elapsedRealtime()
    fun mark(step:String){
        val ms=android.os.SystemClock.elapsedRealtime()-began
        android.util.Log.i("DU93proof","$ms ms · $step")
    }
    mark("Start")
    check(Coach87.count89()>=100)
    check(Lessons89.rows.all{it.size==5&&it.all(String::isNotBlank)})
    check(Coach87.suggestion("eddoboozi")=="Kebera eddoboozi")
    check(Coach87.suggestion("mwanga")=="Boresha mwanga")
    check(Coach87.suggestion("How can I get incoming calls?")=="Fix a quiet phone")
    check(Coach87.suggestion("Why do calls drop on Wi-Fi?")=="Move between networks")
    check(Coach87.suggestion("Pause a video upload")=="Manage a transfer")
    check(Coach87.suggestion("Move my number and restore backup")=="Move your account")
    check(Coach87.suggestion("","Camera · Main")=="Steady the camera")
    check(Coach87.suggestion("","Chat")=="Verify a chat")
    check(Coach87.suggestion("zzzzzzz")==null)
    check(Coach87.suggestion("calendar conflict")=="Link a calendar")
    check(Coach87.suggestion("withdraw consent")=="Take private minutes")
    check(Coach87.suggestion("agenda timer")=="Time the agenda")
    check(Coach87.suggestion("xlsx")=="Export a meeting report")
    val peer=File(app.filesDir,"test-peer86").readText().trim()
    fun ui(f:()->Unit){
        var failure:Throwable?=null
        test.runOnMainSync{try{f()}catch(t:Throwable){failure=t}}
        failure?.let{throw it}
    }
    fun until(label:String,condition:()->Boolean){
        repeat(148){
            Thread.sleep(500)
            if(condition()){mark(label);return}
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
    ui{
        root.findViewWithTag<EditText>("draft86").apply{setText("Please keep this draft");setSelection(7)}
    }
    val wasWide=a.resources.configuration.screenWidthDp>=600
    fun resize(wide:Boolean){
        val size=if(wide)"1768x2208" else "1080x1920"
        android.os.ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm size "+size)).use{it.readBytes()}
        Thread.sleep(1600)
        ui{
            check((a.resources.configuration.screenWidthDp>=600)==wide)
            val input=root.findViewWithTag<EditText>("draft86")
            check(input.text.toString()=="Please keep this draft"&&input.selectionStart==7)
        }
    }
    resize(!wasWide)
    proofShot86(test,app,a,"Resized")
    resize(wasWide)
    ui{a.onBackPressed()}
    proofShot86(test,app,a,"Connect")
    ui{a.finish()}
    test.waitForIdleSync()
    // A fresh activity must recover the draft after the previous editor was destroyed.
    val reopened=start("home")
    ui{
        reopened.thread(people)
        val editor=reopened.findViewById<android.view.View>(android.R.id.content).findViewWithTag<EditText>("draft86")
        check(editor.text.toString()=="Please keep this draft")
        reopened.finish()
    }
    test.waitForIdleSync()
    val prefs93=app.duSharedPreferences("mail86",0)
    val protected93=Private93.key(Cloud84.me,room)
    try {
        prefs93.edit().putBoolean(protected93,true).commit()
        check(Private93.hidden(app,Cloud84.me,room))
        check(Mail86.unread90(Cloud84.me,peer)==0)
        check(!Private93.locked(app,Cloud84.me,room+"x"))
    }finally{prefs93.edit().remove(protected93).commit()}
    mark("Draft, resize and privacy checks done")
    val widget=start("tools")
    proofShot86(test,app,widget,"Widget")
    ui{widget.preview87(0)}
    proofShot86(test,app,widget,"Compact")
    ui{widget.preview87(1)}
    proofShot86(test,app,widget,"Standard")
    ui{widget.finish()}
    for((page,name) in listOf("network" to "Lab","files" to "Transfer","move" to "Archive")){
        mark(name)
        val page87=start(page)
        Thread.sleep(1250)
        if(page=="files")ui{
            val toggle=page87.findViewById<View>(android.R.id.content).findViewWithTag<View>("wifi88")
            check(toggle.performClick())
            check(Mail86.wifi88())
            Mail86.setWifi88(false)
        }
        proofShot86(test,app,page87,name)
        if(page=="network"){
            ui{check(page87.findViewById<View>(android.R.id.content).findViewWithTag<View>("help87").performClick())}
            Thread.sleep(750)
            ui{
                val coach=requireNotNull(CoachPanel95.current.get())
                val panel=requireNotNull(coach.window).decorView
                check(panel.findViewWithTag<View>("coach95.explain")==null)
                check(panel.findViewWithTag<View>("coach95.ask").performClick())
            }
            Thread.sleep(750)
            ui{
                val dialog=requireNotNull(Coach87.current.get())
                val v=requireNotNull(dialog.window).decorView
                v.findViewWithTag<EditText>("ask87").setText("How can I get incoming calls?")
                check(v.findViewWithTag<android.widget.TextView>("topic87").text.toString()=="Fix a quiet phone")
                check(v.findViewWithTag<android.widget.TextView>("go87").text.toString().contains("Connection lab"))
                for(tag in listOf("speak88","speed88","check88")){
                    val button=v.findViewWithTag<View>(tag)
                    val visible=android.graphics.Rect()
                    check(button.isEnabled && button.getGlobalVisibleRect(visible) &&
                        visible.height()>=button.height-2 && visible.width()>=button.width-2){"Hidden coach control "+tag}
                }
                check(v.findViewWithTag<View>("speed88").performClick())
                check(v.findViewWithTag<View>("check88").isEnabled)
                check(Check88.details(page87).contains("Microphone"))
                v.findViewWithTag<EditText>("ask87").apply{
                    setText("")
                    for(letter in "what next")append(letter.toString())
                }
                check(v.findViewWithTag<android.widget.TextView>("topic87").text.toString()=="Fix a quiet phone")
                check(v.findViewWithTag<View>("next87").performClick())
            }
            Thread.sleep(700)
            ui{
                val d=requireNotNull(Coach87.current.get())
                val v=requireNotNull(d.window).decorView
                val image=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
                v.draw(Canvas(image))
                File(app.filesDir,"Coach-86.png").outputStream().use{check(image.compress(Bitmap.CompressFormat.PNG,100,it))}
                image.recycle()
                check(v.findViewWithTag<View>("lang89.1").performClick())
                check(v.findViewWithTag<android.widget.TextView>("topic87").text.toString()=="Yakusa ekifaananyi")
                check(v.findViewWithTag<View>("lang89.2").performClick())
                check(v.findViewWithTag<android.widget.TextView>("topic87").text.toString()=="Lenga picha")
                check(v.findViewWithTag<View>("lang89.0").performClick())
                check(v.findViewWithTag<View>("lab89").performClick())
            }
            fun capture89(d:android.app.Dialog,name:String){
                val view=requireNotNull(d.window).decorView
                val frame=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                view.draw(Canvas(frame))
                File(app.filesDir,name+"-86.png").outputStream().use{check(frame.compress(Bitmap.CompressFormat.PNG,100,it))}
                frame.recycle();d.dismiss()
            }
            Thread.sleep(700)
            ui{
                val d=requireNotNull(Lab89.current.get())
                d.findViewById<View>(android.R.id.content).findViewWithTag<android.widget.SeekBar>("split89").progress=43
                capture89(d,"Compare")
                requireNotNull(Coach87.current.get()).dismiss()
                check(page87.findViewById<View>(android.R.id.content).findViewWithTag<View>("island89").performClick())
            }
            Thread.sleep(700)
            ui{capture89(requireNotNull(Island89.current.get()),"Island")}
        }
        ui{page87.finish()}
        test.waitForIdleSync()
    }
    Cloud84.save(peer,"Site office")
    Pulse87.saveFav(app,listOf(peer))
    mark("Archive round trip")
    val key=Box86.key()
    val bytes=Vault87.export(app,key)
    val backup=Vault87.open(bytes.inputStream(),key)
    check(backup.getJSONArray("chats").length()>=3)
    check(backup.getJSONObject("saved").getString(peer)=="Site office")
    check(runCatching{Vault87.open(bytes.inputStream(),Box86.key())}.isFailure)
    check(Vault87.merge(app,backup)==0)
    check(Vault87.check88(app,backup).contains("Contacts   1 / 1"))
    check(Vault87.merge(app,backup)==0)
    val originalOwner=backup.getString("owner")
    backup.put("owner","wrong-owner")
    check(runCatching{Vault87.merge(app,backup)}.isFailure)
    backup.put("owner",originalOwner)
    check(Mail86.list(room).size>=3)
    val id=java.util.UUID.randomUUID().toString()
    Cloud84.record(peer,id,"Missed")
    check(Pulse87.unseen(app)==1)
    Cloud84.record(peer,id,"Missed")
    check(Pulse87.unseen(app)==1)
    Cloud84.finish85(id,63,4096,"test",2,920L,1)
    val history=Cloud84.history()
    check(history.getJSONObject(0).getLong("gap88")==920L)
    check(Vault87.csv(listOf(history.getJSONObject(0))).contains(Cloud84.label(peer)))
    Pulse87.mark(app);check(Pulse87.unseen(app)==0)
    Cloud84.remove86(id)
    val widget87=start("tools")
    proofShot86(test,app,widget87,"Favourites")
    ui{widget87.finish()}
    test.waitForIdleSync()
    val again=test.startActivitySync(Chat86Activity.direct(app,peer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Chat86Activity
    check(Mail86.list(room).count{it.str("from")==peer}>=2)
    ui{again.finish()}
    test.waitForIdleSync()
    val before=Glass93.config(app)
    val oldStudio=InterfaceSkin.custom(app)
    val account=Cloud84.me
    fun base93(which:Int){
        mark("Appearance $which")
        val intent=Intent(app,GlassStudio93::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val studio=test.startActivitySync(intent) as GlassStudio93
        ui{
            val root=studio.findViewById<View>(android.R.id.content)
            check(root.findViewWithTag<View>("glass93.base.$which").performClick())
            check(Glass93.on(app)==(which==1))
        }
        Thread.sleep(360)
        ui{
            val root=studio.findViewById<View>(android.R.id.content)
            check(root.findViewWithTag<View>("glass93.apply").performClick())
        }
        test.waitForIdleSync()
        check(Glass93.on(app)==(which==0))
        check(InterfaceSkin.custom(app)==oldStudio && Cloud84.me==account)
    }
    try{
        check(Glass93.on(app))
        base93(1)
        val classic=start("home")
        ui{check(!Glass93.on(classic));classic.finish()}
        test.waitForIdleSync()
        base93(0)
        check(Glass93.config(app)==before)
        check(Mail86.list(room).count{it.str("from")==peer}>=2)
    }finally{ui{Glass93.save(app,before)}}
    mark("Both bases restored")
    val src09=File.createTempFile("voice09",".m4a",app.cacheDir)
    val out09=File.createTempFile("trim09",".m4a",app.cacheDir)
    try{
        test.context.assets.open("tone56.m4a").use{input->src09.outputStream().use{input.copyTo(it)}}
        check(runCatching{VoiceCut09.cut(src09,out09,850,600)}.isFailure)
        VoiceCut09.cut(src09,out09,200,950)
        val meta=android.media.MediaMetadataRetriever()
        try{
            meta.setDataSource(out09.path)
            val length=meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            check(length!=null&&length in 650L..850L){"Unexpected trim duration $length"}
        }finally{meta.release()}
    }finally{src09.delete();out09.delete()}
    mark("Trimmed AAC sample and checked duration")
}
