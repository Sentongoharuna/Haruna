package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.CheckedTextView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat

internal fun checkWorkflowMenus(test: Instrumentation, app: Context) {
    fun ui(body: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result = runCatching(body) }
        requireNotNull(result).getOrThrow()
    }
    val hub = test.startActivitySync(Intent(app, DevelopUgandaGeneralHubActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    var picked = -1
    lateinit var menu: AlertDialog
    try {
        ui {
            menu = DevelopUgandaDialogStyler.PageBuilder(hub).setTitle("Camera modes")
                .setSingleChoiceItems(arrayOf("Main", "Interview"), 0) { _, i -> picked = i }.show()
        }
        test.waitForIdleSync()
        ui {
            check(ViewCompat.isAccessibilityHeading(menu.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!))
            val list = menu.listView
            val row = list.getChildAt(1)
            check(row.background is RippleDrawable && row.height >= DevelopUgandaFivemods8Theme.touchMinimumPx)
            check(list.performItemClick(row, 1, list.getItemIdAtPosition(1)) && picked == 1)
            menu.dismiss()
        }
    } finally { ui { hub.finish() }; test.waitForIdleSync() }

    val previous = CameraButtonSetup.get(app, CameraButtonSetup.Option.OUTLINE)
    val camera = test.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    fun outlineButton() = WindowInspector.getGlobalWindowViews().asReversed()
        .firstNotNullOf { it.findViewWithTag<TextView>("button_setup_OUTLINE") }
    fun choices() = WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOfOrNull { root ->
        root.findViewById<ListView>(androidx.appcompat.R.id.select_dialog_listview)
    } ?: error("Outline picker not visible")
    try {
        ui { CameraButtonSetup.show(camera) }
        test.waitForIdleSync()
        ui { check(outlineButton().performClick()) }
        test.waitForIdleSync()
        ui {
            val list = choices()
            check(list.count == 3)
            for (index in 0..2) {
                val row = list.getChildAt(index) as CheckedTextView
                check(row.text == OutlineStrength.entries[index].label && row.compoundDrawablesRelative[2] != null)
            }
        }
        saveWorkflowScreenshot(test, app, "OutlineStrength")
        ui {
            val list = choices()
            check(list.performItemClick(list.getChildAt(2), 2, list.getItemIdAtPosition(2)))
        }
        test.waitForIdleSync()
        ui {
            check(CameraControlInk.strength == OutlineStrength.BOLD && outlineButton().text.contains("Bold"))
            check(outlineButton().performClick())
        }
        test.waitForIdleSync()
        ui { check(choices().checkedItemPosition == 2) }
    } finally {
        ui { CameraButtonSetup.set(app, CameraButtonSetup.Option.OUTLINE, previous); camera.finish() }
        test.waitForIdleSync()
    }
}
