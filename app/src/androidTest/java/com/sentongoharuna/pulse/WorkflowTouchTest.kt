package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.ListView
import androidx.appcompat.app.AlertDialog
import com.sentongoharuna.pulse.WorkflowTouch.Group
import com.sentongoharuna.pulse.WorkflowTouch.Setting

internal fun checkWorkflowTouch(test: Instrumentation, app: Context) {
    val activity = test.startActivitySync(Intent(app, DevelopUgandaV275WorkflowSettingsActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    fun ui(block: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result = runCatching(block) }
        requireNotNull(result).getOrThrow()
    }
    fun find(tag: String): View = WindowInspector.getGlobalWindowViews().asReversed()
        .firstNotNullOf { it.findViewWithTag<View>(tag) }
    val entries = Group.entries.flatMap { group -> Setting.entries.map { group to it } }
        .associateWith { (group, setting) -> WorkflowTouch.stored(app, group, setting) }
    val master = CameraButtonSetup.get(app, CameraButtonSetup.Option.FEEDBACK)
    val keys = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE)
    val system = keys.associateWith { Settings.Global.getString(app.contentResolver, it) }
    fun systemMotion(values: Map<String,String?>) {
        test.uiAutomation.adoptShellPermissionIdentity(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        try { values.forEach { (key, value) -> Settings.Global.putString(app.contentResolver, key, value) } }
        finally { test.uiAutomation.dropShellPermissionIdentity() }
    }
    var clicks = 0
    val pulses = mutableListOf<Int>()
    lateinit var probe: Button
    lateinit var dialog: AlertDialog
    fun touch(event: Int) {
        val now = SystemClock.uptimeMillis()
        val input = MotionEvent.obtain(now, now, event, 4f, 4f, 0)
        try { probe.dispatchTouchEvent(input) } finally { input.recycle() }
    }
    try {
        systemMotion(keys.associateWith { "1" })
        ui {
            WorkflowTouch.reset(app)
            CameraButtonSetup.set(app, CameraButtonSetup.Option.FEEDBACK, "System feedback")
            WorkflowTouch.set(app, Group.ALL, Setting.MOTION, "Still")
            WorkflowTouch.set(app, Group.CARDS, Setting.MOTION, "Firm bounce")
            WorkflowTouch.set(app, Group.CARDS, Setting.HAPTIC, "Button click")
            check(WorkflowTouch.value(app, Group.TOOLS, Setting.MOTION) == "Still")
            probe = object : Button(activity) {
                override fun performHapticFeedback(constant: Int): Boolean {
                    pulses += constant
                    return true
                }
            }.apply {
                setOnClickListener { WorkflowTouch.action(this); clicks++ }
                WorkflowTouch.bind(this, Group.CARDS)
                WorkflowTouch.bind(this)
            }
            dialog = AlertDialog.Builder(activity).setView(probe).show()
        }
        test.waitForIdleSync()
        ui { touch(MotionEvent.ACTION_DOWN) }
        SystemClock.sleep(android.view.ViewConfiguration.getTapTimeout() + 80L)
        ui {
            check(probe.scaleX < 1f && probe.scaleY == probe.scaleX) { "Card failed to compress on press" }
            touch(MotionEvent.ACTION_UP)
        }
        test.waitForIdleSync()
        SystemClock.sleep(420)
        ui {
            check(clicks == 1 && pulses == listOf(HapticFeedbackConstants.VIRTUAL_KEY)) { "Click or haptic duplicated: $clicks / $pulses" }
            check(probe.scaleX == 1f && probe.scaleY == 1f)
            WorkflowTouch.set(app, Group.CARDS, Setting.HAPTIC, "Off")
            touch(MotionEvent.ACTION_DOWN)
        }
        SystemClock.sleep(android.view.ViewConfiguration.getTapTimeout() + 80L)
        ui { touch(MotionEvent.ACTION_CANCEL) }
        SystemClock.sleep(370)
        systemMotion(keys.associateWith { "0" })
        ui {
            touch(MotionEvent.ACTION_DOWN)
            check(probe.scaleX == 1f && clicks == 1 && pulses.size == 1)
            touch(MotionEvent.ACTION_CANCEL)
            dialog.dismiss()
            WorkflowTouchSettings.show(activity)
        }
        test.waitForIdleSync()
        ui { check(find("feedback_tag_TOOLS").performClick()); check(find("feedback_field_SPEED").performClick()) }
        test.waitForIdleSync()
        ui {
            val list = WindowInspector.getGlobalWindowViews().asReversed()
                .firstNotNullOf { it.findViewById<ListView>(androidx.appcompat.R.id.select_dialog_listview) }
            val index = (0 until list.count).first { list.getItemAtPosition(it) == "Quick" }
            check(list.performItemClick(list.getChildAt(index), index, list.getItemIdAtPosition(index)))
        }
        test.waitForIdleSync()
        ui {
            check(find("feedback_tag_TOOLS").isSelected)
            check(WorkflowTouch.value(app, Group.TOOLS, Setting.SPEED) == "Quick")
            check((find("feedback_field_SPEED") as Button).text.contains("Quick"))
            check(WorkflowTouch.group(find("feedback_preview")) == Group.TOOLS)
        }
        saveWorkflowScreenshot(test, app, "TouchFeedback")
    } finally {
        systemMotion(system)
        ui {
            entries.forEach { (pair, value) -> WorkflowTouch.set(app, pair.first, pair.second, value) }
            CameraButtonSetup.set(app, CameraButtonSetup.Option.FEEDBACK, master)
            activity.finish()
        }
        test.waitForIdleSync()
    }
}
