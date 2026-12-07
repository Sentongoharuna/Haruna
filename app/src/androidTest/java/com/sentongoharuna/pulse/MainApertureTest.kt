package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.TextView

internal fun checkMainAperture(runner: Instrumentation, app: Context) {
    fun <T> ui(work: () -> T): T {
        var result: Result<T>? = null
        runner.runOnMainSync { result = runCatching(work) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(label: String, ready: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 14000
        do {
            if (ui(ready)) return
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < end)
        error("Timed out waiting for $label")
    }
    val a = runner.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    try {
        val root = ui { a.findViewById<View>(android.R.id.content) }
        await("live camera and measured lens") { a.mainApertureState().let { it.ready && it.lens != null } }
        fun tapPreview() = ui {
            val preview = a.studioPreview()
            val now = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val e = MotionEvent.obtain(now, now + action, action, preview.width * .5f, preview.height * .5f, 0)
                try { preview.dispatchTouchEvent(e) } finally { e.recycle() }
            }
        }
        tapPreview()
        await("aperture beside EV") { root.findViewWithTag<Button>("main_aperture_value")?.isShown == true }
        ui {
            val badge = root.findViewWithTag<Button>("main_aperture_value")
            val bounds = Rect(); val other = Rect()
            check(badge.getGlobalVisibleRect(bounds) && badge.text == a.mainApertureState().badge)
            root.findViewWithTag<View>("main_ev_value")?.let { check(it.getGlobalVisibleRect(other) && !Rect.intersects(bounds, other)) }
            check(badge.performClick())
        }
        await("opened aperture readout") { root.findViewWithTag<TextView>("main_aperture_reading")?.isShown == true }
        val hardware = ui {
            val state = a.mainApertureState()
            val picker = root.findViewWithTag<View>("main_aperture_picker")
            val bounds = Rect(); val recordBounds = Rect()
            check(picker.getGlobalVisibleRect(bounds) && root.findViewWithTag<View>("gi4_professional_record_tally").getGlobalVisibleRect(recordBounds))
            check(!Rect.intersects(bounds, recordBounds))
            check(picker.findViewWithTag<TextView>("main_aperture_reading").text == state.detail)
            check((picker.findViewWithTag<View>("aperture_auto") != null) == state.adjustable)
            a.chooseMainAperture("another-camera", 2.8f)
            check(a.mainApertureState().target == state.target)
            check(root.findViewWithTag<Button>("main_aperture_done").performClick())
            check(root.findViewWithTag<View>("main_aperture_picker") == null)
            "Emulator lens ${state.lens}: ${state.detail}. Advertised stops: ${state.stops}."
        }

        ui {
            val writes = mutableListOf<Pair<String, Float?>>()
            val picker = MainAperturePicker(a, { lens, stop -> writes.add(lens to stop) }, {})
            val wide = MainApertureState("wide", listOf(1.5f, 2.4f, 4f), 1.5f, null, true, true, true, null)
            picker.render(wide)
            val manual = picker.findViewWithTag<Button>("aperture_2.4")
            check(picker.findViewWithTag<Button>("aperture_auto").isSelected)
            check(manual.performClick() && writes.last() == ("wide" to 2.4f))
            picker.render(wide.copy(target = 2.4f, confirmed = false))
            check(!manual.isSelected && picker.findViewWithTag<TextView>("main_aperture_reading").text.contains("lens reports f/1.5"))
            picker.render(wide.copy(measured = 2.4f, target = 2.4f))
            check(manual.isSelected && picker.findViewWithTag<Button>("aperture_auto").performClick() && writes.last().second == null)
            picker.render(wide.copy(lens = "macro", stops = listOf(2.2f), measured = 2.2f))
            check(picker.findViewWithTag<Button>("aperture_auto") == null && picker.findViewWithTag<Button>("aperture_2.4") == null)
            check(picker.findViewWithTag<TextView>("main_aperture_reading").text == "Fixed aperture · f/2.2")
            picker.render(wide.copy(writable = false))
            check(picker.findViewWithTag<Button>("aperture_auto") == null)
            picker.render(wide.copy(stops = emptyList(), measured = null))
            check(picker.findViewWithTag<TextView>("main_aperture_reading").text == "Aperture unavailable")
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Aperture-Check.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/develop.uganda/")
        }
        val uri = requireNotNull(app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        requireNotNull(app.contentResolver.openOutputStream(uri)).bufferedWriter().use {
            it.write(hardware + "\nVariable-lens fixture verified available stops, Auto, pending and confirmed readback, a fixed macro switch, and read-only and unreported lenses.")
        }
    } finally { ui { a.finish() }; runner.waitForIdleSync() }
}
