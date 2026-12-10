package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView

internal fun checkFieldWorkspace(test: Instrumentation, app: Context, hub: Activity, layout: String) {
    val root = hub.window.decorView
    fun ui(block: () -> Unit) = test.runOnMainSync(block)
    fun await(label: String, condition: () -> Boolean) {
        val limit = SystemClock.elapsedRealtime() + 9000
        while (SystemClock.elapsedRealtime() < limit) {
            var ready = false
            ui { ready = condition() }
            if (ready) return
            SystemClock.sleep(90)
        }
        error("Timed out waiting for " + label)
    }
    fun scrollTo(v: View) {
        var p = v.parent
        while (p != null && p !is ScrollView) p = p.parent
        val host = p as ScrollView
        val rect = Rect(0,0,v.width,1)
        host.offsetDescendantRectToMyCoords(v, rect)
        host.scrollTo(0,rect.top)
    }
    val providers = AppWidgetManager.getInstance(app).installedProviders.map { it.provider.className }.toSet()
    check(FieldWidgetKind.entries.all { it.provider.name in providers }) { "Android widget receivers missing" }
    val widgets = root.findViewWithTag<Button>("workspace_widgets_toggle")
    val wasOpen = widgets.text.startsWith("Hide")
    ui { if (!wasOpen) widgets.performClick() }
    await("three workspace widgets") { root.findViewWithTag<View>("workspace_widget_SHOT")?.isShown == true }
    ui {
        val camera = root.findViewWithTag<View>("workspace_widget_CAMERA")
        check(camera.findViewById<View>(R.id.mode_main).hasOnClickListeners())
        check(camera.findViewById<View>(R.id.mode_interview).hasOnClickListeners())
        val readiness = root.findViewWithTag<View>("workspace_widget_READINESS")
        check(readiness.findViewById<TextView>(R.id.field_widget_detail).text.contains("Battery"))
        val panel = root.findViewWithTag<View>("workspace_widget_panel")
        check(panel.parent === root.findViewWithTag<View>("studio_home_panes").parent)
        if (layout == "Fold") check(camera.top == readiness.top && camera.left != readiness.left) {
            "Unfolded widgets did not share the full-width row"
        }
        check(root.findViewWithTag<View>("workspace_widget_SHOT").findViewById<TextView>(R.id.widget_open).text == "Shot planner")
        scrollTo(camera)
    }
    saveWorkflowScreenshot(test, app, "WorkspaceWidgets" + layout)
    ui { if (!wasOpen) widgets.performClick() }

    val focus = root.findViewWithTag<View>("stage_setting_Shoot_focus")
    val oldMode = FieldFocusAssistant.mode(app)
    ui {
        check(focus.createAccessibilityNodeInfo().isCheckable)
        check(focus.performClick() && FieldFocusAssistant.mode(app) == (oldMode xor 1))
        check(focus.performClick() && FieldFocusAssistant.mode(app) == oldMode)
        val stage = root.findViewWithTag<View>("stage_setting_Prepare_descriptions")
        val state = stage.createAccessibilityNodeInfo().isChecked
        check(stage.performClick() && stage.createAccessibilityNodeInfo().isChecked != state)
        check(stage.performClick() && stage.createAccessibilityNodeInfo().isChecked == state)
        val open = root.findViewWithTag<View>("stage_inspector_Prepare")
        check(open.performClick())
    }
    fun result(): TextView? = WindowInspector.getGlobalWindowViews().asReversed()
        .firstNotNullOfOrNull { it.findViewWithTag<TextView>("stage_inspector_results") }
    await("Prepare measurements") { result()?.text?.contains("Readiness") == true }
    ui { check(result()!!.rootView.findViewWithTag<Button>("stage_inspector_hold").performClick()) }
    await("reference comparison") { result()?.text?.contains("unchanged") == true }
    saveWorkflowScreenshot(test, app, "StageReference" + layout)
    ui {
        val dialog = result()!!.rootView
        dialog.findViewWithTag<Button>("stage_inspector_clear").performClick()
        dialog.findViewById<Button>(android.R.id.button2).performClick()
    }
    test.waitForIdleSync()

    if (layout == "Phone") {
        val edge = Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        for (x in 0 until 96) for (y in 0 until 96) edge.setPixel(x,y,if (x % 8 < 4) Color.WHITE else Color.BLACK)
        val output = Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        lateinit var overlay: DevelopUgandaShotAssistView
        ui {
            overlay = DevelopUgandaShotAssistView(hub)
            (hub.window.decorView as ViewGroup).addView(overlay, ViewGroup.LayoutParams(96,96))
            overlay.layout(0,0,96,96)
            overlay.setAssistMode(DevelopUgandaShotAssistView.MODE_PEAK)
            overlay.submitFrame(edge)
        }
        fun painted(): Boolean {
            output.eraseColor(Color.TRANSPARENT)
            overlay.draw(Canvas(output))
            return (44..80).any { x -> (49..78).any { y -> Color.alpha(output.getPixel(x,y)) > 0 } }
        }
        try {
            await("preview edge highlights") { painted() }
            ui { overlay.setAssistMode(DevelopUgandaShotAssistView.MODE_OFF); check(!painted()) }
        } finally {
            ui { (overlay.parent as ViewGroup).removeView(overlay) }
            edge.recycle(); output.recycle()
        }
    }
}
