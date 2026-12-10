package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import android.content.ContentUris
import android.content.ContentValues
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.*
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import org.json.JSONObject

@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkTimelineStudio(test: Instrumentation, app: Context) {
    fun <T> ui(block: () -> T): T {
        var result: Result<T>? = null
        test.runOnMainSync { result = runCatching(block) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(label: String, check: () -> Boolean) {
        val end = SystemClock.uptimeMillis()+8000
        while (!check()) { require(SystemClock.uptimeMillis()<end) { label }; SystemClock.sleep(75) }
    }
    fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText() }
    val density = Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
    val size = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val prefs = app.duSharedPreferences("du_editor_custom_output",Context.MODE_PRIVATE)
    val previous = prefs.getString("timeline_draft",null)
    val previousFrame = prefs.getString("frame",null)
    val previousFill = prefs.getBoolean("fill_frame",false)
    var generated: Uri? = null
    val media = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    fun latest(): Uri? = app.contentResolver.query(media,arrayOf("_id"),"relative_path = ?",
        arrayOf("Movies/develop.uganda/Edited/"),"_id DESC")?.use {
        if (it.moveToFirst()) ContentUris.withAppendedId(media,it.getLong(0)) else null
    }
    val dir = File(app.cacheDir,"clip-grading-test").apply { mkdirs() }
    val image = File(dir,"street.jpg")
    val source = File(dir,"street.mp4")
    var monitor = test.addMonitor(DevelopUgandaColorStudioActivity::class.java.name,null,false)
    var editor: DevelopUgandaEditorActivity? = null
    var studio: DevelopUgandaColorStudioActivity? = null
    try {
        test.context.assets.open("tracker-bus.jpg").use { input -> image.outputStream().use { input.copyTo(it) } }
        val secondImage = File(dir,"paving.jpg")
        test.context.assets.open("pipe-paving.jpg").use { input -> secondImage.outputStream().use { input.copyTo(it) } }
        val built = CompletableFuture<Unit>()
        if (source.exists()) check(source.delete())
        ui {
            val frames = listOf(image,secondImage).map { file ->
                EditedMediaItem.Builder(MediaItem.Builder().setUri(Uri.fromFile(file)).setImageDurationMs(1500).build()).setFrameRate(12).build()
            }
            val clip = Composition.Builder(EditedMediaItemSequence.withVideoFrom(frames)).build()
            Transformer.Builder(app).setVideoMimeType(MimeTypes.VIDEO_H264).addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { built.complete(Unit) }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { built.completeExceptionally(exportException) }
            }).build().start(clip,source.path)
        }
        built.get(35,TimeUnit.SECONDS)
        shell("wm density 160"); shell("wm size 850x900"); SystemClock.sleep(450)
        prefs.edit().remove("timeline_draft").putString("frame","SQUARE").putBoolean("fill_frame",false).commit()
        val activity = test.startActivitySync(Intent(app,DevelopUgandaEditorActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("develop_uganda_edit_uri",Uri.fromFile(source).toString())) as DevelopUgandaEditorActivity
        editor = activity
        val launch = { ui {
            val button = activity.window.decorView.findViewWithTag<View>("timeline_grade_clip")
            check(button.isEnabled && button.performClick()) { "Grade clip action unavailable" }
        }; Unit }
        await("Grade button never enabled") { ui { activity.window.decorView.findViewWithTag<View>("timeline_grade_clip").isEnabled } }
        launch()
        val grade = requireNotNull(test.waitForMonitorWithTimeout(monitor,7000)) as DevelopUgandaColorStudioActivity
        studio = grade
        fun picture() = grade.window.decorView.findViewWithTag<LutComparisonView>("lut_studio_image")
        await("Clip frame not available") { ui { picture().contentDescription == "Selected clip frame" && picture().drawable != null } }
        fun sample(): IntArray = ui {
            val view = picture()
            val bmp = Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            try { IntArray(1000) { i -> bmp.getPixel((view.width*(.25f+(i%40)*.5f/40)).toInt(),(view.height*(.12f+(i/40)*.76f/25)).toInt()) } }
            finally { bmp.recycle() }
        }
        fun scrub(position: Int) = ui {
            grade.window.decorView.findViewWithTag<android.widget.SeekBar>("studio_clip_scrubber").progress = position
        }
        val raw = sample()
        scrub(850)
        await("Scrubbing did not display the second shot") { !sample().contentEquals(raw) }
        scrub(0)
        await("First shot could not be restored") { sample().contentEquals(raw) }
        val shelfId = "OWINO_COPPER"
        val initialFavourite = shelfId in StudioLutRecipes.favourites(app)
        ui {
            val root = grade.window.decorView
            if (!initialFavourite) root.findViewWithTag<View>("studio_favourite_$shelfId").performClick()
            root.findViewWithTag<View>("studio_show_favourites").performClick()
            check(root.findViewWithTag<View>("studio_look_$shelfId").isShown)
            check(DevelopUgandaColorEngine.selectedMenuIndex(app,"TIMELINE_STUDIO") == 1)
        }
        saveWorkflowScreenshot(test,app,"FavouriteLooks")
        ui {
            val root = grade.window.decorView
            root.findViewWithTag<View>("studio_show_all").performClick()
            if (!initialFavourite) root.findViewWithTag<View>("studio_favourite_$shelfId").performClick()
        }
        ui { grade.window.decorView.findViewWithTag<View>("studio_look_KAMPALA_LASTLIGHT").performClick() }
        await("Graded frame did not change") { !sample().contentEquals(raw) }
        val graded = sample()
        ui { grade.window.decorView.findViewWithTag<View>("studio_split_compare").performClick() }
        test.waitForIdleSync()
        val split = sample()
        fun matches(left: Boolean): Int = split.indices.count { i ->
            (if (left) i%40<17 else i%40>23) && raw[i]!=graded[i] && split[i] == (if(left) raw[i] else graded[i])
        }
        check(matches(true)>40 && matches(false)>40) { "Split did not show original and grade on opposite sides" }
        saveWorkflowScreenshot(test,app,"ClipGradeSplit")
        ui {
            val slider = grade.window.decorView.findViewWithTag<android.widget.SeekBar>("studio_wipe_position")
            slider.progress = 72
            check(kotlin.math.abs(picture().fraction-.72f)<.01f)
            grade.window.decorView.findViewWithTag<View>("lut_apply_to_clip").performClick()
        }
        fun stored(): Grade? = runCatching {
            Grade.read(JSONObject(prefs.getString("timeline_draft",null)!!).getJSONArray("clips").getJSONArray(0).getJSONObject(23))
        }.getOrNull()
        await("Confirmed grade not persisted to clip") { stored()?.lutName == "Kampala Last Light" }
        studio = null
        val applied = requireNotNull(stored())
        check(File(applied.lut).length() == 33L*33*33*4)
        check(JSONObject(applied.studioRecipe).getString("profile") == "KAMPALA_LASTLIGHT")
        test.waitForIdleSync()
        saveWorkflowScreenshot(test,app,"GradedTimeline")
        val before = latest()
        ui { activity.window.decorView.findViewWithTag<View>("timeline_export_video").performClick() }
        val deadline = SystemClock.uptimeMillis()+28000
        do {
            generated = latest()?.takeIf { it != before }
            if (generated == null) SystemClock.sleep(120)
        } while (generated == null && SystemClock.uptimeMillis()<deadline)
        val published = requireNotNull(generated) { "Timeline export did not publish the graded clip" }
        fun frameOf(uri: Uri): Bitmap {
            val reader = MediaMetadataRetriever()
            try { reader.setDataSource(app,uri); return requireNotNull(reader.getScaledFrameAtTime(700000,MediaMetadataRetriever.OPTION_CLOSEST,240,240)) }
            finally { reader.release() }
        }
        val input = frameOf(Uri.fromFile(source))
        val encoded = frameOf(published)
        val selected = DevelopUgandaColorEngine.resolve(app,"TIMELINE_STUDIO","GENERAL")
        val expected = StudioLutRecipes.render(input,requireNotNull(DevelopUgandaColorEngine.studioCube(app,"TIMELINE_STUDIO",selected)))
        try {
            val scale = minOf(encoded.width.toFloat()/input.width,encoded.height.toFloat()/input.height)
            val left = (encoded.width-input.width*scale)/2
            val top = (encoded.height-input.height*scale)/2
            var originalError=0L; var gradedError=0L
            fun distance(a: Int,b: Int) = kotlin.math.abs(Color.red(a)-Color.red(b))+
                kotlin.math.abs(Color.green(a)-Color.green(b))+kotlin.math.abs(Color.blue(a)-Color.blue(b))
            for (y in 4 until input.height-4 step 2) for (x in 4 until input.width-4 step 2) {
                val actual = encoded.getPixel((left+x*scale).toInt(),(top+y*scale).toInt())
                originalError += distance(actual,input.getPixel(x,y))
                gradedError += distance(actual,expected.getPixel(x,y))
            }
            check(gradedError < originalError) { "Decoded clip failed grade comparison: original $originalError, grade $gradedError" }
        } finally { input.recycle(); encoded.recycle(); expected.recycle() }
        val fields = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"CLIP_STUDIO_VERIFIED.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH,"Movies/develop.uganda")
            put(MediaStore.MediaColumns.IS_PENDING,1)
        }
        val evidence = requireNotNull(app.contentResolver.insert(media,fields))
        requireNotNull(app.contentResolver.openInputStream(published)).use { inputStream ->
            requireNotNull(app.contentResolver.openOutputStream(evidence)).use { inputStream.copyTo(it) }
        }
        check(app.contentResolver.update(evidence,ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) },null,null)==1)
        // Waiting for a matching activity retires its Instrumentation monitor.
        monitor = test.addMonitor(DevelopUgandaColorStudioActivity::class.java.name,null,false)
        launch()
        val reopened = requireNotNull(test.waitForMonitorWithTimeout(monitor,7000)) { "Clip grading editor did not reopen" } as DevelopUgandaColorStudioActivity
        studio = reopened
        check(ui { reopened.window.decorView.findViewWithTag<View>("studio_look_KAMPALA_LASTLIGHT").isSelected })
        ui { reopened.window.decorView.findViewWithTag<View>("studio_look_SIPI_MIST").performClick(); reopened.finish() }
        test.waitForIdleSync()
        check(stored() == applied) { "Cancel changed the committed grade" }
    } finally {
        ui { studio?.finish(); editor?.finish() }; test.waitForIdleSync()
        generated?.let { app.contentResolver.delete(it,null,null) }
        prefs.edit().putString("timeline_draft",previous).putString("frame",previousFrame).putBoolean("fill_frame",previousFill).commit()
        shell("wm size "+(size ?: "reset")); shell("wm density "+(density ?: "reset"))
        test.removeMonitor(monitor)
        dir.deleteRecursively()
    }
}
