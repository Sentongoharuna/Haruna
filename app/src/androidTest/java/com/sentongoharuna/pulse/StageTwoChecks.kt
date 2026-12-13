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
            fun error(file:File):Double{
                val data=BitmapFactory.decodeFile(file.path)
                check(data.width==w && data.height==h)
                data.getPixels(pixels,0,w,0,0,w,h);data.recycle()
                var total=0.0;var ct=0
                for(y in 40 until h-40)for(x in 40 until w-40){
                    val value=Color.green(pixels[y*w+x])
                    if(x in 300..340 && y in 215..278) check(value<base+90)
                    val delta=value-scene(x,y)
                    total+=delta*delta;ct++
                }
                return sqrt(total/ct)
            }
            val a=error(files.first());val b=error(resultFile)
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
                click("still_restore")
                check(!PhotoSettings.read(app,p).enabled)
                close("still_summary");close("photo_head")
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
                    click("gi4_professional_record_tally")
                    val limit=SystemClock.elapsedRealtime()+50000
                    while(ui{a.lastMainPhotos().isEmpty()} && SystemClock.elapsedRealtime()<limit)SystemClock.sleep(180)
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
