package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.ScrollView
import android.widget.TextView

internal fun checkLightScope(runner: Instrumentation, app: Context) {
    val prefs = app.duSharedPreferences(DevelopUgandaV277LightingExposure.PREFS, Context.MODE_PRIVATE)
    val previousCoach = if (prefs.contains("lighting_coach")) prefs.getBoolean("lighting_coach", true) else null
    prefs.edit().putBoolean("lighting_coach", false).commit()
    try {
        check(LightScopeHistogram.bin(0) == 0 && LightScopeHistogram.bin(3) == 0)
        check(LightScopeHistogram.bin(4) == 1 && LightScopeHistogram.bin(255) == 63)
        check(LightScopeHistogram.fractions(List(64) { 0 }).isEmpty())
        check(LightScopeHistogram.fractions(List(64) { -1 }).isEmpty())
        val testFrame = Bitmap.createBitmap(40, 24, Bitmap.Config.ARGB_8888)
        try {
            val pixels = IntArray(40 * 24) { if (it % 40 < 20) Color.BLACK else Color.WHITE }
            testFrame.setPixels(pixels, 0, 40, 0, 0, 40, 24)
            val sample = DevelopUgandaV277LightingExposure.analysePreview(
                app, testFrame, null, null, null, scopeActive = true,
            )
            check(sample.histogram.first() == 480 && sample.histogram.last() == 480)
            check(sample.histogram.size == 64 && sample.histogram.sum() == 960)
            val fractions = LightScopeHistogram.fractions(sample.histogram)
            check(fractions.first() == .5f && fractions.last() == .5f)
            check(sample.shadowPct == 50 && sample.highlightPct == 50)
            check(LightScopeHistogram.levels(sample.histogram) == LightScopeHistogram.Levels(1, 1, 253))
            check(LightScopeHistogram.levels(List(64) { 0 }) == null)
            val history = LightScopeHistory()
            history.add(100L, sample.histogram)
            history.add(200L, sample.histogram)
            history.add(800L, sample.histogram)
            check(history.readings().map { it.at } == listOf(100L, 800L))
            check(history.readings().all { it.midtone == 1 && it.bins.first() == .5f })
            history.add(9000L, sample.histogram)
            check(history.readings().single().at == 9000L)
            history.add(20L, sample.histogram)
            check(history.readings().single().at == 20L)
        } finally {
            testFrame.recycle()
        }

        fun shell(command: String) =
            ParcelFileDescriptor.AutoCloseInputStream(runner.uiAutomation.executeShellCommand(command))
                .bufferedReader().use { it.readText() }
        fun <T> ui(action: () -> T): T {
            var result: Result<T>? = null
            runner.runOnMainSync { result = runCatching(action) }
            return requireNotNull(result).getOrThrow()
        }
        fun await(label: String, condition: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 15000
            do {
                if (ui(condition)) return
                SystemClock.sleep(100)
            } while (SystemClock.uptimeMillis() < deadline)
            error("Light Scope timed out waiting for $label")
        }

        val oldSize = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
        val oldDensity = Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
        val priorTimeout = CameraOptionTimeout.seconds(app)
        try {
            shell("wm density 160")
            CameraOptionTimeout.setSeconds(app, 30)
            for ((layout, size) in listOf("Compact" to "390x870", "Wide" to "820x960")) {
                shell("wm size $size")
                SystemClock.sleep(450)
                val camera = runner.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
                fun view(tag: String) = camera.window.decorView.findViewWithTag<View>(tag)
                try {
                    await("$layout viewfinder") { view("viewfinder_controls")?.isAttachedToWindow == true }
                    ui {
                        val controls = view("viewfinder_controls") as ViewfinderControls
                        controls.onFocusTap(camera.studioRoot().height * .5f)
                        controls.openToolList()
                    }
                    await("$layout Tool 03") { view("numbered_tool_3")?.isShown == true }
                    ui { check(view("numbered_tool_3")!!.performClick()) }
                    await("$layout launch") { view("tool03_open_scope")?.isShown == true }
                    ui { check(view("tool03_open_scope")!!.performClick()) }
                    await("$layout live luminance history") {
                        val marker = view("tool03_scope_histogram")?.contentDescription?.toString().orEmpty()
                        val frames = marker.substringAfter("history, ", "").substringBefore(' ').toIntOrNull() ?: 0
                        view("tool03_layout_" + layout.lowercase(java.util.Locale.US))?.isShown == true &&
                            view("tool03_scope_hold")?.isEnabled == true && frames >= 8
                    }
                    ui {
                        check(view("camera_mode_settings")?.isShown != true)
                        check(view("du.live.coach")?.isShown != true)
                    }
                    if (layout == "Wide") saveWorkflowScreenshot(runner, app, "LightScopeWideSurface")
                    if (layout == "Compact") {
                        ui {
                            val chart = view("tool03_scope_histogram")!!
                            chart.requestRectangleOnScreen(Rect(0, 0, chart.width, chart.height), true)
                        }
                        val bounds = ui {
                            Rect().also { check(view("tool03_scope_histogram")!!.getGlobalVisibleRect(it)) }
                        }
                        fun chartPixels(bitmap: Bitmap): List<Int> {
                            val colors = ArrayList<Int>()
                            for (y in bounds.top + bounds.height() / 5 until bounds.bottom - 12 step 5) {
                                for (x in bounds.left + 16 until bounds.right - 16 step 5) colors.add(bitmap.getPixel(x, y))
                            }
                            return colors
                        }
                        var surface = emptyList<Int>()
                        saveWorkflowScreenshot(runner, app, "LightScopeHistory") { bitmap ->
                            surface = chartPixels(bitmap)
                            surface.isNotEmpty()
                        }
                        ui { check(view("tool03_scope_trails")!!.performClick()) }
                        await("live percentile trails") {
                            view("tool03_scope_histogram")?.contentDescription?.startsWith("Live percentile trails") == true
                        }
                        saveWorkflowScreenshot(runner, app, "LightScopeTrails") { bitmap ->
                            val pixels = chartPixels(bitmap)
                            val changed = pixels.indices.count { k ->
                                val a = pixels[k]
                                val b = surface[k]
                                kotlin.math.abs(Color.red(a) - Color.red(b)) +
                                    kotlin.math.abs(Color.green(a) - Color.green(b)) +
                                    kotlin.math.abs(Color.blue(a) - Color.blue(b)) > 40
                            }
                            // Look for the blue or cyan percentile stroke across the actual screenshot.
                            val tracedColumns = (bounds.left + 30 until bounds.right - 18 step 6).count { x ->
                                (bounds.top until bounds.bottom).any { y ->
                                    val c = bitmap.getPixel(x, y)
                                    val r = Color.red(c)
                                    val g = Color.green(c)
                                    val b = Color.blue(c)
                                    b > 170 && g > 140 && b - r > 72 && g - r > 52
                                }
                            }
                            changed > pixels.size / 12 && tracedColumns > bounds.width() / 25
                        }
                    }
                    ui { check(view("tool03_scope_ab")!!.performClick()) }
                    await("$layout live histogram") {
                        view("tool03_scope_histogram")?.contentDescription == "Live brightness histogram"
                    }
                    ui {
                        val deck = Rect()
                        val record = Rect()
                        check(view("tool03_scope_viewport")!!.getGlobalVisibleRect(deck))
                        check(view("gi4_professional_record_tally")!!.getGlobalVisibleRect(record))
                        check(!Rect.intersects(deck, record))
                        check(view("tool03_scope_hold")!!.performClick())
                        check((view("tool03_scope_delta") as TextView).text.startsWith("B − A"))
                        check(view("tool03_scope_histogram")?.contentDescription == "Live and reference brightness histograms")
                        check(view("tool03_scope_copy")?.isEnabled == true)
                        val phases = (view("tool03_scope_phases") as TextView).text.toString()
                        check(phases.startsWith("Comparing A with live B"))
                        check("960 samples · 64 bins" in phases && "ms interval" in phases)
                        check("P10" in (view("tool03_scope_live") as TextView).text)
                        check("Midtones" in (view("tool03_scope_delta") as TextView).text)
                    }
                    val initialPhases = ui { (view("tool03_scope_phases") as TextView).text.toString() }
                    await("$layout advancing live measurements") {
                        (view("tool03_scope_phases") as TextView).text.toString() != initialPhases
                    }
                    saveWorkflowScreenshot(runner, app, "LightScope$layout")
                    if (layout == "Compact") {
                        ui { (view("tool03_scope_viewport") as ScrollView).fullScroll(View.FOCUS_DOWN) }
                        SystemClock.sleep(350)
                        saveWorkflowScreenshot(runner, app, "LightScopeComparison")
                    }
                    ui {
                        check(view("tool03_scope_clear")!!.performClick())
                        check(view("tool03_scope_histogram")?.contentDescription == "Live brightness histogram")
                        check(view("tool03_scope_history")!!.performClick())
                        check(view("tool03_scope_histogram")?.contentDescription?.startsWith("Live luminance history") == true)
                        (view("tool03_scope_viewport") as ScrollView).scrollTo(0, 0)
                    }
                    val done = ui { Rect().also { check(view("tool03_scope_done")!!.getGlobalVisibleRect(it)) } }
                    shell("input tap ${done.centerX()} ${done.centerY()}")
                    await("$layout close by touch") { view("tool03_scope_viewport") == null }
                } finally {
                    ui { camera.finish() }
                    runner.waitForIdleSync()
                }
            }
        } finally {
            shell("wm size " + (oldSize ?: "reset"))
            shell("wm density " + (oldDensity ?: "reset"))
            CameraOptionTimeout.setSeconds(app, priorTimeout)
            SystemClock.sleep(450)
        }
    } finally {
        val edit = prefs.edit()
        if (previousCoach == null) edit.remove("lighting_coach") else edit.putBoolean("lighting_coach", previousCoach)
        edit.commit()
    }
}
