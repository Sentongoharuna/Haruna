package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.widget.TextView
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal fun checkSpeedCopies(test:Instrumentation,app:Context) {
    val movie=File.createTempFile("speed-source-",".mp4",app.cacheDir)
    try {
        val original=test.context.assets.open("clarity-chart.mp4").use{it.readBytes()}
        movie.writeBytes(original)
        val uri=Uri.fromFile(movie)
        val before=ClarityExport.info(app,uri)
        for((name,ratio) in listOf("Slow" to .5f,"Fast" to 4f)){
            val future=CompletableFuture<Uri>()
            TimeCopy.enqueue(app,uri,ratio){res->res.fold({future.complete(it)},{future.completeExceptionally(it)})}
            val copy=future.get(32,TimeUnit.SECONDS)
            try {
                val after=ClarityExport.info(app,copy)
                check(!after.audio && after.w==before.w && after.h==before.h)
                check(if(ratio<1)after.duration>before.duration else after.duration<before.duration)
                writeCameraEvidence(app,"Speed-$name.mp4",requireNotNull(app.contentResolver.openInputStream(copy)).use{it.readBytes()})
                check(original.contentEquals(movie.readBytes()))
            }finally{app.contentResolver.delete(copy,null,null)}
        }
    } finally {movie.delete()}
}

internal fun checkToolJobs(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        size("1080x1920")
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            val p=WorkflowSetup.prefs(app)
            click("home_shutter")
            click("shutter_size0");click("shutter_finish1")
            click("shutter_contrast")
            check(!p.getBoolean("shutter.contrast",true))
            click("shutter_contrast")
            check(p.getInt("shutter.size",-1)==0 && p.getInt("shutter.finish",-1)==1)
            SystemClock.sleep(460);saveWorkflowScreenshot(test,app,"ShutterStyle")
            click("shutter_restore");check(!p.contains("shutter.size"))
            close("shutter_restore")
            click("desk_tools")
            for((name,ids) in linkedMapOf("Scene" to listOf(1,2,3,10),"Tracking" to listOf(4,5,6,7),"Capture" to listOf(8,9,11,12))){
                click("directory_"+name)
                for(n in ids) {
                    val state=(1..12).map{StudioToolActions.option(app,it)}
                    click(StudioToolActions.job(n))
                    for(k in 1..12) check(StudioToolActions.option(app,k)==(state[k-1] xor (k==n)))
                    if(n in 1..8 && n!=3 && !state[n-1])check(p.getBoolean(StudioToolActions.key(n),false))
                }
                if(name=="Tracking"){SystemClock.sleep(450);saveWorkflowScreenshot(test,app,"ToolJobs")}
            }
            click("directory_edit_11");click("tools.defaults.11")
            check(!StudioToolActions.option(app,11))
            close("tools.defaults.11");close("directory_Capture")
        } finally {finish(a)}
    }
}

internal fun checkCaptureDesk(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)) {
    inStudio {
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
            SystemClock.sleep(500)
        }
        val page=DevelopUgandaCameraPage.MAIN
        val p=WorkflowSetup.prefs(app)
        val type=if(fold)"Fold" else "Phone"
        fun pic(title:String) {test.waitForIdleSync();SystemClock.sleep(550);saveWorkflowScreenshot(test,app,title+type)}
        val a=start(DevelopUgandaAllProCameraActivity::class.java){putExtra(Footage.VIDEO,true)}
        try {
            waitFor("camera control strip") {find("du_modes")?.isShown==true && (find("du_modes")?.width?:0)>0}
            waitFor("first exposure reading") {
                val label=find("du_light")?.contentDescription.toString()
                label.contains("Exposure held") || label.contains("Manual exposure") ||
                    label.contains("Automatic exposure") || label.contains("Lock ")
            }
            SystemClock.sleep(900)
            pic("Capture")
            click("du_light")
            val held=p.getBoolean("exposure.keep.$page",true)
            click("du_light_fixed")
            check(held!=p.getBoolean("exposure.keep.$page",true))
            click("du_light_fixed")
            click("du_screen_fixed")
            check(ui {a.window.attributes.screenBrightness<0} == !p.getBoolean(ExposureKeeper.SCREEN,true))
            click("du_screen_fixed")
            SystemClock.sleep(1750);pic("Brightness")
            close("du_light_state")
            click("du_modes")
            check(ui {TakeMode.entries.all { find("take_"+it.name)?.isEnabled==true }})
            pic("Modes")
            click("take_EXPERT_VIDEO")
            waitFor("expert controls"){find("du_quick_bits")?.isShown==true}
            SystemClock.sleep(900);pic("Expert")
            click("du_modes");click("du_detail")
            click("du_detail_2")
            check(LensDetail.value(a,page,false)==2)
            pic("Lens")
            click("du_detail_restore")
            close("du_detail_status")
            for(mode in listOf(TakeMode.PRO_PHOTO,TakeMode.EXPERT_PHOTO,TakeMode.PHOTO,TakeMode.PRO_VIDEO,TakeMode.SLOW,TakeMode.LAPSE,TakeMode.VIDEO)){
                click("du_modes");click("take_"+mode.name)
                SystemClock.sleep(650)
                check(ui {(find("du_modes") as TextView).contentDescription.toString().contains(mode.label)})
                check(ui {(find("du_quick_iso")!=null)==(mode.tier>0)})
                if(mode==TakeMode.EXPERT_PHOTO) {check(ui {find("du_quick_format")!=null});pic("ExpertStill")}
                if(mode.timed) {
                    click("du_modes");click("du_rate_1")
                    check(mode.speed(a)==mode.speeds[1])
                    pic(if(mode==TakeMode.SLOW)"Slow" else "Lapse")
                    close("take_note")
                }
            }
        } finally {finish(a)}
    }
}
