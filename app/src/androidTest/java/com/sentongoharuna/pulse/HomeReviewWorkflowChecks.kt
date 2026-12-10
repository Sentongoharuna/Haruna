package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.media3.ui.PlayerView
import org.json.JSONArray

internal fun checkHomeReviewWorkflow(test: Instrumentation, app: Context) {
    fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText() }
    fun ui(f: () -> Unit) {
        var result: Result<Unit>?=null
        test.runOnMainSync { result=runCatching(f) }
        requireNotNull(result).getOrThrow()
        test.waitForIdleSync()
    }
    fun find(id: String): View = WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOf { it.findViewWithTag<View>(id) }
    fun click(id: String) = ui { val v=find(id); check(v.isEnabled && v.performClick()) { "Cannot open $id" } }
    fun dismiss(id: String,button: Int = android.R.id.button2) = ui { check(find(id).rootView.findViewById<Button>(button).performClick()) }
    fun capture(id: String,name: String) {
        ui { check(find(id).rootView.isShown) }
        SystemClock.sleep(350)
        saveWorkflowScreenshot(test,app,name)
    }
    fun media(root: View): PlayerView? {
        if(root is PlayerView) return root
        if(root is ViewGroup) for(i in 0 until root.childCount) media(root.getChildAt(i))?.let { return it }
        return null
    }
    val prefs=WorkflowSetup.prefs(app)
    val stateKey="operator.workflow.steps"
    val oldSteps=prefs.getString(stateKey,null)
    val coach=app.duSharedPreferences(DevelopUgandaV270Guidance.PREFS_NAME,Context.MODE_PRIVATE)
    val oldCoach=coach.all["coach_seen_271"] as? Boolean
    val size=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val uri=Uri.parse("android.resource://"+app.packageName+"/"+R.raw.around_corner_replay)
    val vault=DevelopUgandaV274MediaVaultStore
    val vaultPrefs=app.duSharedPreferences("develop_uganda_v274_media_vault",Context.MODE_PRIVATE)
    val originalIndex=vaultPrefs.getString("clips_json",null)
    try {
        val fixtures=JSONArray()
        for(i in 1..251) fixtures.put(org.json.JSONObject().put("id","history-$i").put("name","History $i")
            .put("uri","content://media/external/video/media/$i").put("createdMs",i))
        vaultPrefs.edit().putString("clips_json",fixtures.toString()).commit()
        coach.edit().putBoolean("coach_seen_271",true).commit()
        vault.onClipFinalized(app,"Location scout",uri.toString(),34000,0,"Original","Exterior coverage","Camera A",2,1,emptyList(),DevelopUgandaCameraPage.MAIN)
        check(vault.clips(app).size==252 && vault.clips(app).any { it.id=="history-1" }) { "Older takes lost when recording a new one" }
        for ((layout,dimensions) in listOf("Phone" to "360x780","Fold" to "900x1020")) {
            shell("wm size $dimensions"); SystemClock.sleep(450)
            prefs.edit().remove(stateKey).commit()
            val hub=test.startActivitySync(Intent(app,DevelopUgandaGeneralHubActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            var opened: Activity?=null
            try {
                click("home_layout_options"); click("home.show.Review take")
                ui { check(hub.window.decorView.findViewWithTag<View>("home_review_take").visibility==View.GONE) }
                click("home.show.Review take"); dismiss("home_layout_reset")
                click("home_my_workflow")
                val id=JSONArray(prefs.getString(stateKey,"[]")).getJSONObject(0).getString("id")
                click("sequence_options_$id"); click("sequence_enabled")
                ui { check(!find("sequence_enabled").createAccessibilityNodeInfo().isChecked) }
                click("sequence_enabled"); click("sequence_done")
                click("sequence_edit")
                ui { (find("sequence_note") as EditText).setText("Confirm the lens before the first take.") }
                dismiss("sequence_note",android.R.id.button1)
                click("sequence_tags"); click("tag_choice_Camera"); dismiss("tag_choice_Camera")
                capture("sequence_enabled","StepSetup$layout")
                dismiss("sequence_enabled")
                ui { check((find("sequence_summary") as TextView).text.startsWith("1 of 4")); check((find("sequence_next") as Button).text.contains("Focus")) }
                capture("sequence_next","Sequence$layout")
                click("sequence_add")
                ui { (find("sequence_search") as EditText).setText("Light Scope") }
                capture("sequence_pick_tool.options.3","ActionPicker$layout"); click("sequence_pick_tool.options.3")
                check(JSONArray(prefs.getString(stateKey,"[]")).length()==5)
                dismiss("sequence_next")
                click("home_review_take")
                click("take_page_next")
                ui { check((find("take_page_count") as TextView).text.contains("13–24")) }
                ui { (find("review_source_search") as EditText).setText("History 1") }
                ui { check((find("take_page_count") as TextView).text.startsWith("Takes 1–")) }
                ui { (find("review_source_search") as EditText).setText("Location scout") }
                val monitor=test.addMonitor(DevelopUgandaStoryPlayerActivity::class.java.name,null,false)
                try {
                    click("review_source_"+uri)
                    opened=requireNotNull(test.waitForMonitorWithTimeout(monitor,5000)) { "Review did not open the story player" }
                } finally { test.removeMonitor(monitor) }
                val player=requireNotNull(media(requireNotNull(opened).window.decorView)?.player)
                val deadline=SystemClock.uptimeMillis()+8000
                var ready=false
                while(!ready && SystemClock.uptimeMillis()<deadline) {
                    ui { ready=player.duration>15000 && player.playbackState==androidx.media3.common.Player.STATE_READY }
                    if(!ready) SystemClock.sleep(100)
                }
                check(ready) { "Bundled location video did not prepare" }
                ui { player.pause() }
                ui { check((find("take_playback_status") as TextView).text.startsWith("PAUSED")) { "Paused video must show PAUSED in the player header" } }
                ui { player.seekTo(2250) }
                click("take_review_controls")
                click("review_clear")
                click("review_in")
                ui { player.seekTo(8250) }; click("review_out"); click("review_loop")
                ui {
                    check(find("review_loop").createAccessibilityNodeInfo().isChecked)
                    check((find("review_range") as TextView).text.contains("00:08.250"))
                }
                capture("review_range","ReviewDesk$layout")
                click("review_forward"); dismiss("review_range"); click("take_mark_frame")
                ui { (find("review_note") as EditText).setText("Hold the wide shot before cutting to the entrance.") }
                dismiss("review_note",android.R.id.button1)
                click("take_review_controls"); click("review_markers")
                capture("review_add_mark","ReviewMarkers$layout")
                dismiss("review_add_mark")
                click("review_options"); click("review_mute")
                ui { check(player.volume==if(find("review_mute").createAccessibilityNodeInfo().isChecked) 0f else 1f) }
                dismiss("review_mute"); dismiss("review_range")
                click("take_review_controls")
                ui { check((find("review_range") as TextView).text.contains("00:08.250")) }
                dismiss("review_range")
            } finally {
                ui { opened?.finish(); hub.finish() }
            }
        }
    } finally {
        prefs.edit().putString(stateKey,oldSteps).commit()
        vaultPrefs.edit().putString("clips_json",originalIndex).commit()
        val edit=coach.edit(); if(oldCoach==null) edit.remove("coach_seen_271") else edit.putBoolean("coach_seen_271",oldCoach); edit.commit()
        shell(if(size==null) "wm size reset" else "wm size $size")
    }
}
