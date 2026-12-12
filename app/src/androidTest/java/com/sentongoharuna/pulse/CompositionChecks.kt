package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import java.io.File

internal class GuideChecks(val test:Instrumentation,val app:Context) {
    private fun shell(cmd:String)=ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText() }
    fun <T> ui(body:()->T):T {
        var result:Result<T>?=null
        test.runOnMainSync { result=runCatching(body) }
        return requireNotNull(result).getOrThrow()
    }
    fun find(tag:String)=WindowInspector.getGlobalWindowViews().asReversed().firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
    fun waitFor(label:String,predicate:()->Boolean) {
        val end=SystemClock.elapsedRealtime()+14000
        while (!ui(predicate)) {
            if(SystemClock.elapsedRealtime()>=end) {
                saveWorkflowScreenshot(test,app,"CompositionFailure")
                error("Timed out waiting for $label")
            }
            SystemClock.sleep(100)
        }
    }
    fun click(tag:String) {
        waitFor(tag) { find(tag)?.isEnabled==true }
        ui { check(requireNotNull(find(tag)).performClick()) }; test.waitForIdleSync()
    }
    fun close(tag:String) {
        ui { check(requireNotNull(find(tag)).rootView.findViewById<Button>(android.R.id.button2).performClick()) }
        test.waitForIdleSync()
    }
    fun screen(stage:String) { SystemClock.sleep(280); saveWorkflowScreenshot(test,app,"Composition"+stage) }
    fun size(v:String) { shell("wm size $v"); shell("wm density 400"); SystemClock.sleep(350) }
    fun start(cls:Class<*>,extras:Intent.()->Unit={}):Activity =
        test.startActivitySync(Intent(app,cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply(extras))
    fun finish(a:Activity?) { ui { a?.finish() }; test.waitForIdleSync() }
    fun pixels(view:View?,mint:Boolean=false):Int {
        if(view==null || view.width<=0 || view.height<=0 || !view.isShown) return 0
        val bmp=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bmp); canvas.scale(256f/view.width,256f/view.height); view.draw(canvas)
        val values=IntArray(256*256); bmp.getPixels(values,0,256,0,0,256,256); bmp.recycle()
        if (mint) return values.count { Color.alpha(it)>10 && Color.green(it)>215 && Color.blue(it)>165 && Color.red(it)<120 }
        return values.count { Color.alpha(it)>12 && Color.red(it)>220 && Color.green(it) in 172..222 && Color.blue(it)<86 }
    }
    fun cameraOverlay(v:View):View? {
        if(v is DevelopUgandaShotAssistView) return v
        if(v is ViewGroup) for(i in 0 until v.childCount) cameraOverlay(v.getChildAt(i))?.let { return it }
        return null
    }
    fun isolated(body:()->Unit) {
        val oldSize=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
        val oldDensity=Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
        val prefs=WorkflowSetup.prefs(app)
        val keys=DevelopUgandaModeProfiles.all().flatMap { listOf(CompositionGuides.key(it.page),FrameCheck.key(it.page),ShotMatch.key(it.page),Clarity.key(it.page)) }
        val original=keys.associateWith { prefs.getString(it,null) }
        val selected=DevelopUgandaModeProfiles.selected(app).page
        val coach=app.duSharedPreferences(DevelopUgandaV270Guidance.PREFS_NAME,Context.MODE_PRIVATE)
        val oldCoach=coach.all["coach_seen_271"] as? Boolean
        try {
            coach.edit().putBoolean("coach_seen_271",true).commit()
            prefs.edit().apply { keys.forEach { remove(it) } }.commit()
            DevelopUgandaModeProfiles.rememberSelected(app,DevelopUgandaCameraPage.MAIN)
            body()
        } finally {
            prefs.edit().apply { for ((k,v) in original) if(v==null) remove(k) else putString(k,v) }.commit()
            coach.edit().apply { if(oldCoach==null) remove("coach_seen_271") else putBoolean("coach_seen_271",oldCoach) }.commit()
            DevelopUgandaModeProfiles.rememberSelected(app,selected)
            shell("wm density "+(oldDensity ?: "reset")); shell("wm size "+(oldSize ?: "reset"))
        }
    }
}

internal fun checkCompositionCameras(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        size("1080x1920")
        for(mode in DevelopUgandaModeProfiles.all()) {
            val a=start(mode.destination) { putExtra(CompositionGuides.OPEN,true) }
            try {
                click("composition_enabled")
                val layer=when(mode.page) {
                    DevelopUgandaCameraPage.MAIN -> "squares"
                    DevelopUgandaCameraPage.LIVE -> "grid"
                    DevelopUgandaCameraPage.TIKTOK -> "flip_x"
                    DevelopUgandaCameraPage.STATUS -> "triangles"
                    DevelopUgandaCameraPage.INTERVIEW -> "eyeline"
                }
                click("composition_"+layer)
                if(layer in listOf("grid","triangles","eyeline")) click("composition_spiral")
                close("composition_enabled")
                waitFor("visible guides in "+mode.page.name) { pixels(cameraOverlay(a.window.decorView))>20 }
                screen(mode.page.name)
            } finally { finish(a) }
        }
    }
}

internal fun checkCompositionWorkflow(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        val main=DevelopUgandaCameraPage.MAIN
        val prefs=WorkflowSetup.prefs(app)
        val movie=File.createTempFile("composition-test-",".mp4",app.cacheDir)
        val uri=Uri.fromFile(movie)
        try {
            test.context.assets.open("construction-patterns.mp4").use { src -> movie.outputStream().use { src.copyTo(it) } }
            for ((layout,dim) in listOf("Phone" to "1080x1920","Fold" to "1800x1920")) {
                size(dim); prefs.edit().remove(CompositionGuides.key(main)).commit()
                val hub=start(DevelopUgandaGeneralHubActivity::class.java)
                var cam:Activity?=null; var review:Activity?=null
                try {
                    click("workspace_workflow_map")
                    ui { (find("map_search") as EditText).setText("composition") }; test.waitForIdleSync()
                    screen("Home"+layout); close("map_search")
                    val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                    try { click("home_composition"); cam=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                    finally { test.removeMonitor(monitor) }
                    click("composition_enabled"); click("composition_eyeline"); screen("Settings"+layout)
                    val style=CompositionGuides.cameraStyle(app,main)
                    check(style.enabled && style.eyeline && style.spiral)
                    close("composition_enabled")
                    val camera=requireNotNull(cam)
                    waitFor("camera framing") { pixels(cameraOverlay(camera.window.decorView))>20 }
                    screen("On"+layout)
                    finish(camera)
                    ResolutionReceipt.save(app,uri,ResolutionReceipt.Request("Auto",null,null,"MAIN","test","SDR","Auto",style.encode()))
                    prefs.edit().remove(CompositionGuides.key(main)).commit()
                    review=start(DevelopUgandaStoryPlayerActivity::class.java) {
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Construction take")
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,1000L)
                        putExtra(CompositionGuides.OPEN,true)
                    }
                    click("composition_reset")
                    close("composition_enabled")
                    waitFor("recorded guide overlay") { pixels(find("review_guides_overlay"))>20 }
                    screen("Review"+layout)
                    click("take_review_controls"); click("review_composition"); click("composition_enabled")
                    check(!CompositionGuides.reviewStyle(app,uri).enabled)
                    close("composition_enabled"); close("review_composition")
                    waitFor("clean review playback") { pixels(find("review_guides_overlay"))==0 }
                    screen("Off"+layout)
                    click("take_review_controls"); click("review_composition"); click("composition_reset")
                    check(CompositionGuides.reviewStyle(app,uri)==style && !CompositionGuides.cameraStyle(app,main).enabled)
                } finally { finish(review); finish(cam); finish(hub) }
            }
        } finally {
            app.duSharedPreferences("composition_review",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
            app.duSharedPreferences("du_take_resolution",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
            movie.delete()
        }
    }
}
