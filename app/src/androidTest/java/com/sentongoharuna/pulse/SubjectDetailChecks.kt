package com.sentongoharuna.pulse

import android.hardware.camera2.CaptureResult as F

internal fun verifySubjectFocus(){
    val gate=SubjectFocus()
    val lock=F.CONTROL_AF_STATE_FOCUSED_LOCKED
    val rest=F.LENS_STATE_STATIONARY
    check(!gate.read(1,null,null) && !gate.observed)
    check(!gate.read(2,lock,rest) && gate.observed)
    check(!gate.read(2,lock,rest))
    check(!gate.read(3,lock,F.LENS_STATE_MOVING))
    check(!gate.read(4,lock,rest))
    check(!gate.read(5,F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,rest))
    check(!gate.read(6,lock,rest) && gate.read(7,lock,rest))
    val passive=SubjectFocus()
    check(!passive.read(8,F.CONTROL_AF_STATE_PASSIVE_FOCUSED,null))
    check(passive.read(9,F.CONTROL_AF_STATE_PASSIVE_FOCUSED,null))
}

internal fun checkMotionLimits(){
    val range=ExposureCapabilities(true,true,android.util.Range(100,1600),android.util.Range(1000L,500_000_000L),
        250_000_000L,android.util.Range(-6,6),1.0/3)
    val frame=33_333_333L
    val m=MotionExposure.MOTION
    val a=MotionExposure.ACTION
    check(m.plan(range,200,20_000_000,frame)==SensorSetting(400,10_000_000,frame))
    check(a.plan(range,200,20_000_000,frame)==SensorSetting(1000,4_000_000,frame))
    check(a.plan(range,1600,20_000_000,frame)==SensorSetting(1600,20_000_000,frame))
    check(m.plan(range,200,1_000_000,frame)==SensorSetting(200,1_000_000,frame))
    check(m.plan(range,200,20_000_000,frame,-1.0)==SensorSetting(200,10_000_000,frame))
    check(m.plan(range,100,3_000_000,frame,-1.0)==SensorSetting(100,1_500_000,frame))
    check(!a.available(range.copy(iso=null)))
    check(!a.available(range.copy(shutter=android.util.Range(5_000_000L,600_000_000L))))
    check(m.plan(range.copy(iso=null),100,30_000_000,frame)==null)
    check(a.plan(range,200,0,frame)==null)
    check(m.plan(range,400,8_000_000,5_000_000L)==SensorSetting(640,5_000_000L,5_000_000L))
}
internal enum class DetailSuite {LIGHT,STEADY,SUBJECT}

internal fun checkDetailPanel(test:android.app.Instrumentation,app:android.content.Context,fold:Boolean,
                              suite:DetailSuite=DetailSuite.SUBJECT)=with(GuideChecks(test,app)) {
    inStudio {
        val kind=if(fold)"Fold" else "Phone"
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){
            android.os.ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
            android.os.SystemClock.sleep(500)
        }
        val p=DevelopUgandaCameraPage.MAIN
        val i=ModeManager.intent(app,p,ShootMode.PRO_VIDEO)
        val cam=start(DevelopUgandaAllProCameraActivity::class.java){putExtras(i)} as DevelopUgandaCameraActivity
        try{
            val e=ui{cam.exposureControl}
            waitFor("Manual sensor and initial lock"){cam.hasWindowFocus() && e.fresh?.aeHeld==true && e.motionReady && e.tools!=null}
            check(ui{e.motion}==MotionExposure.BALANCED)
            waitFor("Video format shortcut"){find("finder52_Format")?.isShown==true}
            click("finder52_Format")
            waitFor("Capture settings entry"){find("tool52_Capture settings")?.isShown==true}
            click("tool52_Capture settings")
            if(suite!=DetailSuite.SUBJECT){
                if(suite==DetailSuite.LIGHT)mixedPanelChecks(e,kind,cam)
                else steadyPanelChecks(e,kind)
                close("m4_exposure")
                return@inStudio
            }
            click("d5_open")
            // Scrolling to the meter resumes preview sampling on compact screens.
            waitFor("Meter laid out"){(find("d5_meter")?.height ?: 0)>0}
            val scroll=ui{
                val meter=requireNotNull(find("d5_meter") as? android.widget.TextView)
                var node=meter.parent
                while(node is android.view.ViewGroup && node !is android.widget.ScrollView)node=node.parent
                val scroller=requireNotNull(node as? android.widget.ScrollView)
                val area=android.graphics.Rect()
                meter.getDrawingRect(area)
                scroller.offsetDescendantRectToMyCoords(meter,area)
                scroller.scrollTo(0,(area.top-scroller.height/3).coerceAtLeast(0))
                scroller
            }
            waitFor("Preview sampled"){
                val meter=find("d5_meter") as? android.widget.TextView
                meter!=null && meter.getLocalVisibleRect(android.graphics.Rect()) && meter.text.contains("RGB")
            }
            val base=ui{e.ev}
            if(ui{e.canSetEv && base>requireNotNull(e.limits?.ev).lower}){
                click("d5_protect")
                waitFor("Exposure reduced by user"){e.ev<base && e.fresh?.requestEv==e.ev}
                click("d5_restore")
                waitFor("Exposure restored"){e.ev==base && e.fresh?.requestEv==base}
            }
            ui { scroll.scrollTo(0,0) }
            val reading=StringBuilder()
            for(value in listOf(MotionExposure.MOTION,MotionExposure.ACTION)){
                click("d5_"+value.name)
                waitFor("Camera reports "+value.title){e.fresh?.let{ it.manual && it.wbHeld && it.requestShutter!=null &&
                        e.motionReading().contains("Target") && find("d5_"+value.name)?.isSelected==true}==true}
                val id=ui{requireNotNull(e.tools).lens.id}
                check(MotionExposure.read(app,p,ShootMode.PRO_VIDEO,id)==value)
                check(MotionExposure.read(app,p,ShootMode.VIDEO,id)==MotionExposure.BALANCED)
                check(MotionExposure.read(app,DevelopUgandaCameraPage.LIVE,ShootMode.PRO_VIDEO,id)==MotionExposure.BALANCED)
                android.os.SystemClock.sleep(520)
                reading.appendLine(ui{e.readings()})
                saveWorkflowScreenshot(test,app,"Stage5"+value.name+kind)
            }
            close("d5_readings");close("m4_exposure")
            waitFor("Preview after motion selection"){cam.hasWindowFocus() && e.fresh?.manual==true}
            if(!fold){
                val old=VideoReport.lastUri(app,p)
                ui{cam.pressStudioRecord()}
                waitFor("Fast Action recording"){cam.studioRecording() && e.recordedNs>0L}
                ui{
                    check(!e.setMixed(MixedLook.room))
                    check(!e.setMotion(MotionExposure.BALANCED))
                    check(!e.setGain(GainBudget.TWO) && !e.setFilter(true) && !e.holdFocus())
                }
                android.os.SystemClock.sleep(3600)
                ui{cam.pressStudioRecord()}
                waitFor("Fast Action saved"){!cam.studioRecording() && VideoReport.lastUri(app,p)!=old &&
                    VideoReport.details(app,p)!=null && ExposureTrace.latest!=null}
                val data=requireNotNull(ExposureTrace.latest).readLines()
                    .filter{it.firstOrNull()?.isDigit()==true}.map{it.split(',')}
                check(data.size>5)
                check(data.all{ it[17]=="0" && it[4]=="0" && it[22]=="0" })
                for(k in listOf(19,20,21))check(data.first()[k].isNotEmpty() && data.all{it[k]==data.first()[k]})
                reading.appendLine("Requests fixed for "+data.size+" readings. ISO "+data.first()[19]+", shutter ns "+data.first()[20])
                reading.appendLine(VideoReport.details(app,p))
                writeCameraEvidence(app,"Stage5-Detail.txt",reading.toString().toByteArray())
            }
            ui{check(e.setMotion(MotionExposure.BALANCED))}
            waitFor("Returned to normal exposure"){e.fresh?.aeHeld==true && e.fresh?.manual==false}
        }finally{finish(cam)}
    }
}
