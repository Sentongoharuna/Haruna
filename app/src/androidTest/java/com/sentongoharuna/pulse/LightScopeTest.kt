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
import android.content.ContentValues
import android.provider.MediaStore
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
            // Reversing two equally bright halves preserves the histogram but moves the light.
            check(sample.fieldLuma.size == LightField.SIZE)
            check(sample.fieldLuma.withIndex().all { (i, level) -> level == if (i % 8 < 4) 0 else 255 })
            val reversed = pixels.map { if (it == Color.BLACK) Color.WHITE else Color.BLACK }.toIntArray()
            testFrame.setPixels(reversed, 0, 40, 0, 0, 40, 24)
            val swapped = DevelopUgandaV277LightingExposure.analysePreview(app, testFrame, null, null, null, scopeActive = true)
            check(swapped.histogram == sample.histogram)
            val field = LightField()
            field.add(100L, sample.fieldLuma)
            field.add(1000L, swapped.fieldLuma)
            check(field.direction() == "Moving left" && field.last!!.centre!!.x < .4f)
            field.add(1900L, sample.fieldLuma)
            check(field.direction() == "Moving right")
            field.add(2800L, sample.fieldLuma)
            check(field.direction() == "Centre steady")
            field.add(3700L, List(48) { 128 })
            check(field.last!!.centre == null && field.direction() == "Even light")
            field.add(7000L, swapped.fieldLuma)
            check(field.previous == null)
            field.add(10L, sample.fieldLuma)
            check(field.readings().single().at == 10L)
            field.add(20L, emptyList())
            check(field.last == null)
            val tracking = LightField()
            fun spots(a: Int, b: Int?) = List(48) { i ->
                when (i) { a -> 245; b -> 218; else -> 28 }
            }
            tracking.add(0, spots(17, 22))
            check(tracking.last!!.tracks.first!!.x < tracking.last!!.tracks.second!!.x)
            tracking.add(800, spots(21, 18)) // relative strength changes while the spots close.
            check(tracking.last!!.tracks.phase == LightAreaTracker.Phase.CLOSING)
            check(tracking.last!!.tracks.first!!.x < tracking.last!!.tracks.second!!.x)
            tracking.add(1500, spots(18, null))
            check(tracking.last!!.tracks.phase == LightAreaTracker.Phase.SINGLE)
            tracking.add(5000, List(48) { 130 })
            check(tracking.last!!.tracks.first == null)
            val crossing = LightFieldDemo(List(48) { 180 }, 0L, FieldMode.TRACKS)
            val observed = mutableSetOf<LightAreaTracker.Phase>()
            for (elapsed in 0L..10000L step 130L) {
                crossing.update(elapsed)
                val tracks = crossing.field.last!!.tracks
                observed.add(tracks.phase)
                if (tracks.phase == LightAreaTracker.Phase.JOINED) check(tracks.second == null && tracks.distance == null)
            }
            check(observed.containsAll(listOf(LightAreaTracker.Phase.CLOSING, LightAreaTracker.Phase.JOINED,
                LightAreaTracker.Phase.OPENING, LightAreaTracker.Phase.STEADY)))
            val pass = LightFieldDemo(List(48) { 95 }, 0L, FieldMode.RELIEF)
            val reliefPhases = mutableSetOf<String>()
            for (at in 0L..10000L step 120L) {
                pass.update(at)
                reliefPhases.add(pass.field.last!!.change.phase)
            }
            check(reliefPhases.containsAll(listOf("Building light", "Light shifting", "Fading light", "Settled")))
            val constant = LightField()
            constant.add(0L, List(48) { 80 })
            constant.add(400L, List(48) { 82 })
            check(constant.last!!.change.phase == "Settled")
            constant.add(850L, List(48) { 180 })
            check(constant.last!!.change.rising == 48)
            constant.add(4200L, List(48) { 55 })
            check(!constant.last!!.change.ready)
            val crossed = crossing.field.last!!.tracks
            check(crossed.first!!.x > crossed.second!!.x && crossed.distance!! > 5f)
            val history = LightScopeHistory()
            history.add(100L, sample.histogram)
            history.add(200L, sample.histogram)
            history.add(800L, sample.histogram)
            check(history.readings().map { it.at } == listOf(100L, 800L))
            check(history.readings().all { it.midtone == 1 && it.bins.first() == .5f })
            fun concentrated(bin: Int) = List(64) { if (it == bin) 960 else 0 }
            val motion = LightScopeHistory()
            motion.add(0L, concentrated(20))
            check(motion.trend() == LightScopeHistory.Trend.WAITING)
            motion.add(1000L, concentrated(20))
            check(motion.trend() == LightScopeHistory.Trend.STEADY)
            motion.add(2000L, concentrated(40))
            check(motion.trend() == LightScopeHistory.Trend.RISING)
            motion.add(3000L, concentrated(20))
            check(motion.trend() == LightScopeHistory.Trend.FALLING)
            motion.add(4000L, List(64) { if (it == 10 || it == 30) 480 else 0 })
            check(motion.trend() == LightScopeHistory.Trend.WIDENING)
            motion.add(5000L, concentrated(20))
            check(motion.trend() == LightScopeHistory.Trend.NARROWING)
            motion.add(8500L, concentrated(30))
            check(motion.trend() == LightScopeHistory.Trend.WAITING)
            val sweep = LightScopeSweep(concentrated(30), 0L)
            check(sweep.estimate(0f) == sweep.bins && sweep.stops(2500) == -2f && sweep.stops(7500) == 2f)
            check(sweep.stops(10000) == 0f && sweep.estimate(2f).sum() == 960)
            val dark = LightScopeHistogram.levels(sweep.estimate(-2f))!!
            val light = LightScopeHistogram.levels(sweep.estimate(2f))!!
            check(dark.midtones < 121 && light.midtones > 121)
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
                fun captureField(name: String) {
                    val origin = ui {
                        val field = view("tool03_light_field")!!
                        IntArray(2).also(field::getLocationOnScreen) to field.width
                    }
                    val left = origin.first[0] + origin.second / 2 - 28
                    val y = origin.first[1] + 12
                    saveWorkflowScreenshot(runner, app, name) { bitmap ->
                        fun near(x: Int, red: Int, green: Int, blue: Int): Boolean {
                            val color = bitmap.getPixel(x, y)
                            return kotlin.math.abs(Color.red(color) - red) <= 3 &&
                                kotlin.math.abs(Color.green(color) - green) <= 3 &&
                                kotlin.math.abs(Color.blue(color) - blue) <= 3
                        }
                        near(left + 9, 20, 52, 67) && near(left + 51, 169, 80, 64)
                    }
                }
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
                    if (layout == "Wide") {
                        saveWorkflowScreenshot(runner, app, "LightScopeWideSurface")
                        ui { check(view("tool03_scope_field_tab")!!.performClick()) }
                        await("wide field") { view("tool03_light_field")?.isShown == true && view("tool03_scope_sweep")?.isEnabled == true }
                        captureField("LightScopeFieldWide")
                        ui { check(view("tool03_field_tracks")!!.performClick()) }
                        await("wide live tracks") { (view("tool03_scope_status") as TextView).text.startsWith("Live tracks") }
                        SystemClock.sleep(200)
                        captureField("LightScopeTracksWide")
                        ui { check(view("tool03_field_relief")!!.performClick()) }
                        await("wide relief") { view("tool03_light_relief")?.isShown == true }
                        SystemClock.sleep(300)
                        saveWorkflowScreenshot(runner, app, "LightScopeReliefWide")
                    }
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
                        val durationScale = shell("settings get global animator_duration_scale").trim()
                        try {
                            shell("settings put global animator_duration_scale 1")
                            ui {
                                check(view("tool03_scope_history")!!.performClick())
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(!view("tool03_scope_hold")!!.isEnabled)
                            }
                            var trails = false
                            val states = captureScopeSequence(runner, app, "LightScope-Motion.zip") { elapsed ->
                                if (elapsed >= 4900L && !trails) {
                                    ui { check(view("tool03_scope_trails")!!.performClick()) }
                                    trails = true
                                }
                                (if (trails) "Trails" else "Surface") to ui { (view("tool03_scope_status") as TextView).text.toString() }
                            }
                            check("Sweep preview" in states && " EV " in states)
                            await("sweep returns to live history") {
                                view("tool03_scope_histogram")?.contentDescription?.startsWith("Live percentile trails") == true &&
                                    view("tool03_scope_hold")?.isEnabled == true
                            }
                            ui {
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(view("tool03_scope_hold")!!.isEnabled)
                            }
                            ui { check(view("tool03_scope_field_tab")!!.performClick()) }
                            await("live field") {
                                view("tool03_light_field")?.isShown == true && view("tool03_scope_sweep")?.isEnabled == true
                            }
                            captureField("LightScopeFieldLive")
                            val fieldBounds = ui { Rect().also { check(view("tool03_light_field")!!.getGlobalVisibleRect(it)) } }
                            val touch = "input tap ${fieldBounds.centerX()} ${fieldBounds.centerY()}"
                            ui {
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(!view("tool03_scope_hold")!!.isEnabled)
                            }
                            var pinToggled = false
                            var released = false
                            val fieldStates = captureScopeSequence(runner, app, "LightScope-Field.zip") { elapsed ->
                                if (elapsed > 2450 && !pinToggled) {
                                    shell(touch)
                                    await("zone pinned") { view("tool03_light_field")!!.contentDescription.contains("pinned") }
                                    pinToggled = true
                                }
                                if (elapsed > 6850 && !released) {
                                    shell(touch)
                                    await("zone released") { !view("tool03_light_field")!!.contentDescription.contains("pinned") }
                                    released = true
                                }
                                ui {
                                    view("tool03_light_field")!!.contentDescription.toString() to
                                        (view("tool03_scope_status") as TextView).text.toString()
                                }
                            }
                            check(pinToggled && released && "Moving left" in fieldStates && "Moving right" in fieldStates)
                            await("field returns to live") { (view("tool03_scope_status") as TextView).text.startsWith("Live field") }
                            ui { check(view("tool03_field_tracks")!!.performClick()) }
                            await("live tracks") { (view("tool03_scope_status") as TextView).text.startsWith("Live tracks") }
                            SystemClock.sleep(200)
                            captureField("LightScopeTracksLive")
                            ui { check(view("tool03_scope_sweep")!!.performClick()) }
                            val trackStates = captureScopeSequence(runner, app, "LightScope-Tracks.zip") {
                                ui {
                                    (view("tool03_scope_live") as TextView).text.toString().substringAfter('\n') to
                                        (view("tool03_scope_status") as TextView).text.toString()
                                }
                            }
                            check(listOf("Approaching", "One shared area", "Separating").all { it in trackStates })
                            await("tracks return to live") { (view("tool03_scope_status") as TextView).text.startsWith("Live tracks") }
                            ui { check(view("tool03_field_relief")!!.performClick()) }
                            await("live relief") { view("tool03_light_relief")?.isShown == true &&
                                (view("tool03_scope_status") as TextView).text.startsWith("Live relief") }
                            SystemClock.sleep(300)
                            saveWorkflowScreenshot(runner, app, "LightScopeReliefLive")
                            ui { check(view("tool03_scope_sweep")!!.performClick()) }
                            val reliefStates = captureScopeSequence(runner, app, "LightScope-Relief.zip") {
                                ui {
                                    view("tool03_light_relief")!!.contentDescription.toString() to
                                        (view("tool03_scope_status") as TextView).text.toString()
                                }
                            }
                            check(listOf("Building light","Light shifting","Fading light","Settled").all { it in reliefStates })
                            await("relief returns to live") { (view("tool03_scope_status") as TextView).text.startsWith("Live relief") }

                            ui {
                                check(view("tool03_scope_hold")!!.isEnabled)
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(view("tool03_field_centre")!!.performClick())
                                check((view("tool03_scope_status") as TextView).text.startsWith("Live field"))
                            }
                            ui {
                                check(view("tool03_scope_sweep")!!.performClick())
                                check(view("tool03_scope_trails")!!.performClick())
                                check(view("tool03_scope_hold")!!.isEnabled)
                            }
                        } finally {
                            if (durationScale == "null" || durationScale.isEmpty()) shell("settings delete global animator_duration_scale")
                            else shell("settings put global animator_duration_scale $durationScale")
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


internal fun captureScopeSequence(
    runner: Instrumentation,
    app: Context,
    archiveName: String,
    frameLabel: (Long) -> Pair<String, String>,
): String {
    val states = StringBuilder()
    val start = SystemClock.uptimeMillis()
    val resolver = app.contentResolver
    val info = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, archiveName)
        put(MediaStore.Downloads.MIME_TYPE, "application/zip")
        put(MediaStore.Downloads.RELATIVE_PATH, "Download/develop.uganda")
        put(MediaStore.Downloads.IS_PENDING, 1)
    }
    val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, info))
    try {
        ZipOutputStream(requireNotNull(resolver.openOutputStream(uri)).buffered()).use { zip ->
            zip.setLevel(0)
            do {
                val elapsed = SystemClock.uptimeMillis() - start
                val label = frameLabel(elapsed)
                val frame = requireNotNull(runner.uiAutomation.takeScreenshot())
                val time = SystemClock.uptimeMillis() - start
                val name = "frame-$time.jpg"
                try {
                    zip.putNextEntry(ZipEntry(name))
                    check(frame.compress(Bitmap.CompressFormat.JPEG, 90, zip))
                    zip.closeEntry()
                } finally { frame.recycle() }
                states.append("$time\t$name\t${label.first}\t${label.second}\n")
                SystemClock.sleep((140L - (SystemClock.uptimeMillis() - start - elapsed)).coerceAtLeast(1L))
            } while (SystemClock.uptimeMillis() - start < 11000L)
            zip.putNextEntry(ZipEntry("readings.tsv"))
            zip.write(states.toString().toByteArray())
            zip.closeEntry()
        }
        info.clear()
        info.put(MediaStore.Downloads.IS_PENDING, 0)
        check(resolver.update(uri, info, null, null) == 1)
    } catch (error: Throwable) {
        resolver.delete(uri, null, null)
        throw error
    }
    return states.toString()
}
