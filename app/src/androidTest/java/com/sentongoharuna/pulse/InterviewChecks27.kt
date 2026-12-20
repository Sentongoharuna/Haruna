package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.util.concurrent.*
import org.json.JSONObject

/** CI-only stock interview, installed in androidTest assets. No footage is packaged with the application. */
internal fun checkExport27(test:Instrumentation,app:Context) {
    val src=File(app.filesDir,"fixture27.mp4")
    test.context.assets.open("fixture27.mp4").use{input->src.outputStream().use{input.copyTo(it)}}
    check(src.length()>100000)
    val dir=File(app.filesDir,"evidence27").apply{mkdirs()}
    val pts48=longArrayOf(0,33001,66661,100000)
    check(InterviewBurn48.aligned(pts48,longArrayOf(0,33000,66667,100000)))
    check(!InterviewBurn48.aligned(pts48,longArrayOf(0,33000,100000)))
    check(!InterviewBurn48.aligned(pts48,longArrayOf(0,33000,78000,100000)))
    check(!InterviewBurn48.aligned(pts48,longArrayOf(0,33000,33000,100000)))
    val taps=Turns47()
    taps.reset("Test marker 1 · original view\nTest marker 2 · cropped view of the same take\nTest marker 3 · two moments from the same take")
    for(ms in listOf(600L,2450L,2800L,10500L,12000L,14000L,14500L,22500L,24000L,25100L,25400L,30300L))taps.tap(ms)
    val turns=taps.finish(30400L)
    check(turns.size==3 && turns.first().a0-turns.first().q1==350L)
    check(Store47.compare("I counted 42","I counted 45").startsWith("Different numbers"))
    check(Store47.compare("I did","I did not").startsWith("Negation"))
    val plan=Plan27(0,0xff6eeadd.toInt(),density=3,speaker="DU   /   SILENT CAMERA TEST",cues47=turns.mapIndexed{i,q->q.copy(answer=listOf("Test answer interval · original view","Test answer interval · closer view","Two views of one guest · test interval")[i])},
        // The fixture is edited. Mark the subject on the incoming image at each cut, as with a live tap.
        picks=listOf(Pick27(12000L,.46f,.44f,.5625f,false,true),Pick27(24000L,.46f,.24f,.5625f,false,true)))
    val before=src.length()
    val result=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    val input=Uri.fromFile(src)
    val meta=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("DU27_Interview","INTERVIEW",System.currentTimeMillis(),
        "",null,null,null,null,null,null,null,true,brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),interviewPlan=plan,
        detail28=Picture31(look=Look31.NATURAL).plan(Detail28()))
    test.runOnMainSync {
        DevelopUgandaFivemods9DualOutputExporter(app,{false}){result.complete(it)}.enqueue(input,meta)
    }
    val outcome=result.get(2150,TimeUnit.SECONDS)
    val uri=requireNotNull(outcome.brandUri){outcome.detail}
    check(src.length()==before)
    val output=File(dir,"Interview.mp4")
    app.contentResolver.openInputStream(uri)!!.use{f->output.outputStream().use{f.copyTo(it)}}
    val review=File(dir,"Review47.mp4")
    val third=requireNotNull(outcome.review47){outcome.detail}
    check(third!=uri)
    app.contentResolver.openInputStream(third)!!.use{stream->review.outputStream().use{stream.copyTo(it)}}
    src.copyTo(File(dir,"Clean47.mp4"),true)
    val record=JSONObject(requireNotNull(app.duSharedPreferences("interview27.takes",0).getString(uri.toString(),null)))
    val doc=requireNotNull(Store47.read(app,record))
    check(doc.optInt("sampleRows")>100 && doc.notes47().isNotEmpty())
    check(doc.turns47()==plan.cues47)
    val board=doc.getJSONObject("burn49")
    check(board.getInt("crops")==board.getInt("frames")*18)
    check(board.getJSONArray("keys").length()>=39)
    check(record.optString("review47")==third.toString())
    for(ext in listOf("pdf","csv","json")){
        val saved=Reports47.render(app,JSONObject(doc.toString()),ext)
        check(saved.length()>200)
        saved.copyTo(File(dir,"Report47."+ext),true)
    }
    val file=File(app.filesDir,"interviews27/"+record.getString("report"))
    file.copyTo(File(dir,"Readings.csv"),true)
    val rows=file.readLines()
    val timed=rows.drop(1).map{it.split(",")}
    val columns=rows.first().split(",")
    for(s in listOf("Eye opening","Eye A","Eye B","Lip width","Lip opening","Chin travel","Head yaw")){
        val column=columns.indexOfFirst{it.startsWith(s)}
        check(timed.mapNotNull{it[column].toFloatOrNull()}.distinct().size>=4){"Missing changing $s"}
    }
    check(record.getInt("count")>650){"Unexpected loss of lock · "+record.getInt("count")}
    check(timed.last().first().toLong()>=30000)
    check(timed.count{it.first().toLong()>=24000 && it[2].toInt()>1}>20){"Second face unavailable in paired view"}
    check(timed.any{it[columns.indexOfFirst{c->c.startsWith("Last blink")}].toFloatOrNull()?.let{v->v in 25f..470f}==true}){"Bilateral closure and reopening missing"}
    check(record.getJSONArray("events").length()>0)
    val clean=MediaMetadataRetriever()
    val burn=MediaMetadataRetriever()
    try{
        clean.setDataSource(src.absolutePath);burn.setDataSource(output.absolutePath)
        val duration=burn.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        check(duration in 30000L..31000L)
        val ref=MediaMetadataRetriever()
        try{
            ref.setDataSource(review.absolutePath)
            check(ref.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)==clean.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
            val at=doc.notes47().first().getLong("t")*1000
            val raw=requireNotNull(clean.getFrameAtTime(at,MediaMetadataRetriever.OPTION_CLOSEST))
            val rv=requireNotNull(ref.getFrameAtTime(at,MediaMetadataRetriever.OPTION_CLOSEST))
            var different=0
            for(y in rv.height*5/6 until rv.height step 3)for(x in 0 until rv.width step 3){
                if(kotlin.math.abs(Color.red(raw.getPixel(x,y))-Color.red(rv.getPixel(x,y)))>38)different++
            }
            check(different>500)
            File(dir,"ReviewStill.png").outputStream().use{rv.compress(Bitmap.CompressFormat.PNG,100,it)}
            rv.recycle();raw.recycle()
        }finally{ref.release()}
        check(clean.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)==burn.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
        for(ms in listOf(1000L,4450L,8050L,15500L,21700L,25900L,29800L)){
            val a=requireNotNull(clean.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST))
            val b=requireNotNull(burn.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST))
            check(a.width==b.width && a.height==b.height)
            var marks=0;var data=0;var red=0;var mint=0;var same=0;var total=0
            for(y in 0 until b.height step 2)for(x in 0 until b.width step 2){
                val q=a.getPixel(x,y);val k=b.getPixel(x,y)
                val sx=((x-b.width*.135f)/.73f).toInt()
                val sy=(y/.73f).toInt()
                if(sx in 2 until a.width-2 && sy in 2 until a.height-2){
                    total++
                    val raw=a.getPixel(sx,sy)
                    if(kotlin.math.abs(Color.green(raw)-Color.green(k))<34)same++
                    if(Color.red(k)>145 && Color.green(k)<105 && Color.red(k)-Color.green(k)>92)red++
                    if(Color.green(k)>145 && Color.blue(k)>100 && Color.green(k)-Color.red(k)>42)mint++
                }
                if(kotlin.math.abs(Color.red(q)-Color.red(k))>45){
                    if(y in b.height/4..b.height*2/3 && Color.green(k)-Color.red(k)>35)marks++
                    if(y>b.height*4/5)data++
                }
            }
            File(dir,"Decoded-$ms.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
            File(dir,"picture53.csv").appendText(listOf(ms,total,same,red,mint).joinToString(",")+"\n")
            check(red>3 && mint>3 && same>total*.80){"Source picture or tracking marks lost at "+ms+" "+listOf(total,same,red,mint)}
            check(marks>30 && data>1500){"No encoded graphics at $ms / $marks / $data"}
            a.recycle();b.recycle()
        }
        Motion27(app).use{m->
            var frame:Frame27?=null
            for(i in 0..24){
                val image=requireNotNull(clean.readRecognitionFrame(3200000L+i*80000L,820))
                frame=m.read(image,i*80L,plan);image.recycle()
            }
            val selected=requireNotNull(frame)
            check(selected.active>=0 && selected.regions47.first().dots.size>=478)
            check(selected.values.keys.containsAll(listOf(Signal27.UP_A,Signal27.NOSE,Signal27.JAW_B,Signal27.CORNER_A)))
            val renderer=Graphics27()
            for(i in 0..4){
                val image=requireNotNull(clean.getFrameAtTime(5120000,MediaMetadataRetriever.OPTION_CLOSEST)).copy(Bitmap.Config.ARGB_8888,true)
                renderer.draw(Canvas(image),selected,plan.copy(style=i),selected.ms)
                File(dir,"Style-$i.png").outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
                image.recycle()
            }
            // Calibrate from a user-selected target, respect disabled channels and confirm both
            // the live renderer and lost-lock handling use the same source landmarks.
            val sample=requireNotNull(clean.readRecognitionFrame(5120000L,820))
            val r=selected.boxes[selected.active]
            val tap=Pick27(0,r.centerX(),r.centerY(),sample.width.toFloat()/sample.height,false,true)
            val choice=plan.copy(requireTap=true,off=setOf("GAP"),picks=listOf(tap))
            val retarget=m.read(sample,1990L,choice)
            check(retarget.active>=0 && Signal27.GAP !in retarget.values && Signal27.EYE in retarget.values)
            val preview=sample.copy(Bitmap.Config.ARGB_8888,true)
            renderer.draw(Canvas(preview),retarget,choice,1990L,true)
            check(!preview.sameAs(sample))
            preview.recycle();sample.recycle()
            val blank=Bitmap.createBitmap(320,480,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.GRAY)}
            check(m.read(blank,3060,choice).values.isEmpty())
            check(m.read(blank,3200,plan.copy(requireTap=true)).values.isEmpty())
            val out51=Bitmap.createBitmap(540,810,Bitmap.Config.ARGB_8888)
            val board51=BurnBoard49(4000)
            board51.draw(Canvas(out51),m.read(blank,3260L,plan),plan,3260000L,blank)
            check(Color.green(out51.getPixel(270,405)) in 120..145){"Source image lost while waiting for face"}
            out51.recycle();board51.release();blank.recycle()
        }
        // Spatial separation check using adjacent real images from two points in the same stock take.
        // This exercises per-face assignment without involving identity recognition.
        Motion27(app).use{m->
            var dual=false
            for(ms in listOf(3200L,4250L,5000L,6030L,7350L)){
                val left=requireNotNull(clean.readRecognitionFrame(ms*1000,820))
                val right=requireNotNull(clean.readRecognitionFrame((ms+460)*1000,820))
                val pair=Bitmap.createBitmap(left.width*2,left.height,Bitmap.Config.ARGB_8888)
                val canvas=Canvas(pair)
                canvas.drawBitmap(left,0f,0f,null);canvas.drawBitmap(right,left.width.toFloat(),0f,null)
                left.recycle();right.recycle()
                m.reset()
                val f=m.read(pair,ms,plan)
                if(f.regions47.size==2){
                    check(f.regions47.map{it.id}.distinct().size==2)
                    check(f.regions47.all{it.dots.size>=478 && it.values.containsKey(Signal27.CORNER_B)})
                    Graphics27().draw(canvas,f,plan.copy(speaker="TWO FRAME TEST",cues47=emptyList()),ms)
                    File(dir,"TwoFrames47.png").outputStream().use{pair.compress(Bitmap.CompressFormat.PNG,100,it)}
                    dual=true
                }
                pair.recycle()
                if(dual)break
            }
            check(dual){"Two face tracking did not return two sets of readings"}
        }
        File(dir,"checks.txt").writeText("Verified Android export, clean source, independent decode and changing metrics.\nFrames with tracking: "+record.getInt("count")+"\nBookmarks: "+record.getJSONArray("events").length())
    }finally{clean.release();burn.release()}
}
internal fun uiInterview27(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val end=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val cam=start(DevelopUgandaInterviewCameraActivity::class.java){
            putExtra(ModeManager.PAGE,DevelopUgandaCameraPage.INTERVIEW.name)
            putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try {
            fun hit(tag:String){
                waitFor(tag){find(tag)?.isEnabled==true}
                ui{check(requireNotNull(find(tag)).performClick())}
            }
            waitFor("Interview consent notice"){
                android.view.inspector.WindowInspector.getGlobalWindowViews().any{w->
                    w.findViewById<android.widget.TextView>(android.R.id.message)?.text?.startsWith("Tell the subject that they are being recorded")==true
                }
            }
            saveWorkflowScreenshot(test,app,"Interview27Consent"+end)
            ui{
                for(w in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                    val b=w.findViewById<android.widget.Button>(android.R.id.button2)
                    if(b?.text.toString().equals("Close",true))b.performClick()
                }
            }
            waitFor("Interview live Island"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true && find("interview27_layer")?.isAttachedToWindow==true}
            android.os.SystemClock.sleep(950)
            saveWorkflowScreenshot(test,app,"Interview27Finder"+end)
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Interview shortcut"){find("is17_key_interview27")?.isShown==true}
            android.os.SystemClock.sleep(470)
            saveWorkflowScreenshot(test,app,"Interview27Island"+end)
            hit("is17_key_interview27")
            waitFor("Interview desk"){find("i27_page0")?.isShown==true}
            val live=ui{requireNotNull((cam as DevelopUgandaCameraActivity).readings27)}
            check(!live.enabled && live.cleanFile48("test")==null)
            check(ui{find("i27_import48")!=null})
            for(i in 0..5){
                hit("i27_page"+i)
                waitFor("Section $i"){find("i27_page"+i)?.isSelected==true}
                if(i==2){
                    for(signal in listOf("PRESS","FLARE","DRIFT","TRAVEL","EYE_A","EYE_B","HEAD","SPAN","TIP","CLOSE","NOSTRIL_B","PUPIL_A","UP_A","CORNER_B","JAW_B")){
                        val on=live.plan().on(signal)
                        hit("i27_toggle_"+signal);check(live.plan().on(signal)!=on)
                        hit("i27_toggle_"+signal);check(live.plan().on(signal)==on)
                    }
                    hit("i27_toggle_GAP");check(!live.plan().on("GAP"))
                    hit("i27_toggle_GAP");check(live.plan().on("GAP"))
                }
                if(i==3)for(k in listOf(1,2,3,4,0)){
                    hit("i27_look"+k);check(live.plan().style==k)
                }
                if(i==4){
                    hit("i27_toggle_Burn into video");check(!live.plan().on("Burn into video"))
                    hit("i27_toggle_Burn into video");check(live.plan().on("Burn into video"))
                }
                if(i==5){
                    waitFor("Review playback"){(find("i27_video") as? android.widget.VideoView)?.duration?.let{it>9000}==true}
                    hit("i27_event0");hit("i27_speed0.5");android.os.SystemClock.sleep(750)
                }
                android.os.SystemClock.sleep(370)
                saveWorkflowScreenshot(test,app,"Interview27Page"+i+end)
            }
            hit("i27_work47")
            for((tag,name)in listOf("timeline" to "Timeline","summary51" to "Summary","timeline" to "","read0" to "Intervals","timeline" to "", "event0" to "Event","next" to "Step","timeline" to "","pair" to "Compare","choose2800" to "","choose14500" to "","playBoth" to "SideBySide","speech" to "Speech","files" to "Files")){
                hit("i47_"+tag)
                if(name.isNotEmpty()){
                    android.os.SystemClock.sleep(if(name=="Event" || name=="Intervals" || name=="SideBySide")2100 else 650)
                    saveWorkflowScreenshot(test,app,"Interview47"+name+end)
                }
            }
            hit("i47_close")
            hit("i27_close")
            waitFor("Interview return"){cam.hasWindowFocus() && find("i27_close")==null}
            check(!live.enabled)
            if(fold){
                val prefs=app.duSharedPreferences("interview27.takes",0)
                val old=prefs.getString("last",null)
                val source48=ui{
                    live.permit(true)
                    check(live.plan().on("Clean copy in Gallery") && live.plan().on("Full interview board"))
                    live.prefs.edit().putStringSet("off",live.plan().off+setOf("Clean copy in Gallery")).apply()
                    val file=requireNotNull(live.cleanFile48("phone48"))
                    live.start()
                    val p=live.finish("",emptyList())
                    check(p.on("Burn into video") && p.on("Landmarks") && !p.on("Clean copy in Gallery"))
                    live.permit(false)
                    check(!live.enabled)
                    file
                }
                test.context.assets.open("portrait48.mp4").use{stream->source48.outputStream().use{stream.copyTo(it)}}
                val input=Uri.fromFile(source48)
                val length=source48.length()
                ui{
                    live.prefs.edit().putStringSet("off",live.plan().off+setOf("Review master","Burn into video")).apply()
                    live.host.burnSaved48(input)
                }
                val until=android.os.SystemClock.elapsedRealtime()+240000L
                while(prefs.getString("last",null)==old && android.os.SystemClock.elapsedRealtime()<until)android.os.SystemClock.sleep(500)
                val item=requireNotNull(prefs.getString("last",null))
                check(item!=old){"Saved video did not produce an analysis master"}
                val result=JSONObject(prefs.getString(item,"")!!)
                check(result.getString("source")==input.toString() && result.getInt("count")>24)
                check(length==source48.length() && !live.enabled)
                val folder=File(app.filesDir,"evidence27").apply{mkdirs()}
                source48.copyTo(File(folder,"PhoneSource48.mp4"),true)
                val saved=File(folder,"PhoneAnalysis48.mp4")
                app.contentResolver.openInputStream(Uri.parse(item))!!.use{stream->saved.outputStream().use{stream.copyTo(it)}}
                val reader=MediaMetadataRetriever()
                try{
                    reader.setDataSource(saved.path)
                    check(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                    check(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)=="36")
                    val still=requireNotNull(reader.readRecognitionFrame(600000L,960))
                    check(still.height>still.width)
                    File(folder,"Decoded-portrait48.png").outputStream().use{still.compress(Bitmap.CompressFormat.PNG,100,it)}
                    still.recycle()
                }finally{reader.release()}
                live.prefs.edit().remove("off").apply()
                android.os.SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"Interview48ReadyFold")
            }
        }finally{finish(cam)}
    }
}
