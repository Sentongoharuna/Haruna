package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import android.view.MotionEvent

internal fun checkInterface(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)) {
    inStudio {
        val store=InterfaceSkin.storage(app)
        val old=listOf("current","undo","slot.1","slot.1.name").associateWith { store.getString(it,null) }
        fun shot(name:String) {
            test.waitForIdleSync();SystemClock.sleep(430)
            saveWorkflowScreenshot(test,app,"Interface"+name)
        }
        try {
            for(style in InterfaceSkin.Finish.entries) {
                val skin=InterfaceSkin().apply { pick(style) }
                check(skin.contrast()>=4.5) {style.label}
                skin.spec.put("tone.2",skin.panel)
                check(skin.contrast()<4.5)
            }
            size(if(fold)"1384x1536" else "1080x1920")
            if(fold) {
                ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use { it.readBytes() }
                SystemClock.sleep(500)
            }
            InterfaceSkin.install(app,InterfaceSkin())
            val a=start(DevelopUgandaGeneralHubActivity::class.java)
            try {
                waitFor("Interface Studio shortcut") { (find("home_interface")?.width ?: 0)>0 }
                click("home_interface")
                click("ui_look_COPPER")
                ui { check(find("ui_apply")?.isEnabled==true) }
                if(!fold) {
                    shot("Looks")
                    click("ui_tone.2")
                    click("swatch_21323C")
                    ui {
                        val input=requireNotNull(find("ui_color_input"))
                        check(input.rootView.findViewById<Button>(android.R.id.button1).performClick())
                    }
                    test.waitForIdleSync()
                    ui { check(find("ui_apply")?.isEnabled==false) { "Low contrast must block Apply" } }
                    click("ui_look_COPPER")
                    ui { check(find("ui_apply")?.isEnabled==true) }
                    click("ui_tab_1")
                    ui { (find("ui_fontScale") as SeekBar).progress=7 }
                    shot("Type")
                    click("ui_tab_2");shot("Controls")
                    click("ui_tab_3");shot("Home")
                    click("ui_tab_4");shot("Stages")
                    click("ui_tab_5");click("ui_save_1")
                    ui {
                        val name=find("look_name") as EditText
                        name.setText("Copper 107")
                        check(name.rootView.findViewById<Button>(android.R.id.button1).performClick())
                    }
                    waitFor("Saved style") {find("ui_load_1")?.isEnabled==true}
                    check(InterfaceSkin.read(store.getString("slot.1",null)).size==107)
                    shot("Saved")
                    click("ui_load_1")
                }
                close("ui_sample")
                check(InterfaceSkin.active(app).finish==InterfaceSkin.Finish.PLAN)
                var applied=false
                ui { InterfaceStudio(a) { applied=true }.show() }
                click(if(fold)"ui_look_COPPER" else "ui_look_PEARL")
                click("ui_apply")
                ui { check(applied) }
                InterfaceSkin.restoreCache()
                check(InterfaceSkin.active(app).finish==(if(fold)InterfaceSkin.Finish.COPPER else InterfaceSkin.Finish.PEARL))
                check(InterfaceSkin.read(store.getString("undo",null)).finish==InterfaceSkin.Finish.PLAN)
            } finally {finish(a)}
            val b=start(DevelopUgandaGeneralHubActivity::class.java)
            try {
                waitFor("Dials") { (find("knob_detail")?.width ?: 0)>0 }
                shot(if(fold)"CopperFold" else "PearlPhone")
                val main=DevelopUgandaCameraPage.MAIN
                val live=DevelopUgandaCameraPage.LIVE
                click("knob_detail");click("rack_plus")
                if(fold)shot("Dials")
                click("rack_apply")
                check(Clarity.cameraStyle(app,main).strength==66)
                click("home_mode_LIVE")
                ui {check(requireNotNull(find("knob_smooth")).performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null))}
                check(Clarity.cameraStyle(app,live).strength==65 && Clarity.cameraStyle(app,live).smoothing==31)
                check(Clarity.cameraStyle(app,main).smoothing==30)
                click("knob_rate");click("rack_minus");close("rack_value")
                check(Clarity.cameraStyle(app,live).boost==20)
                if(fold)for(mode in DevelopUgandaModeProfiles.all()) {
                    click("home_mode_"+mode.page.name)
                    fun drag(cancel:Boolean) {
                        ui {
                            val knob=requireNotNull(find("knob_rate"))
                            val t=SystemClock.uptimeMillis()
                            fun send(action:Int,frac:Float) {
                                val e=MotionEvent.obtain(t,t+(100*frac).toLong(),action,frac*knob.width,.5f*knob.height,0)
                                try { knob.dispatchTouchEvent(e) } finally { e.recycle() }
                            }
                            send(MotionEvent.ACTION_DOWN,.2f)
                            send(MotionEvent.ACTION_MOVE,.75f)
                            send(if(cancel)MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,.8f)
                        }
                    }
                    val before=DevelopUgandaModeProfiles.all().associate { it.page to Clarity.cameraStyle(app,it.page) }
                    drag(true)
                    check(Clarity.cameraStyle(app,mode.page)==before.getValue(mode.page))
                    drag(false)
                    val changed=Clarity.cameraStyle(app,mode.page)
                    check(changed.boost>before.getValue(mode.page).boost && changed.boost<=60)
                    for((other,original) in before)if(other!=mode.page)check(Clarity.cameraStyle(app,other)==original)
                }
            } finally {finish(b)}
        } finally {
            store.edit().apply { for((k,v) in old)putString(k,v) }.commit()
            InterfaceSkin.restoreCache()
        }
    }
}
