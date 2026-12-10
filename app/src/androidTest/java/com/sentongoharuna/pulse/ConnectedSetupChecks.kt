package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

internal fun checkConnectedSetup(test: Instrumentation, app: Context, hub: Activity, layout: String) {
    val root = hub.window.decorView
    fun <T> ui(block: () -> T): T {
        var result: Result<T>? = null
        test.runOnMainSync { result = runCatching(block) }
        return result!!.getOrThrow()
    }
    fun window(tag: String): View = WindowInspector.getGlobalWindowViews().asReversed()
        .firstNotNullOf { it.findViewWithTag<View>(tag) }
    fun done(tag: String) {
        ui { check(window(tag).rootView.findViewById<Button>(android.R.id.button2).performClick()) }
        test.waitForIdleSync()
    }
    fun all(v: View): Sequence<View> = sequence {
        yield(v)
        if (v is ViewGroup) for (i in 0 until v.childCount) yieldAll(all(v.getChildAt(i)))
    }
    ui { check(root.findViewWithTag<View>("workspace_workflow_map").performClick()) }
    test.waitForIdleSync()
    ui {
        val stage = window("map_stage_Prepare")
        check(stage.performClick())
        val query = window("map_search") as EditText
        query.setText("planner")
        val options = all(query.rootView).filterIsInstance<Button>().single { it.tag?.toString().orEmpty().startsWith("map_options_") }
        check(options.performClick())
    }
    test.waitForIdleSync()
    ui { check(window("route_edit_tags").performClick()) }
    test.waitForIdleSync()
    val custom = "Location " + layout
    ui {
        (window("card_new_tag") as EditText).setText(custom)
        check(window("card_add_tag").performClick())
        check(window("tag_choice_$custom").createAccessibilityNodeInfo().isChecked)
    }
    done("card_new_tag")
    ui { check(window("route_option_star").performClick()); check(window("route_option_visible").performClick()) }
    done("route_option_star")
    ui {
        (window("map_search") as EditText).setText("")
        check(window("map_filter_Hidden").performClick())
        check(all(window("map_search").rootView).filterIsInstance<Button>().any { it.tag?.toString().orEmpty().startsWith("map_launch_") && it.text.contains("planner",true) })
        check(window("map_filter_Starred").performClick())
        val options = all(window("map_search").rootView).filterIsInstance<Button>().first { it.tag?.toString().orEmpty().startsWith("map_options_") }
        check(options.performClick())
    }
    test.waitForIdleSync()
    ui { check(window("route_option_star").rootView.findViewById<Button>(android.R.id.button3).performClick()) }
    test.waitForIdleSync()
    ui { check(window("map_filter_All cards").performClick()) }
    ui {
        check(window("map_tag_$custom").performClick())
        val results = all(window("map_search").rootView).filterIsInstance<Button>().filter { it.tag?.toString().orEmpty().startsWith("map_launch_") }.toList()
        check(results.size == 1 && results.first().text.contains(custom))
    }
    saveWorkflowScreenshot(test,app,"Tags" + layout)
    ui {
        check(window("map_tag_$custom").performClick())
        val tagged = all(window("map_search").rootView).filterIsInstance<Button>().first { it.tag?.toString().orEmpty().startsWith("map_launch_") && it.text.contains(custom) }
        val id = tagged.tag.toString().removePrefix("map_launch_")
        check(window("map_options_$id").performClick())
        check(window("route_edit_tags").performClick())
        check(window("tag_choice_$custom").performClick())
    }
    done("card_new_tag")
    done("route_edit_tags")
    saveWorkflowScreenshot(test,app,"WorkflowMap" + layout)
    done("map_search")

    val prefs = WorkflowSetup.prefs(app)
    val first = DevelopUgandaCameraPage.MAIN
    val second = DevelopUgandaCameraPage.INTERVIEW
    val backup = "Device check baseline"
    val alternate = "Device check alternate"
    val archive = app.duSharedPreferences("du_saved_operator_setups",Context.MODE_PRIVATE)
    WorkflowSetup.save(app,backup)
    try {
        val mainOn = CameraFraming.key(first,"enabled")
        prefs.edit().putBoolean(mainOn,true).putString(CameraFraming.key(first,"ratio"),"1:1")
            .putBoolean(CameraFraming.key(second,"enabled"),false).putBoolean("tools.show.3",false).apply()
        WorkflowSetup.save(app,alternate)
        prefs.edit().putBoolean(mainOn,false).putBoolean("tools.show.3",true).apply()
        check(WorkflowSetup.recall(app,alternate))
        val guide = CameraFraming.read(app,first)
        check(guide.enabled && !CameraFraming.read(app,second).enabled && !prefs.getBoolean("tools.show.3",true))
        val bounds = RectF(10f,20f,310f,200f)
        check(CameraFraming.frame(bounds,1f) == RectF(70f,20f,250f,200f))
        val bitmap = Bitmap.createBitmap(320,220,Bitmap.Config.ARGB_8888)
        try {
            CameraFraming.draw(Canvas(bitmap),bounds,guide.copy(mask = true,colour = Color.CYAN),1f,Paint())
            check(Color.alpha(bitmap.getPixel(15,90)) > 0 && Color.alpha(bitmap.getPixel(1,1)) == 0)
            check(Color.alpha(bitmap.getPixel(100,50)) == 0)
        } finally { bitmap.recycle() }
        ui { CameraFraming.settings(hub,first) {} }
        test.waitForIdleSync()
        saveWorkflowScreenshot(test,app,"CameraFraming" + layout)
        ui {
            check(window("framing_dot").performClick())
            check(window("framing_diagonals").performClick())
            check(window("framing_golden").performClick())
            check(CameraFraming.read(app,first).dot && CameraFraming.read(app,first).diagonals && CameraFraming.read(app,first).golden)
            CameraFraming.copyTo(app,first,listOf(second))
            check(CameraFraming.read(app,first) == CameraFraming.read(app,second))
        }
        saveWorkflowScreenshot(test,app,"FramingStudio" + layout)
        done("framing_enabled")
        ui { NumberedToolSetup.detail(hub,3) {} }
        ui {
            check(window("tools.star.3").performClick())
            check(window("tools.export.3").performClick())
            check(prefs.getBoolean("tools.star.3",false) && !prefs.getBoolean("tools.export.3",true))
        }
        saveWorkflowScreenshot(test,app,"ToolOptions" + layout)
        done("tools.star.3")
        ui { check(root.findViewWithTag<Button>("stage_links_Shoot").performClick()) }
        ui { check(window("Shoot.cameraLink.INTERVIEW").performClick()) }
        done("Shoot.cameraLink.INTERVIEW")
        ui {
            val link = root.findViewWithTag<Button>("stage_link_Shoot_INTERVIEW")
            check(link.visibility == View.VISIBLE && link.performClick())
            check(window("linked_run_sheet").performClick())
            check((window("run_camera") as TextView).text == DevelopUgandaModeProfiles.interview.displayName)
        }
        done("run_camera")
        done("linked_framing")
    } finally {
        check(WorkflowSetup.recall(app,backup))
        archive.edit().remove(backup).remove(alternate).apply()
    }
}
