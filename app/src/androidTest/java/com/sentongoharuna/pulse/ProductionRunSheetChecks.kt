package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView

internal fun checkProductionRunSheet(test: Instrumentation, app: Context, hub: Activity, layout: String) {
    fun ui(action: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result = runCatching(action) }
        requireNotNull(result).getOrThrow()
        test.waitForIdleSync()
    }
    fun view(id: String): View = WindowInspector.getGlobalWindowViews().asReversed()
        .firstNotNullOf { it.findViewWithTag<View>(id) }
    fun findList(root: View): ListView? {
        if (root is ListView && root.isShown) return root
        if (root is ViewGroup) for (i in 0 until root.childCount) findList(root.getChildAt(i))?.let { return it }
        return null
    }
    fun pick(id: String, label: String) {
        ui { check(view(id).performClick()) }
        ui {
            val list = WindowInspector.getGlobalWindowViews().asReversed()
                .firstNotNullOf(::findList)
            val i = (0 until list.count).first { list.getItemAtPosition(it).toString() == label }
            check(list.performItemClick(list.getChildAt(i - list.firstVisiblePosition),i,list.getItemIdAtPosition(i)))
        }
    }
    fun done(id: String) = ui { check(view(id).rootView.findViewById<Button>(android.R.id.button2).performClick()) }
    check(ProductionRunSheet.minutes(null,2,12,1) == null)
    check(ProductionRunSheet.minutes(1_000_000_000L,2,12,1) == 0L)
    check(ProductionRunSheet.minutes(2_000_000_000L,0,12,1) == 21L)
    check(ProductionRunSheet.minutes(2_000_000_000L,0,12,2) == 10L)
    check(ProductionRunSheet.minutes(2_000_000_000L,0,null,1) == null)
    val db = ProductionRunLog.from(app)
    val prefs = WorkflowSetup.prefs(app)
    val rateKey = "run.MAIN.rate"
    val prev = prefs.all[rateKey] as? Int
    val note = "Check the microphone level before the next take."
    var entryId: Long? = null
    try {
        ui { check(hub.window.decorView.findViewWithTag<Button>("console_run_sheet").performClick()) }
        pick("run_choose_camera",DevelopUgandaModeProfiles.main.displayName)
        pick("run_rate","Custom value…")
        ui {
            val input = view("run_custom_value") as EditText
            input.setText("141")
            check(input.rootView.findViewById<Button>(android.R.id.button1).performClick())
        }
        check(prefs.getInt(rateKey,0) == 141)
        pick("run_rate","12 Mbps")
        ui {
            check(prefs.getInt(rateKey,0) == 12)
            check((view("run_capacity") as TextView).text.startsWith("Estimated recording time"))
            check(view("run_assumptions").createAccessibilityNodeInfo().isCheckable)
        }
        saveWorkflowScreenshot(test,app,"RunSheet" + layout)
        ui { check(view("run_log").performClick()); check(view("run_add_Retake").performClick()) }
        ui {
            val input = view("run_note_input") as EditText
            input.setText(note)
            check(input.rootView.findViewById<Button>(android.R.id.button1).performClick())
        }
        val mark = db.page("MAIN","Retake",null).first { it.note == note }
        entryId = mark.id
        check(db.page("MAIN","Retake",null,search = "microphone").any { it.id == mark.id })
        check(db.page("MAIN","Retake",null,search = "unknown fixture 29796").none { it.id == mark.id })
        ui { check((view("run_mark_" + mark.id) as Button).text.contains(note)) }
        pick("run_filter","Retake")
        saveWorkflowScreenshot(test,app,"TakeLog" + layout)
        done("run_log")
        ui { check(hub.window.decorView.findViewWithTag<Button>("stage_run_sheet_Shoot").performClick()) }
        ui { check(view("run_log").performClick()); check((view("run_mark_" + mark.id) as Button).text.contains(note)) }
        done("run_log")
        val widget = FieldWidgets.views(app,FieldWidgetKind.BUDGET,android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
        ui {
            // AppCompat hosts must keep the same RemoteViews-compatible lamps as the launcher.
            val tile=widget.apply(hub,null)
            check(tile.findViewById<TextView>(R.id.widget_open).text == "Open run sheet")
            tile.findViewById<android.widget.ImageView>(R.id.widget21_lamps)?.let {
                check(it.javaClass==android.widget.ImageView::class.java)
            }
        }
    } finally {
        entryId?.let { db.remove(it) }
        val edit = prefs.edit()
        if (prev == null) edit.remove(rateKey) else edit.putInt(rateKey,prev)
        edit.apply()
    }
}
