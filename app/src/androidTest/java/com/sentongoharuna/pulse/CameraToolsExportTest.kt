package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.*
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal fun checkNumberedTools(test: Instrumentation, app: Context) {
    fun <T> ui(block: () -> T): T {
        var value: Result<T>? = null
        test.runOnMainSync { value = runCatching(block) }
        return requireNotNull(value).getOrThrow()
    }
    fun find(tag: String) = WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
    fun waitFor(tag: String, visible: Boolean = true) {
        val until = SystemClock.uptimeMillis() + 15000
        do {
            if (ui { (find(tag)?.isShown == true) == visible }) return
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < until)
        error("Tools menu failed at $tag ($visible): timeout=${CameraOptionTimeout.duration(app,10000)} ms, " +
            ui { find(tag)?.let { "focus=${it.hasWindowFocus()} / ${it.findFocus()?.javaClass?.simpleName}, visible=${it.isShown}" }.orEmpty() })
    }
    val prior = CameraOptionTimeout.seconds(app)
    CameraOptionTimeout.setSeconds(app, 5)
    val a = test.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    try {
        waitFor("camera_mode_settings")
        ui { find("camera_mode_settings")!!.performClick() }; waitFor("settings_numbered_tools")
        ui { find("settings_numbered_tools")!!.performClick() }; waitFor("numbered_tool_1")
        saveWorkflowScreenshot(test, app, "Tools")
        for (n in 1..12) {
            ui {
                val row = requireNotNull(find("numbered_tool_$n")) as TextView
                check(row.background is android.graphics.drawable.RippleDrawable)
                check(row.text.startsWith(n.toString().padStart(2, '0')))
                row.requestRectangleOnScreen(Rect(0, 0, row.width, row.height), true)
                check(row.performClick())
                check((find("numbered_tool_back") as TextView).text.contains("Tool " + n.toString().padStart(2, '0')))
                if (n == 12) {
                    val frame = Rect()
                    val shutter = Rect()
                    check(find("numbered_tools_panel")!!.getGlobalVisibleRect(frame))
                    check(find("gi4_professional_record_tally")!!.getGlobalVisibleRect(shutter))
                    check(frame.bottom <= shutter.top)
                }
            }
            if (n == 6) saveWorkflowScreenshot(test, app, "Recognition")
            ui { find("numbered_tool_back")!!.performClick() }
        }
        waitFor("numbered_tools_panel", false)
        ui { (find("viewfinder_controls") as ViewfinderControls).onFocusTap(120f) }
        waitFor("numbered_tools_touch")
        ui { find("numbered_tools_touch")!!.performClick() }; waitFor("numbered_tool_6")
    } finally {
        ui { a.finish() }; test.waitForIdleSync(); CameraOptionTimeout.setSeconds(app, prior)
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkRecognitionExport(test: Instrumentation, app: Context) {
    val dir = File(app.cacheDir, "recognition-export-test").apply { mkdirs() }
    var referenceId: String? = null
    try {
        val image = File(dir, "subjects.png")
        val full = test.context.assets.open("tracker-bus.jpg").use { requireNotNull(BitmapFactory.decodeStream(it)) }
        val scaled = Bitmap.createScaledBitmap(full, 384, 512, true)
        image.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
        full.recycle(); scaled.recycle()
        val source = File(dir, "source.mp4")
        val made = CompletableFuture<Unit>()
        test.runOnMainSync {
            val item = EditedMediaItem.Builder(MediaItem.Builder().setUri(Uri.fromFile(image)).setImageDurationMs(2000).build())
                .setFrameRate(10).build()
            Transformer.Builder(app).setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) { made.complete(Unit) }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        made.completeExceptionally(exportException)
                    }
                }).build().start(item, source.path)
        }
        made.get(30, TimeUnit.SECONDS)
        fun frame(uri: Uri, us: Long): Bitmap {
            val reader = MediaMetadataRetriever()
            return try { reader.setDataSource(app, uri); requireNotNull(reader.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)) }
            finally { reader.release() }
        }
        val referenceFrame = frame(Uri.fromFile(source), 500_000L)
        try {
            val subjects = DevelopUgandaTypedDetector(app).use { it.scanCandidates(referenceFrame) }
            val bus = requireNotNull(subjects.firstOrNull { it.label == "BUS" })
            val signature = ObjectReferenceMemory.signature(referenceFrame, bus.bounds)
            ObjectReferenceMemory.save(app, "BUS", "First bus name", signature)
            val savedReference = requireNotNull(ObjectReferenceMemory.match("BUS", signature,
                ObjectReferenceMemory.all(app)))
            referenceId = savedReference.id
            val alternate = FloatArray(signature.size) { signature[it] * .65f }
            check(ObjectReferenceMemory.addView(app, savedReference.id, "BUS", alternate))
            check(!ObjectReferenceMemory.addView(app, savedReference.id, "BUS", alternate))
            val entries = ObjectReferenceMemory.all(app)
            check(entries.single { it.id == savedReference.id }.views.size == 2)
            check(ObjectReferenceMemory.match("BUS", signature, entries)?.id == savedReference.id)
            check(ObjectReferenceMemory.match("BUS", alternate, entries)?.id == savedReference.id)
            val competitor = NamedObjectReference("other", "BUS", "Different bus", listOf(alternate))
            check(ObjectReferenceMemory.match("BUS", alternate, entries + competitor) == null)
            ObjectReferenceMemory.rename(app, savedReference.id, "Crew coach")
            val renamed = DevelopUgandaTypedDetector(app).use {
                it.detect(referenceFrame, ObjectReferenceMemory.MODE, emptyList())
            }
            check(renamed.any { it.label == "≈ Crew coach" } && renamed.any { it.label == "PERSON" })
            check(ObjectReferenceMemory.match("CAR", signature, ObjectReferenceMemory.all(app)) == null)
        } finally { referenceFrame.recycle() }
        val timeline = RecognitionTimeline().apply {
            start(RecognitionSetting(ObjectReferenceMemory.MODE, .30f))
            update(1_000_000, RecognitionSetting("OFF", .30f))
        }
        val take = DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("RECOGNITION_TOOL_FIXTURE", "MAIN", 0, "",
            null, null, null, null, null, null, null, false, recognition = timeline.finish())
        val saved = CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
        test.runOnMainSync {
            DevelopUgandaFivemods9DualOutputExporter(app, { false }) { saved.complete(it) }.enqueue(Uri.fromFile(source), take)
        }
        val outcome = saved.get(45, TimeUnit.SECONDS)
        check(outcome.brandUri != null && outcome.brandUri != outcome.recognitionUri)
        val uri = requireNotNull(outcome.recognitionUri) { outcome.detail }
        val clean = frame(Uri.fromFile(source), 500000)
        val on = frame(uri, 500000)
        val off = frame(uri, 1500000)
        try {
            val subjects = DevelopUgandaTypedDetector(app).use { it.detect(clean, ObjectReferenceMemory.MODE, emptyList()) }
            check(subjects.any { it.label == "≈ Crew coach" } && subjects.any { it.label == "PERSON" })
            check(clean.width == on.width && clean.height == on.height)
            val mask = Bitmap.createBitmap(on.width, on.height, Bitmap.Config.ARGB_8888)
            RecognitionFrames().draw(Canvas(mask), subjects, clean.width, clean.height)
            var edges = 0
            var names = 0
            for (y in 0 until on.height) for (x in 0 until on.width) {
                val expected = mask.getPixel(x,y)
                if (Color.alpha(expected) < 220) continue
                val marked = on.getPixel(x,y)
                val blank = off.getPixel(x,y)
                val change = kotlin.math.abs(Color.red(marked)-Color.red(blank)) +
                    kotlin.math.abs(Color.green(marked)-Color.green(blank)) + kotlin.math.abs(Color.blue(marked)-Color.blue(blank))
                if (change < 75) continue
                if (Color.green(expected) > Color.red(expected) + 90 &&
                    Color.green(marked) > Color.red(marked) + 60) edges++
                if (Color.red(expected) > 235 && Color.red(marked) > 185 && Color.blue(marked) > 185) names++
            }
            mask.recycle()
            check(edges > 120 && names > 12) { "Exported box and label pixels: $edges, $names" }
        } finally { clean.recycle(); on.recycle(); off.recycle() }
    } finally {
        referenceId?.let { ObjectReferenceMemory.remove(app, it) }
        dir.deleteRecursively()
    }
}
