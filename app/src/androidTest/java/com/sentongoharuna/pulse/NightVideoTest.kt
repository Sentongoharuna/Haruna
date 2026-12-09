package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.ScrollView
import android.widget.TextView

internal fun checkNightVideo(runner: Instrumentation, app: Context) {
    checkNightViewAssessment()
    check(NightViewPolicy.adaptive("OFF", 4f, 100) == "STRONG")
    check(NightViewPolicy.adaptive("STRONG", 11f, 100) == "STRONG")
    check(NightViewPolicy.adaptive("STRONG", 20f, 100) == "SOFT")
    check(NightViewPolicy.adaptive("SOFT", 55f, 100) == "SOFT")
    check(NightViewPolicy.adaptive("SOFT", 80f, 100) == "OFF")
    check(NightViewPolicy.adaptive("OFF", null, 1700) == "STRONG")
    check(NightViewPolicy.adaptive("OFF", null, null) == "SOFT")
    check(NightViewPolicy.exposureShare(8_000_000L, 16_000_000L) == 50)
    check(NightViewPolicy.exposureShare(16_000_000L, null) == null)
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
    val originalMode = ui { camera.nightPreviewMode() }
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
        ui {
            check(view("tool02_mode_shadow_map")!!.performClick())
            check(camera.nightPreviewMode() == "SHADOW MAP" && camera.nightPreviewStrength() == "SHADOW MAP")
            check(view("tool02_compare")!!.performClick())
            check(camera.nightPreviewComparing() && camera.nightPreviewStrength() == "OFF")
            check(camera.nightPreviewMode() == "SHADOW MAP")
            check(view("tool02_compare")!!.performClick())
            check(!camera.nightPreviewComparing() && camera.nightPreviewStrength() == "SHADOW MAP")
            camera.setNightPreviewMode(originalMode)
        }
        await("idle night panel to disappear") { view("night_video_reading") == null }
        ui { (view("viewfinder_controls") as ViewfinderControls).onFocusTap(100f) }
        await("tap to reopen night panel") { view("night_video_reading")?.isShown == true }
    } finally {
        ui { camera.setNightPreviewMode(originalMode); camera.finish() }
        runner.waitForIdleSync()
        CameraOptionTimeout.setSeconds(app, previous)
    }
    captureNightViewLayouts(runner, app)
}

private fun checkNightViewAssessment() {
    val assessment = NightViewAssessment()
    fun reading(at: Long, shadow: Float = 50f, highlight: Float = 12f) =
        NightViewAssessment.Reading(at, shadow, highlight)
    assessment.update("rear", reading(100), 100)
    assessment.update("rear", reading(100), 150)
    assessment.update("rear", reading(50), 150)
    check(assessment.liveReadings().size == 1)
    assessment.update("rear", reading(500), 500)
    check(assessment.review(500) == null)
    assessment.update("rear", reading(900), 900)
    val held = requireNotNull(assessment.review(900))
    check(held.readings.size == 3 && held.durationMs == 800L)
    check(held.nearBlack == 50.0 && held.nearWhite == 12.0)
    check(held.guidance(null).contains("Add fill light"))
    assessment.update("front", reading(1000), 1000)
    check(assessment.review(1000) == null && held.readings.size == 3)
    assessment.reset(1100)
    assessment.update("front", reading(1000), 1200)
    assessment.update("front", reading(1200, Float.NaN), 1200)
    assessment.update("front", reading(1300), 1200)
    check(assessment.liveReadings().isEmpty())
    assessment.update("front", reading(1200), 1200)
    assessment.update("front", reading(5000), 5000)
    check(assessment.liveReadings().single().at == 5000L)
    assessment.update("front", reading(5400, 20f, 0f), 5400)
    assessment.update("front", reading(5800, 20f, 0f), 5800)
    check(assessment.review(8000) == null)
    assessment.update("front", null, 20000)
    check(assessment.liveReadings().isEmpty())
}

private fun captureNightViewLayouts(runner: Instrumentation, app: Context) {
    fun shell(command: String) =
        ParcelFileDescriptor.AutoCloseInputStream(runner.uiAutomation.executeShellCommand(command))
            .bufferedReader().use { it.readText() }
    fun <T> ui(action: () -> T): T {
        var value: Result<T>? = null
        runner.runOnMainSync { value = runCatching(action) }
        return requireNotNull(value).getOrThrow()
    }
    fun awaitReady(label: String, ready: () -> Boolean) {
        val until = SystemClock.uptimeMillis()+12000L
        do {
            if(ui(ready))return
            SystemClock.sleep(80)
        } while (SystemClock.uptimeMillis()<until)
        error("Night View deck timed out waiting for $label")
    }
    val displaySize=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val displayDensity=Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
    val prior=CameraOptionTimeout.seconds(app)
    try {
        shell("wm density 160")
        CameraOptionTimeout.setSeconds(app, 20)
        for((layout,size) in listOf("Compact" to "390x870","Wide" to "820x960")){
            shell("wm size $size")
            SystemClock.sleep(450)
            val camera=runner.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
            val mode=ui { camera.nightPreviewMode() }
            fun tagged(tag: String)=camera.window.decorView.findViewWithTag<View>(tag)
            try {
                awaitReady("$layout viewfinder attached") { tagged("viewfinder_controls")?.isAttachedToWindow==true }
                ui {
                    val controls=tagged("viewfinder_controls") as ViewfinderControls
                    controls.onFocusTap(camera.studioRoot().height*.5f)
                    controls.openToolList()
                }
                awaitReady("$layout Tool 2 menu entry") { tagged("numbered_tool_2")?.isShown == true }
                ui { check(tagged("numbered_tool_2")!!.performClick()) }
                awaitReady("$layout Night View launch action") { tagged("tool02_open_night_view")?.isShown==true }
                ui { check(tagged("tool02_open_night_view")!!.performClick()) }
                awaitReady("$layout deck geometry") { tagged("tool02_layout_"+layout.lowercase(java.util.Locale.US))?.isShown==true }
                ui {
                    check(tagged("tool02_mode_adaptive")!!.performClick())
                    check(camera.nightPreviewMode()=="ADAPTIVE")
                    check(tagged("tool02_trend") != null)
                    val deck=Rect();val record=Rect()
                    check(tagged("tool02_night_viewport")!!.getGlobalVisibleRect(deck))
                    check(tagged("gi4_professional_record_tally")!!.getGlobalVisibleRect(record))
                    check(!Rect.intersects(deck,record))
                }
                awaitReady("$layout live exposure trend") {
                    val reading=tagged("tool02_state") as? TextView
                    reading?.text?.contains("Live")==true &&
                        tagged("tool02_trend")?.contentDescription?.firstOrNull()?.isDigit()==true
                }
                SystemClock.sleep(750)
                saveWorkflowScreenshot(runner,app,"NightView$layout")
                if(layout=="Compact"){
                    ui { (tagged("tool02_night_viewport") as ScrollView).fullScroll(View.FOCUS_DOWN) }
                    SystemClock.sleep(350)
                    saveWorkflowScreenshot(runner,app,"NightViewScope")
                }
                awaitReady("$layout lighting review available") {
                    tagged("tool02_review")?.isEnabled == true
                }
                ui {
                    check(tagged("tool02_review")!!.performClick())
                    check((tagged("tool02_assessment_state") as TextView).text.startsWith("Held review"))
                    check(tagged("tool02_trend")?.contentDescription?.startsWith("Held") == true)
                    check((tagged("tool02_copy") as TextView).text == "Copy lighting review")
                    if (layout == "Compact") {
                        (tagged("tool02_night_viewport") as ScrollView).fullScroll(View.FOCUS_DOWN)
                    }
                }
                if (layout == "Compact") {
                    SystemClock.sleep(350)
                    saveWorkflowScreenshot(runner, app, "NightViewReview")
                }
                ui {
                    check(tagged("tool02_review")!!.performClick())
                    check(!(tagged("tool02_assessment_state") as TextView).text.startsWith("Held review"))
                    check(tagged("tool02_review")?.isEnabled == false)
                }
                ui {
                    check(tagged("tool02_compare")!!.performClick())
                    check(camera.nightPreviewComparing())
                    check(tagged("tool02_done")!!.performClick())
                    check(!camera.nightPreviewComparing()&&camera.nightPreviewMode()=="ADAPTIVE")
                }
            } finally {
                ui { camera.setNightPreviewMode(mode); camera.finish() }
                runner.waitForIdleSync()
            }
        }
    } finally {
        shell("wm size "+(displaySize?:"reset"))
        shell("wm density "+(displayDensity?:"reset"))
        CameraOptionTimeout.setSeconds(app,prior)
        SystemClock.sleep(450)
    }
}
