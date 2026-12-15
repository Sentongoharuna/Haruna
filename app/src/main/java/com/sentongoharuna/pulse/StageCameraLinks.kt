package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.LinearLayout

internal class StageCameraLinks(private val a: Activity, private val stage: String) {
    private val prefs = WorkflowSetup.prefs(a)
    private val modes = DevelopUgandaModeProfiles.all()
    val view = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val buttons = modes.associateWith { mode ->
        WorkflowSetup.button(a,mode.displayName,"stage_link_${stage}_${mode.page}") {
            val body = WorkflowSetup.column(a)
            body.addView(WorkflowSetup.button(a,"Open camera","linked_open_camera") {
                DevelopUgandaModeProfiles.rememberSelected(a,mode.page)
                a.startActivity(Intent(a,mode.destination))
            })
            body.addView(WorkflowSetup.button(a,"Live island","linked_island"){ IslandDesk.open(a,mode.page,4) })
            body.addView(WorkflowSetup.button(a,"Focus assistant","linked_focus") { FieldFocusAssistant.settings(a) {} })
            body.addView(WorkflowSetup.button(a,"Camera switches","linked_switches") { CameraSwitches(a,mode.page).show(a) })
            body.addView(WorkflowSetup.button(a,"Shot path","linked_path") { StudioPath.show(a,CameraSwitches(a,mode.page)) {} })
            body.addView(WorkflowSetup.button(a,"Clarity","linked_clarity") { Clarity.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Shot match","linked_shot_match") { ShotMatch.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Frame check","linked_frame_check") { FrameCheck.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Composition guides","linked_composition") { CompositionGuides.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Spot colour","linked_spot") { SpotColour.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Recording resolution","linked_resolution") { RecordingResolution.launch(a,mode.page) })
            body.addView(WorkflowSetup.button(a,"Framing guides","linked_framing") { CameraFraming.settings(a,mode.page) {} })
            body.addView(WorkflowSetup.button(a,"Production run sheet","linked_run_sheet") { ProductionRunSheet.show(a,mode.page) })
            if (mode.page == DevelopUgandaCameraPage.MAIN) body.addView(WorkflowSetup.button(a,"Numbered tool options","linked_tools") { NumberedToolSetup.show(a) {} })
            WorkflowSetup.sheet(a,mode.displayName,body)
        }.also { view.addView(it) }
    }
    private fun key(mode: DevelopUgandaModeProfile) = "$stage.cameraLink.${mode.page}"
    fun refresh() {
        for ((mode,button) in buttons) button.visibility = if (prefs.getBoolean(key(mode),false)) View.VISIBLE else View.GONE
        view.visibility = if (buttons.values.any { it.visibility == View.VISIBLE }) View.VISIBLE else View.GONE
    }
    fun edit() {
        val body = WorkflowSetup.column(a)
        for (mode in modes) {
            val key = key(mode)
            WorkflowSetup.toggle(a,body,mode.displayName,key,{ prefs.getBoolean(key,false) }) {
                prefs.edit().putBoolean(key,it).apply()
                refresh()
            }
        }
        WorkflowSetup.sheet(a,"Camera shortcuts · $stage",body)
    }
}
