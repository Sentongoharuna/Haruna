package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView

internal fun checkTabletop(runner: Instrumentation, context: Context, tests: Context) {
    fun ui(block: () -> Unit) {
        var problem: Throwable? = null
        runner.runOnMainSync { try { block() } catch (e: Throwable) { problem = e } }
        problem?.let { throw it }
    }
    fun await(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 20000
        do {
            var ok = false
            ui { ok = check() }
            if (ok) return
            SystemClock.sleep(85)
        } while (SystemClock.elapsedRealtime() < end)
        error("Timed out waiting for " + label)
    }
    fun rect(view: View): Rect {
        val point = IntArray(2).also(view::getLocationInWindow)
        return Rect(point[0], point[1], point[0] + view.width, point[1] + view.height)
    }
    val resolver = context.contentResolver
    val videoCollection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "TABLETOP_FIXTURE_CLEAN.mp4")
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/develop.uganda/")
    }
    val seed = requireNotNull(resolver.insert(videoCollection, values))
    tests.assets.open("transition-test.mp4").use { input -> requireNotNull(resolver.openOutputStream(seed)).use { input.copyTo(it) } }
    val camera = runner.startActivitySync(Intent(context, DevelopUgandaInterviewCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaInterviewCameraActivity
    val host = camera.findViewById<ViewGroup>(android.R.id.content)
    fun tagged(name: String): View = requireNotNull(host.findViewWithTag<View>(name)) { "Missing $name" }
    var saved: Uri? = null
    try {
        await("live interview preview") { camera.tabletop != null && camera.studioPreview().previewStreamState.value == PreviewView.StreamState.STREAMING }
        val position = rect(host)
        val y = position.top + position.height() * 46 / 100
        val hinge = Rect(position.left, y, position.right, y + 12)
        val normal = DevelopUgandaResponsiveDeviceLayout.state(camera)
        val half = normal.copy(foldBounds = hinge, foldAxis = DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL,
            posture = DevelopUgandaResponsiveDeviceLayout.Posture.TABLETOP, isSeparating = true)
        val controller = requireNotNull(camera.tabletop)
        val shutter = tagged("gi4_professional_record_tally")
        val preview = camera.studioPreview()
        val flatScale = preview.scaleType
        ui { controller.applyWindow(half) }
        await("folded preview geometry") { rect(preview).bottom == hinge.top && tagged("tabletop_last").isEnabled }
        ui {
            for (view in listOf(shutter, tagged("tabletop_meter"), tagged("tabletop_last"), tagged("fivemods_8_icon_strip"))) {
                check(rect(view).top >= hinge.bottom && rect(view).bottom <= position.bottom + 1) { "Control crosses hinge or window " + rect(view) }
                check(view.isShown && view.width > 0)
            }
            check(preview.scaleType == PreviewView.ScaleType.FIT_CENTER)
            check(!tagged("f12_status_strip").isShown)
            (tagged("tabletop_meter") as TabletopMicMeter).performClick()
        }
        await("pre-record PCM metering") {
            val meter = tagged("tabletop_meter") as TabletopMicMeter
            meter.checking && meter.contentDescription.toString().contains("dBFS")
        }
        ui { shutter.performClick() }
        await("recording levels from the camera") {
            val meter = tagged("tabletop_meter") as TabletopMicMeter
            camera.studioRecording() && !meter.checking && meter.contentDescription.toString().startsWith("REC")
        }
        ui {
            check(!tagged("tabletop_last").isEnabled)
            controller.applyWindow(normal)
        }
        await("unfold during capture") { host.findViewWithTag<View>("tabletop_controls") == null && rect(preview).bottom == position.bottom }
        ui {
            check(camera.studioRecording() && preview.scaleType == flatScale)
            check(tagged("gi4_professional_record_tally") === shutter)
            controller.applyWindow(half.copy(foldBounds = Rect(hinge.left, y, hinge.right, y)))
        }
        await("zero-width crease while recording") {
            rect(preview).bottom == y && rect(tagged("tabletop_controls")).top == y && camera.studioRecording() &&
                tagged("tabletop_meter").contentDescription.toString().startsWith("REC")
        }
        val shot = requireNotNull(runner.uiAutomation.takeScreenshot())
        try {
            val attributes = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "Tabletop-Interview.png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/develop.uganda/")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            }
            val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, attributes))
            requireNotNull(resolver.openOutputStream(uri)).use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { shot.recycle() }
        SystemClock.sleep(1100)
        ui { shutter.performClick() }
        await("finalized take") { !camera.studioRecording() && tagged("tabletop_last").isEnabled }
        val output = resolver.query(videoCollection, arrayOf("_id"), "relative_path = ? AND _display_name LIKE ? AND _id > ?",
            arrayOf("Movies/develop.uganda/", "%_CLEAN.mp4", seed.lastPathSegment), "_id DESC")?.use {
                if (it.moveToFirst()) android.content.ContentUris.withAppendedId(videoCollection, it.getLong(0)) else null
            }
        saved = requireNotNull(output) { "No new clean interview clip" }
        val metadata = MediaMetadataRetriever()
        try {
            metadata.setDataSource(context, saved)
            check(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
            check(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() > 1000)
        } finally { metadata.release() }
        val gallery = runner.addMonitor(GalleryActivity::class.java.name, null, false)
        try {
            ui { tagged("tabletop_last").performClick() }
            val opened = requireNotNull(runner.waitForMonitorWithTimeout(gallery, 5000))
            check(opened.intent.data == saved)
            ui { opened.finish() }
        } finally { runner.removeMonitor(gallery) }
        ui { controller.applyWindow(half.copy(posture = DevelopUgandaResponsiveDeviceLayout.Posture.BOOK,
            foldAxis = DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL)) }
        await("book layout") { host.findViewWithTag<View>("tabletop_controls") == null }
    } finally {
        ui { camera.finish() }
        resolver.delete(seed, null, null)
        // Completed takes can still be read by the app's normal background export.
    }
}
