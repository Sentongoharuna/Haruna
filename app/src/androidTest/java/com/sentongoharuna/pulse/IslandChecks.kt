package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.ViewFlipper

internal fun islandPolicy(c:Context) {
    val safe=ClearBase(true,true,true,true,true,true,true,true)
    check(safe.motionPreset(ShootMode.VIDEO,1080,30)==MotionExposure.MOTION)
    check(safe.motionPreset(ShootMode.PRO_VIDEO,2160,30)==MotionExposure.BALANCED)
    check(safe.motionPreset(ShootMode.PHOTO,3000,30)==MotionExposure.BALANCED)
    check(safe.copy(motion=false).motionPreset(ShootMode.VIDEO,2160,30)==MotionExposure.BALANCED)
    check(safe.target(100,4_000_000L)==5_000_000L)
    check(safe.target(900,4_000_000L)==10_000_000L && safe.clean(900,false))
    check(!safe.clean(100,false) && !safe.copy(denoise=false).clean(1000,true))
    check(safe.look(true,true).optical && safe.look(true,true).graded)
    check(!safe.look(true,false).optical && !safe.look(false,true).active)
    val caps=ExposureCapabilities(true,true,android.util.Range(50,6400),android.util.Range(10000L,500000000L),500000000L,null,0.0)
    val plan=MotionExposure.MOTION.plan(caps,100,20_000_000L,33_333_333L,targetNs=safe.target(100,4_000_000L))
    check(plan?.shutter==5_000_000L && plan.iso==400)
    check(MotionExposure.MOTION.plan(caps,800,30_000_000L,33_333_333L,gain=GainBudget.TWO)?.shutter==15_000_000L)
    val fast=StreetDetail()
    val street=fast.target(100,8_000_000L,10_000_000L,10_000_000L)
    check(street==3_125_000L)
    val moving=fast.target(100,8_000_000L,4_000_000L,5_000_000L)
    check(moving==2_000_000L)
    val exposure=MotionExposure.MOTION.plan(caps,100,8_000_000L,33_333_333L,targetNs=moving)
    check(exposure?.shutter==2_000_000L && exposure.iso==400)
    check(fast.target(100,20_000_000L,4_000_000L,5_000_000L)==5_000_000L)
    check(fast.target(640,20_000_000L,4_000_000L,10_000_000L)==10_000_000L)
    check(fast.copy(daylight=false).target(100,8_000_000L,4_000_000L,5_000_000L)==5_000_000L)
    check(fast.copy(pan=false).target(100,8_000_000L,4_000_000L,5_000_000L)==street)
    check(fast.noise(intArrayOf(0,1,3),200,1,true)==3 && fast.noise(intArrayOf(0,1),200,1,true)==0)
    check(fast.noise(intArrayOf(0,1),600,1,true)==1 && fast.noise(intArrayOf(0,1),200,1,false)==1)
    check(StreetDetail.lost(3,6,0) && !StreetDetail.lost(3,6,1) && !StreetDetail.lost(3,4,0))
    val good=SignalLights.Sample(82,6_000_000_000L,0,false,238)
    check(good.flags(false,0).size==3 && good.flags(false,1).isEmpty())
    check(good.light(true,2).second==SignalLights.RED)
    check(good.copy(heat=4).light(false,0).second==SignalLights.RED)
    check(good.copy(free=800_000_000L).light(false,3).second==SignalLights.GOLD)
    for(page in DevelopUgandaCameraPage.entries){
        check(ModeManager.intent(c,page,ShootMode.PHOTO).getStringExtra(ModeManager.PAGE)==page.name)
        check(ModeManager.intent(c,page,ShootMode.VIDEO).getStringExtra(ModeManager.PAGE)==page.name)
    }
}

internal fun islandScreens(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        fun run(command:String)=ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(command)).use{it.readBytes()}
        val kind=if(fold)"Fold" else "Phone"
        fun shot(name:String){
            test.waitForIdleSync();SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"Island"+name+kind)
        }
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){run("wm density 266");SystemClock.sleep(600)}
        val store=WorkflowSetup.prefs(app)
        val granted=Settings.canDrawOverlays(app)
        val key=ClearBase.key(DevelopUgandaCameraPage.MAIN,"texture")
        store.edit().remove(key).remove("is15.camera").remove("is15.x").remove("is15.y").commit()
        val widget=ModeFaces.key(false)
        store.edit().remove(widget+"right").remove(widget+"lamps").remove(widget+"signal").remove(widget+"size").commit()
        val a=start(CameraIslandActivity::class.java){putExtra("camera15","MAIN")}
        try {
            waitFor("Island permission setup"){a.hasWindowFocus() && find("is15_power")!=null}
            click("is15_tab1")
            check(ClearBase.read(app,DevelopUgandaCameraPage.MAIN).texture)
            shot("Base")
            click("is15_texture")
            check(!ClearBase.read(app,DevelopUgandaCameraPage.MAIN).texture)
            click("is15_cam4");check(ClearBase.read(app,DevelopUgandaCameraPage.INTERVIEW).texture)
            click("is15_cam0");click("is15_restore")
            check(!store.contains(key))
            click("is15_motion16")
            val main=DevelopUgandaCameraPage.MAIN
            shot("Motion")
            click("is15_motion_speed")
            check(StreetDetail.read(app,main).ordinary==500)
            click("is15_motion_daylight")
            check(!StreetDetail.read(app,main).daylight && ui{find("is15_motion_speed")==null})
            for(n in 1..4){
                click("is15_cam"+n)
                check(StreetDetail.read(app,DevelopUgandaCameraPage.entries[n]).daylight)
                check(ui{find("is15_motion_speed")!=null})
            }
            click("is15_cam0");click("is15_reset16")
            check(StreetDetail.read(app,main)==StreetDetail())
            click("is15_motion_retry")
            check(ui{find("is15_motion_size")==null})
            click("is15_motion_retry")
            click("is15_motion_wide");click("is15_motion_marks")
            withChart { uri->
                ui{FrameDetail.show(a,main,uri)}
                waitFor("Five decoded samples"){find("focus16_cut4")!=null}
                val tile="focus16_tile_1_0"
                waitFor("Second sample visible in Review"){
                    val v=find(tile) ?: return@waitFor false
                    val rect=android.graphics.Rect()
                    v.isShown && v.getGlobalVisibleRect(rect) && rect.height()>=v.height*3/4 && rect.width()>0
                }
                shot("Frames")
                val point=ui{
                    val v=requireNotNull(find(tile))
                    val xy=IntArray(2)
                    v.getLocationOnScreen(xy)
                    (xy[0]+v.width/2) to (xy[1]+v.height/2)
                }
                run("input tap "+point.first+" "+point.second)
                waitFor("Clarity at selected moment and horizontal position"){
                    val loupe=find("clarity_loupe") as? ClarityLoupe
                    loupe?.result!=null && loupe.style.x==18
                }
                shot("Inspect")
                close("clarity_loupe")
                close("focus16_cut1")
            }
            click("is15_reset16")
            click("is15_tab2")
            for(n in 1..5)check(ui{find("is15_step"+n)!=null && find("is15_option"+n)!=null})
            shot("Path")
            click("is15_tab0")
            // Isolated Android emulator only. Restore the initial app-op below.
            if(!granted)run("appops set "+app.packageName+" SYSTEM_ALERT_WINDOW allow")
            waitFor("Emulator display grant"){Settings.canDrawOverlays(app)}
            // Exercise a real permission change after rendering the button.
            waitFor("Foreground setup"){a.hasWindowFocus()}
            click("is15_power")
            waitFor("Overlay window"){find("float15_header")?.isShown==true && CameraIslandService.visible}
            // The app-only capture path intentionally omits overlays. Switch to the
            // emulator home screen to exercise the actual out-of-app window.
            run("input keyevent KEYCODE_HOME")
            waitFor("Island over launcher"){!a.hasWindowFocus() && find("float15_header")?.isShown==true}
            SystemClock.sleep(850)
            shot("Compact")
            click("float15_header")
            waitFor("Floating controls"){find("float15_cam4")?.isShown==true}
            for(n in 0..4){
                click("float15_cam"+n)
                waitFor("Selected camera"){IslandDesk.page(app).ordinal==n && find("float15_video")!=null}
            }
            check(ui{find("float15_motion")?.isShown==true})
            shot("Expanded")
            val clip=java.io.File(app.cacheDir,"Music-test.wav")
            try{
                val len=16000*30
                val data=java.nio.ByteBuffer.allocate(44+len).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                data.put("RIFF".toByteArray()).putInt(len+36).put("WAVEfmt ".toByteArray()).putInt(16)
                data.putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16)
                data.put("data".toByteArray()).putInt(len)
                for(sample in 0 until len/2)data.putShort((kotlin.math.sin(sample*0.345575)*450).toInt().toShort())
                clip.writeBytes(data.array())
                IslandMusic21.replace(app,listOf(android.net.Uri.fromFile(clip)))
                waitFor("Track controls"){find("float15_play21")!=null}
                click("float15_play21")
                waitFor("Audio position advances"){(find("float15_seek21") as? android.widget.SeekBar)?.progress?.let{it>0}==true}
                click("float15_skin21")
                waitFor("Music skin"){store.getInt("is15.skin21",0)==1 && find("float15_height21")!=null}
                click("float15_height21")
                waitFor("Thinner floating bar"){find("float15_header")?.minimumHeight==app.px15(36)}
                shot("Music21")
                click("float15_play21")
                waitFor("Pause control"){(find("float15_play21") as? android.widget.TextView)?.text?.toString()=="Play"}
                android.util.Log.i("DU_Island","Floating music • WAV advanced and paused after skin and height change • "+kind)
            }finally{
                IslandMusic21.replace(app,emptyList())
                store.edit().remove("is15.skin21").remove("is15.height21").apply()
                clip.delete()
            }
            val manager=app.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            manager.appTasks.first { it.taskInfo.taskId==a.taskId }.moveToFront()
            waitFor("Back on setup"){a.hasWindowFocus()}
            click("float15_stop")
            waitFor("Stopped overlay"){!CameraIslandService.visible && find("float15_header")==null}
            click("is15_widgets")
            waitFor("Signal choices"){find("m4_face_signal")!=null}
            click("m4_face_signal")
            check(store.getInt(ModeFaces.key(false)+"signal",0)==1)
            click("m4_face_signal")
            waitFor("Battery lamp"){
                val lamp=find("m4_face_3")?.findViewById<ViewFlipper>(R.id.du_signal_right)
                lamp!=null && lamp.childCount>=1
            }
            click("m4_face_right")
            waitFor("Battery moves left"){
                val lamp=find("m4_face_3")?.findViewById<ViewFlipper>(R.id.du_signal_left)
                lamp!=null && lamp.isShown && lamp.childCount>=1
            }
            click("m4_face_right")
            waitFor("Battery moves right"){
                val lamp=find("m4_face_3")?.findViewById<ViewFlipper>(R.id.du_signal_right)
                lamp!=null && lamp.isShown && lamp.childCount>=1
            }
            click("m4_face_signal")
            click("m4_face_signal")
            click("m4_face_signal")
            waitFor("Power, storage and heat"){
                val lamp=find("m4_face_3")?.findViewById<ViewFlipper>(R.id.du_signal_right)
                lamp?.findViewById<android.widget.ImageView>(R.id.widget21_lamps)?.drawable!=null &&
                    WidgetTools21.lamps(app,SignalLights.read(app),false).size==6
            }
            shot("Signals")
            close("m4_face_signal")
        }finally{
            app.stopService(Intent(app,CameraIslandService::class.java))
            finish(a)
            if(!granted)run("appops set "+app.packageName+" SYSTEM_ALERT_WINDOW default")
        }
    }
}
