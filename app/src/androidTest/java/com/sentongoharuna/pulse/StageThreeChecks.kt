package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

internal fun videoTimeChecks(){
    val steady=LongArray(18001){it*1_000_000L/60}
    val b=steady[3];steady[3]=steady[1];steady[1]=b
    val a=VideoReport.timing(steady,60)
    check(a.fps==60.0 && a.missing==0L && a.duplicates==0)
    val gap=VideoReport.timing(longArrayOf(0,33333,66667,166667,200000,200000),30)
    check(gap.missing==2L && gap.duplicates==1)
    check(VideoReport.timing(longArrayOf(33000,0,66000,99000),0).missing==0L)
    check(VideoEngine.bitrate(2160,60,1,1,120000000)==110000000)
    check(VideoEngine.bitrate(2160,60,2,1,136000000)==136000000)
    check(VideoEngine.bitrate(2160,60,1,1,84000000)==84000000)
    val uhd=MasterFormat(androidx.camera.video.Quality.UHD,android.util.Size(3840,2160),60,false,"video/hevc",110000000,2,"0",true,true)
    val hdr=uhd.copy(hz=30,hdr=true)
    val fast=uhd.copy(quality=androidx.camera.video.Quality.FHD,size=android.util.Size(1920,1080))
    val list=listOf(uhd,hdr,fast)
    check(VideoEngine.choose(list,MoviePlan(),null,null)==uhd)
    check(VideoEngine.choose(list,MoviePlan(priority=1),null,null)==hdr)
    check(VideoEngine.choose(listOf(hdr,fast),MoviePlan(priority=2),null,null)==fast)
    check(!VideoEngine.canHdr(null) && !VideoEngine.supports(null,2))
}

internal fun videoHomeCheck(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        val kind=if(fold)"Fold" else "Phone"
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold) {
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use {it.readBytes()}
            SystemClock.sleep(500)
        }
        val page=DevelopUgandaCameraPage.MAIN
        MoviePlan().save(app,page)
        val hub=start(DevelopUgandaGeneralHubActivity::class.java)
        fun shot(name:String){
            test.waitForIdleSync();SystemClock.sleep(430)
            saveWorkflowScreenshot(test,app,"Stage3"+name+kind)
        }
        try{
            waitFor("Live space reading"){(find("v3_reading") as? TextView)?.text?.contains("Heat")==true}
            ui{
                val panes=find("studio_home_panes") as LinearLayout
                if(fold) check(panes.orientation==LinearLayout.HORIZONTAL && panes.getChildAt(0).height==panes.getChildAt(1).height)
                val title=find("du_page_title") as TextView
                check(title.layout.getEllipsisCount(0)==0)
            }
            shot("Home")
            click("home_v3_dial_rate")
            check(MoviePlan.read(app,page).on && MoviePlan.read(app,page).rate==2)
            MoviePlan().save(app,page)
            click("home_v3_display")
            for(tag in listOf("v3_reading","home_v3_dials","home_v3_last")){
                click("v3_part_"+tag)
                ui{check(find(tag)?.visibility==View.GONE)}
                click("v3_part_"+tag)
                ui{check(find(tag)?.visibility==View.VISIBLE)}
            }
            shot("Display")
            close("v3_show_all")
            for(p in DevelopUgandaCameraPage.entries){
                click("home_mode_"+p.name)
                click("home_video_path")
                if(p==page){
                    shot("Path")
                    click("v3_step_toggle_1")
                    check(MoviePlan.read(app,page).on)
                }
                click("v3_step_1")
                if(p==page){
                    click("v3_dial_0")
                    check(MoviePlan.read(app,page).rate==2)
                    click("v3_dial_0")
                    check(MoviePlan.read(app,page).rate==0)
                    click("v3_dial_0")
                    shot("Video")
                    click("v3_meter")
                    check(!MoviePlan.read(app,page).monitor)
                    click("v3_restore")
                }
                close("v3_summary")
                close("v3_step_1")
            }
            click("home_mode_MAIN")
            check(MoviePlan.read(app,page).on && !MoviePlan.read(app,DevelopUgandaCameraPage.LIVE).on)
            ui {
                val card=requireNotNull(find("home_video_desk"))
                card.requestRectangleOnScreen(android.graphics.Rect(0,0,card.width,card.height),true)
            }
            shot("Desk")
        }finally{finish(hub)}
    }
}
internal fun videoLongCheck(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio {
        size("1080x1920")
        val p=DevelopUgandaCameraPage.MAIN
        val old=VideoReport.lastUri(app,p)
        val inputs=app.getSystemService(android.media.AudioManager::class.java).getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)
        val mic=inputs.firstOrNull {it.type==android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC}?.id ?: -1
        MoviePlan(on=true,rate=0,input=mic,range=1).save(app,p)
        val a=start(DevelopUgandaAllProCameraActivity::class.java){putExtra(Footage.VIDEO,true)} as DevelopUgandaCameraActivity
        try{
            waitFor("Media ready"){a.hasWindowFocus() && a.exposureControl.fresh?.requestLock==true && a.recordingFormat() in listOf("SDR","SDR fallback")}
            ui {a.pressStudioRecord()}
            waitFor("Master recording"){a.studioRecording() && find("v3_meter")!=null}
            val begin=SystemClock.elapsedRealtime()
            SystemClock.sleep(3300)
            saveWorkflowScreenshot(test,app,"Stage3Recording")
            var checkpoint=0L
            while(ui{a.exposureControl.recordedNs}<301_000_000_000L){
                val elapsed=SystemClock.elapsedRealtime()-begin
                check(ui{a.studioRecording()} && elapsed<375000){"Video stopped at "+elapsed+" ms, "+ui{a.exposureControl.recordedNs}+" ns"}
                if(elapsed>=checkpoint){
                    checkpoint+=30000
                    android.util.Log.i("DU_DESIGN","Stage 3 · "+ui{(find("v3_meter") as? TextView)?.text})
                }
                SystemClock.sleep(350)
            }
            ui {a.pressStudioRecord()}
            waitFor("Final master video"){!a.studioRecording() && VideoReport.lastUri(app,p)!=old}
            waitFor("Report read from final file"){VideoReport.details(app,p)!=null}
            val body=requireNotNull(VideoReport.details(app,p))
            writeCameraEvidence(app,"Stage3-Clip.txt",body.toByteArray())
            val uri=requireNotNull(VideoReport.lastUri(app,p))
            val result=VideoReport.inspect(app,uri,0)
            check(result.samples>300 && result.seconds>=300 && result.audio && result.decoded==3 && "AAC" in body){body}
            ui {VideoReport.show(a,p)}
            waitFor("Playback control"){find("v3_play")!=null}
            SystemClock.sleep(550)
            saveWorkflowScreenshot(test,app,"Stage3Report")
            close("v3_play")
        }finally{finish(a)}
        val hub=start(DevelopUgandaGeneralHubActivity::class.java)
        try{
            waitFor("Latest clip on Home"){(find("home_v3_last") as? TextView)?.text?.contains("Mbps")==true}
            ui {
                val card=requireNotNull(find("home_video_desk"))
                card.requestRectangleOnScreen(android.graphics.Rect(0,0,card.width,card.height),true)
            }
            SystemClock.sleep(400)
            saveWorkflowScreenshot(test,app,"Stage3LastTake")
            click("home_v3_last")
            waitFor("Last take opens"){find("v3_play")!=null}
            close("v3_play")
        }finally{finish(hub)}
    }
}
