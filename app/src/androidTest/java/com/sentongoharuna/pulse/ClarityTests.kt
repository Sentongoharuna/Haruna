package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.camera.video.Quality
import java.io.File
import kotlin.math.abs

internal fun checkClarityMath() {
    val image=Bitmap.createBitmap(16,16,Bitmap.Config.ARGB_8888)
    image.eraseColor(Color.rgb(100,100,100))
    for(y in 0..15) for(x in 8..15) image.setPixel(x,y,Color.rgb(164,164,164))
    image.setPixel(2,2,Color.rgb(105,105,105))
    val style=ClarityStyle(zoom=1)
    val result=ClarityImage.sample(image,style)
    check(result.changed>0)
    check(Color.red(result.adjusted.getPixel(7,8))<100 && Color.red(result.adjusted.getPixel(8,8))>164)
    check(Color.red(result.adjusted.getPixel(2,2))<105)
    check(Color.red(result.adjusted.getPixel(3,11))==100)
    check(ClarityImage.sample(image,style.copy(enabled=false)).adjusted.sameAs(image))
    check(ClarityStyle.decode(style.encode())==style)
    check(ClarityImage.target(24_000_000,Quality.FHD,30,style)==28_800_000)
    check(ClarityImage.target(24_000_000,Quality.UHD,30,style)==69_600_000)
    check(ClarityImage.target(45_000_000,Quality.UHD,60,style)>90_000_000)
    check(ClarityImage.target(12_000_000,Quality.UHD,60,style,true)==12_000_000)
    check(ClarityImage.target(12_000_000,Quality.FHD,30,style.copy(richer=false))==12_000_000)
    check(ClarityImage.region(200,480,style.copy(x=100,y=0,zoom=4)).right==200)
}

private fun GuideChecks.readyClarity() {
    waitFor("clarity frame") { (find("clarity_loupe") as? ClarityLoupe)?.result!=null }
}
private fun GuideChecks.shot(name:String) {
    SystemClock.sleep(350)
    saveWorkflowScreenshot(test,app,"Clarity"+name)
}
internal fun GuideChecks.withChart(body:(Uri)->Unit) {
    val movie=File.createTempFile("clarity-source-",".mp4",app.cacheDir)
    val uri=Uri.fromFile(movie)
    try {
        test.context.assets.open("clarity-chart.mp4").use { src -> movie.outputStream().use { src.copyTo(it) } }
        body(uri)
    } finally {
        Clarity.reviewPrefs(app).edit().remove(uri.toString()).commit()
        app.duSharedPreferences("du_take_resolution",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
        movie.delete()
    }
}
internal fun checkClarityCamera(test:Instrumentation,app:Context,p:DevelopUgandaCameraPage) = with(GuideChecks(test,app)) {
    isolated {
        size("1080x1920")
        val mode=DevelopUgandaModeProfiles.forPage(p)
        val a=start(mode.destination) { putExtra(Clarity.OPEN,true) }
        try {
            readyClarity()
            val option=when(p) {
                DevelopUgandaCameraPage.MAIN -> "refresh"
                DevelopUgandaCameraPage.LIVE -> "smooth"
                DevelopUgandaCameraPage.TIKTOK -> "compare"
                DevelopUgandaCameraPage.STATUS -> "halo"
                DevelopUgandaCameraPage.INTERVIEW -> "protect"
            }
            click("clarity_"+option)
            ui { (find("clarity_loupe") as ClarityLoupe).move(48,54) }
            waitFor("updated camera inspector") { (find("clarity_loupe") as? ClarityLoupe)?.style?.x==48 }
            val selected=Clarity.cameraStyle(app,p)
            check(selected!=ClarityStyle(x=48,y=54))
            check(DevelopUgandaModeProfiles.all().filter { it.page!=p }.all { Clarity.cameraStyle(app,it.page)==ClarityStyle() })
            shot(p.name)
            click("clarity_enabled")
            waitFor("unfiltered camera sample") {
                val pane = find("clarity_loupe") as? ClarityLoupe ?: return@waitFor false
                return@waitFor !pane.style.enabled && pane.result?.changed == 0
            }
            click("clarity_reset")
            check(Clarity.cameraStyle(app,p)==ClarityStyle())
            close("clarity_enabled")
        } finally { finish(a); waitFor("released camera") { a.isDestroyed } }
    }
}

internal fun checkClarityWorkflow(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        val main=DevelopUgandaCameraPage.MAIN
        withChart { uri ->
            for ((layout,dim) in listOf("Phone" to "1080x1920","Fold" to "1800x1920")) {
                size(dim)
                WorkflowSetup.prefs(app).edit().remove(Clarity.key(main)).commit()
                val hub=start(DevelopUgandaGeneralHubActivity::class.java)
                var cam:Activity?=null
                var review:Activity?=null
                try {
                    click("workspace_workflow_map")
                    ui { (find("map_search") as EditText).setText("clarity") }
                    test.waitForIdleSync()
                    shot("Home"+layout)
                    close("map_search")
                    click("clarity_prepare_card")
                    click("clarity_setup_LIVE")
                    check(!Clarity.cameraStyle(app,DevelopUgandaCameraPage.LIVE).richer)
                    shot("Prepare"+layout)
                    click("clarity_setup_LIVE")
                    close("clarity_setup_MAIN")
                    val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                    try { click("home_clarity"); cam=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                    finally { test.removeMonitor(monitor) }
                    readyClarity()
                    check(Clarity.cameraStyle(app,main).uhd)
                    click("clarity_uhd")
                    check(!Clarity.cameraStyle(app,main).uhd)
                    click("clarity_uhd")
                    check(Clarity.cameraStyle(app,main).uhd)
                    shot("Camera"+layout)
                    click("clarity_protect")
                    val style=Clarity.cameraStyle(app,main)
                    close("clarity_enabled")
                    finish(cam)
                    cam=null
                    ResolutionReceipt.save(app,uri,ResolutionReceipt.Request("Auto",null,null,"MAIN","test","SDR","Auto",clarity=style.encode()))
                    WorkflowSetup.prefs(app).edit().remove(Clarity.key(main)).commit()
                    review=start(DevelopUgandaStoryPlayerActivity::class.java) {
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Clarity chart")
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,500L)
                        putExtra(Clarity.OPEN,true)
                    }
                    readyClarity()
                    check(Clarity.reviewStyle(app,uri)==style)
                    waitFor("detail changes and file dimensions") {
                        (find("clarity_loupe") as ClarityLoupe).result!!.changed>0 &&
                            (find("clarity_summary") as TextView).text.contains("384")
                    }
                    shot("Review"+layout)
                    click("clarity_peak")
                    click("clarity_zebra")
                    waitFor("screen-only clarity marks") {
                        val loupe=find("clarity_loupe") as ClarityLoupe
                        loupe.style.peaking && loupe.style.zebra && loupe.result?.monitor!=null
                    }
                    shot("Monitor"+layout)
                    click("clarity_peak")
                    click("clarity_zebra")
                    click("clarity_enabled")
                    waitFor("original only") { !(find("clarity_loupe") as ClarityLoupe).style.enabled }
                    check(!Clarity.reviewStyle(app,uri).enabled)
                    shot("Off"+layout)
                    close("clarity_enabled")
                    click("take_review_controls")
                    click("review_clarity")
                    click("clarity_reset")
                    readyClarity()
                    check(Clarity.reviewStyle(app,uri)==style && Clarity.cameraStyle(app,main)==ClarityStyle())
                } finally { finish(review); finish(cam); finish(hub) }
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun checkClarityExport(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        size("1080x1920")
        withChart { uri ->
            val player=start(DevelopUgandaStoryPlayerActivity::class.java) {
                putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Clarity export test")
                putExtra(Clarity.OPEN,true)
            }
            var copy:Activity?=null
            try {
                readyClarity()
                click("clarity_colour")
                check(Clarity.reviewStyle(app,uri).colourClean)
                click("clarity_export")
                val limit=SystemClock.elapsedRealtime()+55000
                while(!ui { find("clarity_play")?.visibility==View.VISIBLE }) {
                    val report=ui { (find("clarity_report") as? TextView)?.text?.toString().orEmpty() }
                    check(!report.contains("failed") && SystemClock.elapsedRealtime()<limit) { "Clarity export · $report" }
                    SystemClock.sleep(180)
                }
                shot("Saved")
                val monitor=test.addMonitor(DevelopUgandaStoryPlayerActivity::class.java.name,null,false)
                try { click("clarity_play"); copy=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                finally { test.removeMonitor(monitor) }
                val saved=Uri.parse(requireNotNull(copy).intent.getStringExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI))
                check(saved!=uri)
                val original=ClarityExport.info(app,uri)
                val out=ClarityExport.info(app,saved)
                check(out.w==original.w && out.h==original.h && out.audio && abs(out.duration-original.duration)<200)
                val r=MediaMetadataRetriever()
                try {
                    r.setDataSource(app,saved)
                    val bmp=requireNotNull(r.getFrameAtTime(500000L,MediaMetadataRetriever.OPTION_CLOSEST))
                    check(bmp.width==384 && bmp.height==640)
                    check(abs(Color.red(bmp.getPixel(154,320))-Color.red(bmp.getPixel(226,320)))>25)
                } finally { r.release() }
            } finally { finish(copy); finish(player) }
        }
    }
}
