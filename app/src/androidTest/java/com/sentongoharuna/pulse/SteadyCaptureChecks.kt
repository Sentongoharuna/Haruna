package com.sentongoharuna.pulse

import android.hardware.camera2.CaptureResult as F
import android.os.SystemClock
import android.util.Range
import android.widget.TextView

internal fun steadyCaptureChecks(){
    val caps=ExposureCapabilities(true,true,Range(100,6400),Range(1000L,200_000_000L),
        200_000_000L,Range(-9,9),1.0/3)
    val period=33_333_333L
    val fast=MotionExposure.ACTION
    check(MotionExposure.INDOOR.plan(caps,200,30_000_000L,period)==SensorSetting(300,20_000_000L,period))
    check(fast.plan(caps,200,32_000_000L,period,gain=GainBudget.TWO)==SensorSetting(400,16_000_000L,period))
    check(fast.plan(caps,200,32_000_000L,period,gain=GainBudget.FOUR)==SensorSetting(800,8_000_000L,period))
    check(fast.plan(caps,200,32_000_000L,period,-1.0,GainBudget.FOUR)==SensorSetting(800,4_000_000L,period))
    check(fast.plan(caps,200,32_000_000L,8_000_000L,gain=GainBudget.TWO)==SensorSetting(800,8_000_000L,8_000_000L))
    check(fast.plan(caps,300,2_000_000L,period,gain=GainBudget.TWO)==SensorSetting(300,2_000_000L,period))
    check(fast.plan(caps,6400,30_000_000L,period,gain=GainBudget.TWO)==SensorSetting(6400,30_000_000L,period))
    for((bright,expected) in listOf(0 to 0,1 to 1,10 to 2,50 to 3)){
        check(highlightSteps(HighlightMap.Reading(bright,bright,1000),caps.step)==expected)
    }
    check(highlightSteps(HighlightMap.Reading(0,11,1000),caps.step)==1)
    check(highlightSteps(HighlightMap.Reading(30,50,1000),0.0)==0)
    val lock=StillFocus(5f)
    fun frame(i:Long,d:Float=1.2f)=ExposureFrame(n=i,time=i,lens="wide",mode=null,ae=null,locked=null,
        wbMode=null,awb=null,whiteLocked=null,af=F.CONTROL_AF_STATE_PASSIVE_FOCUSED,ev=null,iso=null,
        shutter=null,period=null,requestLock=null,requestWhite=null,requestMode=null,requestEv=null,
        requestIso=null,requestShutter=null,requestPeriod=null,at=i*32,afMode=F.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
        diopters=d,lensState=F.LENS_STATE_STATIONARY)
    lock.observe(frame(1));lock.observe(frame(2));lock.observe(frame(2))
    check(lock.candidate==null)
    lock.observe(frame(3).copy(lensState=F.LENS_STATE_MOVING))
    lock.observe(frame(4));lock.observe(frame(5));lock.observe(frame(6,2f))
    check(lock.candidate==null)
    lock.observe(frame(7,2f));lock.observe(frame(8,2f).copy(lens="tele"))
    check(lock.candidate==null)
    lock.observe(frame(9));lock.observe(frame(10));lock.observe(frame(11))
    check(!lock.take(frame(10)) && lock.take(frame(11)))
    val pinned=frame(12).copy(afMode=F.CONTROL_AF_MODE_OFF)
    check(lock.confirmed(pinned) && !lock.confirmed(pinned.copy(lens="tele")))
    check(!lock.confirmed(pinned.copy(diopters=0f)) && !lock.confirmed(frame(13)))
    check(lock.changedLens(pinned.copy(lens="tele")) && !lock.changedLens(pinned))
    lock.release()
    check(!lock.confirmed(pinned) && !StillFocus(null).supported)
}

internal fun GuideChecks.steadyPanelChecks(e:ExposureController,kind:String){
    click("m4_steady")
    click("s6_INDOOR")
    waitFor("Indoor sensor request") {
        e.motion==MotionExposure.INDOOR && e.planned!=null && e.fresh?.manual==true &&
            e.fresh?.requestShutter==e.planned?.shutter && find("s6_INDOOR")?.isSelected==true
    }
    // Eligibility and the tap must refer to the same metering sample.
    val pin=ui{
        val control=find("s6_pin")
        if(!e.canPin || control?.isEnabled!=true)false else {
            check(control.performClick() && e.pinned)
            true
        }
    }
    if(pin){
        waitFor("Lens confirmation"){e.focus.confirmed(e.fresh)}
    }
    SystemClock.sleep(460)
    saveWorkflowScreenshot(test,app,"Stage6Motion"+kind)
    if(pin){
        click("s6_pin")
        waitFor("Return to autofocus"){!e.pinned && e.fresh?.afMode!=F.CONTROL_AF_MODE_OFF}
    }
    click("s6_ACTION")
    click("s6_light")
    click("s6_gain_TWO")
    waitFor("Bounded ISO plan and highlight reading"){
        e.gain==GainBudget.TWO && e.motion==MotionExposure.ACTION && e.planned!=null &&
            e.fresh?.requestIso==e.planned?.iso && e.fresh?.requestShutter==e.planned?.shutter &&
            (find("s6_meter") as? TextView)?.text?.contains("Near white")==true
    }
    val useFast=ui{find("s6_filter")?.isEnabled==true && e.detail?.fastFilter==false}
    if(useFast){
        click("s6_filter")
        waitFor("Fast filter request"){e.detail?.fastFilter==true && e.fresh?.noiseRequest==F.NOISE_REDUCTION_MODE_FAST}
    }
    SystemClock.sleep(480)
    saveWorkflowScreenshot(test,app,"Stage6Light"+kind)
    if(ui{find("s6_protect")?.isEnabled==true}){
        val start=ui{e.ev}
        click("s6_protect")
        waitFor("One highlight adjustment"){e.ev<start && e.fresh?.requestIso==e.planned?.iso}
        val held=ui{e.ev}
        waitFor("Fresh sample after trim"){(find("s6_meter") as? TextView)?.text?.contains("Before")==true}
        check(ui{e.ev==held})
        click("s6_restore")
        waitFor("Restore original EV"){e.ev==start && e.fresh?.requestShutter==e.planned?.shutter}
    }
    if(useFast)click("s6_filter")
    click("s6_gain_FULL")
    click("s6_move")
    click("s6_BALANCED")
    waitFor("AE restored after Stage 6"){e.gain==GainBudget.FULL && e.fresh?.aeHeld==true && e.fresh?.manual==false}
    close("s6_reading")
}
