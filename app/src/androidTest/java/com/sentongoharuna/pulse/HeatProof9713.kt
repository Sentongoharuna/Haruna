package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import java.io.File

/** Run only on the disposable Android 15 CI emulator under simulated severe pressure. */
internal fun heatProof9713(t:Instrumentation,app:Context){
    val packet=Packet98(0,1200L,android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME,ByteArray(12),true)
    val meta=packet.meta(80L)
    check(meta.flags==packet.flags && meta.size==12 && meta.presentationTimeUs==1120L)
    val power=app.getSystemService(PowerManager::class.java)
    check(power.currentThermalStatus==PowerManager.THERMAL_STATUS_SEVERE)
    val a=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
    val rig=a.rig
    fun ui(block:()->Unit){
        var error:Throwable?=null
        t.runOnMainSync{try{block()}catch(e:Throwable){error=e}}
        error?.let{throw it}
    }
    fun waitFor(seconds:Int,stage:String,ok:()->Boolean){
        val end=SystemClock.elapsedRealtime()+seconds*1000L
        while(SystemClock.elapsedRealtime()<end){
            var done=false
            ui{done=ok()}
            if(done)return
            Thread.sleep(200)
        }
        error("Timeout at $stage, suspended=${rig.suspended}, rolling=${rig.rolling}, ${rig.issue}")
    }
    fun control(id:String)=checkNotNull(a.window.decorView.findViewWithTag<View>("cine94.$id"))
    fun tap(id:String)=ui{val v=control(id);check(v.isEnabled&&v.performClick()){id}}
    fun shot(name:String){
        Thread.sleep(850)
        val bmp=checkNotNull(t.uiAutomation.takeScreenshot())
        try{File(app.filesDir,"$name-94.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}}
        finally{bmp.recycle()}
    }
    fun deck(id:String)=ui{
        val v=Desk98.open.get()?.window?.decorView?.findViewWithTag<View>("du98.$id")
        check(v?.performClick()==true){id}
    }
    val prefs98=Vault98.prefs(app)
    val auditUris=linkedMapOf<String,android.net.Uri>()
    val syncLog=File(app.filesDir,"sync36.txt")
    syncLog.writeText("")
    fun audit(name:String,uri:android.net.Uri,flow:String){
        auditUris[name]=uri
        val s=TakeCheck28.inspect(app,uri)
        val line="$name · ${s.count} video samples · ${s.span/1000} ms\n"+Review32.syncCheck(s)+"\n"+flow+"\n"
        syncLog.appendText(line)
        android.util.Log.i("Sync36",line)
    }
    try{
        waitFor(45,"severe launch"){rig.ready&&control("record").isEnabled}
        tap("Film")
        waitFor(12,"film warning"){(control("notice") as TextView).text.contains("High heat")}
        shot("HotFilm")
        tap("Camera")
        tap("cool")
        waitFor(8,"manual pause"){rig.suspended}
        tap("resume")
        waitFor(45,"manual resume"){rig.ready&&control("record").isEnabled}
        shot("HotReady")
        prefs98.edit().clear().putInt("pre",5).putInt("segment",5).putInt("safe",12).putInt("hum",50).apply()
        tap("desk98")
        deck("buffer");deck("journal")
        shot("Guard98")
        deck("tab1");deck("wav");deck("loud")
        shot("Sound98")
        deck("tab2");deck("mix");deck("comp");deck("limit")
        shot("Mix98")
        deck("done")
        ui{rig.audio=true;rig.limitSeconds=0}
        tap("record")
        waitFor(10,"prompt"){a.recordPrompt?.isShowing==true}
        ui{checkNotNull(a.recordPrompt).getButton(AlertDialog.BUTTON_POSITIVE).performClick()}
        waitFor(25,"recording"){rig.started>0L}
        waitFor(20,"armed"){rig.pcm33?.session?.let{it.armed && it.pre.span>1_000_000L}==true}
        shot("Armed98")
        tap("record")
        Thread.sleep(7000)
        val initial=a.display?.rotation?:0
        try{
            check(t.uiAutomation.setRotation((initial+1)%4))
            Thread.sleep(8000)
            ui{check(rig.rolling&&!rig.stopping&&!rig.suspended)}
            check(t.uiAutomation.setRotation(initial))
            Thread.sleep(11000)
        }finally{t.uiAutomation.setRotation(android.app.UiAutomation.ROTATION_UNFREEZE)}
        ui{check(rig.rolling&&!rig.stopping&&!rig.suspended&&control("record").isEnabled)}
        check(power.currentThermalStatus==PowerManager.THERMAL_STATUS_SEVERE)
        shot("HotRecording")
        tap("record")
        waitFor(45,"manual stop"){!rig.rolling&&rig.lastFile!=null}
        val file=checkNotNull(rig.lastFile)
        android.util.Log.i("Sync36","Master ${file.length()} bytes · ${prefs98.getString("parts98",null)}")
        waitFor(40,"file inspection"){CineMedia94.data(file).optString("state")=="inspected"}
        val j=CineMedia94.data(file)
        audit("Cinematic",android.net.Uri.fromFile(file),j.optString("flow35"))
        check(j.getInt("heatAtStart")==3&&j.getInt("heatAtEnd")==3)
        check(j.getInt("finalizeError")==0&&j.getDouble("durationSec")>15&&j.getInt("timestamps")>1)
        check(j.optString("stopReason").isBlank())
        File(app.filesDir,"heat-proof.json").writeText(org.json.JSONObject().apply{
            for(key in listOf("durationSec","heatAtStart","heatAtEnd","fileWidth","fileHeight","timestamps","finalizeError","stopReason"))put(key,j.get(key))
        }.toString())
        waitFor(25,"companion files"){prefs98.contains("parts98")&&prefs98.contains("last98")}
        val copies=Vault98.dir(app).listFiles().orEmpty().toList()
        val wav=copies.filter{it.extension=="wav"}
        val parts=copies.filter{it.extension=="mp4"&&it.name.contains("_part")}
        val message=buildString{
            appendLine(prefs98.getString("last98",null))
            appendLine(prefs98.getString("parts98",null))
            for(w in wav){
                val b=java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                w.inputStream().use{java.io.DataInputStream(it).readFully(b.array())}
                check(b.getInt(40)+44L==w.length() && w.length()>44)
                appendLine("${w.name}   ${w.length()} bytes")
            }
        }
        android.util.Log.i("Sync36",message)
        check(wav.size>=3&&parts.size>=2)
        val rebuilt=Files98.join(app,parts)
        val result=TakeCheck28.inspect(app,android.net.Uri.fromFile(rebuilt))
        check(result.count>0 && result.span>15_000_000)
        val original98=TakeCheck28.inspect(app,android.net.Uri.fromFile(file))
        check(original98.count==result.count && kotlin.math.abs(original98.span-result.span)<100000L){
            "Rebuilt ${result.count}/${original98.count} frames. Span delta ${result.span-original98.span} µs"
        }
        // Recreate an interrupted part from real codec output, independent
        // of the race between file creation and the segment worker.
        val torn=File(Vault98.dir(app),"test_torn.duj")
        val ex=android.media.MediaExtractor()
        try{
            ex.setDataSource(parts.first().path)
            val formats=(0 until ex.trackCount).associateWith{ex.getTrackFormat(it)}
            val writer=Journal9811.Writer(torn,formats,0)
            try{
                formats.keys.forEach{ex.selectTrack(it)}
                val data=java.nio.ByteBuffer.allocate(8*1024*1024)
                while(ex.sampleTrackIndex>=0){
                    data.clear()
                    val size=ex.readSampleData(data,0)
                    if(size<=0)break
                    val payload=ByteArray(size)
                    data.position(0);data.get(payload)
                    writer.add(Packet98(ex.sampleTrackIndex,ex.sampleTime,ex.sampleFlags and 1,payload,false))
                    if(!ex.advance())break
                }
            }finally{writer.close(false)}
        }finally{ex.release()}
        java.io.RandomAccessFile(torn,"rw").use{it.setLength(it.length()-13)}
        val rescue=Journal9811.recover(app,torn)
        val speed=Files98.test(app,null)
        Vault98.note(app,"speed98",speed)
        File(app.filesDir,"studio98.txt").writeText(message+"Rejoined ${parts.size} parts · ${result.count} frames · ${result.span/1000} ms\n"+Review32.syncCheck(result)+"\n"+rescue+"\n"+speed)
        ui{Desk98(a).show(3)}
        shot("Files98");deck("done")
    }finally{prefs98.edit().clear().apply();ui{a.finish()}}
    t.waitForIdleSync()
    // Verify the actual main Video button and the recovered file in the same Activity.
    val main=t.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaAllProCameraActivity
    try{
        fun streaming()=main.window.decorView.findViewWithTag<View>("camera_open_workflow")?.isShown==true &&
            main.studioPreview().previewStreamState.value==androidx.camera.view.PreviewView.StreamState.STREAMING
        waitFor(40,"main preview"){streaming()}
        ui{
            val dial=main.viewfinderDials(3).first{it.name=="Capture mode"}
            val video=dial.values.indexOf("VIDEO")
            if(video>=0&&video!=dial.index)dial.apply?.invoke(video)
        }
        Thread.sleep(1800)
        waitFor(25,"main video"){streaming()&&main.window.decorView.findViewWithTag<View>("gi4_professional_record_tally")?.isEnabled==true}
        val settings=app.duSharedPreferences("studio_MAIN",Context.MODE_PRIVATE)
        val before=settings.getString("original",null)
        val field=FieldStore9732(app,Cam19.MAIN)
        fun desk(){
            ui{
                val opener=checkNotNull(main.window.decorView.findViewWithTag<View>("camera_open_workflow"))
                check(opener.performLongClick())
            }
            Thread.sleep(500)
            ui{
                val studio=checkNotNull(IconStudio973.open.get()?.window?.decorView)
                check(studio.findViewWithTag<View>("dock973_field").performClick())
            }
            Thread.sleep(500)
        }
        fun action(id:String)=ui{
            val panel=checkNotNull(FieldDesk9732.open.get()?.window?.decorView)
            val button=checkNotNull(panel.findViewWithTag<View>("fd32_"+id)){"Missing "+id}
            check(button.performClick()){id}
        }
        desk()
        action("access1");action("access3");action("access8")
        check(field.read("dock")==266)
        shot("Access32")
        action("tab4");action("quick");action("advance");action("slate")
        check(field.list("shots").size==3 && field.on("advance"))
        shot("Plan32")
        action("tab3");action("meter");action("done")
        waitFor(20,"main after setup"){main.hasWindowFocus()&&streaming()}
        ui{main.pressStudioRecord()}
        waitFor(25,"main recording under severe pressure"){
            if(!main.studioRecording())android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
                .mapNotNull{it.findViewById<android.widget.Button>(android.R.id.button1)}
                .firstOrNull{it.text.toString().equals("Use for this take",true)}?.performClick()
            main.studioRecording()
        }
        // PNG compression on a two-core emulator can extend the trial past the 15 s
        // segment boundary. Collect the live images now and encode them after Stop.
        val samples=mutableListOf<Pair<String,Bitmap>>()
        try{
            Thread.sleep(2400)
            samples+="MainHeat" to checkNotNull(t.uiAutomation.takeScreenshot())
            ui{check(main.studioRecording()&&power.currentThermalStatus==PowerManager.THERMAL_STATUS_SEVERE)}
            File(app.filesDir,"waiting9721.txt").writeText("ready")
            waitFor(25,"continuity across thermal change"){power.currentThermalStatus in 0..2&&main.studioRecording()}
            Thread.sleep(2400)
            samples+="MainRecovered" to checkNotNull(t.uiAutomation.takeScreenshot())
            ui{check(main.studioRecording());main.pressStudioRecord()}
            for((name,bmp) in samples)File(app.filesDir,"$name-94.png").outputStream().use{
                check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))
            }
        }finally{samples.forEach{it.second.recycle()}}
        waitFor(35,"saved main take"){
            settings.getString("original",null)?.let{it!=before&&ResolutionReceipt.read(app,android.net.Uri.parse(it))!=null}==true
        }
        val uri=android.net.Uri.parse(settings.getString("original",null)!!)
        val info=ClarityExport.info(app,uri)
        check(info.duration>4000&&info.w>0&&info.h>0)
        val entry=field.list("takes").single()
        check(entry.optLong("duration")>0 && entry.optLong("bytes")>0)
        check(entry.optString("title")=="Wide establishing shot" && field.read("index")==1)
        check(entry.optString("uri")==uri.toString())
        waitFor(25,"preview after saving"){streaming() && !main.studioRecording()}
        desk()
        action("tab5");action("take0");shot("Review32")
        check(Review32.report(app,uri).contains("frames"))
        val flow35=entry.optString("flow35")
        audit("Main",uri,flow35)
        check(flow35.contains("Video   ")&&flow35.contains("Audio   ")){flow35}
        Thread.sleep(1850);shot("Flow35")
        val written34=entry.optInt("written34")
        val saved34=TakeCheck28.inspect(app,uri).count
        check(written34>0&&written34==saved34){"Main video wrote $written34 and saved $saved34"}
        action("sync")
        waitFor(30,"saved sync offsets"){
            main.window.decorView.isAttachedToWindow &&
                FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<TextView>("flow35_file")
                    ?.text?.contains("Longest audio interval")==true
        }
        ui{FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<View>("flow35_file")?.let{
            it.requestRectangleOnScreen(android.graphics.Rect(0,0,it.width,it.height),true)
        }}
        shot("Receipt34")
        val candidates=Review32.highlights(app,uri,entry)
        check(candidates.size in 1..3 && candidates.all{it.first in 0 until info.duration})
        field.set("mb",3);field.set("height",480)
        field.set("speech",36);field.set("cut",80);field.set("gate",30)
        field.set("track33",1)
        action("deliver")
        waitFor(20,"Delivery controls"){FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<View>("fd32_render")!=null}
        shot("Delivery32")
        action("render")
        waitFor(330,"Delivery saved and checked"){
            check(field.text("exportError34").isEmpty()){field.text("exportError34")}
            field.text("delivered")==entry.optString("id")&&
                FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<View>("fd32_exported")!=null
        }
        shot("Export32")
        action("detail")
        action("tab3");Thread.sleep(2000);shot("Sound32")
        // Only this disposable emulator runs heatProof9713. No physical microphone or file.
        val virtual=app.getSystemService(android.media.AudioManager::class.java)
            .getDevices(android.media.AudioManager.GET_DEVICES_INPUTS).firstOrNull{
                it.type==android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC}
        fun probe35()=android.view.inspector.WindowInspector.getGlobalWindowViews().firstOrNull{it.tag=="input35_probe"}
        if(virtual!=null){
            ui{InputProbe35.run(main,virtual)}
            Thread.sleep(11000)
            shot("Input35")
            ui{
                val probe=checkNotNull(probe35())
                val msg=probe.findViewById<TextView>(android.R.id.message)?.text
                File(app.filesDir,"input35.txt").writeText(msg.toString())
                check(probe.findViewById<View>(android.R.id.button2).performClick())
            }
        }else{
            File(app.filesDir,"input35.txt").writeText("No emulator input")
            shot("Input35")
        }
        action("tab2");action("sample");action("rgb");action("mask3");shot("Exposure32")
        fun panel32(tag:String)=android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
            .firstOrNull{it.findViewWithTag<View>(tag)!=null}
        action("photo")
        waitFor(55,"Edited preview"){panel32("photo32_image")?.findViewWithTag<android.widget.ImageView>("photo32_image")?.drawable!=null}
        shot("Photo32")
        ui{check(panel32("photo32_save")!!.findViewWithTag<View>("photo32_save").performClick())}
        waitFor(25,"Saved photo copy"){
            panel32("photo32_status")?.findViewWithTag<TextView>("photo32_status")?.text?.contains("Saved a new JPEG")==true
        }
        ui{check(panel32("photo32_image")!!.findViewById<View>(android.R.id.button2).performClick())}
        action("tab1");action("axis");action("frame.reserve");shot("Frame32")
        action("done")
        Thread.sleep(900)
        shot("Guides32")
        ui{Coach32.open(main)}
        waitFor(12,"Production assistant"){panel32("crew32_go")!=null}
        ui{
            val host=panel32("crew32_go")!!
            check(a.rig.fps!=0||a.rig.rateText=="Auto")
            val q=host.findViewWithTag<android.widget.EditText>("crew32_question")
            val ask=host.findViewWithTag<View>("crew32_go")
            q.setText("Filming an interview");ask.performClick()
            check(host.findViewWithTag<TextView>("crew32_answer").text.contains("1/50"))
            q.setText("What about sound?");ask.performClick()
            check(host.findViewWithTag<TextView>("crew32_answer").text.contains("Interview"))
        }
        shot("Coach32")
        ui{
            val host=panel32("crew32_go")!!
            val q=host.findViewWithTag<android.widget.EditText>("crew32_question")
            val ask=host.findViewWithTag<View>("crew32_go")
            val out=host.findViewWithTag<TextView>("crew32_answer")
            q.setText("25 fps and 180°");ask.performClick()
            check(out.text.contains("1/50"))
            q.setText("at 50 instead?");ask.performClick()
            check(out.text.contains("1/100"))
            q.setText("why?");ask.performClick()
            check(out.text.contains("frame rate"))
        }
        shot("Coach33")
        ui{
            val box=panel32("crew32_go")!!.findViewWithTag<android.widget.CheckBox>("production34_ai")
            check(!box.isChecked)
            box.performClick()
            check(box.isChecked)
        }
        shot("Coach34")
        ui{check(panel32("crew32_go")!!.findViewWithTag<View>("coach35_test").performClick())}
        waitFor(100,"Local generation result or explicit fallback"){
            panel32("crew32_go")!!.findViewWithTag<TextView>("coach35_result").text.toString().let{it.isNotBlank()&&!it.contains("Checking local answer")&&!it.startsWith("Uses your next")}
        }
        shot("Coach35")
        ui{check(panel32("crew32_go")!!.findViewById<View>(android.R.id.button2).performClick())}
        waitFor(15,"Camera after production assistant"){main.hasWindowFocus()&&streaming()}
        ui{
            val mode=main.window.decorView.findViewWithTag<View>("camera_tab_MAIN")
            check(mode.performClick())
        }
        Thread.sleep(500)
        action("reset")
        check(field.read("dock")==0)
        action("tab1");action("resetFrame");action("done")
        check(!field.on("frame.on"))
        File(app.filesDir,"desk32.txt").writeText("Virtual input "+File(app.filesDir,"input35.txt").readText()+"\n"+Review32.report(app,uri,written34)+"\n"+ "$flow35\nMain video wrote $written34 and saved $saved34 · Plan 3 · blocked 0 · saved 1 · next shot 2 · samples "+entry.optInt("samples")+" · highlights "+candidates.size+" · delivery verified · JPEG saved · angle follow-up 1/100 · "+entry.optString("issues33")+" · "+entry.optString("pcm33")+" · "+field.text("trackingReceipt33"))
        File(app.filesDir,"main-recovery.txt").writeText("durationMs=${info.duration} width=${info.w} height=${info.h} fps=${info.fps}")
        for((name,uri105) in auditUris)auditSound105(app,name,uri105,syncLog)
    }finally{ui{main.finish()}}
}
