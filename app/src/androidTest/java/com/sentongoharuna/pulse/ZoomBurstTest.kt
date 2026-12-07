package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.*
import java.io.File
import kotlin.math.abs

internal fun checkZoomBurst(runner:Instrumentation,app:Context) {
    fun <T> ui(work:()->T):T {
        var r:Result<T>?=null
        runner.runOnMainSync { r=runCatching(work) }
        return requireNotNull(r).getOrThrow()
    }
    fun await(label:String, ok:()->Boolean) {
        val end=SystemClock.elapsedRealtime()+16000
        do { if(ui(ok)) return; SystemClock.sleep(90) } while(SystemClock.elapsedRealtime()<end)
        error("Timed out waiting for $label")
    }
    val dir=File(app.cacheDir,"zoom-test-"+System.nanoTime()).apply { mkdirs() }
    val media=mutableListOf<Uri>()
    var activity:DevelopUgandaCameraActivity?=null
    var gallery:GalleryActivity?=null
    val report=mutableListOf<String>()
    val prefs=app.duSharedPreferences("studio_MAIN",Context.MODE_PRIVATE)
    val keys=listOf("original","ready","readyLook","video","verified_video_format")
    val prior=prefs.all.filterKeys { it in keys }
    try {
        val base=MainZoomReading.Lens("0","wide",5f)
        check(MainZoomReading.describe(5f,null,base,null)=="5×")
        check(MainZoomReading.describe(5f,base,base,1f).contains("Main camera · digital crop"))
        check(MainZoomReading.describe(5f,MainZoomReading.Lens("0","long",16f),base,5f).contains("5× telephoto"))
        val w=320; val h=240
        val rand=java.util.Random(913)
        val texture=IntArray(w*h){ 48+rand.nextInt(144) }
        fun shot(name:String, dx:Int,dy:Int, extra:Int, flat:Boolean):File {
            val p=IntArray(w*h) { i ->
                val tone=if(flat) 122 else texture[(i/w+dy).coerceIn(0,h-1)*w+(i%w+dx).coerceIn(0,w-1)]+extra
                Color.rgb(tone,tone,tone)
            }
            val b=Bitmap.createBitmap(p,w,h,Bitmap.Config.ARGB_8888)
            val f=File(dir,name)
            try { f.outputStream().use { check(b.compress(Bitmap.CompressFormat.JPEG,100,it)) } } finally { b.recycle() }
            return f
        }
        val a=shot("a.jpg",0,0,0,false); val b=shot("b.jpg",5,-3,9,false); val blur=shot("flat.jpg",0,0,0,true)
        val pair=ZoomBurst.save(app,listOf(a,b,blur))
        media.add(pair.original)
        val fused=requireNotNull(pair.combined) { "The translated JPEG was not aligned" }; media.add(fused)
        check(pair.used==2)
        val raw=requireNotNull(app.contentResolver.openInputStream(pair.original)).use { it.readBytes() }
        val first=raw.contentEquals(a.readBytes()); check(first || raw.contentEquals(b.readBytes()))
        val ref=app.decodePhoto(pair.original,500); val merged=app.decodePhoto(fused,500)
        var delta=0.0; var square=0.0; var n=0
        for(y in 15 until h-15 step 2) for(x in 15 until w-15 step 2) {
            val diff=Color.red(merged.getPixel(x,y))-Color.red(ref.getPixel(x,y))
            delta+=diff; square+=diff*diff; n++
        }
        ref.recycle(); merged.recycle()
        check((if(first) delta/n else -delta/n) in 2.2..6.9 && square/n < 65) { "Registered output error: ${delta/n}, ${square/n}" }
        val solo=ZoomBurst.save(app,listOf(a,blur)); media.add(solo.original); check(solo.combined==null)
        report.add("Translated JPEG fixture: 2 aligned frames, 1 blurred frame rejected; original identical byte for byte. Unmatched burst saved only the original.")

        val g=runner.startActivitySync(Intent(app,GalleryActivity::class.java).setDataAndType(pair.original,"image/jpeg").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as GalleryActivity
        gallery=g
        val galleryRoot=ui { g.findViewById<View>(android.R.id.content) }
        ui { check(galleryRoot.findViewWithTag<Button>("gallery_compare").performClick()) }
        fun photo(name:String)=(galleryRoot.findViewWithTag<ImageView>("gallery_image_"+name)?.drawable as? BitmapDrawable)?.bitmap
        await("linked burst comparison") { photo("Sharpest original")?.width==w && photo("Combined")?.width==w }
        ui { check(galleryRoot.findViewWithTag<Button>("gallery_compare_zoom").performClick()) }
        await("matched two-times crop") { photo("Sharpest original")?.width==w/2 && photo("Combined")?.width==w/2 }
        val old=ui { photo("Combined") }
        val oldOriginal=ui { requireNotNull(photo("Sharpest original")) }
        ui {
            val image=galleryRoot.findViewWithTag<ImageView>("gallery_image_Combined")
            val now=SystemClock.uptimeMillis()
            for ((action,x) in listOf(MotionEvent.ACTION_DOWN to .65f, MotionEvent.ACTION_MOVE to .30f, MotionEvent.ACTION_UP to .30f)) {
                val ev=MotionEvent.obtain(now,now+action,action,image.width*x,image.height*.5f,0)
                try { image.dispatchTouchEvent(ev) } finally { ev.recycle() }
            }
        }
        await("panned comparison") { photo("Combined")!==old && photo("Combined")?.width==w/2 }
        ui {
            val left=requireNotNull(photo("Sharpest original")); val right=requireNotNull(photo("Combined"))
            check(abs(Color.red(left.getPixel(51,41))-Color.red(right.getPixel(51,41)))<15)
            check((10..80 step 5).any { x -> left.getPixel(x,40)!=oldOriginal.getPixel(x,40) })
            g.finish()
        }
        runner.waitForIdleSync(); gallery=null
        report.add("Gallery opened the saved pair automatically; both panes zoomed and panned to matching content.")

        val cam=runner.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
        activity=cam
        val root=ui { cam.findViewById<View>(android.R.id.content) }
        await("live camera") { cam.mainApertureState().ready && root.findViewWithTag<View>("camera_mode_settings")?.isShown==true }
        ui {
            val preview=cam.studioPreview(); val now=SystemClock.uptimeMillis()
            for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
                val e=MotionEvent.obtain(now,now+action,action,preview.width*.5f,preview.height*.5f,0)
                try { preview.dispatchTouchEvent(e) } finally { e.recycle() }
            }
        }
        await("viewfinder zoom badge") { root.findViewWithTag<View>("main_zoom_value")?.isShown==true }
        ui { check(root.findViewWithTag<View>("main_zoom_value").performClick()) }
        fun tag(s:String)=WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>(s) }
        await("lens readout") { tag("zoom_lens_reading")?.isShown==true }
        report.add("Main Camera emulator zoom: "+ui { (tag("zoom_lens_reading") as TextView).text.toString() })
        ui { check(requireNotNull(tag("zoom_burst_toggle")).performClick()) }
        await("JPEG shutter ready") {
            val shutter=root.findViewWithTag<View>("gi4_professional_record_tally")
            cam.zoomBurstActive() && cam.mainPhotoReady() && shutter?.isShown==true && shutter.isEnabled && shutter.performClick()
        }
        val saveDeadline=SystemClock.elapsedRealtime()+35000
        while (ui { cam.lastMainPhotos().isEmpty() } && SystemClock.elapsedRealtime()<saveDeadline) SystemClock.sleep(125)
        check(ui { cam.lastMainPhotos().isNotEmpty() }) { "Burst shutter: "+ui { cam.mainPhotoStatus() } }
        media.addAll(ui { cam.lastMainPhotos() })
        for ((index,uri) in ui { cam.lastMainPhotos() }.withIndex()) {
            val name=app.contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)!!.use {
                check(it.moveToFirst()); it.getString(0)
            }
            val detail=CaptureLens.read(app,uri,name)
            if(index==0) check(detail.contains("requested")) { detail } else check(detail.startsWith("Combined from")) { detail }
            report.add("Saved lens: $detail")
        }
        report.add("Main Camera shutter: "+ui { cam.mainPhotoStatus() })
        val fields=ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"Zoom-Burst-Check.txt"); put(MediaStore.MediaColumns.MIME_TYPE,"text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/develop.uganda/")
        }
        val dest=requireNotNull(app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,fields))
        requireNotNull(app.contentResolver.openOutputStream(dest)).bufferedWriter().use { it.write(report.joinToString("\n")) }
    } finally {
        ui { gallery?.finish(); activity?.finish() }; runner.waitForIdleSync()
        prefs.edit().also { edit -> keys.forEach(edit::remove); prior.forEach { (k,v) -> when(v) { is String->edit.putString(k,v); is Boolean->edit.putBoolean(k,v) } } }.commit()
        media.forEach { app.contentResolver.delete(it,null,null) };dir.deleteRecursively()
    }
}
