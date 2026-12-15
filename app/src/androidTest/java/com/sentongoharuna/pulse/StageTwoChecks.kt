package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import java.io.File
import kotlin.math.*

internal fun duoNativeChecks(app:Context) {
    check(PhotoSettings(1).count(80,5_000_000L)==6)
    check(PhotoSettings(1).count(800,5_000_000L)==12)
    check(PhotoSettings(1).count(100,18_000_000L)==9)
    val dir=File(app.cacheDir,"pair-fixture")
    dir.mkdirs()
    try {
        val report=StringBuilder("Synthetic JPEG scenes on Android. No physical camera measurements.\n")
        for((label,base,n) in listOf(Triple("Bright",150,6),Triple("Dim",42,12))) {
            val w=768;val h=1056
            val random=java.util.Random(713)
            val picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            fun scene(x:Int,y:Int)=(base+11*sin(.067*x+.063*y)+11*sin(.22*y)+8*cos(.21*x)).roundToInt()+
                if(x%110 in 0..7)70 else 0
            val pixels=IntArray(w*h)
            val files=(0 until n).map {f->
                val dx=if(f==0)0 else if(f%2==0)4 else -6
                for(i in pixels.indices){
                    val x=i%w
                    val y=i/w
                    val value=(scene(x-dx,y)+random.nextGaussian()*(if(n==6)5 else 9)).roundToInt().coerceIn(0,255)
                    pixels[i]=if(f!=0 && x in 275..365 && y in 180..325)Color.WHITE else Color.rgb(value,value,value)
                }
                picture.setPixels(pixels,0,w,0,0,w,h)
                File(dir,"sample-"+f+".jpg").also {file->file.outputStream().use {check(picture.compress(Bitmap.CompressFormat.JPEG,99,it))}}
            }
            picture.recycle()
            val original=files.first().readBytes()
            val resultFile=File(dir,"result.jpg")
            val result=StackingPipeline.combine(app,files.first(),files.drop(1),resultFile,0)
            check(original.contentEquals(files.first().readBytes()))
            check(result.contributors==n && result.width==w && result.height==h && result.coverage>30)
            val reference=IntArray(41*64)
            var changed=0
            var maxDrift=0
            fun error(file:File):Double{
                val data=BitmapFactory.decodeFile(file.path)
                check(data.width==w && data.height==h)
                data.getPixels(pixels,0,w,0,0,w,h);data.recycle()
                var total=0.0;var ct=0
                for(y in 40 until h-40)for(x in 40 until w-40){
                    val value=Color.green(pixels[y*w+x])
                    // A bright printed stripe crosses this exact patch at x=330. The reference
                    // itself can exceed the old absolute threshold. Compare to its decoded pixel,
                    // allowing only the known shadow curve and a second JPEG encoding.
                    if(x in 300..340 && y in 215..278) {
                        val index=(y-215)*41+(x-300)
                        if(file==files.first())reference[index]=value
                        else {
                            val t=reference[index]/255.0
                            val expected=reference[index]+(12*t*(1-t)*(1-t)).roundToInt()
                            val drift=abs(value-expected)
                            maxDrift=maxOf(maxDrift,drift)
                            changed+=drift
                        }
                    }
                    val delta=value-scene(x,y)
                    total+=delta*delta;ct++
                }
                return sqrt(total/ct)
            }
            val a=error(files.first());val b=error(resultFile)
            check(maxDrift<=10 && changed.toDouble()/reference.size<2.0) {
                "$label motion patch changed · peak $maxDrift · total $changed"
            }
            report.appendLine("$label occlusion · peak $maxDrift · mean "+changed.toDouble()/reference.size)
            check(b<a){"$label noise $a -> $b"}
            report.appendLine("$label · $result · RMSE $a -> $b")
            writeCameraEvidence(app,"Stage2-"+label+"-Original.jpg",original)
            writeCameraEvidence(app,"Stage2-"+label+"-Stack.jpg",resultFile.readBytes())
        }
        writeCameraEvidence(app,"Stage2-Native.txt",report.toString().toByteArray())
    }finally{dir.deleteRecursively()}
}
internal fun duoSurfaceChecks(test:Instrumentation,app:Context,wide:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        val store=InterfaceSkin.storage(app)
        val old=listOf("current","undo").associateWith {store.getString(it,null)}
        val p=DevelopUgandaCameraPage.MAIN
        val previous=PhotoSettings.read(app,p)
        try {
            size(if(wide)"1384x1536" else "1080x1920")
            if(wide) {
                ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use {it.readBytes()}
                SystemClock.sleep(500)
            }
            val skin=InterfaceSkin().apply {
                spec.put("photoDials",true).put("knob",if(wide)"Silver" else "Brass")
                    .put("keyFinish",if(wide)"Titanium" else "Brass").put("keyLegend",if(wide)"Engraved" else "Raised")
            }
            InterfaceSkin.install(app,LookFiles.parse(LookFiles.encode(skin)))
            PhotoSettings().save(app,p)
            val a=start(DevelopUgandaGeneralHubActivity::class.java)
            try {
                click("home_photo_quality")
                click("photo_engine")
                click("still_engine_1")
                click("dial_frames")
                click("dial_look")
                check(PhotoSettings.read(app,p)==PhotoSettings(1,6,1))
                click("dial_look");click("dial_look")
                check(PhotoSettings.read(app,p).look==0)
                test.waitForIdleSync();SystemClock.sleep(490)
                saveWorkflowScreenshot(test,app,if(wide)"Stage2Fold" else "Stage2Phone")
                val option=WorkflowSetup.prefs(app)
                val oldWidget=option.getBoolean("widget.photo",false)
                try {
                    for(on in listOf(true,false)){
                        option.edit().putBoolean("widget.photo",on).apply()
                        val widget=FieldWidgets.views(app,FieldWidgetKind.CAMERA,android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
                        ui {
                            val layout=WidgetDeck.inflate(widget,android.widget.FrameLayout(a))
                            val action=layout.findViewById<android.widget.TextView>(R.id.widget_photo_still)
                            check((action.visibility==android.view.View.VISIBLE)==on)
                            if(on)check(action.hasOnClickListeners() && action.text.toString()=="Stack")
                        }
                    }
                }finally{option.edit().putBoolean("widget.photo",oldWidget).apply()}
                click("still_restore")
                check(!PhotoSettings.read(app,p).enabled)
                close("still_summary");close("photo_head")
                check(PhotoWidget.layout(120,130,0)==1)
                check(PhotoWidget.layout(270,120,0)==2)
                check(PhotoWidget.layout(280,270,0)==3)
                val prefs=WorkflowSetup.prefs(app)
                prefs.edit().putInt("desk.home.layout",0).putInt("desk.workspace.layout",0).apply()
                for(size in 1..3){
                    val widget=PhotoWidget.views(app,0,false,size)
                    ui {
                        val row=WidgetDeck.inflate(widget,android.widget.FrameLayout(a))
                        check(row.findViewById<android.view.View>(R.id.still_widget_open).hasOnClickListeners())
                        check((row.findViewById<android.view.View>(R.id.still_widget_other).visibility==android.view.View.VISIBLE)==(size>1))
                        check((row.findViewById<android.view.View>(R.id.still_widget_more).visibility==android.view.View.VISIBLE)==(size==3))
                    }
                }
                ui {PhotoWidget.customise(a,wide){}}
                click("photo_widget_tint")
                click("photo_widget_second")
                val target=if(wide)"desk.workspace." else "desk.home."
                val other=if(wide)"desk.home." else "desk.workspace."
                check(prefs.getInt(target+"tint",0)==1 && prefs.getInt(other+"tint",0)==0)
                test.waitForIdleSync();SystemClock.sleep(480)
                saveWorkflowScreenshot(test,app,if(wide)"Stage2WidgetFold" else "Stage2WidgetPhone")
                click("photo_widget_reset")
                check(!prefs.contains(target+"tint"))
                close("photo_widget_home")
            }finally{finish(a)}
        }finally{
            store.edit().apply {old.forEach {(k,v)->putString(k,v)}}.commit();InterfaceSkin.restoreCache()
            previous.save(app,p)
        }
    }
}
internal fun duoShutterCheck(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio {
        size("1080x1920")
        val p=DevelopUgandaCameraPage.MAIN
        val previous=PhotoSettings.read(app,p)
        val report=StringBuilder("Android emulator camera\n")
        try{
            for(raw in listOf(false,true)){
                PhotoSettings(if(raw)0 else 1,6,0,raw).save(app,p)
                val a=start(DevelopUgandaAllProCameraActivity::class.java) {putExtra(PhotoLab.EXTRA,p.name)} as DevelopUgandaAllProCameraActivity
                try {
                    waitFor("Stage 2 preview ready"){a.mainPhotoReady()}
                    SystemClock.sleep(850)
                    fun releaseShutter() {
                        click("gi4_professional_record_tally")
                        val limit=SystemClock.elapsedRealtime()+50000
                        SystemClock.sleep(400)
                        while(ui{a.photoInProgress()} && SystemClock.elapsedRealtime()<limit)SystemClock.sleep(180)
                        check(!ui{a.photoInProgress()}) {ui{a.mainPhotoStatus()}}
                    }
                    releaseShutter()
                    val first=ui{a.mainPhotoStatus()}
                    if(first.startsWith("Focus missed") || first.startsWith("Focus timed out")) {
                        // The virtual camera can report an unfocused target. Verify that
                        // it saved nothing, then explicitly use the app's manual dial.
                        check(ui{a.lastMainPhotos().isEmpty()})
                        report.appendLine("Autofocus rejected the shot · $first")
                        ui {
                            val dial=a.proDials(1).first {it.name=="Manual focus distance"}
                            val infinity=dial.values.indexOf("Infinity")
                            check(infinity>=0)
                            requireNotNull(dial.apply).invoke(infinity)
                        }
                        waitFor("Manual focus selected"){a.proDials(1).first{it.name=="Manual focus distance"}.let{it.values[it.index]=="Infinity"}}
                        SystemClock.sleep(850)
                        report.appendLine("Operator selected manual focus at infinity and retried")
                        releaseShutter()
                    }
                    val saved=ui{a.lastMainPhotos()}
                    val status=ui{a.mainPhotoStatus()}
                    report.appendLine(status)
                    check(saved.isNotEmpty() && saved.first()==PhotoLab.last(app,p)){status}
                    if(!raw){
                        check(status.contains("of 6") && saved.size==2){status}
                        saved.forEachIndexed {i,uri->
                            writeCameraEvidence(app,if(i==0)"Stage2-Camera-Original.jpg" else "Stage2-Camera-Stack.jpg",
                                app.contentResolver.openInputStream(uri)!!.use{it.readBytes()})
                        }
                        saveWorkflowScreenshot(test,app,"Stage2Result")
                        ui {PhotoLab.inspect(a,saved.first(),saved[1],status)}
                        click("photo_side")
                        waitFor("Two centre crops"){(find("photo_side_crop") as? android.widget.ImageView)?.drawable!=null}
                        test.waitForIdleSync();SystemClock.sleep(320)
                        saveWorkflowScreenshot(test,app,"Stage2Compare")
                        close("photo_info")
                    }else{
                        val dng=saved.find {app.contentResolver.getType(it)?.contains("dng")==true}
                        if(dng!=null) {
                            val bytes=app.contentResolver.openInputStream(dng)!!.use{it.readBytes()}
                            check(bytes.size>1024 && (bytes[0].toInt()==73 || bytes[0].toInt()==77))
                            report.appendLine("DNG file size "+bytes.size)
                            writeCameraEvidence(app,"Stage2-Raw.dng",bytes)
                        }else report.appendLine("RAW pair unavailable, JPEG fallback")
                    }
                }finally{finish(a)}
            }
            writeCameraEvidence(app,"Stage2-Camera.txt",report.toString().toByteArray())
        }finally{previous.save(app,p)}
    }
}
