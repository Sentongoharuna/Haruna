package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.TextView

internal fun checkNightVideo(runner: Instrumentation, app: Context) {
    val scope = NightVideoRate.Scope("rear", "SOCIAL 60", 60)
    check(NightVideoRate.offer(60, true, 25f, null, false))
    check(NightVideoRate.offer(60, true, null, 1200, false))
    check(!NightVideoRate.offer(60, false, 25f, 1600, true))
    check(!NightVideoRate.offer(30, true, 10f, 1200, false))
    check(!NightVideoRate.offer(60, true, 500f, 100, false))
    check(!NightVideoRate.offer(60, true, null, null, false))
    check(NightVideoRate.shutter(null) == "—")
    check(NightVideoRate.shutter(8_333_333) == "1/120 s")
    val rate = NightVideoRate()
    rate.queue(scope)
    check(!rate.bound && rate.finish(false) && rate.queued == scope)
    rate.bind(scope, true)
    check(rate.bound && !rate.finish(true) && rate.bound)
    check(rate.finish(false) && !rate.bound && rate.queued == null)
    rate.queue(scope)
    rate.bind(scope.copy(cameraId = "front"), true)
    check(rate.queued == null)
    rate.queue(scope)
    rate.bind(scope, false)
    check(rate.queued == null)

    fun <T> ui(work: () -> T): T {
        var result: Result<T>? = null
        runner.runOnMainSync { result = runCatching(work) }
        return requireNotNull(result).getOrThrow()
    }
    fun await(label: String, ready: () -> Boolean) {
        val until = SystemClock.uptimeMillis() + 15000
        do {
            if (ui(ready)) return
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < until)
        error("Timed out waiting for $label")
    }
    fun view(tag: String) = WindowInspector.getGlobalWindowViews()
        .firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
    val previous = CameraOptionTimeout.seconds(app)
    CameraOptionTimeout.setSeconds(app, 5)
    val camera = runner.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    try {
        await("settings") { view("camera_mode_settings")?.isShown == true }
        ui { check(view("camera_mode_settings")!!.performClick()) }
        await("Night Video") { view("settings_night_video") != null }
        ui { check(view("settings_night_video")!!.performClick()) }
        await("night readout") {
            val reading = view("night_video_reading") as? TextView
            reading?.isShown == true && reading.text.contains("Shutter") && reading.text.contains("ISO")
        }
        ui {
            val card = requireNotNull(view("night_video_reading"))
            val shutter = requireNotNull(view("gi4_professional_record_tally"))
            val a = Rect()
            val b = Rect()
            check(card.getGlobalVisibleRect(a) && shutter.getGlobalVisibleRect(b) && a.bottom <= b.top)
        }
        await("idle night panel to disappear") { view("night_video_reading") == null }
        ui { (view("viewfinder_controls") as ViewfinderControls).onFocusTap(100f) }
        await("tap to reopen night panel") { view("night_video_reading")?.isShown == true }
    } finally {
        ui { camera.finish() }
        runner.waitForIdleSync()
        CameraOptionTimeout.setSeconds(app, previous)
    }
}
