package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.RippleDrawable
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button

internal fun saveWorkflowScreenshot(test: Instrumentation, context: Context, name: String,
                                    acceptFrame: (Bitmap) -> Boolean = { true }) {
    // Live panels can keep the message queue busy indefinitely. The commit
    // callback below is the actual barrier for these explicitly signalled frames.
    if (!name.startsWith("Skin30") && !name.startsWith("Six") && !name.startsWith("CompositionCentre26") &&
        !name.startsWith("Detail28") && !name.startsWith("Interview27") && !name.startsWith("Island17")) test.waitForIdleSync()
    var window: android.view.Window? = null
    val committed = java.util.concurrent.CountDownLatch(1)
    test.runOnMainSync {
        val root = WindowInspector.getGlobalWindowViews().lastOrNull { it.isShown && it.hasWindowFocus() }
        if (root == null) {
            committed.countDown()
        } else {
            val content = root.findViewById<ViewGroup>(android.R.id.content)
            val owner = generateSequence(content?.getChildAt(0)?.context) {
                (it as? android.content.ContextWrapper)?.baseContext
            }.filterIsInstance<android.app.Activity>().firstOrNull()
            window = owner?.window?.takeIf { it.decorView === root }
            fun redraw(view: View) {
                view.invalidate()
                if (view is ViewGroup) for (i in 0 until view.childCount) redraw(view.getChildAt(i))
            }
            if (root.isHardwareAccelerated) {
                root.viewTreeObserver.registerFrameCommitCallback { committed.countDown() }
            } else {
                root.postOnAnimation { root.postOnAnimation { committed.countDown() } }
            }
            redraw(root)
        }
    }
    check(committed.await(5, java.util.concurrent.TimeUnit.SECONDS)) { "No committed frame for $name" }
    fun capture(): Bitmap {
        val rendered = if(name.startsWith("Skin55"))test.uiAutomation.takeScreenshot() else window?.let { test.uiAutomation.takeScreenshot(it) }
        return requireNotNull(rendered ?: test.uiAutomation.takeScreenshot())
    }
    val deadline = android.os.SystemClock.uptimeMillis() + 5000
    var bitmap = capture()
    while (!acceptFrame(bitmap)) {
        bitmap.recycle()
        check(android.os.SystemClock.uptimeMillis() < deadline) { "Screen did not present $name" }
        android.os.SystemClock.sleep(100)
        bitmap = capture()
    }
    saveCommittedFrame57(context,name,bitmap)
}

internal fun saveCommittedFrame57(context:Context,name:String,bitmap:Bitmap){
    val fields = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "Workflow-$name.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/develop.uganda")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val target = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, fields))
    try {
        requireNotNull(resolver.openOutputStream(target)).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        fields.clear()
        fields.put(MediaStore.Images.Media.IS_PENDING, 0)
        check(resolver.update(target, fields, null, null) == 1)
    } catch (e: Exception) {
        resolver.delete(target, null, null)
        throw e
    } finally { bitmap.recycle() }
}

internal fun checkWorkflowCoach(test: Instrumentation, app: Context) {
    val hub = test.startActivitySync(Intent(app, DevelopUgandaGeneralHubActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    fun buttons(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
    try {
        saveWorkflowScreenshot(test, app, "Reference")
        test.runOnMainSync { check(hub.window.decorView.findViewWithTag<View>("du.live.coach").performClick()) }
        test.waitForIdleSync()
        var guide: View? = null
        test.runOnMainSync {
            guide = WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>("du.coach.guide") }
            val actions = buttons(requireNotNull(guide))
            check(actions.any { it.text == "Guide" })
            check(actions.all { it.background is RippleDrawable })
            check(actions.first { it.text == "Tour" }.performClick())
        }
        SystemClock.sleep(220)
        saveWorkflowScreenshot(test, app, "Coach")
        test.runOnMainSync { check(buttons(requireNotNull(guide)).first { it.text == "Done" }.performClick()) }
    } finally { test.runOnMainSync { hub.finish() }; test.waitForIdleSync() }
}

private fun checkHomeCardRings(root: View) {
    val hero = requireNotNull(root.findViewWithTag<View>("studio_home_card"))
    val theme = DevelopUgandaFivemods8Theme
    val stroke = root.resources.displayMetrics.density.toInt().coerceAtLeast(1)
    val size = maxOf(128, 4 * theme.radiusPx + 20)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val enabled = android.R.attr.state_enabled
    val states = listOf(intArrayOf(enabled), intArrayOf(enabled, android.R.attr.state_selected),
        intArrayOf(enabled, android.R.attr.state_pressed), intArrayOf(enabled, android.R.attr.state_focused),
        intArrayOf(enabled, android.R.attr.state_activated), intArrayOf(enabled, android.R.attr.state_checked), intArrayOf())
    fun checkFace(view: View, label: String) {
        val copy = requireNotNull(view.background.constantState).newDrawable(root.resources).mutate()
        // Inspect the card layer independently of the time-based touch ripple.
        val face = if (copy is RippleDrawable) copy.getDrawable(0) else copy
        face.setBounds(0, 0, size, size)
        for (state in states) {
            face.state = state
            bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
            face.draw(canvas)
            val fill = bitmap.getPixel(size / 2, size / 2)
            for (offset in 0 until stroke + 6) {
                val expected = if (offset < stroke) theme.outline else fill
                for (along in size / 3 until 2 * size / 3) {
                    check(bitmap.getPixel(offset, along) == expected && bitmap.getPixel(size - 1 - offset, along) == expected &&
                        bitmap.getPixel(along, offset) == expected && bitmap.getPixel(along, size - 1 - offset) == expected) {
                        "$label perimeter differs at depth $offset, position $along, state ${state.toList()}"
                    }
                }
            }
            check(bitmap.getPixel(0, 0) == android.graphics.Color.TRANSPARENT || theme.radiusPx == 0)
        }
    }
    try {
        checkFace(hero, "Develop Uganda")
        for (tag in listOf("workspace_pin_0", "home_mode_MAIN", "home_mode_LIVE", "home_production_console_toggle", "home_production_console_body")) {
            checkFace(requireNotNull(root.findViewWithTag<View>(tag)), tag)
        }
        for (role in StudioCardStyle.Role.entries) {
            val view = View(root.context).apply { isClickable = true }
            StudioCardStyle.bind(view, role, android.graphics.Color.MAGENTA, active = true)
            checkFace(view, role.label)
        }
    } finally { bitmap.recycle() }
}

private fun checkCardAppearanceOverrides(context: Context) {
    val type = StudioCardStyle.Role.CONSOLE
    val other = StudioCardStyle.Role.WORKSPACE
    val width = StudioCardAppearance.Part.WIDTH
    val color = StudioCardAppearance.Part.COLOR
    val prefs = StudioCardStyle.prefs(context)
    val globalKey = StudioCardAppearance.key(null, width)
    val localKey = StudioCardAppearance.key(type, color)
    val previousGlobal = prefs.getString(globalKey, null)
    val previousLocal = prefs.getString(localKey, null)
    try {
        val initial = StudioCardAppearance.resolve(context, type)
        prefs.edit().putString(globalKey, "3 dp").putString(localKey, "#FA0550").apply()
        val customized = StudioCardAppearance.resolve(context, type)
        check(customized.width == (3 * context.resources.displayMetrics.density).toInt())
        check(customized.color == android.graphics.Color.rgb(250, 5, 80))
        check(StudioCardAppearance.resolve(context, other).color == initial.color)
        prefs.edit().remove(localKey).remove(globalKey).apply()
        check(StudioCardAppearance.resolve(context, type) == initial)
    } finally { prefs.edit().putString(globalKey, previousGlobal).putString(localKey, previousLocal).apply() }
}

internal fun checkStudioHome(test: Instrumentation, app: Context) {
    fun shell(command: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(
        test.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText() }
    fun ui(block: () -> Unit) {
        var outcome: Result<Unit>? = null
        test.runOnMainSync { outcome = runCatching(block) }
        requireNotNull(outcome).getOrThrow()
    }
    val previous = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    fun descendants(view: View): List<View> = listOf(view) + if (view is ViewGroup)
        (0 until view.childCount).flatMap { descendants(view.getChildAt(it)) } else emptyList()
    fun chooseSection(host: View, title: String, screenshot: String? = null) {
        ui { check(host.findViewWithTag<Button>("studio_section_picker").performClick()) }
        test.waitForIdleSync()
        if (screenshot != null) {
            ui {
                val dialog = WindowInspector.getGlobalWindowViews().asReversed().first { window ->
                    window.findViewWithTag<View>("studio_section_search") != null
                }
                val search = dialog.findViewWithTag<android.widget.EditText>("studio_section_search")
                val list = descendants(dialog).filterIsInstance<android.widget.ListView>().first()
                search.setText("no-such-section")
                check(list.count == 0 && dialog.findViewWithTag<View>("studio_sections_empty").isShown)
                search.setText(if (title == "Deliver") "LIV" else "rifi")
                check(list.count == 1 && list.getItemAtPosition(0).toString() == title)
            }
            saveWorkflowScreenshot(test, app, screenshot)
        }
        ui {
            val list = WindowInspector.getGlobalWindowViews().asReversed().flatMap(::descendants)
                .filterIsInstance<android.widget.ListView>().first { it.isShown }
            val index = (0 until list.count).first { list.getItemAtPosition(it).toString() == title }
            check(list.performItemClick(list.getChildAt(index - list.firstVisiblePosition), index, list.getItemIdAtPosition(index)))
        }
        test.waitForIdleSync()
    }
    val startingMode = DevelopUgandaModeProfiles.selected(app)
    val prefs = app.duSharedPreferences(DevelopUgandaV270Guidance.PREFS_NAME, Context.MODE_PRIVATE)
    val hadSeen = prefs.contains("coach_seen_271")
    val seen = prefs.getBoolean("coach_seen_271", false)
    prefs.edit().putBoolean("coach_seen_271", true).commit()
    try {
        for ((layout, size) in listOf("Phone" to "360x780", "Fold" to "900x1020")) {
            shell("wm size $size")
            SystemClock.sleep(420)
            val hub = test.startActivitySync(Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try {
                val root = hub.window.decorView
                test.waitForIdleSync()
                ui {
                    val grid = requireNotNull(root.findViewWithTag<ViewGroup>("studio_mode_grid")) {
                        "Studio home missing on $layout. " + descendants(root).filterIsInstance<android.widget.TextView>()
                            .take(8).joinToString(" | ") { it.text.toString() }
                    }
                    checkHomeCardRings(root)
                    checkCardAppearanceOverrides(app)
                    check(DevelopUgandaAdaptivePageLayout.foldColumnGap(744, 372, 372, 12) == (366 to 378))
                    check(DevelopUgandaAdaptivePageLayout.foldColumnGap(744, 302, 338, 12) == (302 to 338))
                    val panes = requireNotNull(root.findViewWithTag<android.widget.LinearLayout>("studio_home_panes"))
                    check((panes.orientation == android.widget.LinearLayout.HORIZONTAL) == (layout == "Fold"))
                    if (layout == "Fold") {
                        val rows = descendants(root).filterIsInstance<StudioPairRow>()
                        check(rows.isNotEmpty())
                        for (row in rows) {
                            val cards = (0 until row.childCount).map(row::getChildAt).filterIsInstance<ViewGroup>()
                            if (cards.isEmpty()) continue
                            check(row.height >= 32 * row.resources.displayMetrics.density &&
                                cards.all { it.height == row.height && it.width > 0 }) {
                                "Fold card row collapsed or misaligned: ${cards.map { it.width to it.height }} in ${row.height}"
                            }
                        }
                    }
                    // Count camera buttons across the interface's one or more rows.
                    val modeKeys=descendants(grid).filterIsInstance<Button>()
                    check(modeKeys.size==5 && grid.width>0)
                    check(modeKeys.map { it.tag }==DevelopUgandaModeProfiles.all().map { "home_mode_"+it.page.name })
                    for ((i,button) in modeKeys.withIndex()) {
                        val bounds = android.graphics.Rect()
                        check(button.isEnabled && button.hasOnClickListeners() && button.width>0 && button.height>0)
                        check(button.measuredHeight == button.height) { "Mode text measured outside its cell on $layout" }
                        check(button.getLocalVisibleRect(bounds) && bounds.width() == button.width) { "Hidden mode $i on $layout" }
                    }
                    val toggle = requireNotNull(root.findViewWithTag<Button>("home_production_console_toggle"))
                    val console = requireNotNull(root.findViewWithTag<View>("home_production_console_body"))
                    val initial = console.visibility
                    check(toggle.performClick() && console.visibility != initial)
                    check(toggle.performClick() && console.visibility == initial)
                    for (profile in DevelopUgandaModeProfiles.all()) {
                        val choice = requireNotNull(root.findViewWithTag<Button>("home_mode_${profile.page.name}"))
                        check(choice.performClick() && choice.isSelected && DevelopUgandaModeProfiles.selected(app).page == profile.page)
                        check(root.findViewWithTag<View>("du_primary_action").contentDescription == "Open ${profile.displayName}")
                        val stageGrid = root.findViewWithTag<ViewGroup>("console_stage_grid")
                        check((0 until stageGrid.childCount).map { stageGrid.getChildAt(it).tag } ==
                            profile.stages.map { "console_stage_${it.id}" })
                        check(root.findViewWithTag<StudioCardCaption>("workspace_mode_caption").text.toString() ==
                            DevelopUgandaCameraModeRoutes.guidance(profile.page).first)
                    }
                    check(root.findViewWithTag<Button>("home_mode_MAIN").performClick())
                    val names = descendants(root).filterIsInstance<Button>().map { it.text.toString() }
                    check(names.containsAll(listOf("Gallery", "Editor", "Camera settings", "Workflow settings")))
                }
                SystemClock.sleep(650)
                saveWorkflowScreenshot(test, app, "Home$layout")
                val toggle = root.findViewWithTag<Button>("home_production_console_toggle")
                val console = root.findViewWithTag<View>("home_production_console_body")
                val wasOpen = console.visibility == View.VISIBLE
                ui { if (!wasOpen) toggle.performClick() }
                test.waitForIdleSync()
                val project = root.findViewWithTag<android.widget.TextView>("console_project")
                ui {
                    check(project.text.contains(DevelopUgandaModeProfiles.selected(app).displayName))
                    val scroller = descendants(root).filterIsInstance<android.widget.ScrollView>().first()
                    val bounds = android.graphics.Rect(0, 0, console.width, 1)
                    scroller.offsetDescendantRectToMyCoords(console, bounds)
                    scroller.scrollTo(0, bounds.top)
                    check(project.isShown && root.findViewWithTag<View>("console_qa").isShown)
                    check(root.findViewWithTag<View>("console_recommendation").isShown)
                    val review = root.findViewWithTag<Button>("console_stage_REVIEW")
                    check(review.performClick() && review.isSelected)
                    check(root.findViewWithTag<Button>("console_stage_action").text == "Open media vault")
                    check(root.findViewWithTag<Button>("console_auto").performClick())
                    check(root.findViewWithTag<ViewGroup>("console_metric_grid").childCount == 8)
                }
                test.waitForIdleSync()
                saveWorkflowScreenshot(test, app, "ConsoleOverview$layout")
                val customize = root.findViewWithTag<Button>("console_customize")
                fun layoutDialog(): android.widget.ListView = WindowInspector.getGlobalWindowViews().asReversed()
                    .flatMap(::descendants).filterIsInstance<android.widget.ListView>().first { it.isShown }
                val checklist = root.findViewWithTag<Button>("console_shot_list")
                val shot = DevelopUgandaV269StoryDeskStore.SHOTS.first()
                val initialShot = DevelopUgandaV269StoryDeskStore.isShotDone(app, shot)
                repeat(2) { pass ->
                    ui { check(checklist.performClick()) }
                    test.waitForIdleSync()
                    ui {
                        val list = layoutDialog()
                        check(list.count == DevelopUgandaV269StoryDeskStore.SHOTS.size)
                        check(list.performItemClick(list.getChildAt(0), 0, list.getItemIdAtPosition(0)))
                        check(list.rootView.findViewById<Button>(android.R.id.button1).performClick())
                    }
                    test.waitForIdleSync()
                    val expected = if (pass == 0) !initialShot else initialShot
                    check(DevelopUgandaV269StoryDeskStore.isShotDone(app, shot) == expected) {
                        "Shot checklist did not persist the saved state for $shot"
                    }
                }
                ui { check(customize.performClick()) }
                test.waitForIdleSync()
                ui {
                    val list = layoutDialog()
                    val battery = (0 until list.count).first { list.getItemAtPosition(it).toString() == "Battery" }
                    check(list.isItemChecked(battery))
                    check(list.performItemClick(list.getChildAt(battery - list.firstVisiblePosition), battery, list.getItemIdAtPosition(battery)))
                    check(list.rootView.findViewById<Button>(android.R.id.button1).performClick())
                }
                test.waitForIdleSync()
                ui {
                    check(root.findViewWithTag<View>("console_metric_battery").visibility == View.GONE)
                    check(customize.performClick())
                }
                test.waitForIdleSync()
                ui { check(layoutDialog().rootView.findViewById<Button>(android.R.id.button3).performClick()) }
                test.waitForIdleSync()
                ui { check(root.findViewWithTag<View>("console_metric_battery").visibility == View.VISIBLE) }
                val diagnostics = root.findViewWithTag<View>("console_diagnostics")
                val detailToggle = root.findViewWithTag<Button>("console_diagnostics_toggle")
                val wasDetailed = diagnostics.visibility == View.VISIBLE
                ui {
                    if (!wasDetailed) detailToggle.performClick()
                    val scroll = descendants(root).filterIsInstance<android.widget.ScrollView>().first()
                    val pos = android.graphics.Rect(0, 0, diagnostics.width, 1)
                    scroll.offsetDescendantRectToMyCoords(detailToggle, pos)
                    scroll.scrollTo(0, pos.top)
                }
                test.waitForIdleSync()
                saveWorkflowScreenshot(test, app, "FieldConsoleChecks$layout")
                ui {
                    if (!wasDetailed) detailToggle.performClick()
                    check(detailToggle.performClick() && (diagnostics.visibility == View.VISIBLE) != wasDetailed)
                    val signal = root.findViewWithTag<Button>("console_signal_delivery")
                    check(signal.text.contains("queued") && signal.hasOnClickListeners())
                    check(detailToggle.performClick() && (diagnostics.visibility == View.VISIBLE) == wasDetailed)
                    val grid = root.findViewWithTag<ViewGroup>("workspace_shortcuts")
                    check(grid.childCount == 2 && grid.getChildAt(0).measuredHeight == grid.getChildAt(1).measuredHeight)
                    val stages = root.findViewWithTag<View>("console_stage_grid")
                    stages.requestRectangleOnScreen(android.graphics.Rect(0, 0, stages.width, stages.height), true)
                }
                test.waitForIdleSync()
                saveWorkflowScreenshot(test, app, "ProductionConsole$layout")
                checkFieldWorkspace(test, app, hub, layout)
                checkConnectedSetup(test, app, hub, layout)
                checkProductionRunSheet(test, app, hub, layout)
                ui {
                    if (!wasOpen) toggle.performClick()
                    descendants(root).filterIsInstance<android.widget.ScrollView>().first().scrollTo(0,0)
                }
                ui {
                    val summary = requireNotNull(root.findViewWithTag<View>("f12_home_status_footer"))
                    val help = requireNotNull(root.findViewWithTag<View>("du.live.coach"))
                    val disclosure = requireNotNull(root.findViewWithTag<Button>("home_field_disclosure"))
                    val details = requireNotNull(root.findViewWithTag<android.widget.TextView>("home_field_details"))
                    check(help.parent === disclosure.parent && summary.parent === help.parent)
                    check(details.visibility == View.GONE && disclosure.performClick())
                    check(details.visibility == View.VISIBLE && details.text.contains("GPS"))
                }
                if (layout == "Phone") saveWorkflowScreenshot(test, app, "FieldDetails")
                ui { check(root.findViewWithTag<Button>("home_field_disclosure").performClick()) }
                if (layout == "Phone") {
                    val cameraMonitor = test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name, null, false)
                    try {
                        ui { check(root.findViewWithTag<Button>("home_qcam").performClick()) }
                        val camera = requireNotNull(test.waitForMonitorWithTimeout(cameraMonitor, 8000))
                        try {
                            val deadline = SystemClock.uptimeMillis() + 8000
                            var opened = false
                            while (!opened && SystemClock.uptimeMillis() < deadline) {
                                test.waitForIdleSync()
                                ui { opened = camera.window.decorView.findViewWithTag<View>("v242_settings_drawer")?.isShown == true }
                                if (!opened) SystemClock.sleep(100)
                            }
                            check(opened) { "Home Q Main did not open Main Camera quick controls" }
                        } finally { ui { camera.finish() }; test.waitForIdleSync() }
                    } finally { test.removeMonitor(cameraMonitor) }
                    chooseSection(root, "Deliver", "HomeSections")
                    SystemClock.sleep(450)
                    ui { check(descendants(root).filterIsInstance<android.widget.ScrollView>().any { it.scrollY > 0 }) }
                    chooseSection(root, "Home")
                    val monitor = test.addMonitor(DevelopUgandaV275CameraSettingsActivity::class.java.name, null, false)
                    try {
                        ui { check(descendants(root).filterIsInstance<Button>().first { it.text == "Camera settings" }.performClick()) }
                        val settings = requireNotNull(test.waitForMonitorWithTimeout(monitor, 6000))
                        try {
                            test.waitForIdleSync()
                            val content = settings.window.decorView
                            ui {
                                val search = descendants(content).filterIsInstance<android.widget.EditText>().first()
                                search.setText("audio")
                                val results = requireNotNull(content.findViewWithTag<android.widget.TextView>("settings_results"))
                                check(results.visibility == View.VISIBLE && results.text.contains("matching item"))
                                search.setText("zzzzzz")
                                check(results.text.startsWith("No matches"))
                            }
                            saveWorkflowScreenshot(test, app, "SettingsNoMatches")
                            ui {
                                val search = descendants(content).filterIsInstance<android.widget.EditText>().first()
                                val clear = requireNotNull(content.findViewWithTag<Button>("settings_clear_search"))
                                check(clear.visibility == View.VISIBLE && clear.performClick())
                                check(search.text.isNullOrEmpty() && clear.visibility == View.GONE)
                                search.clearFocus()
                            }
                            saveWorkflowScreenshot(test, app, "StudioSettings")
                            ui { descendants(content).filterIsInstance<android.widget.EditText>().first().setText("audio") }
                            chooseSection(content, "Verification", "SettingsSections")
                            ui { check(descendants(content).filterIsInstance<android.widget.EditText>().first().text.isEmpty()) }
                        } finally { ui { settings.finish() }; test.waitForIdleSync() }
                    } finally { test.removeMonitor(monitor) }
                }
            } finally { ui { hub.finish() }; test.waitForIdleSync() }
        }
    } finally {
        DevelopUgandaModeProfiles.rememberSelected(app, startingMode.page)
        prefs.edit().apply { if (hadSeen) putBoolean("coach_seen_271", seen) else remove("coach_seen_271") }.commit()
        shell("wm size " + (previous ?: "reset"))
        SystemClock.sleep(450)
    }
}
