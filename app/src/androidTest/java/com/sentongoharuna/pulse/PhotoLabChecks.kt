package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.hardware.camera2.CaptureResult
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.widget.TextView
import java.io.File

// Test app storage is removed when connectedDebugAndroidTest finishes. Use the same
// Downloads channel as the recording receipt so no extra storage grant is required.
internal fun writeCameraEvidence(app:Context, name:String, data:ByteArray) {
    check(data.isNotEmpty())
    val resolver=app.contentResolver
    val fields=android.content.ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.b64.txt")
        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/develop.uganda/")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri=requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, fields))
    val body=android.util.Base64.encode(data,android.util.Base64.NO_WRAP)
    requireNotNull(resolver.openOutputStream(uri)).use { it.write(body) }
    fields.clear()
    fields.put(MediaStore.MediaColumns.IS_PENDING,0)
    check(resolver.update(uri,fields,null,null)==1)
    check(requireNotNull(resolver.openInputStream(uri)).use { it.readBytes() }.contentEquals(body))
}

private fun GuideChecks.photoScreen(name:String) {
    test.waitForIdleSync();SystemClock.sleep(420);saveWorkflowScreenshot(test,app,"Photo"+name)
}

internal fun checkPhotoPlans(test:Instrumentation,app:Context,wide:Boolean)=with(GuideChecks(test,app)) {
    inStudio {
        size(if(wide)"1384x1536" else "1080x1920")
        if(wide) {
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use {it.readBytes()}
            SystemClock.sleep(500)
        }
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            val main=DevelopUgandaCameraPage.MAIN
            val original=PhotoPlan.read(app,main)
            click("home_photo_quality")
            waitFor("Photo styles"){(find("photo_style_1")?.width ?: 0)>0}
            photoScreen(if(wide)"FineFold" else "FinePhone")
            click("photo_style_1");click("photo_clean")
            check(PhotoPlan.read(app,main)==PhotoPlan(1,false,true,!original.clean))
            if(!wide)photoScreen("Best")
            click("photo_style_2")
            if(wide)photoScreen("Night")
            click("photo_high");click("photo_focus")
            check(PhotoPlan.read(app,main)==PhotoPlan(2,true,false,!original.clean))
            close("photo_head")
            photoScreen(if(wide)"HomeFold" else "HomePhone")
            for(p in DevelopUgandaModeProfiles.all().drop(1)) {
                click("home_mode_"+p.page.name);click("home_photo_quality")
                val before=PhotoPlan.read(app,p.page)
                click("photo_style_3")
                check(PhotoPlan.read(app,p.page)==PhotoPlan.preset(3,before.clean))
                if(p.page==DevelopUgandaCameraPage.LIVE && wide)photoScreen("Live")
                click("photo_restore");check(PhotoPlan.read(app,p.page)==before)
                close("photo_head")
            }
            check(PhotoPlan.read(app,main).stack)
        } finally {finish(a)}
    }
}

internal fun checkFocusAndMotion() {
    val focus=PhotoFocus()
    val now=SystemClock.elapsedRealtime()
    check(!focus.scanning(now,now))
    focus.update(CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN,null)
    check(focus.scanning(now,SystemClock.elapsedRealtime()))
    check(!focus.scanning(now,SystemClock.elapsedRealtime()+600))
    focus.update(null,CaptureResult.CONTROL_AE_STATE_SEARCHING)
    check(focus.scanning(now,SystemClock.elapsedRealtime()))
    focus.update(CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED,CaptureResult.CONTROL_AE_STATE_CONVERGED)
    check(!focus.scanning(now,SystemClock.elapsedRealtime()))
    check(!NativeBlend.allowed(8000,6000,192L*1024*1024))
    check(!NativeBlend.allowed(4000,3000,64L*1024*1024))
    check(NativeBlend.allowed(4000,3000,300L*1024*1024))
    val a=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888)
    val b=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888)
    a.eraseColor(Color.rgb(100,100,100));b.eraseColor(Color.rgb(110,110,110))
    b.setPixel(60,60,Color.WHITE)
    check(NativeBlend.mix(a,b,NativeBlend.Offset(0,0,0.0),1))
    check(Color.red(a.getPixel(3,4))==105 && Color.red(a.getPixel(60,60))==100)
    a.recycle();b.recycle()
    val edges=IntArray(120*120){if(it%120<60)30 else 210}
    val blur=IntArray(120*120){30+((it%120-54)*15).coerceIn(0,180)}
    check(ZoomBurst.edgeScore(edges,120,120)>ZoomBurst.edgeScore(blur,120,120))
}

internal fun checkNativeStack(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        size("1384x1536")
        val dir=File(app.cacheDir,"native-frames").apply {mkdirs()}
        val w=2304;val h=1296
        val random=java.util.Random(7834)
        val fields=IntArray(160*90){random.nextInt(167)+38}
        fun source(x:Int,y:Int)=fields[((y+32)/16)*160+(x+32)/16]
        val files=(0..2).map { i->
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val row=IntArray(w)
            for(y in 0 until h) {
                for(x in row.indices) {
                    val l=source(x-4*(i-1),y+4*(i-1))+random.nextInt(21)-10
                    row[x]=Color.rgb(l,l,l)
                }
                b.setPixels(row,0,w,0,y,w,1)
            }
            val f=File(dir,"$i.jpg")
            f.outputStream().use {check(b.compress(Bitmap.CompressFormat.JPEG,99,it))};b.recycle();f
        }
        val pair=ZoomBurst.saveDetail(app,files,emptyMap(),"DU_PhotoLab",true)
        val second=checkNotNull(pair.saved.combined) {"Failed translation on a textured target"}
        val before=app.contentResolver.openInputStream(pair.saved.original)!!.use {it.readBytes()}
        val after=app.contentResolver.openInputStream(second)!!.use {it.readBytes()}
        check(before.contentEquals(files[pair.selected-1].readBytes()))
        fun rms(data:ByteArray):Double {
            val b=BitmapFactory.decodeByteArray(data,0,data.size)
            check(b.width==w && b.height==h)
            var total=0.0;var n=0
            for(y in 40 until h-40 step 7)for(x in 40 until w-40 step 7) {
                val delta=Color.green(b.getPixel(x,y))-source(x-4*(pair.selected-2),y+4*(pair.selected-2))
                total+=delta*delta;n++
            }
            b.recycle();return kotlin.math.sqrt(total/n)
        }
        val old=rms(before);val new=rms(after)
        check(new<old*.92) {"Noise error $old → $new"}
        writeCameraEvidence(app,"Photo-Original.jpg",before)
        writeCameraEvidence(app,"Photo-Stack.jpg",after)
        val stats="Translated grayscale test pattern\nSize $w x $h\nOriginal byte match confirmed\nKept frame ${pair.selected} of 3\nFrames blended ${pair.saved.used}\nRMS error before $old\nRMS error after $new\n"
        writeCameraEvidence(app,"Photo-noise.txt",stats.toByteArray())
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            ui {PhotoLab.inspect(a,pair.saved.original,second,"Alignment test  ·  synthetic texture  /  "+pair.saved.used+" frames")}
            waitFor("Crop"){(find("photo_info") as? TextView)?.text?.contains("2304")==true}
            photoScreen("Crop");click("photo_blend")
            waitFor("Blend"){(find("photo_info") as? TextView)?.text?.contains("2304")==true}
            photoScreen("Blend");close("photo_info")
        } finally {
            finish(a);dir.deleteRecursively()
            app.contentResolver.delete(pair.saved.original,null,null);app.contentResolver.delete(second,null,null)
        }
    }
}

internal fun checkPhotoShutter(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        size("1080x1920")
        val p=DevelopUgandaCameraPage.MAIN
        PhotoPlan(1,false,true,true).save(app,p)
        val a=start(DevelopUgandaAllProCameraActivity::class.java) {putExtra(PhotoLab.EXTRA,p.name)} as DevelopUgandaAllProCameraActivity
        try {
            waitFor("Photo shortcut ready") { a.mainPhotoReady() }
            click("gi4_professional_record_tally")
            val until=SystemClock.uptimeMillis()+32000
            while(ui{a.lastMainPhotos().isEmpty()} && SystemClock.uptimeMillis()<until)SystemClock.sleep(180)
            val saved=ui {a.lastMainPhotos()}
            check(saved.size==1 && saved.single()==PhotoLab.last(app,p)) {ui {a.mainPhotoStatus()}}
            check(ui {a.mainPhotoStatus().contains("of 3")})
            val result=PhotoLab.sample(app,saved.single(),128)
            check(result.image.width==128)
            val data=app.contentResolver.openInputStream(saved.single())!!.use {it.readBytes()}
            writeCameraEvidence(app,"Photo-Camera.jpg",data)
            val stats="Android emulator camera\n"+ui {a.mainPhotoStatus()}+"\n"+result.info+"\n"
            writeCameraEvidence(app,"Photo-capture.txt",stats.toByteArray())
            photoScreen("Shutter")
        } finally {finish(a)}
        val hub=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            click("home_photo_quality");click("photo_review")
            waitFor("Saved JPEG detail"){(find("photo_info") as? TextView)?.text?.contains("MP")==true}
            photoScreen("Inspect");close("photo_info");close("photo_head")
        } finally {finish(hub)}
    }
}
