package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.widget.*
import kotlin.math.abs

private fun GuideChecks.deskShot(name:String) {
    test.waitForIdleSync();SystemClock.sleep(430)
    saveWorkflowScreenshot(test,app,"Desk"+name)
}
private fun GuideChecks.withHub(wide:Boolean,body:(Activity)->Unit) {
    inStudio {
        size(if(wide)"1384x1536" else "1080x1920")
        if(wide) {
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use { it.readBytes() }
            SystemClock.sleep(500)
        }
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            waitFor("Stage strip"){ (find("desk_step_0")?.width ?: 0)>0 }
            body(a)
        } finally { finish(a) }
    }
}

internal fun checkShotPlan(test:Instrumentation,app:Context,wide:Boolean)=with(GuideChecks(test,app)) {
    withHub(wide) { a ->
        val name=if(wide)"Fold" else "Phone"
        val main=DevelopUgandaCameraPage.MAIN
        val plan=ShotPlan(a,CameraSwitches(a,main))
        click("desk_step_0")
        check(plan.current==0)
        click("plan_pick")
        if(wide)deskShot("Assign")
        click("plan_assign_spot")
        check(plan.group(0).key=="spot")
        val previous=plan.option(0).read()
        click("plan_toggle")
        check(plan.option(0).read()!=previous)
        click("plan_toggle")
        click("plan_note")
        ui {
            val note=find("plan_memo") as EditText
            (find("plan_name") as EditText).setText("Exterior  /  01")
            note.setText("Check the colour of the facade before the first take.")
            check(note.rootView.findViewById<Button>(android.R.id.button1).performClick())
        }
        waitFor("Saved note"){ find("plan_note_text")!=null }
        check(plan.note(0).startsWith("Check") && plan.name=="Exterior  /  01")
        deskShot("Prepare"+name)
        click("plan_done")
        check(plan.done(0) && plan.current==1)
        click("plan_toggle")
        val shoot=plan.option(1).read()
        check(shoot)
        if(wide)deskShot("Shoot")
        click("plan_done")
        check(plan.current==2 && plan.count()==2)
        click("plan_pick");click("plan_assign_frame_check")
        check(plan.group(2).key=="frame_check")
        val old=FrameCheck.cameraStyle(app,main).histogram
        click("plan_toggle")
        check(FrameCheck.cameraStyle(app,main).histogram!=old)
        if(wide)deskShot("Direct")
        click("plan_done")
        check(plan.current==3 && plan.count()==3)
        click("plan_pick");click("plan_assign_clarity")
        deskShot("Review"+name)
        click("plan_done");click("plan_toggle")
        check(plan.current==4 && plan.option(4).read())
        click("plan_advance");check(!plan.advance())
        click("plan_done");check(plan.count()==5)
        if(wide)deskShot("Deliver")
        click("plan_step_2");click("plan_done")
        check(!plan.done(2) && plan.current==2)
        close("plan_header")
        if(wide)deskShot("Progress")
        click("home_mode_LIVE")
        val live=ShotPlan(a,CameraSwitches(a,DevelopUgandaCameraPage.LIVE))
        check(live.count()==0 && live.note(0).isBlank())
        click("home_mode_MAIN");click("desk_step_0")
        check(plan.note(0).startsWith("Check") && plan.count()==4)
        click("plan_open")
        waitFor("Prepare opens assigned tool") {find("desk_spot_auto")!=null}
        close("desk_spot_auto");close("plan_header")
        plan.newShot()
        check(plan.count()==0 && plan.note(0).isEmpty() && plan.group(0).key=="spot" && plan.number==2)
    }
}
internal fun checkFinder(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    withHub(false) {
        val main=DevelopUgandaCameraPage.MAIN
        click("home_find_switch")
        click("finder_next");click("finder_back")
        ui { (find("finder_query") as EditText).setText("histogram") }
        click("finder_pin_frame_check_hist")
        deskShot("Find")
        ui { (find("finder_query") as EditText).setText("") }
        click("finder_filter_3")
        check(ui{ (find("finder_total") as TextView).text.endsWith("of 6") })
        deskShot("Pinned")
        close("finder_query")
        val frame=FrameCheck.cameraStyle(app,main)
        click("desk_switch_frame_check")
        check(FrameCheck.cameraStyle(app,main)==frame.copy(histogram=!frame.histogram))
        click("home_mode_LIVE")
        val bank=CameraSwitches(app,DevelopUgandaCameraPage.LIVE)
        check(bank.homeFlag(bank.groups.first { it.key=="frame_check" }).id=="zones")
        click("home_mode_MAIN")
        click("home_find_switch")
        ui { (find("finder_query") as EditText).setText("zznomatch") }
        click("finder_clear")
        click("finder_filter_2")
        check(ui { (find("finder_total") as TextView).text.toString()!="No matches" })
        click("finder_filter_3")
        click("finder_pin_frame_check_hist")
        close("finder_query")
        val original=FrameCheck.cameraStyle(app,main)
        click("desk_switch_frame_check")
        check(FrameCheck.cameraStyle(app,main)==original.copy(zones=!original.zones))
    }
}
internal fun checkLooks(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    withHub(true) {
        val main=DevelopUgandaCameraPage.MAIN
        val live=DevelopUgandaCameraPage.LIVE
        val custom=ClarityStyle(uhd=true,boost=41,zoom=6,x=7,y=9,richer=false)
        WorkflowSetup.prefs(app).edit().putString(Clarity.key(live),custom.encode()).apply()
        click("home_recipes");click("looks_5")
        deskShot("Shadows")
        close("looks_chart")
        check(Clarity.cameraStyle(app,main)==ClarityStyle())
        click("home_recipes");click("looks_6")
        ui { (find("looks_amount") as SeekBar).progress=62 }
        deskShot("Signs")
        click("looks_to_LIVE")
        click("looks_apply")
        ui {
            val w=android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
            val ok=w.firstNotNullOfOrNull { it.findViewById<Button>(android.R.id.button1) }
            check(requireNotNull(ok).performClick())
        }
        waitFor("look applied") { find("looks_chart")==null }
        val expected=ClarityStyle().preset(6).copy(colourStrength=62)
        check(Clarity.cameraStyle(app,main)==expected)
        check(Clarity.cameraStyle(app,live)==ClarityLooks.transfer(expected,custom))
        check(Clarity.cameraStyle(app,DevelopUgandaCameraPage.INTERVIEW)==ClarityStyle())
        click("home_recipes");click("looks_restore");click("looks_apply")
        check(Clarity.cameraStyle(app,main)==ClarityStyle())
    }
}
internal fun checkShadowCleanupAndFiles() {
    val image=Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888)
    image.eraseColor(Color.rgb(52,52,52))
    image.setPixel(4,5,Color.rgb(78,44,52))
    image.setPixel(8,8,Color.rgb(170,15,52))
    image.setPixel(14,14,Color.rgb(239,222,221))
    val s=ClarityStyle(zoom=1,sharpen=false,smooth=false,colourClean=true,colourStrength=90)
    val adjusted=ClarityImage.sample(image,s).adjusted
    check(abs(Color.red(adjusted.getPixel(4,5))-52)<6)
    check(adjusted.getPixel(8,8)==image.getPixel(8,8))
    check(adjusted.getPixel(14,14)==image.getPixel(14,14))
    check(image.getPixel(4,5)==Color.rgb(78,44,52))
    check(ClarityImage.sample(image,s.copy(colourClean=false)).adjusted.sameAs(image))
    for(i in ClarityStyle.names.indices)check(ClarityStyle.decode(s.preset(i).encode())==s.preset(i))
    val look=InterfaceSkin().apply {pick(InterfaceSkin.Finish.COPPER);spec.put("spectrum",false).put("nodes","Keys").put("run.MAIN.note.1","PRIVATE")}
    val data=LookFiles.encode(look)
    check(!data.contains("PRIVATE"))
    val result=LookFiles.parse(data)
    check(result.finish==look.finish && result.string("nodes","")=="Keys" && !result.flag("spectrum"))
    check(runCatching { LookFiles.parse("not a look") }.isFailure)
    check(runCatching { LookFiles.parse("x".repeat(20_000)) }.isFailure)
    look.spec.put("tone.2",look.panel)
    check(runCatching { LookFiles.parse(LookFiles.encode(look)) }.isFailure)
}
internal fun checkStars(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    withHub(true) {
        click("desk_tools")
        click("directory_star_1")
        click("directory_Tracking");click("directory_star_5")
        click("directory_Capture");click("directory_star_11")
        click("directory_Stars")
        ui { for(i in listOf(1,5,11))check(find("directory_open_$i")?.isClickable==true) }
        deskShot("Stars")
        click("directory_star_1")
        ui {check(find("directory_open_1")==null && find("directory_open_5")!=null)}
        close("directory_Stars")
        click("home_interface")
        click("ui_tab_5")
        ui { check(find("ui_export")?.isClickable==true && find("ui_import")?.isClickable==true) }
        deskShot("Transfer")
        close("ui_sample")
    }
}
