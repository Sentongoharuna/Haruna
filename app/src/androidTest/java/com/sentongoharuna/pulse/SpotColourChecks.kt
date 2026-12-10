package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import java.io.File

internal fun checkSpotSampling() {
    val bmp = Bitmap.createBitmap(3,3,Bitmap.Config.ARGB_8888)
    bmp.eraseColor(Color.rgb(30,60,90))
    bmp.setPixel(0,0,Color.rgb(255,0,90))
    check(SpotColour.sample(bmp,0f,0f,1) == SpotColour.Sample(Color.rgb(255,0,90),2,4,1))
    check(SpotColour.sample(bmp,.5f,.5f,3) == SpotColour.Sample(Color.rgb(55,53,90),2,4,9))
    check(SpotColour.sample(bmp,0f,0f,5).count==9)
    check(SpotColour.sample(bmp,1f,1f,3) == SpotColour.Sample(Color.rgb(30,60,90),0,0,4))
    bmp.recycle()
}

internal fun checkSpotWorkflow(test: Instrumentation, app: Context) {
    fun shell(cmd:String) = ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText() }
    fun <T> ui(f:()->T):T {
        var result:Result<T>? = null
        test.runOnMainSync { result=runCatching(f) }
        return requireNotNull(result).getOrThrow()
    }
    fun find(tag:String):View? = WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
    fun await(label:String, pred:()->Boolean) {
        val end=SystemClock.elapsedRealtime()+15000
        while(!ui(pred)) {
            if (SystemClock.elapsedRealtime() >= end) {
                saveWorkflowScreenshot(test,app,"SpotFailure")
                val state=ui { "windows="+WindowInspector.getGlobalWindowViews().size+" panel="+(find("spot_pin")!=null)+
                    " values="+(find("spot_values") as? TextView)?.text }
                error("Timed out waiting for $label · $state")
            }
            SystemClock.sleep(90)
        }
    }
    fun click(tag:String) {
        await(tag) { find(tag)?.isEnabled == true }
        ui { check(find(tag)!!.performClick()) }; test.waitForIdleSync()
    }
    fun close(tag:String) { ui { find(tag)!!.rootView.findViewById<Button>(android.R.id.button2).performClick() }; test.waitForIdleSync() }
    fun capture(label:String) { SystemClock.sleep(300); saveWorkflowScreenshot(test,app,label) }
    val prefs=WorkflowSetup.prefs(app)
    val stored=prefs.all.filterKeys { it.startsWith("spotColour.") }
    val oldMode=DevelopUgandaModeProfiles.selected(app).page
    val coach=app.duSharedPreferences(DevelopUgandaV270Guidance.PREFS_NAME,Context.MODE_PRIVATE)
    val oldCoach=coach.all["coach_seen_271"] as? Boolean
    val size=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val density=Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
    val movie=File.createTempFile("spot-review-",".mp4",app.cacheDir)
    try {
        test.context.assets.open("construction-patterns.mp4").use { src -> movie.outputStream().use { src.copyTo(it) } }
        coach.edit().putBoolean("coach_seen_271",true).commit()
        DevelopUgandaModeProfiles.rememberSelected(app,DevelopUgandaCameraPage.MAIN)
        for ((layout,dimensions) in listOf("Phone" to "1080x1920","Fold" to "1800x1920")) {
            shell("wm size $dimensions"); shell("wm density 400"); SystemClock.sleep(450)
            val hub=test.startActivitySync(Intent(app,DevelopUgandaGeneralHubActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            var camera: Activity?=null; var player:Activity?=null
            try {
                click("workspace_workflow_map")
                ui { (find("map_search") as EditText).setText("spot colour") }; test.waitForIdleSync()
                capture("SpotMap$layout"); close("map_search")
                val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                try { click("home_spot"); camera=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                finally { test.removeMonitor(monitor) }
                click("spot_pin")
                check(prefs.contains("spotColour.reference.A"))
                await("captured RGB swatch") { (find("spot_difference") as? TextView)?.text?.contains("ΔRGB  +0  +0  +0")==true }
                click("spot_hex")
                ui { check(!(find("spot_values") as TextView).text.contains("#")) }
                click("spot_hex")
                capture("SpotCamera$layout")
                close("spot_pin"); ui { camera?.finish() }; test.waitForIdleSync()
                player=test.startActivitySync(Intent(app,DevelopUgandaStoryPlayerActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,Uri.fromFile(movie).toString())
                    .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Colour check")
                    .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,400L))
                click("take_review_controls"); click("review_spot")
                await("decoded take and shared reference") { find("spot_pin")?.isEnabled==true && (find("spot_difference") as TextView).text.contains("ΔRGB") }
                ui {
                    val view=find("spot_picture")!!
                    val now=SystemClock.uptimeMillis()
                    for (action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
                        val e=MotionEvent.obtain(now,now,action,view.width*.55f,view.height*.48f,0)
                        check(view.dispatchTouchEvent(e)); e.recycle()
                    }
                }
                capture("SpotReview$layout"); click("spot_centre")
                click("spot_delta")
                ui { check(!(find("spot_difference") as TextView).text.contains("ΔRGB")) }
                click("spot_reset")
                await("restored readouts and retained reference") {
                    find("spot_pin")?.isEnabled==true && (find("spot_difference") as? TextView)?.text?.contains("ΔRGB")==true
                }
                click("spot_clear")
                check(!prefs.contains("spotColour.reference.A"))
            } finally { ui { player?.finish(); camera?.finish(); hub.finish() }; test.waitForIdleSync() }
        }
    } finally {
        shell("wm density "+(density ?: "reset")); shell("wm size "+(size ?: "reset"))
        val edit=prefs.edit()
        prefs.all.keys.filter { it.startsWith("spotColour.") }.forEach { edit.remove(it) }
        for ((k,v) in stored) when (v) { is Int -> edit.putInt(k,v); is String -> edit.putString(k,v); is Boolean -> edit.putBoolean(k,v) }
        edit.commit(); movie.delete()
        if(oldCoach==null) coach.edit().remove("coach_seen_271").commit() else coach.edit().putBoolean("coach_seen_271",oldCoach).commit()
        DevelopUgandaModeProfiles.rememberSelected(app,oldMode)
    }
}
