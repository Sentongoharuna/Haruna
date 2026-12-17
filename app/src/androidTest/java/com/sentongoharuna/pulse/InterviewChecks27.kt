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
    val plan=Plan27(0,0xff6eeadd.toInt(),density=3,speaker="DU   /   INTERVIEW CAM")
    val before=src.length()
    val result=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    val input=Uri.fromFile(src)
    val meta=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("DU27_Interview","INTERVIEW",System.currentTimeMillis(),
        "",null,null,null,null,null,null,null,true,brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),interviewPlan=plan,
        detail28=Picture31(look=Look31.NATURAL).plan(Detail28()))
    test.runOnMainSync {
        DevelopUgandaFivemods9DualOutputExporter(app,{false}){result.complete(it)}.enqueue(input,meta)
    }
    val outcome=result.get(520,TimeUnit.SECONDS)
    val uri=requireNotNull(outcome.brandUri){outcome.detail}
    check(src.length()==before)
    val output=File(dir,"Interview.mp4")
    app.contentResolver.openInputStream(uri)!!.use{f->output.outputStream().use{f.copyTo(it)}}
    val record=JSONObject(requireNotNull(app.duSharedPreferences("interview27.takes",0).getString(uri.toString(),null)))
    val file=File(app.filesDir,"interviews27/"+record.getString("report"))
    file.copyTo(File(dir,"Readings.csv"),true)
    val rows=file.readLines()
    val timed=rows.drop(1).map{it.split(",")}
    val columns=rows.first().split(",")
    for(s in listOf("Eye opening","Eye A","Eye B","Lip width","Lip opening","Chin travel","Head yaw")){
        val column=columns.indexOfFirst{it.startsWith(s)}
        check(timed.mapNotNull{it[column].toFloatOrNull()}.distinct().size>=4){"Missing changing $s"}
    }
    check(record.getInt("count")>30)
    check(record.getJSONArray("events").length()>0)
    val clean=MediaMetadataRetriever()
    val burn=MediaMetadataRetriever()
    try{
        clean.setDataSource(src.absolutePath);burn.setDataSource(output.absolutePath)
        val duration=burn.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        check(duration in 9800..10200)
        check(clean.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)==burn.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
        for(ms in listOf(1000L,4450L,8050L)){
            val a=requireNotNull(clean.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST))
            val b=requireNotNull(burn.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST))
            check(a.width==b.width && a.height==b.height)
            var marks=0;var data=0
            for(y in 0 until b.height step 2)for(x in 0 until b.width step 2){
                val q=a.getPixel(x,y);val k=b.getPixel(x,y)
                if(kotlin.math.abs(Color.red(q)-Color.red(k))>45){
                    if(y in b.height/4..b.height*2/3 && Color.green(k)-Color.red(k)>35)marks++
                    if(y>b.height*4/5)data++
                }
            }
            File(dir,"Decoded-$ms.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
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
            check(selected.active>=0)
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
            blank.recycle()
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
            check(!live.enabled)
            for(i in 0..5){
                hit("i27_page"+i)
                waitFor("Section $i"){find("i27_page"+i)?.isSelected==true}
                if(i==2){
                    for(signal in listOf("EYE_A","EYE_B","HEAD","SPAN","TIP","CLOSE")){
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
            hit("i27_close")
            waitFor("Interview return"){cam.hasWindowFocus() && find("i27_close")==null}
            check(!live.enabled)
        }finally{finish(cam)}
    }
}
