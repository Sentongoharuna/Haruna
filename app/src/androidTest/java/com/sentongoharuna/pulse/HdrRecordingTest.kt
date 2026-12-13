package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.TextView
import org.json.JSONObject

internal fun checkHdrRecording(runner: Instrumentation, app: Context, assets: Context) {
    fun <T> ui(work: () -> T): T {
        var r: Result<T>? = null
        runner.runOnMainSync { r = runCatching(work) }
        return requireNotNull(r).getOrThrow()
    }
    fun await(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 14000
        do {
            if (ui(check)) return
            SystemClock.sleep(75)
        } while (SystemClock.elapsedRealtime() < end)
        error("Timed out waiting for $label")
    }
    val report = mutableListOf<String>()
    val files = mutableListOf<Uri>()
    val resolver = app.contentResolver
    val prefs = app.duSharedPreferences("studio_MAIN", Context.MODE_PRIVATE)
    val keys = listOf("original", "ready", "readyLook", "verified_video_format", "video")
    val before = prefs.all.filterKeys { it in keys }
    var cam: DevelopUgandaCameraActivity? = null
    try {
        val listings = listOf("hlg" to "HLG HDR · 10-bit · BT.2020", "pq" to "PQ HDR · 10-bit · BT.2020",
            "sdr" to "SDR (BT.709) · 8-bit · BT.709", "stream" to "HLG HDR · 10-bit · BT.2020")
        for ((sample, expected) in listings) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "du-hdr-check-$sample.mp4")
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/develop.uganda/test/")
            }
            val uri = requireNotNull(resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values))
            files.add(uri)
            assets.assets.open("hdr-check-$sample.mp4").use { stream ->
                requireNotNull(resolver.openOutputStream(uri)).use { stream.copyTo(it) }
            }
            val result = HdrRecordingFile.inspect(app, uri)
            check(result == expected) { "$sample expected $expected, read $result" }
            report.add("$sample file: $result")
        }
        check(HdrRecordingFile.describe(JSONObject("""{"pix_fmt":"yuv420p10le"}""")).startsWith("Transfer unspecified · 10-bit"))
        check(!HdrRecordingFile.describe(JSONObject("""{"pix_fmt":"yuv420p","color_transfer":"arib-std-b67","color_primaries":"bt2020"}""")).contains("HDR"))
        val a = runner.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
        cam = a
        val root = ui { a.findViewById<View>(android.R.id.content) }
        await("Main Camera settings") { root.findViewWithTag<View>("camera_mode_settings")?.isShown == true }
        ui {
            val mode = a.proDials(3).first { it.name == "Capture mode" }
            val video = mode.values.indexOf("VIDEO")
            if (video >= 0 && mode.index != video) requireNotNull(mode.apply).invoke(video)
        }
        await("bound video recorder and resolved preview") {
            a.recordingFormat() in listOf("SDR","HLG 10-bit","SDR fallback") && !a.captureRangeDescription().contains("Waiting")
        }
        ui { check(root.findViewWithTag<View>("camera_mode_settings").performClick()) }
        await("HDR recording entry") { WindowInspector.getGlobalWindowViews().any { it.findViewWithTag<View>("settings_hdr_recording")?.isShown == true } }
        ui { check(WindowInspector.getGlobalWindowViews().firstNotNullOf { it.findViewWithTag<View>("settings_hdr_recording") }.performClick()) }
        await("negotiated stream readout") {
            WindowInspector.getGlobalWindowViews().any { it.findViewWithTag<TextView>("record_check_details")?.text?.contains(a.captureRangeDescription()) == true }
        }
        report.add(ui { a.captureRangeDescription() })
        runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        runner.waitForIdleSync()
        val oldUri = prefs.getString("original",null)
        val shutter = ui { requireNotNull(root.findViewWithTag<View>("gi4_professional_record_tally")) }
        ui { check(shutter.performClick()) }
        await("live Main recording") { a.studioRecording() }
        SystemClock.sleep(1500)
        saveWorkflowScreenshot(runner,app,"VideoRecording")
        SystemClock.sleep(1700)
        ui { check(shutter.performClick()) }
        await("verified finalized file") {
            !a.studioRecording() && prefs.getString("original",null)?.let { it != oldUri } == true &&
                prefs.getString("verified_video_format",null) != null
        }
        val actual = Uri.parse(prefs.getString("original",null)!!)
        files.add(actual)
        val measured=Footage.measure(app,actual)
        check(measured.contains("fps") && measured.contains("Mbps")) {measured}
        report.add(requireNotNull(Footage.latest(app,DevelopUgandaCameraPage.MAIN)))
        report.add(measured)
        requireNotNull(resolver.openInputStream(actual)).use {input->
            java.io.File(app.filesDir,"Camera-run.mp4").outputStream().use { dest->input.copyTo(dest) }
        }
        val saved = HdrRecordingFile.inspect(app, actual)
        check(saved != HdrRecordingFile.unavailable && saved.contains("-bit") && saved == a.lastSavedFormat()) { "Finalized clip: $saved" }
        ui { a.reviewLastFormat() }
        await("saved clip review") { root.findViewWithTag<TextView>("saved_video_format")?.text == "Saved · $saved" }
        report.add("Main Camera saved clip: $saved")
        runner.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        runner.waitForIdleSync()
        // An existing project may predate the automatic receipt. Inspect its actual original on open.
        prefs.edit().putString("original",files.first().toString()).putBoolean("video",true).remove("verified_video_format").commit()
        ui { a.reviewLastFormat() }
        await("HDR file opened from an earlier session") {
            root.findViewWithTag<TextView>("saved_video_format")?.text == "Saved · HLG HDR · 10-bit · BT.2020"
        }
        val fields = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "HDR-Record-Check.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/develop.uganda/")
        }
        val out = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, fields))
        requireNotNull(resolver.openOutputStream(out)).bufferedWriter().use { it.write(report.joinToString("\n")) }
    } finally {
        ui { cam?.finish() }; runner.waitForIdleSync()
        prefs.edit().also { edit ->
            keys.forEach { edit.remove(it) }
            before.forEach { (k,v) -> when(v) { is Boolean -> edit.putBoolean(k,v); is String -> edit.putString(k,v) } }
        }.commit()
        files.forEach { resolver.delete(it,null,null) }
    }
}
