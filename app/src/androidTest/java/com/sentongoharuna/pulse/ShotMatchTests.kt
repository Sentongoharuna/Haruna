package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.EditText
import android.widget.TextView
import java.io.File

internal fun checkMatchMath() {
    val a=Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888)
    a.eraseColor(Color.BLACK)
    val b=a.copy(Bitmap.Config.ARGB_8888,true)
    b.setPixel(0,0,Color.RED)
    b.setPixel(5,5,Color.rgb(16,16,16))
    val style=MatchStyle(view=MatchView.DELTA,gain=2,tolerance=16)
    val area=FrameSettings(top=20,margin=10,bottom=30,side=20)
    val result=MatchStills.measure(a,b,style,area)
    check(result.count==100 && result.different==1 && result.drift>0.0)
    check(result.delta?.getPixel(0,0)==Color.RED && result.delta?.getPixel(5,5)==Color.BLACK)
    val inside=MatchStills.measure(a,b,style.copy(safe=true),area)
    check(inside.count==35 && inside.different==0)
    val mono=MatchStills.measure(a,b,style.copy(mono=true,tolerance=0),area)
    check(mono.delta?.getPixel(0,0)==Color.WHITE && mono.delta?.getPixel(5,5)==Color.rgb(32,32,32))
    a.setPixel(9,0,Color.RED)
    check(MatchStills.measure(a,b,style.copy(flip=true),area).different==0)
    check(MatchStyle.decode(style.encode())==style)
}

private fun GuideChecks.withReference(page:DevelopUgandaCameraPage,body:(Uri)->Unit) {
    val prev=MatchStills.read(app,page)
    val file=File.createTempFile("match-sample-",".mp4",app.cacheDir)
    val uri=Uri.fromFile(file)
    try {
        test.context.assets.open("construction-patterns.mp4").use { src -> file.outputStream().use { src.copyTo(it) } }
        val decoder=MediaMetadataRetriever()
        val still=try {
            decoder.setDataSource(file.path)
            requireNotNull(decoder.getFrameAtTime(1000000L,MediaMetadataRetriever.OPTION_CLOSEST))
        } finally { decoder.release() }
        check(MatchStills.write(app,page,still))
        check(requireNotNull(MatchStills.read(app,page)).width==still.width)
        body(uri)
    } finally {
        MatchStills.worker.submit<Boolean> { MatchStills.write(app,page,prev) }.get()
        ShotMatch.reviewPrefs(app).edit().remove(uri.toString()).commit()
        app.duSharedPreferences("du_take_resolution",Context.MODE_PRIVATE).edit().remove(uri.toString()).commit()
        file.delete()
    }
}

private fun GuideChecks.compared() {
    waitFor("measured camera comparison") { (find("match_view") as? ShotComparison)?.result?.count?.let { it>0 }==true }
}

private fun GuideChecks.captureMatch(name:String) {
    SystemClock.sleep(340)
    saveWorkflowScreenshot(test,app,"Match"+name)
}

private fun guideInk(view:View?):Int {
    if(view==null || !view.isShown || view.width<=0 || view.height<=0) return 0
    val b=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888)
    val c=Canvas(b)
    c.scale(64f/view.width,64f/view.height)
    view.draw(c)
    val samples=IntArray(4096)
    b.getPixels(samples,0,64,0,0,64,64)
    b.recycle()
    return samples.count { Color.alpha(it) in 85..125 }
}

internal fun checkMatchCamera(test:Instrumentation,app:Context,p:DevelopUgandaCameraPage) = with(GuideChecks(test,app)) {
    isolated {
        size("1080x1920")
        withReference(p) {
            val mode=DevelopUgandaModeProfiles.forPage(p)
            val a=start(mode.destination) { putExtra(ShotMatch.OPEN,true) }
            try {
                compared()
                val option=when(p) {
                    DevelopUgandaCameraPage.MAIN -> MatchView.SPLIT
                    DevelopUgandaCameraPage.LIVE -> MatchView.PAIR
                    DevelopUgandaCameraPage.TIKTOK -> MatchView.STACK
                    DevelopUgandaCameraPage.STATUS -> MatchView.DELTA
                    DevelopUgandaCameraPage.INTERVIEW -> MatchView.BLEND
                }
                click("match_"+option.name)
                click("match_guide")
                if(p==DevelopUgandaCameraPage.TIKTOK) click("match_safe")
                if(p==DevelopUgandaCameraPage.LIVE) click("match_swap")
                if(p==DevelopUgandaCameraPage.MAIN) ui { (find("match_view") as ShotComparison).onMove(38) }
                compared()
                val style=ShotMatch.cameraStyle(app,p)
                check(style.guide && style.view==option)
                if(p==DevelopUgandaCameraPage.MAIN) check(style.cut==38)
                ui { check(requireNotNull((find("match_view") as ShotComparison).result).different>0) }
                captureMatch(p.name)
                close("match_enabled")
                waitFor("blend guide on "+p.name) { guideInk(cameraOverlay(a.window.decorView))>80 }
                ui { WorkflowSetup.prefs(app).edit().putString(ShotMatch.key(p),style.copy(guide=false).encode()).apply() }
                waitFor("clean preview") { guideInk(cameraOverlay(a.window.decorView))<80 }
                check(DevelopUgandaModeProfiles.all().filter { it.page!=p }.all { ShotMatch.cameraStyle(app,it.page)==MatchStyle() })
            } finally {
                finish(a)
                waitFor("closed camera") { a.isDestroyed }
            }
        }
    }
}

internal fun checkMatchWorkflow(test:Instrumentation,app:Context) = with(GuideChecks(test,app)) {
    isolated {
        val main=DevelopUgandaCameraPage.MAIN
        withReference(main) { uri ->
            for ((layout,dim) in listOf("Phone" to "1080x1920","Fold" to "1800x1920")) {
                size(dim)
                WorkflowSetup.prefs(app).edit().remove(ShotMatch.key(main)).commit()
                val hub=start(DevelopUgandaGeneralHubActivity::class.java)
                var cam:Activity?=null
                var review:Activity?=null
                try {
                    click("workspace_workflow_map")
                    ui { (find("map_search") as EditText).setText("shot match") }
                    test.waitForIdleSync()
                    captureMatch("Home"+layout)
                    close("map_search")
                    click("match_direct_card")
                    click("direct_match_guide_MAIN")
                    check(ShotMatch.cameraStyle(app,main).guide)
                    captureMatch("Direct"+layout)
                    close("direct_match_guide_MAIN")
                    val monitor=test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
                    try { click("home_shot_match"); cam=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000)) }
                    finally { test.removeMonitor(monitor) }
                    compared()
                    click("match_PAIR")
                    click("match_safe")
                    compared()
                    captureMatch("Camera"+layout)
                    val original=ShotMatch.cameraStyle(app,main)
                    val selected=ui { requireNotNull((find("match_view") as ShotComparison).b) }
                    click("match_pin")
                    waitFor("camera pin") { (find("match_view") as ShotComparison).a===selected }
                    compared()
                    ui { check((find("match_view") as ShotComparison).result?.different==0) }
                    click("match_reset")
                    check(ShotMatch.cameraStyle(app,main)==MatchStyle())
                    close("match_enabled")
                    finish(cam)
                    cam=null
                    ResolutionReceipt.save(app,uri,ResolutionReceipt.Request("Auto",null,null,"MAIN","test","SDR","Auto",match=original.encode()))
                    review=start(DevelopUgandaStoryPlayerActivity::class.java) {
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Construction take")
                        putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,1000L)
                        putExtra(ShotMatch.OPEN,true)
                    }
                    compared()
                    check(ShotMatch.reviewStyle(app,uri)==original)
                    click("match_SPLIT")
                    compared()
                    captureMatch("Review"+layout)
                    click("match_pin")
                    compared()
                    click("match_later")
                    waitFor("next moment") { (find("match_status") as TextView).text.startsWith("Review · 2.00") }
                    compared()
                    click("match_enabled")
                    check(!ShotMatch.reviewStyle(app,uri).enabled)
                    captureMatch("Off"+layout)
                    close("match_enabled")
                    click("take_review_controls")
                    click("review_shot_match")
                    click("match_reset")
                    compared()
                    check(ShotMatch.reviewStyle(app,uri)==original && ShotMatch.cameraStyle(app,main)==MatchStyle())
                } finally { finish(review); finish(cam); finish(hub) }
            }
        }
    }
}
