package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import android.widget.EditText
import android.widget.TextView
import java.io.File

private fun GuideChecks.captureFrame(name:String) {
    SystemClock.sleep(350)
    saveWorkflowScreenshot(test,app,"Frame"+name)
}

private fun GuideChecks.sampleReady(area:String) {
    waitFor("sampled $area pixels") {
        val state=(find("frame_status") as? TextView)?.text?.toString().orEmpty()
        state.contains(area) && state.endsWith(" px")
    }
}

internal fun checkFrameCamera(test:Instrumentation,app:Context,page:DevelopUgandaCameraPage) = with(GuideChecks(test,app)) {
    val pattern=Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888)
    pattern.eraseColor(Color.rgb(255,32,0))
    pattern.setPixel(0,0,Color.BLUE)
    val full=FrameAnalysis.measure(pattern,FrameSettings())
    check(full.count==100 && full.bins[0][255]==99 && full.bins[0][0]==1 && full.bins[1][32]==99 && full.bins[2][255]==1)
    val crop=FrameSettings(safeOnly=true,margin=10,top=20,bottom=30,side=20)
    val part=FrameAnalysis.measure(pattern,crop)
    check(part.count==35 && part.bins[0][255]==35 && part.bins[2][0]==35)
    check(crop==FrameSettings.decode(crop.encode()))
    pattern.recycle()
    isolated {
        size("1080x1920")
        val mode=DevelopUgandaModeProfiles.forPage(page)
        run {
            check(FrameCheck.cameraStyle(app,mode.page)==FrameSettings())
            val a=start(mode.destination) { putExtra(FrameCheck.OPEN,true) }
            try {
                sampleReady("Full frame")
                click("frame_zones")
                val option=when(mode.page) {
                    DevelopUgandaCameraPage.MAIN -> "auto"
                    DevelopUgandaCameraPage.LIVE -> "left"
                    DevelopUgandaCameraPage.TIKTOK -> "shade"
                    DevelopUgandaCameraPage.STATUS -> "header"
                    DevelopUgandaCameraPage.INTERVIEW -> "controls"
                }
                click("frame_"+option)
                click("frame_safe_only")
                sampleReady("Safe area")
                val saved=FrameCheck.cameraStyle(app,mode.page)
                check(saved.zones && saved.safeOnly && saved!=FrameSettings(zones=true,safeOnly=true))
                captureFrame(mode.page.name)
                close("frame_zones")
                waitFor("safe zone on "+mode.page.name) { pixels(cameraOverlay(a.window.decorView),true)>20 }
            } finally {
                finish(a)
                waitFor("camera released") { a.isDestroyed }
            }
        }
        check(DevelopUgandaModeProfiles.all().filter { it.page!=page }.all { FrameCheck.cameraStyle(app,it.page)==FrameSettings() })
    }
}

internal fun checkFrameWorkflow(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        val main=DevelopUgandaCameraPage.MAIN
        val prefs=WorkflowSetup.prefs(app)
        val movie=File.createTempFile("frame-check-",".mp4",app.cacheDir)
        val uri=Uri.fromFile(movie)
        try {
            test.context.assets.open("construction-patterns.mp4").use { src -> movie.outputStream().use { src.copyTo(it) } }
            for ((layout,dim) in listOf("Phone" to "1080x1920","Fold" to "1800x1920")) {
                size(dim)
                prefs.edit().remove(FrameCheck.key(main)).commit()
                val hub=start(DevelopUgandaGeneralHubActivity::class.java)
                var cam:Activity?=null
                var review:Activity?=null
                try {
                    click("workspace_workflow_map")
                    ui { (find("map_search") as EditText).setText("frame check") }
                    test.waitForIdleSync()
                    captureFrame("Home"+layout)
                    close("map_search")
                    val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                    try { click("home_frame_check"); cam=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                    finally { test.removeMonitor(monitor) }
                    sampleReady("Full frame")
                    click("frame_zones")
                    click("frame_safe_only")
                    sampleReady("Safe area")
                    captureFrame("Camera"+layout)
                    val style=FrameCheck.cameraStyle(app,main)
                    check(style==FrameSettings(zones=true,safeOnly=true))
                    click("frame_reset")
                    check(FrameCheck.cameraStyle(app,main)==FrameSettings())
                    close("frame_zones")
                    finish(cam)
                    cam=null
                    ResolutionReceipt.save(app,uri,ResolutionReceipt.Request("Auto",null,null,"MAIN","test","SDR","Auto",frameCheck=style.encode()))
                    review=start(DevelopUgandaStoryPlayerActivity::class.java) {
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Construction take")
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,1000L)
                        putExtra(FrameCheck.OPEN,true)
                    }
                    sampleReady("Safe area")
                    check(FrameCheck.reviewStyle(app,uri)==style)
                    captureFrame("Review"+layout)
                    close("frame_zones")
                    waitFor("safe zones on playback") { pixels(find("review_guides_overlay"),true)>20 }
                    click("take_review_controls")
                    click("review_frame_check")
                    sampleReady("Safe area")
                    click("frame_zones")
                    click("frame_safe_only")
                    sampleReady("Full frame")
                    click("frame_clipping")
                    click("frame_histogram")
                    check(FrameCheck.reviewStyle(app,uri)==FrameSettings(histogram=false,clipping=false))
                    captureFrame("Off"+layout)
                    waitFor("clean player") { pixels(find("review_guides_overlay"),true)==0 }
                    click("frame_reset")
                    sampleReady("Safe area")
                    check(FrameCheck.reviewStyle(app,uri)==style && FrameCheck.cameraStyle(app,main)==FrameSettings())
                } finally { finish(review); finish(cam); finish(hub) }
            }
        } finally {
            app.duSharedPreferences("du_frame_check",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
            app.duSharedPreferences("du_take_resolution",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
            movie.delete()
        }
    }
}
