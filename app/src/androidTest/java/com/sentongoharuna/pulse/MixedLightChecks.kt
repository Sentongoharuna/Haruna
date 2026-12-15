package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import kotlin.math.abs

internal fun mixedLightChecks(){
    check(!MixedLook.plain.active)
    for(w in listOf(-4,0,4))for(t in listOf(-4,0,4))for(channel in 0..2){
        val points=MixedLook(4,4,w,t).points(96,channel)
        check(points[0]==0f && points[1]==0f && points[190]==1f)
        for(i in 2 until points.size step 2){
            check(points[i]>points[i-2] && points[i+1]>=points[i-1] && points[i+1]<=1f)
        }
    }
    val window=MixedLook.window
    check(window.map(.25,1)>.25 && window.map(.5,1)==.5 && window.map(.95,1)<.95)
    val source=Bitmap.createBitmap(40,48,Bitmap.Config.ARGB_8888)
    source.eraseColor(Color.rgb(100,105,120))
    val sample=MixedLook.room.inspect(source)
    check(sample.shown.width==40 && sample.shown.height==48 && sample.bins.sum()==1920)
    check(requireNotNull(sample.neutral(.5f,.5f)).first>0)
    check(!sample.shown.sameAs(source) && source.getPixel(9,9)==Color.rgb(100,105,120))
    source.eraseColor(Color.WHITE)
    check(MixedLook.plain.inspect(source).bright==1920 && sample.neutral(.5f,.5f)==null)
    source.eraseColor(Color.BLACK)
    check(MixedLook.plain.inspect(source).dark==1920 && sample.neutral(.5f,.5f)==null)
    val p=DevelopUgandaCameraPage.MAIN
    check(MixedLook.key(p,ShootMode.PRO_VIDEO,"1")!=MixedLook.key(p,ShootMode.PRO_VIDEO,"0"))
    check(MixedLook.key(p,ShootMode.PRO_VIDEO,"1")!=MixedLook.key(p,ShootMode.VIDEO,"1"))
}

internal fun GuideChecks.mixedPanelChecks(e:ExposureController,kind:String,cam:DevelopUgandaCameraActivity){
    val base=ui{e.ev}
    val lens=ui{requireNotNull(e.mixed)}
    click("m4_mixed")
    waitFor("Live mixed light histogram"){(find("mix_scope") as? MixedScope)?.sample!=null}
    val supported=ui{lens.available}
    if(supported)click("mix_room")
    else {
        check(ui{find("mix_lift")?.isEnabled==false})
        if(ui{e.detail?.fastAvailable==true}){click("mix_tab2");click("mix_clean");click("mix_tab0")}
    }
    val expected=ui{lens.effective(if(supported)MixedLook.room else MixedLook(clean=true))}
    click("mix_apply")
    fun evidence()=ui{
        "frame="+e.fresh+" EV="+e.ev+" expected="+expected+" current="+lens.look+
            " status="+(find("mix_report") as? TextView)?.text
    }
    try {waitFor("Tone request with exposure held"){
        e.ev==base && e.fresh?.aeHeld==true && lens.look==expected &&
            (!expected.graded || e.fresh?.requestedTone==CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE) &&
            (!expected.clean || e.fresh?.noiseRequest==CaptureRequest.NOISE_REDUCTION_MODE_FAST)
    }}catch(ex:IllegalStateException){error(ex.message+" "+evidence())}
    android.util.Log.i("DU_DESIGN","Mixed light verified on "+kind+" "+evidence())
    val id=ui{requireNotNull(e.tools).lens.id}
    val key=MixedLook.key(DevelopUgandaCameraPage.MAIN,ShootMode.PRO_VIDEO,id)
    check(MixedLook.read(app,key)==expected)
    SystemClock.sleep(950)
    saveWorkflowScreenshot(test,app,"Stage7Tone"+kind)
    click("mix_tab1")
    SystemClock.sleep(350)
    saveWorkflowScreenshot(test,app,"Stage7Colour"+kind)
    click("mix_tab2")
    SystemClock.sleep(350)
    saveWorkflowScreenshot(test,app,"Stage7Motion"+kind)
    if(kind=="Phone"){
        // Check the repeating request on a saved take as well as preview metadata.
        click("mix_close")
        close("m4_exposure")
        waitFor("Return to locked preview"){cam.hasWindowFocus() && e.fresh?.aeHeld==true}
        val page=DevelopUgandaCameraPage.MAIN
        val previous=VideoReport.lastUri(app,page)
        ui{cam.pressStudioRecord()}
        waitFor("Mixed light recording"){cam.studioRecording() && e.recordedNs>0L}
        ui{check(!e.setMixed(MixedLook.plain))}
        SystemClock.sleep(1800)
        waitFor("Island follows the real recorder") {
            val v=find("is17_pill") as? IslandMeter
            v!=null && v.isShown && v.rolling && IslandFeed.forHost(cam).bytes>0L
        }
        saveWorkflowScreenshot(test,app,"Stage8Recording")
        ui{check(requireNotNull(find("is17_pill")).performLongClick())}
        waitFor("Live mark button"){find("is17_key_mark")?.isShown==true && IslandFeed.forHost(cam).mbps()!=null}
        ui{check(requireNotNull(find("is17_key_mark")).performClick())}
        val mark=ui{IslandFeed.forHost(cam).moments.single()}
        check(mark>0L)
        SystemClock.sleep(500)
        fun checkIslandBounds(){
            waitFor("Expanded island clipped above the camera shutter"){
                val panel=find("is17_panel") as? android.widget.ScrollView ?:return@waitFor false
                val box=CameraControlSpace.rect(cam.window.decorView,panel) ?:return@waitFor false
                val trigger=CameraControlSpace.rect(cam.window.decorView,find("gi4_professional_record_tally"))
                val clip=panel.clipBounds
                panel.clipChildren && clip!=null && clip.height()==panel.height && (trigger==null || box.bottom<=trigger.top)
            }
        }
        checkIslandBounds()
        check(ui{find("is17_key_plus")?.isShown==false && find("is17_key_settings")?.isShown==false})
        saveWorkflowScreenshot(test,app,"Island18Recording")
        ui{check(requireNotNull(find("is17_key_close")).performClick())}
        SystemClock.sleep(800)
        ui{cam.pressStudioRecord()}
        waitFor("Mixed light take saved"){!cam.studioRecording() && VideoReport.lastUri(app,page)!=previous &&
            VideoReport.details(app,page)!=null && ExposureTrace.latest!=null}
        val saved=requireNotNull(VideoReport.lastUri(app,page))
        check(mark in IslandMarks.read(app,saved))
        waitFor("Island ready after save"){find("is17_pill")?.isShown==true && cam.hasWindowFocus()}
        ui{check(requireNotNull(find("is17_pill")).performLongClick())}
        waitFor("Saved bookmark available in the island"){find("is18_mark_0")?.isShown==true}
        SystemClock.sleep(1200)
        checkIslandBounds()
        saveWorkflowScreenshot(test,app,"Island18Saved")
        ui{check(requireNotNull(find("is17_key_tune")).performClick())}
        waitFor("Controls replace the thumbnail and bookmark strip"){find("is17_key_plus")?.isShown==true && find("is18_review")?.isShown==false}
        checkIslandBounds()
        ui{check(requireNotNull(find("is17_key_close")).performClick())}
        val rows=requireNotNull(ExposureTrace.latest).readLines().filter{it.firstOrNull()?.isDigit()==true}.map{it.split(',')}
        check(rows.size>5 && rows.all{it[15]=="true" && it[22]=="0"})
        if(expected.graded)check(rows.all{it[27]==CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE.toString()})
        android.util.Log.i("DU_DESIGN","Stage 7 recorded "+rows.size+" locked frames · reported tone modes "+rows.map{it[24]}.distinct())
        // The live viewfinder continually posts work. Wait for the actual
        // destination after each tap instead of waiting for a globally idle UI.
        fun openPanel(tag:String) {
            waitFor("Ready to open "+tag) {
                find(tag)?.let{it.isEnabled && it.isShown && it.hasWindowFocus()}==true
            }
            ui { check(requireNotNull(find(tag)).performClick()) }
        }
        openPanel("m4_controls")
        openPanel("m4_mixed")
        waitFor("Preview after recording"){(find("mix_scope") as? MixedScope)?.sample!=null}
    }
    click("mix_reset")
    click("mix_apply")
    waitFor("Return to inherited camera curve"){
        !lens.look.active && e.ev==base && e.motion==MotionExposure.BALANCED &&
            e.fresh?.aeHeld==true && (!expected.graded || e.fresh?.requestedTone!=CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE)
    }
    check(!MixedLook.read(app,key).active)
    click("mix_close")
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun mixedLightReview(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    isolated {
        size("1080x1920")
        withChart { uri->
            val player=start(DevelopUgandaStoryPlayerActivity::class.java){
                putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
                putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Mixed light test")
                putExtra(Clarity.OPEN,true)
            }
            var copy:Activity?=null
            try{
                waitFor("Clarity ready"){(find("clarity_loupe") as? ClarityLoupe)?.result!=null}
                val original=ClarityExport.info(app,uri)
                click("clarity_mixed")
                waitFor("Review split image"){(find("mix_scope") as? MixedScope)?.sample?.let{!it.original.sameAs(it.shown)}==true}
                SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"Stage7Review")
                click("mix_apply")
                val limit=SystemClock.elapsedRealtime()+60000
                while(!ui{find("mix_play")?.visibility==View.VISIBLE}){
                    val state=ui{(find("mix_report") as? TextView)?.text.toString()}
                    check(!state.contains("failed") && SystemClock.elapsedRealtime()<limit){"Mixed export · "+state}
                    SystemClock.sleep(200)
                }
                SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"Stage7Saved")
                val monitor=test.addMonitor(DevelopUgandaStoryPlayerActivity::class.java.name,null,false)
                try{click("mix_play");copy=requireNotNull(test.waitForMonitorWithTimeout(monitor,8000))}
                finally{test.removeMonitor(monitor)}
                val saved=Uri.parse(requireNotNull(copy).intent.getStringExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI))
                check(saved!=uri && original==ClarityExport.info(app,uri))
                val out=ClarityExport.info(app,saved)
                check(out.w==original.w && out.h==original.h && out.audio && abs(out.duration-original.duration)<200)
            }finally{finish(copy);finish(player)}
        }
    }
}
