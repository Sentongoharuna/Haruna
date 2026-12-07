package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.inspector.frame.FrameExtractor
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkImagingLooks(runner: Instrumentation, app: Context, tests: Context) {
    val source = File.createTempFile("looks-source-", ".mp4", app.cacheDir)
    tests.assets.open("transition-test.mp4").use { input -> source.outputStream().use { input.copyTo(it) } }
    var activity: ImagingLabActivity? = null
    fun ui(block: () -> Unit) {
        var failure: Throwable? = null
        runner.runOnMainSync { try { block() } catch (e: Throwable) { failure = e } }
        failure?.let { throw it }
    }
    fun await(label: String, predicate: () -> Boolean) {
        val limit = SystemClock.uptimeMillis() + 16000
        do {
            var ready = false
            ui { ready = predicate() }
            if (ready) return
            SystemClock.sleep(65)
        } while (SystemClock.uptimeMillis() < limit)
        error("Timed out waiting for " + label)
    }
    try {
        val lab = runner.startActivitySync(Intent(app, ImagingLabActivity::class.java).setData(Uri.fromFile(source))
            .putExtra("tool", "LOOKS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ImagingLabActivity
        activity = lab
        val root = lab.findViewById<ViewGroup>(android.R.id.content)
        fun card(look: FilmLook) = root.findViewWithTag<View>("look_card_" + look.name)
        fun frame(look: FilmLook) = (root.findViewWithTag<ImageView>("look_frame_" + look.name).drawable as? BitmapDrawable)?.bitmap
        fun seek(position: Float) {
            val bar = root.findViewWithTag<SeekBar>("look_scrubber")
            val data = Bundle().apply { putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, position) }
            check(bar.performAccessibilityAction(android.R.id.accessibilityActionSetProgress, data))
        }
        fun inspectSet() {
            val original = requireNotNull(frame(FilmLook.ORIGINAL))
            for (look in FilmLook.entries) {
                val expected = look.preview(original)
                try { require(expected.sameAs(frame(look))) { "Mismatched comparison frame for " + look.title } }
                finally { if (expected !== original) expected.recycle() }
            }
        }
        await("initial look frames") { card(FilmLook.ORIGINAL)?.isEnabled == true }
        ui { seek(100f) }
        await("early comparison") { frame(FilmLook.ORIGINAL)?.let { val c = it.getPixel(it.width/2,it.height/2); Color.red(c) > Color.blue(c) + 80 } == true }
        ui {
            inspectSet()
            card(FilmLook.FADED).performClick()
            require(card(FilmLook.FADED).isSelected && !card(FilmLook.ORIGINAL).isSelected)
            require(root.findViewWithTag<TextView>("look_description").text.contains(FilmLook.FADED.description))
            seek(850f)
        }
        await("later comparison") { frame(FilmLook.ORIGINAL)?.let { val c = it.getPixel(it.width/2,it.height/2); Color.blue(c) > Color.red(c) + 80 } == true }
        var shown = 0; var ungraded = 0
        ui {
            inspectSet()
            val selected = requireNotNull(frame(FilmLook.FADED))
            shown = selected.getPixel(selected.width/2, selected.height/2)
            ungraded = requireNotNull(frame(FilmLook.ORIGINAL)).getPixel(selected.width/2, selected.height/2)
            require(shown != ungraded && card(FilmLook.FADED).isSelected)
            root.findViewWithTag<View>("lab_render").performClick()
        }
        await("graded MP4") { root.findViewWithTag<View>("lab_save").isEnabled }
        val state = Bundle()
        ui { runner.callActivityOnSaveInstanceState(lab, state) }
        require(state.getString("look") == FilmLook.FADED.name && state.getInt("look_frame") == 850)
        val copy = File(app.cacheDir, requireNotNull(state.getString("result")))
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(copy.absolutePath)
            require(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
            require(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() in 1900..2100)
        } finally { reader.release() }
        val exported = FrameExtractor.Builder(app, MediaItem.fromUri(Uri.fromFile(copy))).build().use {
            it.getFrame(1700).get(10, TimeUnit.SECONDS).bitmap
        }
        val actual = exported.getPixel(exported.width/2, exported.height/2)
        fun error(c: Int) = abs(Color.red(c)-Color.red(actual)) + abs(Color.green(c)-Color.green(actual)) + abs(Color.blue(c)-Color.blue(actual))
        require(error(shown) < 30 && error(shown) < error(ungraded)) { "Export ${Color.valueOf(actual)} differs from preview ${Color.valueOf(shown)}" }
        exported.recycle()
        ui { card(FilmLook.COOL).performClick(); require(!root.findViewWithTag<View>("lab_save").isEnabled) }
    } finally {
        ui { activity?.finish() }
        source.delete()
    }
}
