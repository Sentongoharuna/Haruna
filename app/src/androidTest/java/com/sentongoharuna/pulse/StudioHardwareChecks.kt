package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.SeekBar

internal fun checkHardwareArtwork(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    ui {
        val skin=InterfaceSkin()
        check(StudioHardware.on(skin))
        val bitmap=Bitmap.createBitmap(240,160,Bitmap.Config.ARGB_8888)
        val c=Canvas(bitmap)
        val pixels=IntArray(240*160)
        fun frame(body:()->Unit):Int {
            bitmap.eraseColor(Color.TRANSPARENT)
            body()
            bitmap.getPixels(pixels,0,240,0,0,240,160)
            return pixels.contentHashCode()
        }
        try{
            val head=ShutterHead(skin)
            val frames=ShutterHead.State.entries.map { mode ->
                frame {head.render(c,120f,80f,76f,mode,false,true)}
            }
            check(frames.toSet().size==5)
            check(frame{head.render(c,120f,80f,76f,ShutterHead.State.READY,true,true)}!=frames.first())
            val plate=StudioHardware.plate(skin,StudioHardware.Part.KEY,2f,22f,skin.accent)
            val copy=requireNotNull(plate.constantState).newDrawable().mutate()
            copy.setBounds(0,0,240,160)
            val enabled=android.R.attr.state_enabled
            val unique=listOf(intArrayOf(enabled),intArrayOf(enabled,android.R.attr.state_pressed),
                intArrayOf(enabled,android.R.attr.state_selected),intArrayOf(),intArrayOf(enabled,android.R.attr.state_focused))
                .map {state->frame{copy.state=state;copy.draw(c)}}
            check(unique.toSet().size==5)
            val hollow=StudioHardware.plate(skin,StudioHardware.Part.FINDER,2f,18f,skin.accent)
            hollow.setBounds(0,0,240,160)
            frame{hollow.draw(c)}
            check(bitmap.getPixel(120,80)==Color.TRANSPARENT)
            skin.spec.put("hardware",false);check(!StudioHardware.on(skin))
            skin.spec.put("hardware",true).put("relief",0);check(!StudioHardware.on(skin))
            val bar=SeekBar(app).apply{max=20;progress=7}
            StudioTracks.fit(bar)
            val knob=bar.thumb
            StudioTracks.fit(bar)
            check(knob===bar.thumb && bar.progress==7 && bar.max==20)
            bar.progress=17
            check(bar.progress==17)
        }finally{bitmap.recycle()}
    }
}

private fun GuideChecks.hardwareShot(name:String){
    test.waitForIdleSync();SystemClock.sleep(550)
    saveWorkflowScreenshot(test,app,"Stage8"+name)
}

internal fun checkHardwareHome(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio{
        val kind=if(fold)"Fold" else "Phone"
        val prefs=InterfaceSkin.storage(app)
        val before=listOf("current","undo").associateWith{prefs.getString(it,null)}
        try{
            size(if(fold)"1384x1536" else "1080x1920")
            if(fold){
                ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
                SystemClock.sleep(500)
            }
            InterfaceSkin.install(app,InterfaceSkin())
            val hub=start(DevelopUgandaGeneralHubActivity::class.java)
            try{
                waitFor("Home ready"){hub.hasWindowFocus() && (find("home_mode_MAIN")?.width ?: 0)>0}
                ui {
                    val bg= requireNotNull(find("home_mode_MAIN")).background as RippleDrawable
                    check((0 until bg.numberOfLayers).any {bg.getDrawable(it) is KeyPlate})
                }
                hardwareShot("Home"+kind)
                click("home_interface");click("ui_tab_2")
                click("ui_metal_Field")
                check(InterfaceSkin.active(app).string("pilot","Follow theme")=="Follow theme")
                hardwareShot("Controls"+kind)
                click("ui_sample")
                check(ui{find("ui_sample")?.contentDescription?.contains("PHOTO")==true})
                click("ui_metal_reset")
                close("ui_sample")
                check(InterfaceSkin.active(app).string("pilot","Follow theme")=="Follow theme")
                var applied=false
                ui{InterfaceStudio(hub){applied=true}.show()}
                click("ui_tab_2");click(if(fold)"ui_metal_Classic" else "ui_metal_Field")
                click("ui_apply")
                check(applied)
                InterfaceSkin.restoreCache()
                check(InterfaceSkin.active(app).string("pilot","")==if(fold)"Amber" else "Lime")
            }finally{finish(hub)}
            val cam=start(DevelopUgandaAllProCameraActivity::class.java){
                putExtras(ModeManager.intent(app,DevelopUgandaCameraPage.MAIN,ShootMode.PRO_VIDEO))
            } as DevelopUgandaCameraActivity
            try{
                waitFor("Ready shutter"){cam.hasWindowFocus() && cam.exposureControl.fresh?.aeHeld==true &&
                    (find("gi4_professional_record_tally")?.width ?: 0)>0}
                hardwareShot("Shutter"+kind)
                click("m4_controls")
                hardwareShot("Panel"+kind)
                click("m4_mixed")
                waitFor("Live histogram"){(find("mix_scope") as? MixedScope)?.sample!=null}
                hardwareShot("Sliders"+kind)
                click("mix_close");close("m4_exposure")
            }finally{finish(cam)}
        }finally{
            prefs.edit().apply{before.forEach{(k,v)->putString(k,v)}}.commit()
            InterfaceSkin.restoreCache()
        }
    }
}

internal fun checkHardwareModes(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    inStudio{
        size("1080x1920")
        val clip=DevelopUgandaClipQc.Result(android.net.Uri.EMPTY,true,1000L,1280,720,0,
            true,true,1000L,true,"Ready")
        for(profile in DevelopUgandaModeProfiles.all()){
            val cam=start(profile.destination)
            try{
                val id=if(profile.page==DevelopUgandaCameraPage.LIVE)"du_live_shutter" else "gi4_professional_record_tally"
                waitFor("Shutter layout in "+profile.page.name){
                    val key=cam.window.decorView.findViewWithTag<View>(id)
                    key!=null && key.isShown && key.width>0 && key.height>0
                }
                if(profile.page==DevelopUgandaCameraPage.INTERVIEW){
                    // This first-use notice may acquire focus before or after the shutter is laid out.
                    // Close it on the emulator without accepting or changing the app's saved consent.
                    fun closeNotice(){
                        for(window in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                            val message=window.findViewById<android.widget.TextView>(android.R.id.message)
                            if(message?.text?.startsWith("Tell the subject that they are being recorded")!=true)continue
                            val dismiss=window.findViewById<android.widget.Button>(android.R.id.button2)
                            check(dismiss!=null && dismiss.text.toString()=="CLOSE" && dismiss.performClick())
                            break
                        }
                    }
                    SystemClock.sleep(900)
                    ui{closeNotice()}
                    test.waitForIdleSync()
                }
                waitFor("Focused shutter window in "+profile.page.name){
                    cam.hasWindowFocus() && (find(id)?.width ?: 0)>0
                }
                waitFor("LUT below the status panel in "+profile.page.name) {
                    val host=cam.window.decorView
                    val bounds=CameraControlSpace.rect(host,host.findViewWithTag<View>("f12_status_strip"))
                    val lut=CameraControlSpace.rect(host,host.findViewWithTag<View>("develop_uganda_v235_live_grade_panel"))
                    bounds!=null && lut!=null && !android.graphics.Rect.intersects(bounds,lut)
                }
                SystemClock.sleep(2000)
                hardwareShot(profile.page.name)
                if(cam is DevelopUgandaLiveActivity) ui {
                    check(!cam.presentLiveReview("earlier-take",clip))
                    check(cam.presentLiveReview("",clip)) { "Foreground Live review did not open" }
                }
            }finally{finish(cam)}
            if(cam is DevelopUgandaLiveActivity) ui {
                // Deliver the same result after exit, as a delayed inspector would.
                check(!cam.presentLiveReview("",clip)) { "Late review reopened a closed camera" }
            }
        }
    }
}
