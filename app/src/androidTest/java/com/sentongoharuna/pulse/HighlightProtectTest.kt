package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.camera.view.PreviewView

internal fun checkHighlightProtect(runner: Instrumentation, app: Context) {
    fun <T> ui(work: () -> T): T {
        var result: Result<T>? = null
        runner.runOnMainSync { result = runCatching(work) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 12000
        do {
            if (ui(check)) return
            SystemClock.sleep(90)
        } while (SystemClock.elapsedRealtime() < end)
        error("Timed out waiting for $label")
    }
    val samples = intArrayOf(Color.GRAY, Color.rgb(242,242,242), Color.WHITE, Color.RED)
    val image = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888)
    for (y in 0 until image.height) for (x in 0 until image.width) image.setPixel(x, y, samples[x / 16])
    val a = runner.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    try {
        val root = ui { a.findViewById<View>(android.R.id.content) }
        await("camera controls to finish opening") {
            root.findViewWithTag<View>("camera_mode_settings")?.isShown == true
        }
        val preview = ui { a.studioPreview() }
        val host = ui { a.studioRoot() }
        ui {
            val map = HighlightMap()
            val reading = map.measure(image, 93)
            check(reading.bright * 2 == reading.count && reading.channel * 2 == reading.count)
            check(map.measure(image, 100).bright * 4 == reading.count)
            val marks = Bitmap.createBitmap(256, 128, Bitmap.Config.ARGB_8888)
            try {
                map.setBounds(0, 0, 256, 128); map.draw(Canvas(marks))
                fun marked(left: Int) = (left until left + 64).any { x -> (0 until 128).any { y -> marks.getPixel(x,y) != 0 } }
                check(!marked(0) && !marked(64) && marked(128) && marked(192))
                check(image.getPixel(48, 16) == Color.RED)
            } finally { marks.recycle() }
        }
        await("live camera preview") { preview.previewStreamState.value == PreviewView.StreamState.STREAMING }
        ui { check(root.findViewWithTag<View>("camera_mode_settings").performClick()) }
        await("Highlight Protect in Main Camera settings") {
            WindowInspector.getGlobalWindowViews().any { it.findViewWithTag<View>("settings_highlight_protect")?.isShown == true }
        }
        ui {
            val entry = WindowInspector.getGlobalWindowViews().firstNotNullOf { it.findViewWithTag<View>("settings_highlight_protect") }
            check(entry.performClick())
        }
        await("live preview measurement") { root.findViewWithTag<TextView>("highlight_reading")?.text?.contains("RGB near max") == true }
        await("Highlight Protect and shutter laid out") {
            listOf("highlight_protect_panel", "gi4_professional_record_tally").all { tag ->
                root.findViewWithTag<View>(tag)?.getGlobalVisibleRect(Rect()) == true
            }
        }
        val nativeIndex = ui {
            val panel = root.findViewWithTag<View>("highlight_protect_panel")
            val record = root.findViewWithTag<View>("gi4_professional_record_tally")
            val panelRect = Rect(); val recordRect = Rect()
            check(panel.getGlobalVisibleRect(panelRect) && record.getGlobalVisibleRect(recordRect) && !Rect.intersects(panelRect, recordRect)) { "Highlight Protect $panelRect overlaps shutter $recordRect" }
            val dial = a.mainEvDial()
            val lower = root.findViewWithTag<Button>("highlight_lower")
            if (dial != null && dial.index > dial.indices.first) {
                check(lower.isEnabled && lower.performClick()); dial.index
            } else { check(!lower.isEnabled); null }
        }
        val realReading = ui { root.findViewWithTag<TextView>("highlight_reading").text.toString() }
        if (nativeIndex != null) {
            await("camera readback after lowering EV") { a.mainEvDial()?.index == nativeIndex - 1 && root.findViewWithTag<Button>("highlight_restore")?.isEnabled == true }
            ui { check(root.findViewWithTag<Button>("highlight_restore").performClick()) }
            await("restored camera readback") { a.mainEvDial()?.index == nativeIndex }
        }
        ui { check(root.findViewWithTag<Button>("highlight_done").performClick()); check(root.findViewWithTag<View>("highlight_protect_panel") == null) }

        // Cover adjustable, delayed-readback and fixed lenses even on a fixed-EV emulator.
        var index = 0
        var requested: Int? = null
        var writable = true
        val panel = ui {
            HighlightProtect(a, preview, {
                if (writable) DevelopUgandaCameraActivity.MainEvDial(-2..2, 1f / 3, index) { requested = it; true } else null
            }, {}).also { host.addView(it, FrameLayout.LayoutParams(300, -2)) }
        }
        await("test panel layout") { panel.width > 0 }
        ui {
            fun refresh() = panel.frame(image, 93)
            val lower = panel.findViewWithTag<Button>("highlight_lower")
            val restore = panel.findViewWithTag<Button>("highlight_restore")
            refresh(); check(lower.isEnabled && !restore.isEnabled)
            lower.performClick(); check(requested == -1 && !lower.isEnabled && !restore.isEnabled)
            index = -1; refresh(); check(restore.isEnabled)
            lower.performClick(); check(requested == -2)
            index = -2; refresh(); check(!lower.isEnabled && restore.isEnabled)
            restore.performClick(); check(requested == 0)
            index = 0; refresh(); check(!restore.isEnabled)
            lower.performClick(); index = -1; refresh(); index = 1; refresh(); check(!restore.isEnabled)
            writable = false; refresh(); check(!lower.isEnabled && !restore.isEnabled)
        }
        await("stale preview to clear") { panel.findViewWithTag<TextView>("highlight_reading").text == "Waiting for preview" }
        ui { host.removeView(panel) }
        val hardware = nativeIndex?.let { "Live lens confirmed EV indices $it → ${it - 1} → $it" }
            ?: "The emulator lens had no lower EV step available. Its EV button stayed disabled."
        val report = listOf(realReading, hardware,
            "Reference image: 50% bright samples at the 93% threshold, 50% of samples near an RGB limit.",
            "Adjustable-lens fixture confirmed two steps down, lower bound, restore and external change handling.",
            "Fixed-lens fixture disabled EV writes. A stale preview cleared its meter and stripes.").joinToString("\n")
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "Highlight-Protect-Check.txt")
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/develop.uganda/")
        }
        val uri = requireNotNull(app.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        requireNotNull(app.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(report) }
    } finally {
        image.recycle(); ui { a.finish() }; runner.waitForIdleSync()
    }
}
