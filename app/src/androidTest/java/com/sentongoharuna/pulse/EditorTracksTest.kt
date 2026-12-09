package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SeekBar
import android.widget.TextView
import androidx.media3.ui.PlayerView
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.sqrt

internal fun checkEditorTracks(runner: Instrumentation, app: Context, tests: Context) {
    fun <T> ui(block: () -> T): T {
        var result: Result<T>? = null
        runner.runOnMainSync { result = runCatching(block) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(name: String, check: () -> Boolean) {
        val limit = SystemClock.elapsedRealtime() + 20000
        do {
            if (ui(check)) return
            SystemClock.sleep(70)
        } while (SystemClock.elapsedRealtime() < limit)
        error("Timed out waiting for " + name)
    }
    fun views(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (i in 0 until view.childCount) yieldAll(views(view.getChildAt(i)))
    }
    fun windows() = WindowInspector.getGlobalWindowViews().asReversed().asSequence().flatMap(::views)
    val prefs = app.duSharedPreferences("du_editor_custom_output", Context.MODE_PRIVATE)
    val oldDraft = prefs.getString("timeline_draft", null)
    val oldFrame = prefs.getString("frame", null)
    val source = File.createTempFile("tracks-", ".mp4", app.cacheDir)
    tests.assets.open("transition-test.mp4").use { input -> source.outputStream().use { input.copyTo(it) } }
    val src = Uri.fromFile(source)
    val inputBytes = source.readBytes()
    var editor: DevelopUgandaEditorActivity? = null
    var output: Uri? = null
    fun launch(): DevelopUgandaEditorActivity = runner.startActivitySync(Intent(app, DevelopUgandaEditorActivity::class.java)
        .putExtra("develop_uganda_edit_uri", src.toString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaEditorActivity
    fun tag(id: String): View = requireNotNull(editor!!.window.decorView.findViewWithTag(id)) { id }
    fun press(id: String) = ui { val v = tag(id); check(v.isEnabled && v.performClick()) { id } }
    fun button(caption: String) = ui { check(windows().filterIsInstance<Button>().first { it.isShown && it.text.toString().equals(caption, true) }.performClick()) }
    fun option(name: String) = ui {
        val list = windows().filterIsInstance<ListView>().first { it.isShown }
        val pos = (0 until list.count).first { list.getItemAtPosition(it).toString() == name }
        check(list.performItemClick(list.getChildAt(pos - list.firstVisiblePosition), pos, list.getItemIdAtPosition(pos)))
    }
    fun scrub(bar: SeekBar, index: Int) {
        check(bar.performAccessibilityAction(android.R.id.accessibilityActionSetProgress,
            Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, index.toFloat()) }))
    }
    fun slider(id: String, value: Int) = ui { scrub(windows().filterIsInstance<SeekBar>().first { it.tag == id && it.isShown }, value) }
    fun clips() = JSONObject(prefs.getString("timeline_draft", "{}")!!).getJSONArray("clips")
    fun tools() = ui {
        val row = tag("editor_context_tools") as LinearLayout
        (0 until row.childCount).map { (row.getChildAt(it) as Button).text.toString() }
    }
    fun latest(): Uri? = app.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, arrayOf("_id"),
        "relative_path = ?", arrayOf("Movies/develop.uganda/Edited/"), "_id DESC")?.use {
        if (it.moveToFirst()) android.content.ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, it.getLong(0)) else null
    }
    try {
        prefs.edit().remove("timeline_draft").putString("frame", "LANDSCAPE_HD").commit()
        editor = launch()
        await("source frames") { (tag("editor_frame") as TextView).text.contains("/ 60") && tag("track_tool_trim").isEnabled }
        press("track_video_0")
        check(tools() == listOf("Trim", "Split", "Colour"))
        ui {
            check(tag("editor_preview").width >= editor!!.findViewById<View>(android.R.id.content).width * .84)
            val tabs = tag("editor_workspace_tabs")
            val scroll = tag("editor_workspace_scroll") as android.widget.ScrollView
            check(tabs.parent === scroll.parent && tabs.bottom <= scroll.top)
            scroll.fullScroll(View.FOCUS_DOWN)
            check(tabs.getGlobalVisibleRect(android.graphics.Rect()))
            scroll.scrollTo(0, 0)
        }
        val originalHeight = ui { tag("editor_preview").height }
        val originalPlayer = ui { (tag("editor_preview") as PlayerView).player }
        press("editor_expand_preview")
        await("expanded preview") { tag("editor_preview").height > originalHeight && !tag("editor_workspace_tabs").isShown }
        check(ui { (tag("editor_preview") as PlayerView).player === originalPlayer })
        ui {
            val surface = tag("editor_preview") as PlayerView
            val player = requireNotNull(surface.player)
            val position = player.currentPosition
            surface.showController()
            val rewind = surface.findViewById<Button>(androidx.media3.ui.R.id.exo_rew_with_amount)
            val forward = surface.findViewById<Button>(androidx.media3.ui.R.id.exo_ffwd_with_amount)
            check(rewind.text.isNotBlank() && forward.text.isNotBlank())
            player.seekTo(500L)
            check(forward.performClick() && player.currentPosition > 500L)
            check(rewind.performClick() && player.currentPosition == 0L)
            player.seekTo(position)
        }
        saveWorkflowScreenshot(runner, app, "ExpandedEditor")
        ui { editor!!.onBackPressedDispatcher.onBackPressed() }
        await("restored editor") { tag("editor_workspace_tabs").isShown && tag("editor_preview").height == originalHeight }
        press("track_tool_trim")
        slider("track_trim_in", 6); slider("track_trim_out", 53)
        button("Apply")
        await("trim bounds") { clips().getJSONArray(0).getLong(4) == 200L && clips().getJSONArray(0).getLong(5) == 1800L }
        await("trimmed source ready") { (tag("editor_preview") as PlayerView).player?.playbackState == androidx.media3.common.Player.STATE_READY }
        ui { scrub(views(editor!!.window.decorView).filterIsInstance<SeekBar>().first { it.contentDescription == "Scrub the selected clip" }, 24) }
        await("chosen split frame") { (tag("editor_frame") as TextView).text.startsWith("Frame 31 /") }
        press("track_tool_split")
        await("two separate clip segments") { clips().length() == 2 && clips().getJSONArray(1).getLong(4) == 1000L }
        press("track_video_1"); press("track_tool_colour")
        option("Filters"); option("Monochrome")
        button("Apply")
        await("selected clip grade") { clips().getJSONArray(1).getString(14) == "Monochrome" }
        press("track_audio_1")
        check(tools() == listOf("Volume", "Fade", "Mute"))
        press("track_tool_mute")
        check(tools() == listOf("Volume", "Fade", "Unmute"))
        press("track_audio_0"); press("track_tool_volume")
        slider("track_volume_slider", 50); button("Apply")
        press("track_tool_fade"); slider("track_fade_in", 5); slider("track_fade_out", 5); button("Apply")
        ui { editor!!.finish() }
        runner.waitForIdleSync()
        editor = launch()
        await("saved mix") {
            val sound = clips().getJSONArray(0).getJSONArray(31)
            clips().length() == 2 && sound.getInt(0) == 50 && sound.getLong(3) == 250L && sound.getLong(4) == 250L &&
                clips().getJSONArray(1).getBoolean(12)
        }
        press("track_audio_0")
        await("visible audio tools") { tag("track_tool_fade").isShown && (tag("editor_frame") as TextView).text.contains("/ 60") }
        runner.waitForIdleSync()
        val screenshot = requireNotNull(runner.uiAutomation.takeScreenshot())
        try {
            val fields = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "Editor-Tracks.png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/develop.uganda/")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            }
            val image = requireNotNull(app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, fields))
            requireNotNull(app.contentResolver.openOutputStream(image)).use { check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { screenshot.recycle() }
        val before = latest()
        button("Export")
        await("timeline export") { latest()?.let { it != before } == true && views(editor!!.window.decorView).filterIsInstance<TextView>().any { it.text.contains("Timeline saved", true) } }
        output = requireNotNull(latest())
        val meta = MediaMetadataRetriever()
        try {
            meta.setDataSource(app, output)
            val length = meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
            check(length in 1540..1680) { "Trimmed duration was $length" }
            fun pixel(ms: Long): Int {
                val frame = requireNotNull(meta.getFrameAtTime(ms * 1000, MediaMetadataRetriever.OPTION_CLOSEST))
                return try { frame.getPixel(frame.width / 2, frame.height / 2) } finally { frame.recycle() }
            }
            val red = pixel(350); val mono = pixel(1150)
            check(Color.red(red) > Color.blue(red) + 80 && abs(Color.red(mono) - Color.blue(mono)) < 20)
        } finally { meta.release() }
        val exported = File.createTempFile("tracks-out-", ".mp4", app.cacheDir)
        try {
            requireNotNull(app.contentResolver.openInputStream(output)).use { input -> exported.outputStream().use { input.copyTo(it) } }
            fun decode(file: File): ByteArray {
                val pcm = File.createTempFile("tracks-", ".pcm", app.cacheDir)
                try {
                    check(ReturnCode.isSuccess(FFmpegKit.executeWithArguments(arrayOf("-y", "-i", file.path, "-vn", "-ac", "1", "-ar", "8000", "-f", "s16le", pcm.path)).returnCode))
                    return pcm.readBytes()
                } finally { pcm.delete() }
            }
            fun rms(data: ByteArray, ms: Int): Double {
                var sum = 0.0
                for (sample in ms*8 until (ms+40)*8) {
                    val n = sample*2; val v = (data[n].toInt() and 255) or (data[n+1].toInt() shl 8)
                    sum += v.toDouble()*v
                }
                return sqrt(sum / 320)
            }
            val mixed = decode(exported); val original = decode(source)
            val middle = rms(mixed, 370)
            check(middle / rms(original, 570) in .40.. .60) { "Volume did not reach exported audio" }
            check(rms(mixed, 20) < middle*.45 && rms(mixed, 715) < middle*.6) { "Fades absent from exported audio" }
            check(rms(mixed, 1050) < middle*.03) { "Muted clip remained audible" }
            check(source.readBytes().contentEquals(inputBytes))
        } finally { exported.delete() }
    } finally {
        ui { editor?.finish() }
        prefs.edit().putString("timeline_draft", oldDraft).putString("frame", oldFrame).commit()
        output?.let { app.contentResolver.delete(it, null, null) }
        source.delete()
    }
}
