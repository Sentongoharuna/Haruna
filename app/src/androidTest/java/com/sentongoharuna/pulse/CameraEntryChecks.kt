package com.sentongoharuna.pulse

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup

/** Exercise the installed launcher, not an explicit launch of a camera class. */
internal fun GuideChecks.cameraEntryChecks(suffix: String) {
    val monitor = test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name, null, false)
    val local = IslandOptions(WorkflowSetup.prefs(app), DevelopUgandaCameraPage.MAIN)
    try {
        DevelopUgandaModeProfiles.rememberSelected(app, DevelopUgandaCameraPage.STATUS)
        val launcher = requireNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))
        check(launcher.hasCategory(Intent.CATEGORY_LAUNCHER))
        app.startActivity(launcher.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        val main = requireNotNull(test.waitForMonitorWithTimeout(monitor, 14000)) { "Launcher did not open Main" }
        val root = main.window.decorView
        fun tabs() = root.findViewWithTag<ViewGroup>("fivemods_8_icon_strip")?.getChildAt(1) as? ViewGroup
        fun verifyColour(expected: Int) {
            val row = requireNotNull(tabs())
            check(row.childCount == 6 && row.getChildAt(0).isSelected)
            for (i in 0 until row.childCount) {
                val key = row.getChildAt(i)
                val bounds = android.graphics.Rect()
                check(key.getLocalVisibleRect(bounds) && bounds.width() >= key.width - 1 && bounds.height() >= key.height - 1)
                check(key.background == null && key.elevation == 0f)
                check(key.isSelected == (i == 0))
                val bitmap = Bitmap.createBitmap(key.width, key.height, Bitmap.Config.ARGB_8888)
                try {
                    key.draw(Canvas(bitmap))
                    var coloured = 0
                    for (y in 0 until key.height * 2 / 3) for (x in 0 until key.width) {
                        val pixel = bitmap.getPixel(x,y)
                        if (pixel == expected) coloured++
                        if (Color.alpha(pixel) > 245) check(Color.red(pixel) <= Color.red(expected) + 2)
                    }
                    check(coloured > 10) { "Island tint missing on ${key.contentDescription}" }
                } finally { bitmap.recycle() }
            }
        }
        try {
            waitFor("main viewfinder and Workflow") {
                main.hasWindowFocus() && tabs()?.isShown == true && (root.findViewWithTag<View>("camera_open_workflow")?.width ?: 0) > 0
            }
            android.os.SystemClock.sleep(1100L)
            ui { verifyColour(local.accent) }
            screen("Camera24Main$suffix")
            ui { local.advance("colour", IslandOptions.colours.size) }
            waitFor("live Island colour") { CameraPreviewStyle.accent(main) == local.accent }
            android.os.SystemClock.sleep(1100L)
            ui { verifyColour(local.accent) }
            screen("Camera24Tint$suffix")
            ui { local.restore() }
            val hub = test.addMonitor(DevelopUgandaGeneralHubActivity::class.java.name, null, false)
            try {
                click("camera_open_workflow")
                val workflow = requireNotNull(test.waitForMonitorWithTimeout(hub, 14000))
                try {
                    waitFor("Workflow page") { workflow.hasWindowFocus() && find("home_mode_MAIN") != null }
                    check(workflow.intent.action == DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW)
                    check(DevelopUgandaModeProfiles.selected(app).page == DevelopUgandaCameraPage.MAIN)
                    screen("Camera24Workflow$suffix")
                    test.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                    waitFor("return to the original camera") { main.hasWindowFocus() && tabs()?.isShown == true }
                } finally { finish(workflow) }
            } finally { test.removeMonitor(hub) }
        } finally { finish(main) }
    } finally {
        test.removeMonitor(monitor)
        local.restore()
        DevelopUgandaModeProfiles.rememberSelected(app, DevelopUgandaCameraPage.MAIN)
    }
}

internal fun checkEntryOnDisplay(test: android.app.Instrumentation, app: android.content.Context, fold: Boolean) =
    with(GuideChecks(test, app)) {
        isolated {
            val suffix = if (fold) "Fold" else "Phone"
            size(if (fold) "1800x1920" else "1080x1920")
            cameraEntryChecks(suffix)
            for (profile in DevelopUgandaModeProfiles.all().drop(1)) {
                val camera = start(profile.destination) {
                    putExtra(ModeManager.PAGE, profile.page.name)
                    putExtra(ModeManager.MODE, ShootMode.VIDEO.name)
                }
                try {
                    val root = camera.window.decorView
                    waitFor("Workflow on " + profile.page) {
                        if (profile.page == DevelopUgandaCameraPage.INTERVIEW) {
                            // Dismiss the notice without granting consent.
                            for (w in android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                                val msg = w.findViewById<android.widget.TextView>(android.R.id.message)
                                if (msg?.text?.startsWith("Tell the subject that they are being recorded") == true) {
                                    val close = w.findViewById<android.widget.Button>(android.R.id.button2)
                                    if (close?.isShown == true && close.text.toString().equals("Close",true)) close.performClick()
                                    return@waitFor false
                                }
                            }
                        }
                        camera.hasWindowFocus() && root.findViewWithTag<View>("camera_open_workflow")?.isShown == true &&
                            root.findViewWithTag<View>("camera_tab_"+profile.page.name)?.isSelected == true
                    }
                    android.os.SystemClock.sleep(1100L)
                    saveWorkflowScreenshot(test,app,"Island17"+profile.page.name+suffix)
                } finally { finish(camera) }
            }
        }
    }
