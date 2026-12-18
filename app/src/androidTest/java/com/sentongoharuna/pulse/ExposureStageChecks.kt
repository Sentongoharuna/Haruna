package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.os.ParcelFileDescriptor
import android.os.SystemClock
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
            // The camera now exposes the same controller through the EV value.
            fun openSensor(){
                waitFor("Visible EV value"){find("finder52_Exposure")?.isShown==true}
                click("finder52_Exposure")
                waitFor("Sensor editor in exposure sheet"){find("tool52_Sensor")?.isShown==true}
                click("tool52_Sensor")
                waitFor("Sensor readback"){find("exposure_readback")?.isShown==true}
            }
            openSensor()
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
            openSensor()
            val before=ui{requireNotNull(e.fresh).n}
            click("exposure_remeter")
            waitFor("Re-meter ended on a fresh result"){ e.fresh?.let{it.n>before && it.requestLock==true && it.requestWhite==true}==true }
            if(ui { e.canSetEv }) {
                ui{check(e.setEv(1))}
                waitFor("EV changed with locks maintained"){e.fresh?.let{it.requestEv==1 && it.requestLock==true && it.requestWhite==true}==true}
                ui{check(e.setEv(0))}
            }
            if(ui{e.limits?.manual==true}) {
                openSensor();click("exposure_manual")
                waitFor("Manual controls"){find("exposure_apply")!=null}
                SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"Manual"+screen)
                click("exposure_apply")
                waitFor("Three sensor keys and AE off"){
                    e.fresh?.let{it.requestMode==CaptureRequest.CONTROL_AE_MODE_OFF && it.requestIso!=null &&
                        it.requestShutter!=null && it.requestPeriod!=null && it.requestPeriod>=it.requestShutter}==true
                }
                openSensor();click("exposure_auto")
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
            // The encoder and background exports can lag behind the emulator clock.
            // Wait for four real, finalized 15 s files, then stop well inside the
            // following file instead of racing its automatic cut on a busy device.
            val completed=linkedSetOf<String>()
            var segmentStartNs=-1L
            var beforeStop=old
            fun awaitRecorder(label:String,deadline:Long,ready:()->Boolean) {
                while(!ui(ready)) {
                    if(SystemClock.elapsedRealtime()>=deadline) {
                        saveWorkflowScreenshot(test,app,"CompositionFailure")
                        val state=ui {
                            val e=a.exposureControl
                            "recording="+a.studioRecording()+" ns="+e.recordedNs+" between="+e.betweenSegments+
                                " saved="+completed.size+" trace="+(ExposureTrace.latest!=null)+
                                " newFile="+(prefs.getString("original",null)!=beforeStop)
                        }
                        error("Timed out waiting for "+label+" · "+state)
                    }
                    SystemClock.sleep(200)
                }
            }
            awaitRecorder("active segment after four saves",start+140_000L) {
                val shutter=find("gi4_professional_record_tally")
                val engine=a.exposureControl
                val ns=engine.recordedNs
                val uri=prefs.getString("original",null)
                if(uri!=null && uri!=old && completed.add(uri)) segmentStartNs=-1L
                if(completed.size<4 || !a.studioRecording() || engine.betweenSegments ||
                    shutter==null || !shutter.isEnabled) {
                    segmentStartNs=-1L
                    return@awaitRecorder false
                }
                if(segmentStartNs<0)segmentStartNs=ns
                if(ns<63_000_000_000L || ns-segmentStartNs<3_000_000_000L)return@awaitRecorder false
                beforeStop=uri
                a.pressStudioRecord()
                check(!shutter.isEnabled) { "Stop tap did not start finalization" }
                true
            }
            awaitRecorder("last clip and exposure log",SystemClock.elapsedRealtime()+45_000L) {
                !a.studioRecording() && !a.exposureControl.filming && ExposureTrace.latest!=null &&
                    prefs.getString("original",null)?.let{it!=old && it!=beforeStop}==true
            }
            verifyTrace(app,"Stage1-Exposure",true)
        } finally {finish(a)}
    }
}

private fun GuideChecks.awaitExposureDuration(engine:ExposureController,start:Long) {
    while(!ui {engine.recordedNs>=63_000_000_000L && !engine.betweenSegments}) {
        check(SystemClock.elapsedRealtime()-start<99_000){"Recorder reported ${ui{engine.recordedNs}} ns"}
        SystemClock.sleep(250)
    }
}

private fun verifyTrace(app:Context,name:String,segmented:Boolean) {
    val csv=requireNotNull(ExposureTrace.latest).readText()
    writeCameraEvidence(app,"$name.csv",csv.toByteArray())
    val rows=csv.lineSequence().filter{it.firstOrNull()?.isDigit()==true}.map{it.split(',')}.toList()
    val header=csv.lineSequence().first{it.startsWith("elapsed_ms,")}.split(',')
    check(header.takeLast(7)==listOf("af_mode","lens_focus_distance","lens_state","noise_reduction","edge","requested_noise_reduction","requested_edge"))
    check(rows.all{it.size==header.size})
    val files=csv.lines().filter{it.startsWith("# segment=")}
    check(if(segmented) files.size>=4 else files.size==1) {files.toString()}
    check(files.sumOf{it.substringAfter("duration_ns=").toLong()}>=60_000_000_000L)
    check(rows.size>60 && rows.last()[0].toLong()-rows.first()[0].toLong()>=60_000L)
    check(rows.all{it[15]=="true" && it[16]=="true" && it[18]==rows.first()[18] && it[22]=="0"}){"Exposure request changed during take"}
    check(rows.all{(it[6]=="true" || it[5]=="3") && (it[9]=="true" || it[8]=="3")}){"Lock readback missing"}
    for(index in listOf(11,12,13)) check(rows.first()[index].isNotEmpty() && rows.all{it[index]==rows.first()[index]}){"Exposure varied in column $index"}
    check("omitted=0,record_error=false" in csv)
}

internal fun checkContinuousExposure(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio {
        val a=start(DevelopUgandaLiveActivity::class.java) as DevelopUgandaLiveActivity
        try {
            waitFor("Live camera locks"){a.exposureControl.fresh?.let{it.aeHeld && it.wbHeld}==true}
            ui {a.toggleRecording()}
            waitFor("Local Live recorder active"){a.exposureControl.recordedNs>0}
            awaitExposureDuration(a.exposureControl,SystemClock.elapsedRealtime())
            ui {a.toggleRecording()}
            waitFor("Single-file log finalized"){!a.exposureControl.filming && ExposureTrace.latest!=null}
            verifyTrace(app,"Stage1-Continuous",false)
        } finally {finish(a)}
    }
}
