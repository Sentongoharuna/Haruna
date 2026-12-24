package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat

internal class WorkflowPageControls(private val activity: Activity, private val changed: () -> Unit) {
    private val prefs = WorkflowSetup.prefs(activity)
    private val refreshers = mutableListOf<() -> Unit>()
    fun enabled(stage: String, option: String) = prefs.getBoolean("$stage.$option", true)
    fun refresh() = refreshers.forEach { it() }

    fun panel(stage: String, browse: () -> Unit): View {
        val theme = DevelopUgandaFivemods8Theme
        val grid = StudioTileGrid(activity, 196, 2)
        fun control(id: String, title: String, state: () -> Boolean, change: () -> Unit) {
            val row = LinearLayout(activity).apply {
                tag = "stage_setting_${stage}_$id"
                gravity = Gravity.CENTER_VERTICAL
                orientation = LinearLayout.HORIZONTAL
                minimumHeight = (48 * resources.displayMetrics.density).toInt()
                setPaddingRelative(theme.spacingPx(8), theme.spacingPx(3), theme.spacingPx(6), theme.spacingPx(3))
                isClickable = true
                isFocusable = true
                contentDescription = title
            }
            val name = TextView(activity).apply { text = title; setTextColor(theme.content); theme.applyTypeScale(this, 12f) }
            val value = QMainStateTag(activity,stage)
            value.attachTo(row)
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(value)
            fun sync(animate: Boolean) {
                val on = state()
                value.show(on, StudioCardStyle.badge(activity), animate && StudioCardStyle.motion(activity))
                ViewCompat.setStateDescription(row, if (on) "On" else "Off")
            }
            row.accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = "android.widget.Switch"
                    info.isCheckable = true
                    info.isChecked = state()
                }
            }
            StudioCardStyle.bind(row, StudioCardStyle.Role.SETTING)
            row.setOnClickListener {
                WorkflowTouch.action(it)
                change()
                sync(true)
                changed()
            }
            refreshers += { sync(false) }
            sync(false)
            grid.addView(row)
        }
        fun pageOption(key: String, name: String) =
            control(key, name, { enabled(stage, key) }) {
                prefs.edit().putBoolean("$stage.$key", !enabled(stage, key)).apply()
            }
        pageOption("readings", "Card readings")
        pageOption("descriptions", "Descriptions")
        pageOption("tagLabels", "Card tag labels")
        when (stage) {
            "Prepare" -> control("shotlist", "Shot checklist", { DevelopUgandaV269StoryDeskStore.shotListEnabled(activity) }) {
                activity.duSharedPreferences(DevelopUgandaV269StoryDeskStore.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putBoolean("shot_list_enabled", !DevelopUgandaV269StoryDeskStore.shotListEnabled(activity)).apply()
                FieldWidgets.refreshInstalled(activity, FieldWidgetKind.SHOT)
            }
            "Shoot" -> {
                control("focus", "Focus assistant", { FieldFocusAssistant.hasPeaking(activity) }) {
                    FieldFocusAssistant.setPeak(activity, !FieldFocusAssistant.hasPeaking(activity))
                }
                grid.addView(WorkflowSetup.button(activity,"Clarity","stage_clarity") { Clarity.launch(activity) })
                grid.addView(WorkflowSetup.button(activity,"Shot match","stage_shot_match") { ShotMatch.launch(activity) })
                grid.addView(WorkflowSetup.button(activity,"Frame check","stage_frame_check") { FrameCheck.launch(activity) })
                grid.addView(WorkflowSetup.button(activity,"Recording resolution","stage_resolution") { RecordingResolution.launch(activity) })
                val settings = Button(activity).apply {
                    tag = "stage_focus_settings"
                    text = "Focus settings"
                    isAllCaps = false
                    theme.applyTypeScale(this, 13f)
                    setTextColor(theme.content)
                    setOnClickListener { FieldFocusAssistant.settings(activity) { refresh(); changed() } }
                }
                StudioCardStyle.bind(settings, StudioCardStyle.Role.SETTING)
                grid.addView(settings)
            }
            "Review" -> control("vault", "Register new clips", { DevelopUgandaV274MediaVaultStore.autoRegister(activity) }) {
                DevelopUgandaV274MediaVaultStore.setAutoRegister(activity, !DevelopUgandaV274MediaVaultStore.autoRegister(activity))
            }
        }
        grid.addView(WorkflowSetup.button(activity,"Card options","stage_card_options_$stage",browse))
        grid.addView(WorkflowSetup.button(activity,"Camera glass","stage_glass16_$stage"){LensGlass16.show(activity)})
        val links = StageCameraLinks(activity,stage)
        grid.addView(WorkflowSetup.button(activity,"Camera shortcuts","stage_links_$stage",links::edit))
        grid.addView(links.view)
        links.refresh()
        refreshers += links::refresh
        if (stage == "Prepare" || stage == "Shoot") {
            grid.addView(WorkflowSetup.button(activity,"Production run sheet","stage_run_sheet_$stage") {
                ProductionRunSheet.show(activity)
            })
        }
        if (stage == "Shoot") {
            grid.addView(WorkflowSetup.button(activity,"Camera framing guides","stage_framing_guides") {
                CameraFraming.chooseCamera(activity,changed)
            })
            grid.addView(WorkflowSetup.button(activity,"Camera tool menu","stage_tool_menu") {
                NumberedToolSetup.show(activity,changed)
            })
        }
        val inspect = Button(activity).apply {
            text = stage + " readings"
            tag = "stage_inspector_" + stage
            isAllCaps = false
            setTextColor(theme.content)
            theme.applyTypeScale(this,13f)
            setOnClickListener { WorkflowStageInspector.show(activity, stage) }
        }
        StudioCardStyle.bind(inspect, StudioCardStyle.Role.SETTING)
        grid.addView(inspect)
        return grid
    }
}
