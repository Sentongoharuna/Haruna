package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.TextView
import androidx.exifinterface.media.ExifInterface
import java.io.File

internal fun checkTelephotoOptions(runner:Instrumentation,app:Context) {
    fun <T> ui(work:()->T):T {
        var result:Result<T>?=null
        runner.runOnMainSync { result=runCatching(work) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(label:String, condition:()->Boolean) {
        val until=SystemClock.uptimeMillis()+15000
        do { if(ui(condition)) return; SystemClock.sleep(80) } while(SystemClock.uptimeMillis()<until)
        error("Timed out waiting for $label")
    }
    val shot=CaptureLens.Shot(10f,listOf(CaptureLens.Optic("wide",5f,1f),CaptureLens.Optic("mid",12f,3f),CaptureLens.Optic("long",28f,10f)))
    val tracker=CaptureLens.Tracker()
    val early=tracker.begin("0",shot)
    tracker.start("0",10,100); tracker.result("0",10,99,"mid")
    check(tracker.finish(early).physical==null)
    val single=tracker.begin("0",shot)
    tracker.result("0",10,100,"mid")
    tracker.start("0",11,101); tracker.result("0",11,101,"long")
    check(CaptureLens.describe(tracker.finish(single),null).contains("10× telephoto"))
    check(CaptureLens.describe(tracker.finish(single),12f).contains("unconfirmed"))
    val mixed=tracker.begin("0",shot)
    tracker.start("0",12,102);tracker.start("0",13,103)
    tracker.result("0",12,102,"mid");tracker.result("0",13,103,"long")
    check(CaptureLens.describe(tracker.finish(mixed),12f).contains("unconfirmed"))
    val native=CaptureLens.describe(shot,28f)
    check(native.contains("10× telephoto") && !native.contains("crop"))
    check(CaptureLens.describe(shot.copy(optics=shot.optics+CaptureLens.Optic("also-mid",12f,4f)),12f).contains("unconfirmed"))
    check(CaptureLens.describe(shot,null)=="10× requested · Capture lens unconfirmed")
    val before=CameraOptionTimeout.seconds(app)
    val assets=mutableListOf<Uri>()
    val cache=File.createTempFile("tele-capture-", ".jpg",app.cacheDir)
    var gallery:GalleryActivity?=null
    var cam:DevelopUgandaCameraActivity?=null
    val name="DU_Lens_Check_"+System.nanoTime()+".jpg"
    try {
        CameraOptionTimeout.setSeconds(app,5)
        val b=Bitmap.createBitmap(100,64,Bitmap.Config.ARGB_8888)
        try { cache.outputStream().use { check(b.compress(Bitmap.CompressFormat.JPEG,95,it)) } } finally { b.recycle() }
        ExifInterface(cache).apply { setAttribute(ExifInterface.TAG_FOCAL_LENGTH,"12/1"); saveAttributes() }
        val uri=requireNotNull(app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,name); put(MediaStore.MediaColumns.MIME_TYPE,"image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/develop.uganda/")
        }))
        assets.add(uri)
        requireNotNull(app.contentResolver.openOutputStream(uri)).use { out -> cache.inputStream().use { it.copyTo(out) } }
        CaptureLens.save(app,uri,name,shot)
        val actual=CaptureLens.read(app,uri,name)
        check(actual.contains("10× requested") && actual.contains("3× telephoto · digital crop") && actual.contains("12.0 mm in photo")) { actual }
        val g=runner.startActivitySync(Intent(app,GalleryActivity::class.java).setDataAndType(uri,"image/jpeg")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as GalleryActivity
        gallery=g
        val root=ui { g.findViewById<View>(android.R.id.content) }
        await("Gallery ready") { g.hasWindowFocus() && root.findViewWithTag<Button>("gallery_lens")?.isShown==true }
        ui { check(root.findViewWithTag<Button>("gallery_lens").performClick()) }
        var observed="missing"
        val until=SystemClock.uptimeMillis()+7000
        while (observed!=actual && SystemClock.uptimeMillis()<until) {
            val current=ui { root.findViewWithTag<TextView>("gallery_lens_reading")?.text?.toString() }
            if(current!=null) observed=current
            SystemClock.sleep(60)
        }
        check(observed==actual) { "Gallery showed '$observed', expected '$actual', provider name: "+app.contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use { it.moveToFirst(); it.getString(0) } }
        await("gallery lens card to disappear") { root.findViewWithTag<View>("gallery_lens_reading")==null }
        ui { g.finish() };runner.waitForIdleSync()
        val a=runner.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
        cam=a
        val cameraRoot=ui { a.findViewById<View>(android.R.id.content) }
        await("Main Camera settings") { cameraRoot.findViewWithTag<View>("camera_mode_settings")?.isShown==true }
        fun throughWindow(tag:String)=WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
        ui { check(cameraRoot.findViewWithTag<View>("camera_mode_settings").performClick()) }
        await("camera timing option") { throughWindow("camera_option_timing")?.isShown==true }
        ui { check(throughWindow("settings_zoom_burst")!!.performClick()) }
        await("zoom options") { throughWindow("zoom_lens_reading")?.isShown==true }
        // Dispatch input at the dialog decor so the touch reaches its children through Window.Callback.
        val down=SystemClock.uptimeMillis()
        fun event(action:Int)=ui {
            val reading=requireNotNull(throughWindow("zoom_lens_reading"))
            val window=reading.rootView
            val xy=IntArray(2);reading.getLocationInWindow(xy)
            val e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,xy[0]+3f,xy[1]+3f,0)
            try { window.dispatchTouchEvent(e) } finally { e.recycle() }
        }
        event(MotionEvent.ACTION_DOWN)
        SystemClock.sleep(5500)
        check(ui { throughWindow("zoom_lens_reading")?.isShown==true }) {"Options disappeared during a held touch"}
        event(MotionEvent.ACTION_UP)
        await("zoom options to fade after release") { throughWindow("zoom_lens_reading")==null }
        CameraOptionTimeout.setSeconds(app,0)
        ui { check(cameraRoot.findViewWithTag<View>("camera_mode_settings").performClick()) }
        await("Stay open settings") { throughWindow("camera_option_timing")?.isShown==true }
        SystemClock.sleep(5500)
        check(ui { throughWindow("camera_option_timing")?.isShown==true })
        val fields=ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"Telephoto-Check.txt")
            put(MediaStore.MediaColumns.MIME_TYPE,"text/plain"); put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/develop.uganda/")
        }
        val receipt=requireNotNull(app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,fields))
        requireNotNull(app.contentResolver.openOutputStream(receipt)).bufferedWriter().use {
            it.write("JPEG with embedded focal length: $actual\nNative 10x fixture: $native\nDuplicate and missing focal lengths remained unconfirmed. Gallery card faded. Zoom options stayed visible through a held touch, then disappeared after release. Stay open kept camera settings visible.")
        }
    } finally {
        ui { cam?.finish(); gallery?.finish() };runner.waitForIdleSync(); CameraOptionTimeout.setSeconds(app,before)
        assets.forEach { app.contentResolver.delete(it,null,null) };cache.delete()
    }
}
