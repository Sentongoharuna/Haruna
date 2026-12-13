package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Range
import android.view.View
import android.widget.SeekBar

internal fun exposureCapabilityChecks() {
    val c=ExposureCapabilities(true,true,Range(80,1600),Range(1000L,500_000_000L),300_000_000L,Range(-3,3),0.333)
    check(SensorSetting.fit(c,1,100_000_000L,33_333_333L)==SensorSetting(80,33_333_333L,33_333_333L))
    check(SensorSetting.fit(c,9000,400_000_000L,33_333_333L,true)==SensorSetting(1600,300_000_000L,300_000_000L))
    check(SensorSetting.fit(c,400,1L,16_666_666L)==SensorSetting(400,1000L,16_666_666L))
    check(SensorSetting.fit(c.copy(maxFrame=null),400,1L,16_666_666L)==null)
    check(!c.copy(iso=null).manual && !c.copy(shutter=null).manual)
}

private fun GuideChecks.videoMode(a:DevelopUgandaCameraActivity) {
    waitFor("Camera opens"){a.exposureControl.fresh!=null && a.hasWindowFocus()}
    ui {
        val mode=a.proDials(3).first{it.name=="Capture mode"}
        val n=mode.values.indexOf("VIDEO")
        if(n>=0 && n!=mode.index) requireNotNull(mode.apply).invoke(n)
    }
    waitFor("Default hold and camera results") {
        val f=a.exposureControl.fresh
        a.recordingFormat() in listOf("SDR","HLG 10-bit","SDR fallback") && f?.requestLock==true && f.requestWhite==true
    }
}

internal fun checkExposureLayout(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold) {
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
            SystemClock.sleep(450)
        }
        val screen=if(fold)"Fold" else "Phone"
        val a=start(DevelopUgandaAllProCameraActivity::class.java) as DevelopUgandaCameraActivity
        try {
            videoMode(a)
            val e=ui{a.exposureControl}
            waitFor("AE and AF control visible"){find("main_exposure_status")?.isShown==true}
            click("main_exposure_status")
            waitFor("Exposure panel"){find("exposure_remeter")?.isShown==true}
            SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"Hold"+screen)
            ui {
                check(find("exposure_auto")?.isShown==true && find("exposure_locked")?.isShown==true)
                if(e.canSetEv) check(find("exposure_ev") is SeekBar)
                check((find("exposure_manual")!=null)==(e.limits?.manual==true))
            }
            click("exposure_auto")
            waitFor("Auto preview"){e.autoPreview && e.fresh?.requestLock==false && e.fresh?.requestWhite==false}
            click("main_exposure_status")
            val before=ui{requireNotNull(e.fresh).n}
            click("exposure_remeter")
            waitFor("Re-meter ended on a fresh result"){ e.fresh?.let{it.n>before && it.requestLock==true && it.requestWhite==true}==true }
            if(ui { e.canSetEv }) {
                ui{check(e.setEv(1))}
                waitFor("EV changed with locks maintained"){e.fresh?.let{it.requestEv==1 && it.requestLock==true && it.requestWhite==true}==true}
                ui{check(e.setEv(0))}
            }
            if(ui{e.limits?.manual==true}) {
                click("main_exposure_status");click("exposure_manual")
                waitFor("Manual controls"){find("exposure_apply")!=null}
                SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"Manual"+screen)
                click("exposure_apply")
                waitFor("Three sensor keys and AE off"){
                    e.fresh?.let{it.requestMode==CaptureRequest.CONTROL_AE_MODE_OFF && it.requestIso!=null &&
                        it.requestShutter!=null && it.requestPeriod!=null && it.requestPeriod>=it.requestShutter}==true
                }
                click("main_exposure_status");click("exposure_auto")
                waitFor("Leave manual"){e.fresh?.requestMode==CaptureRequest.CONTROL_AE_MODE_ON && e.autoPreview}
            }
        }finally{finish(a)}
    }
}

/** Exercises the app recorder and its actual callback. A moving emulator pattern cannot validate a real phone. */
internal fun checkExposureTake(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio {
        val a=start(DevelopUgandaAllProCameraActivity::class.java) as DevelopUgandaCameraActivity
        try {
            videoMode(a)
            val prefs=app.duSharedPreferences("studio_MAIN",Context.MODE_PRIVATE)
            val old=prefs.getString("original",null)
            ui {a.exposureControl.choose(false)}
            waitFor("Preview metering before recording"){a.exposureControl.fresh?.requestLock==false}
            ui{a.pressStudioRecord()}
            waitFor("Real recorder started"){a.studioRecording() && a.exposureControl.fresh?.requestLock==true}
            val start=SystemClock.elapsedRealtime()
            SystemClock.sleep(2000)
            click("main_exposure_status")
            waitFor("During take"){find("exposure_done")!=null}
            ui {
                check(find("exposure_auto")==null && find("exposure_remeter")==null)
                check(find("exposure_manual")==null)
            }
            SystemClock.sleep(350)
            saveWorkflowScreenshot(test,app,"HoldRecording")
            click("exposure_done")
            SystemClock.sleep((62500L-(SystemClock.elapsedRealtime()-start)).coerceAtLeast(0))
            ui {check(a.studioRecording());a.pressStudioRecord()}
            waitFor("Recording and log finalized"){!a.studioRecording() && ExposureTrace.latest!=null && prefs.getString("original",null)?.let{it!=old}==true}
            val csv=requireNotNull(ExposureTrace.latest).readText()
            writeCameraEvidence(app,"Stage1-Exposure.csv",csv.toByteArray())
            val rows=csv.lineSequence().filter{it.firstOrNull()?.isDigit()==true}.map{it.split(',')}.toList()
            check(rows.size>60 && rows.last()[0].toLong()-rows.first()[0].toLong()>=60_000L)
            check(rows.all{it[15]=="true" && it[16]=="true" && it[18]==rows.first()[18] && it[22]=="0"}){"Exposure request changed while recording"}
            check("omitted=0,record_error=false" in csv)
            val uri=Uri.parse(requireNotNull(prefs.getString("original",null)))
            val resolver=app.contentResolver
            val fields=ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME,"Stage1-Take.mp4")
                put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/develop.uganda/")
                put(MediaStore.MediaColumns.IS_PENDING,1)
            }
            val dest=requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,fields))
            requireNotNull(resolver.openInputStream(uri)).use { input ->
                requireNotNull(resolver.openOutputStream(dest)).use {out->check(input.copyTo(out)>0)}
            }
            fields.clear();fields.put(MediaStore.MediaColumns.IS_PENDING,0)
            check(resolver.update(dest,fields,null,null)==1)
        } finally {finish(a)}
    }
}
