package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.*
import android.graphics.BitmapFactory
import java.util.Locale

private fun GuideChecks.m4Shot(key:String){
    test.waitForIdleSync();SystemClock.sleep(460)
    saveWorkflowScreenshot(test,app,"Stage4"+key)
}
internal fun checkModeHome(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        val kind=if(fold)"Fold" else "Phone"
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
            SystemClock.sleep(500)
        }
        val page=DevelopUgandaCameraPage.MAIN
        fun device(command:String)=ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(command)).bufferedReader().use{it.readText()}.trim()
        val scale=device("settings get global animator_duration_scale")
        val hub=start(DevelopUgandaGeneralHubActivity::class.java)
        try{
            device("settings put global animator_duration_scale 1")
            waitFor("Enable Android motion for the widget test"){android.animation.ValueAnimator.areAnimatorsEnabled()}
            waitFor("Mode list on Home"){find("home_v3_modes")!=null}
            m4Shot("Home"+kind)
            click("home_v3_modes")
            waitFor("Lens table"){find("m4_open_LAPSE")!=null}
            val inv=requireNotNull(CameraDeviceProbe.latest)
            if(inv.lenses.none{!it.fast.isNullOrEmpty()})check(ui{find("m4_open_SLOW")?.isEnabled==false})
            waitFor("Mode rows fully displayed"){
                val row=find("m4_open_PHOTO") ?:return@waitFor false
                val shown=android.graphics.Rect()
                row.getGlobalVisibleRect(shown) && shown.height()==row.height && row.height>0
            }
            m4Shot("Table"+kind)
            val dest=DevelopUgandaModeProfiles.forPage(page).destination
            ui{ModeManager.accepted(hub,page,ShootMode.PRO_PHOTO)}
            click("m4_resume")
            check(ui{ModeManager.startup(hub,dest)?.getStringExtra(ModeManager.MODE)}==ShootMode.PRO_PHOTO.name)
            click("m4_show_PRO_PHOTO")
            check(ui{ModeManager.startup(hub,dest)}==null)
            click("m4_resume")
            check(!WorkflowSetup.prefs(app).getBoolean("strip4.$page.PRO_PHOTO",true))
            click("m4_reset")
            close("m4_open_PHOTO")
            click("home_v3_face")
            waitFor("Face settings"){find("m4_face_size")!=null}
            click("m4_face_tab_false")
            click("m4_face_reset")
            check(ModeFaces.fit(112,112,0)==1 && ModeFaces.fit(270,150,0)==2 && ModeFaces.fit(300,300,0)==3)
            for(j in 1..3){
                click("m4_face_size")
                waitFor("Rendered face "+j){find("m4_face_"+j)?.height?.let{it>0}==true}
                val flip=ui{requireNotNull(find("m4_face_"+j)).findViewById<ViewFlipper>(R.id.mw_flip)}
                ui{
                    check(flip.childCount>=2)
                    for(i in 0 until flip.childCount){
                        val card=flip.getChildAt(i)
                        check(card.findViewById<TextView>(R.id.mw_number).text.isNotBlank())
                        check(card.findViewById<TextView>(R.id.mw_caption).text.isNotBlank())
                    }
                }
                val first=ui{flip.displayedChild}
                if(j==1)waitFor("Reading rotates automatically"){flip.displayedChild!=first}
                if(j==3)ui{
                    val face=requireNotNull(find("m4_face_3"))
                    val before=flip.displayedChild
                    face.findViewById<View>(R.id.mw_ahead).performClick()
                    check(flip.displayedChild!=before)
                    face.findViewById<View>(R.id.mw_back).performClick()
                    check(flip.displayedChild==before)
                }
                m4Shot("Widget"+j+kind)
            }
            if(fold){
                click("m4_compare")
                waitFor("All widget previews"){
                    (1..3).all {requireNotNull(find("m4_compare_"+it)).findViewById<ViewFlipper>(R.id.mw_flip)?.childCount?.let{n->n>1}==true}
                }
                waitFor("All sizes fit on the unfolded preview"){
                    (1..3).all { n->
                        val child=requireNotNull(find("m4_compare_"+n)).findViewById<View>(R.id.mw_root)
                        val shown=android.graphics.Rect()
                        child.getGlobalVisibleRect(shown) && shown.width()>=child.width-1 && shown.height()>=child.height-1
                    }
                }
                m4Shot("GalleryFold")
                val output=device("screenrecord --time-limit 11 --size 864x960 --bit-rate 2400000 /sdcard/Download/DU-Mode-Faces.mp4")
                if(output.isNotEmpty())android.util.Log.i("DU_DESIGN",output.take(200))
                close("m4_compare_3")
            }
            click("m4_face_tab_true")
            click("m4_face_reset")
            click("m4_face_rotate")
            waitFor("Rotation off"){find("m4_face_3")?.findViewById<ViewFlipper>(R.id.mw_flip)?.childCount==1}
            check(WorkflowSetup.prefs(app).getBoolean("mode4.home.rotate",true))
            click("m4_face_reset")
            close("m4_face_size")
        }finally{
            if(scale=="null" || scale.isEmpty())device("settings delete global animator_duration_scale")
            else device("settings put global animator_duration_scale "+scale)
            finish(hub)
        }
    }
}

internal fun checkShooting(test:Instrumentation,app:Context,photos:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        size("1080x1920")
        val p=DevelopUgandaCameraPage.MAIN
        val result=StringBuilder()
        check(NaturalDetail.pick(intArrayOf(1,2,3),true)==3)
        check(NaturalDetail.pick(intArrayOf(1,2,3),false)==2)
        check(NaturalDetail.pick(intArrayOf(),true)==null)
        if(!photos)MoviePlan(on=true,range=1).save(app,p)
        for(m in ShootMode.entries.filter{it.still==photos && !it.motion}){
            val i=ModeManager.intent(app,p,m)
            val a=start(DevelopUgandaAllProCameraActivity::class.java){putExtras(i)} as DevelopUgandaCameraActivity
            try{
                waitFor(m.title+" preview"){a.hasWindowFocus() && (if(photos)a.mainPhotoReady() else a.exposureControl.fresh?.requestLock==true)}
                check(ModeManager.explicit(a)==m)
                val profile=requireNotNull(a.exposureControl.detail)
                result.appendLine(m.title+"  ·  Requested "+profile.noiseLabel+" / "+profile.edgeLabel)
                if(m.pro)waitFor("Lens-specific controls"){a.exposureControl.tools!=null}
                if(!m.pro || m==ShootMode.EXPERT_VIDEO){
                    click("m4_wheel")
                    waitFor("Swipe strip opens"){find("m4_strip")?.isShown==true}
                    check(ui{find("m4_pick_"+m.name)?.isSelected==true})
                    m4Shot("Strip"+m.name)
                    click("m4_wheel")
                    check(ui{find("m4_strip")?.visibility==View.GONE})
                }
                if(m.pro){
                    click("m4_controls")
                    click("m4_grid");click("m4_hist")
                    check(ui{a.exposureControl.tools?.flag("grid")==true})
                    if(m.expert)check(ui{find(if(photos)"m4_photo" else "m4_video")!=null})
                    m4Shot("Panel"+m.name)
                    close("m4_exposure")
                    SystemClock.sleep(1000)
                    m4Shot("Preview"+m.name)
                }
                if(!photos && m==ShootMode.VIDEO){
                    if(ui{a.exposureControl.canMeterPoint()}){
                        ui{a.exposureControl.meterPoint()}
                        waitFor("Subject exposure locked again"){a.exposureControl.held && a.exposureControl.fresh?.aeHeld==true}
                        result.appendLine("Re-metered the centre and confirmed AE hold")
                    }else result.appendLine("Subject region unavailable")
                }
                if(photos){
                    val old=PhotoLab.last(app,p)
                    SystemClock.sleep(900)
                    click("gi4_professional_record_tally")
                    waitFor("Focus or JPEG "+m.title){!a.photoInProgress() &&
                        (PhotoLab.last(app,p)!=old || a.mainPhotoStatus().startsWith("Focus missed"))}
                    if(PhotoLab.last(app,p)==old){
                        check(ui{a.lastMainPhotos().isEmpty() && a.mainPhotoStatus().startsWith("Focus missed")})
                        result.appendLine("AF declined the virtual target. No file saved. Test operator retried with manual infinity.")
                        ui{
                            val dial=a.proDials(1).first{it.name=="Manual focus distance"}
                            val index=dial.values.indexOf("Infinity")
                            check(index>=0)
                            requireNotNull(dial.apply).invoke(index)
                        }
                        waitFor("Manual focus selected"){a.proDials(1).first{it.name=="Manual focus distance"}.let{it.values[it.index]=="Infinity"}}
                        SystemClock.sleep(900)
                        click("gi4_professional_record_tally")
                    }
                    waitFor("Saved JPEG "+m.title){PhotoLab.last(app,p)!=old && !a.photoInProgress()}
                    val uri=requireNotNull(PhotoLab.last(app,p))
                    result.appendLine(PhotoLab.info(app,p) ?: "No camera reading")
                    val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    app.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,o)}
                    check(o.outWidth>0 && o.outHeight>0)
                    val decoded=app.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=8})}
                    check(decoded!=null);decoded.recycle()
                    result.appendLine(m.title+"  ·  JPEG "+o.outWidth+" × "+o.outHeight+"  ·  decoded")
                }else{
                    val old=VideoReport.lastUri(app,p)
                    ui{a.pressStudioRecord()}
                    waitFor(m.title+" recording"){a.studioRecording() && find("v3_meter")!=null}
                    SystemClock.sleep(3800)
                    ui{a.pressStudioRecord()}
                    waitFor(m.title+" saved"){!a.studioRecording() && VideoReport.lastUri(app,p)!=old && VideoReport.details(app,p)!=null}
                    val report=VideoReport.inspect(app,requireNotNull(VideoReport.lastUri(app,p)),30)
                    check(report.seconds>=2 && report.decoded==3 && report.audio)
                    val readings=VideoReport.details(app,p).orEmpty()
                    check("AF callbacks" in readings && "Measured shutter" in readings && "Measured ISO" in readings)
                    check(!readings.contains("\nSDR") || readings.contains("Bright areas"))
                    result.appendLine(readings.lineSequence().filter{it.startsWith("Measured ") || it.startsWith("Bright areas") ||
                        it.startsWith("Lens moving") || it.startsWith("Focus setting")}.joinToString("\n"))
                    result.appendLine(readings.lineSequence().filter{it.startsWith("Noise reduction ") || it.startsWith("AF callbacks") || it.startsWith("Slower than")}.joinToString("\n"))
                    result.appendLine(m.title+"  ·  "+report.short.replace("\n","  ·  ")+"  ·  audio and 3 samples decoded")
                }
            }finally{finish(a)}
            SystemClock.sleep(850)
        }
        writeCameraEvidence(app,if(photos)"Stage4-Photos.txt" else "Stage4-Videos.txt",result.toString().toByteArray())
    }
}

internal fun checkMotion(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio{
        size("1080x1920")
        val p=DevelopUgandaCameraPage.MAIN
        val inv=requireNotNull(CameraDeviceProbe.latest)
        val report=StringBuilder()
        for(m in listOf(ShootMode.SLOW,ShootMode.LAPSE)){
            val lens=MotionFormats.defaultLens(inv,m,null)
            if(lens==null){
                check(m==ShootMode.SLOW)
                report.appendLine("Slow Motion  ·  Hidden  ·  No constrained lens pair")
                continue
            }
            val before=VideoReport.lastUri(app,p)
            val a=start(MotionActivity::class.java){putExtras(ModeManager.intent(app,p,m))}
            try{
                waitFor("Motion preview"){find("m4_record")?.isEnabled==true}
                val start=SystemClock.elapsedRealtime()
                click("m4_record")
                waitFor("Motion recording"){(find("m4_record") as? Button)?.text=="Stop"}
                SystemClock.sleep(3000)
                m4Shot(m.name)
                SystemClock.sleep(4850)
                click("m4_record")
                val elapsed=(SystemClock.elapsedRealtime()-start)/1000.0
                waitFor("Motion file published"){VideoReport.lastUri(app,p)!=before && VideoReport.details(app,p)!=null}
                val sampled=VideoReport.inspect(app,requireNotNull(VideoReport.lastUri(app,p)),30)
                check(sampled.decoded==3 && !sampled.audio && sampled.samples>10)
                if(m==ShootMode.LAPSE){
                    check(elapsed/sampled.seconds in 2.9..5.9){"Time ratio $elapsed / "+sampled.seconds}
                    check(sampled.samples/sampled.seconds in 15.0..36.0){"Hyperlapse playback rate "+sampled.samples/sampled.seconds}
                }else check(sampled.seconds>elapsed*2)
                report.appendLine(String.format(Locale.US,"%s  ·  %.2f s elapsed  ·  %.2f s movie  ·  %d frames",m.title,elapsed,sampled.seconds,sampled.samples))
                report.appendLine(VideoReport.details(app,p))
            }finally{finish(a)}
            SystemClock.sleep(700)
        }
        writeCameraEvidence(app,"Stage4-Motion.txt",report.toString().toByteArray())
    }
}
