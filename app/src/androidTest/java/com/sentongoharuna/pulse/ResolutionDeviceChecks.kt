package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Size
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.TextView
import androidx.camera.video.Quality

internal fun checkRecordingResolution(test:Instrumentation,app:Context) {
    fun shell(command:String)=ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText() }
    fun <T> ui(action:()->T):T {
        var result:Result<T>?=null
        test.runOnMainSync { result=runCatching(action) }
        return requireNotNull(result).getOrThrow()
    }
    fun find(id:String):View?=WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOfOrNull { it.findViewWithTag<View>(id) }
    fun await(label:String,testState:()->Boolean) {
        val end=SystemClock.elapsedRealtime()+15000
        while(!ui(testState)) { check(SystemClock.elapsedRealtime()<end) { "Timed out: $label" }; SystemClock.sleep(80) }
    }
    fun click(id:String) {
        await(id) { find(id)?.isEnabled==true }
        ui { check(find(id)!!.performClick()) }; test.waitForIdleSync()
    }
    fun close(id:String) { ui { check(find(id)!!.rootView.findViewById<Button>(android.R.id.button2).performClick()) }; test.waitForIdleSync() }
    fun capture(name:String) { SystemClock.sleep(330); saveWorkflowScreenshot(test,app,name) }
    val oldSize=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val oldDensity=Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
    val oldMode=DevelopUgandaModeProfiles.selected(app).page
    val ops=WorkflowSetup.prefs(app)
    val coach=app.duSharedPreferences(DevelopUgandaV270Guidance.PREFS_NAME,Context.MODE_PRIVATE)
    val wasSeen=coach.all["coach_seen_271"] as? Boolean
    val keys=ops.all.filterKeys { it.startsWith("resolution.") }
    var recorded:Uri?=null
    check(RecordingResolution.ordered("4K","1080p",listOf(Quality.FHD,Quality.UHD))==listOf(Quality.UHD,Quality.FHD))
    check(RecordingResolution.ordered("1440p","720p",listOf(Quality.FHD))==listOf(Quality.QHD,Quality.HD,Quality.FHD))
    check(RecordingResolution.sameSize(Size(1920,1080),Size(1080,1920)))
    val studio=app.duSharedPreferences("studio_MAIN",Context.MODE_PRIVATE)
    val oldStudio=studio.all.toMap()
    try {
        coach.edit().putBoolean("coach_seen_271",true).commit()
        DevelopUgandaModeProfiles.rememberSelected(app,DevelopUgandaCameraPage.MAIN)
        for((layout,screen) in listOf("Phone" to "1080x2340","Fold" to "1800x2080")) {
            shell("wm size $screen"); shell("wm density 400"); SystemClock.sleep(500)
            val hub=test.startActivitySync(Intent(app,DevelopUgandaGeneralHubActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            var camera:DevelopUgandaCameraActivity?=null
            var player:Activity?=null
            try {
                click("workspace_workflow_map")
                ui { (find("map_search") as android.widget.EditText).setText("resolution") }; test.waitForIdleSync()
                capture("ResolutionMap$layout")
                close("map_search")
                val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                try { click("home_resolution"); camera=test.waitForMonitorWithTimeout(monitor,6000) as DevelopUgandaCameraActivity }
                finally { test.removeMonitor(monitor) }
                val cam=requireNotNull(camera)
                await("resolution sheet from Home") { find("resolution_auto")?.isEnabled==true }
                if(layout=="Phone") {
                    val preference=ui { listOf("720p","1080p","1440p","4K").firstOrNull { find("resolution_pick_$it")?.isEnabled==true } }
                    if(preference!=null) {
                        click("resolution_pick_$preference")
                        await("resolution selection persists") { (find("resolution_summary") as? TextView)?.text?.contains("Requested $preference")==true }
                    }
                }
                capture("Resolution$layout")
                click("resolution_tags");click("resolution_tag_fps")
                capture("ResolutionTags$layout");click("resolution_tag_fps");close("resolution_tag_fps")
                close("resolution_auto")
                capture("ResolutionViewfinder$layout")
                if(recorded==null) {
                    ui {
                        val mode=cam.viewfinderDials(3).first { it.name=="Capture mode" }
                        val video=mode.values.indexOf("VIDEO")
                        if(video>=0 && mode.index!=video) mode.apply?.invoke(video)
                    }
                    await("stream ready") { cam.recordingFormat() in listOf("SDR","HLG 10-bit","SDR fallback") }
                    val guideAtRecord=CompositionGuides.cameraStyle(app,DevelopUgandaCameraPage.MAIN)
                    val previous=studio.getString("original",null)
                    ui { cam.pressStudioRecord() }
                    await("record or confirm fallback") {
                        if(!cam.studioRecording()) WindowInspector.getGlobalWindowViews().asReversed().mapNotNull { it.findViewById<Button>(android.R.id.button1) }
                            .firstOrNull { it.text.toString().equals("Use for this take",true) }?.performClick()
                        cam.studioRecording()
                    }
                    SystemClock.sleep(1500); ui { cam.pressStudioRecord() }
                    await("saved video and request") { studio.getString("original",null)?.let { it!=previous && ResolutionReceipt.read(app,Uri.parse(it))!=null }==true }
                    recorded=Uri.parse(studio.getString("original",null))
                    check(CompositionGuides.recorded(app,requireNotNull(recorded))==guideAtRecord)
                    check(FrameCheck.recorded(app,requireNotNull(recorded))==FrameCheck.cameraStyle(app,DevelopUgandaCameraPage.MAIN))
                    check(ShotMatch.recorded(app,requireNotNull(recorded))==ShotMatch.cameraStyle(app,DevelopUgandaCameraPage.MAIN))
                    check(Clarity.recorded(app,requireNotNull(recorded))==Clarity.cameraStyle(app,DevelopUgandaCameraPage.MAIN))
                    val file=requireNotNull(ResolutionReceipt.inspect(app,requireNotNull(recorded)))
                    check(file.encoded.width>0 && file.encoded.height>0)
                    check(ResolutionReceipt.read(app,requireNotNull(recorded))?.active!=null)
                }
                ui { cam.finish() }; test.waitForIdleSync()
                player=test.startActivitySync(Intent(app,DevelopUgandaStoryPlayerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,recorded.toString()).putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Resolution check"))
                click("take_review_controls"); click("review_resolution")
                await("saved file dimensions") { (find("resolution_file_saved") as? TextView)?.text?.startsWith("Saved ·")==true }
                capture("FileResolution$layout")
                close("resolution_file_saved")
            } finally { ui { player?.finish(); camera?.finish(); hub.finish() }; test.waitForIdleSync() }
        }
    } finally {
        shell("wm density "+(oldDensity ?: "reset")); shell("wm size "+(oldSize ?: "reset"))
        val edit=ops.edit(); ops.all.keys.filter { it.startsWith("resolution.") }.forEach { edit.remove(it) }
        keys.forEach { (k,v)->when(v){is Boolean->edit.putBoolean(k,v); is String->edit.putString(k,v)} }; edit.commit()
        val st=studio.edit().clear()
        oldStudio.forEach { (k,v)->when(v) { is String->st.putString(k,v); is Boolean->st.putBoolean(k,v); is Int->st.putInt(k,v); is Long->st.putLong(k,v); is Float->st.putFloat(k,v) } }
        st.commit()
        if(wasSeen==null) coach.edit().remove("coach_seen_271").commit() else coach.edit().putBoolean("coach_seen_271",wasSeen).commit()
        DevelopUgandaModeProfiles.rememberSelected(app,oldMode)
        recorded?.let { uri ->
            DevelopUgandaV274MediaVaultStore.clips(app).firstOrNull { it.uri==uri.toString() }?.let { DevelopUgandaV274MediaVaultStore.removeEntry(app,it.id) }
            app.contentResolver.delete(uri,null,null)
        }
    }
}

internal fun checkResolutionCameraModes(test:Instrumentation, app:Context) {
    val prefs=WorkflowSetup.prefs(app)
    val seen=mutableSetOf<String>()
    for(mode in DevelopUgandaModeProfiles.all()) {
        val activity=test.startActivitySync(Intent(app,mode.destination).putExtra(RecordingResolution.OPEN,true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            val until=SystemClock.elapsedRealtime()+12000
            var summary=""
            while(!summary.startsWith(mode.displayName) && SystemClock.elapsedRealtime()<until) {
                test.runOnMainSync {
                    summary=WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOfOrNull { it.findViewWithTag<TextView>("resolution_summary") }?.text?.toString().orEmpty()
                }
                if(!summary.startsWith(mode.displayName)) SystemClock.sleep(100)
            }
            check(summary.startsWith(mode.displayName) && !summary.contains("Lens pending")) { "${mode.page} resolution unavailable: $summary" }
            seen+=mode.page.name
            val original=prefs.getBoolean("resolution.${mode.page.name}.tag.range",false)
            var toggled=false
            test.runOnMainSync {
                val root=WindowInspector.getGlobalWindowViews().asReversed().first { it.findViewWithTag<View>("resolution_tags")!=null }
                root.findViewWithTag<View>("resolution_tags").performClick()
                val dialog=WindowInspector.getGlobalWindowViews().asReversed().first { it.findViewWithTag<View>("resolution_tag_range")!=null }
                val control=dialog.findViewWithTag<View>("resolution_tag_range")
                control.performClick()
                toggled=prefs.getBoolean("resolution.${mode.page.name}.tag.range",false)!=original
                control.performClick()
                dialog.findViewById<Button>(android.R.id.button2).performClick()
            }
            check(toggled)
            test.runOnMainSync {
                val cameraSheet=WindowInspector.getGlobalWindowViews().asReversed().first { it.findViewWithTag<View>("resolution_spot")!=null }
                check(cameraSheet.findViewWithTag<View>("resolution_spot").performClick())
                val sampler=WindowInspector.getGlobalWindowViews().asReversed().first { it.findViewWithTag<View>("spot_refresh")!=null }
                check(sampler.findViewWithTag<View>("spot_refresh").performClick())
                sampler.findViewById<Button>(android.R.id.button2).performClick()
            }
        } finally { test.runOnMainSync { activity.finish() };test.waitForIdleSync() }
    }
    check(seen.size==5)
}
