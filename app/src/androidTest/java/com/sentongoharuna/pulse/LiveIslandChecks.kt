package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View

/** Real camera activities and their existing controls, using the normal Android touch path. */
internal fun liveIslandChecks(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val main=DevelopUgandaCameraPage.MAIN
        val prefs=WorkflowSetup.prefs(app)
        val shared=IslandOptions(prefs,null)
        val local=IslandOptions(prefs,main)
        val live=IslandOptions(prefs,DevelopUgandaCameraPage.LIVE)
        val old=prefs.all.filterKeys{it.startsWith("is17.")}
        fun shot(id:String){
            SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"Island17"+id+suffix)
        }
        try{
            shared.restore()
            val bitmap=android.graphics.Bitmap.createBitmap(48,48,android.graphics.Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.BLACK)
            val dark=IslandAnalysis.read(bitmap)
            check(dark.covered && dark.detail==0 && dark.clipped=="Deep shadows")
            bitmap.eraseColor(android.graphics.Color.WHITE)
            check(IslandAnalysis.read(bitmap).clipped=="Bright highlights")
            bitmap.eraseColor(android.graphics.Color.GRAY)
            check(IslandAnalysis.read(bitmap).lowContrast)
            for(i in 0 until 48 step 4)for(j in 0 until 48)bitmap.setPixel(i,j,android.graphics.Color.BLACK)
            check(IslandAnalysis.read(bitmap).detail>60);bitmap.recycle()
            val sound=IslandAudio()
            check(sound.sample(1.0,0L)==null && sound.sample(1.0,300L)=="Clipping risk")
            for(i in 1..4)sound.sample(.0,1000L*i)
            check(sound.sample(.0,5000L)=="Check silence" && sound.sample(null,5100L)==null)
            for(i in 1..3)sound.sample(.4,10000L+i*1000)
            check(sound.sample(.4,14000L)=="Loud background?")
            check(IslandMarks.spoken(listOf(900L to "Mark",1150L to "moment!",3000L to "mark",6000L to "moment"))==listOf(900L))
            val job=IslandActivityCentre.begin("Test export",main)
            check("Test export" in IslandActivityCentre.lines(main,shared,emptyList()))
            IslandActivityCentre.end(job,"Test completed")
            check("Test completed" in IslandActivityCentre.lines(main,shared,emptyList()))
            shared.choose("completed",false)
            check("Test completed" !in IslandActivityCentre.lines(main,shared,emptyList()))
            IslandActivityCentre.dismiss(job)
            shared.restore()
            for(p in DevelopUgandaCameraPage.entries)IslandOptions(prefs,p).restore()
            check(!local.on("voice") && !local.on("voiceMarks"))
            check(IslandOptions.stages.values.flatten().map{it.first}.distinct().size>=40)
            for((_,switches) in IslandOptions.stages)for((id,_) in switches){
                val default=live.on(id)
                local.choose(id,!default)
                check(local.on(id)!=default && live.on(id)==default)
            }
            local.restore()
            shared.choose("audio",false);check(!live.on("audio") && !local.on("audio"))
            local.choose("audio",true);check(local.on("audio") && !live.on("audio"))
            local.restore();check(!local.on("audio"))
            shared.restore();check(local.on("audio"))
            cameraEntryChecks(suffix)
            val setup=start(CameraIslandActivity::class.java){putExtra("tab15",4);putExtra("camera15","MAIN")}
            try{
                waitFor("Live UI setup"){setup.hasWindowFocus() && find("is17_enabled")!=null}
                shot("Setup")
                click("is17_enabled");check(!local.on("enabled") && live.on("enabled"))
                click("is17_enabled")
                click("is17_action");check(local.index("action",IslandOptions.actions.size)==1)
                click("is17_position");check(local.index("position",4)==1)
                click("is15_cam1");check(live.index("position",4)==0)
                click("is15_cam0")
                local.restore()
                for((_,switches) in IslandOptions.stages)for((id,_) in switches)check(ui{find("is17_"+id)!=null})
            }finally{finish(setup)}
            for(profile in DevelopUgandaModeProfiles.all()){
                val cam=start(profile.destination){putExtra(ModeManager.PAGE,profile.page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)}
                try{
                    val pill="is17_pill"
                    // The Interview notice can attach after the first focused frame. Close
                    // only that notice, never grant or persist consent in an automated test.
                    fun closeInterviewNotice():Boolean {
                        if(profile.page!=DevelopUgandaCameraPage.INTERVIEW)return false
                        for(window in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                            val message=window.findViewById<android.widget.TextView>(android.R.id.message)
                            if(message?.text?.startsWith("Tell the subject that they are being recorded")!=true)continue
                            val close=window.findViewById<android.widget.Button>(android.R.id.button2)
                            if(close!=null && close.text.toString().equals("CLOSE",true) && close.isShown){
                                close.performClick()
                                return true
                            }
                        }
                        return false
                    }
                    if(profile.page==DevelopUgandaCameraPage.INTERVIEW){
                        SystemClock.sleep(1000)
                        ui{closeInterviewNotice()}
                        test.waitForIdleSync()
                    }
                    waitFor("Live island on "+profile.page){
                        if(closeInterviewNotice())return@waitFor false
                        val v=cam.window.decorView.findViewWithTag<View>(pill) as? IslandMeter
                        cam.hasWindowFocus() && v!=null && v.isShown && v.width>0 && v.line.isNotEmpty()
                    }
                    SystemClock.sleep(if(profile.page==DevelopUgandaCameraPage.LIVE)6000 else 2800)
                    waitFor("Island clear of the status strip and lens controls on "+profile.page){
                        if(closeInterviewNotice())return@waitFor false
                        val decor=cam.window.decorView
                        val rect=CameraControlSpace.rect(decor,decor.findViewWithTag<View>(pill)) ?:return@waitFor false
                        val scope=decor.findViewWithTag<DevelopUgandaV255ProMonitorView>("studio_exposure_monitor")
                            ?.exposureBoundsIn(decor)
                        val bubble=CameraControlSpace.rect(decor,decor.findViewWithTag<View>("is17_bubble"))
                        val mini=CameraControlSpace.rect(decor,decor.findViewWithTag<View>("is18_mini"))
                        if(mini!=null && (android.graphics.Rect.intersects(rect,mini) ||
                            (bubble!=null && android.graphics.Rect.intersects(bubble,mini)) ||
                            (scope!=null && android.graphics.Rect.intersects(scope,mini))))return@waitFor false
                        if(scope!=null && (android.graphics.Rect.intersects(rect,scope) ||
                            (bubble!=null && android.graphics.Rect.intersects(bubble,scope))))return@waitFor false
                        cam.hasWindowFocus() && listOf("f12_status_strip","v287_main_q_button","develop_uganda_v235_live_grade_panel").none{
                            val other=CameraControlSpace.rect(decor,decor.findViewWithTag<View>(it))
                            other!=null && android.graphics.Rect.intersects(rect,other)
                        }
                    }
                    ui { check(cam.window.decorView.findViewWithTag<View>("camera_open_workflow")?.isShown == true) }
                    shot(profile.page.name)
                    val engine=ui{requireNotNull(cam.window.decorView.findViewWithTag<LiveIsland>("is17_layer")).engine}
                    check(engine.p==profile.page)
                    val running=ui{engine.mode()}
                    ui{check(requireNotNull(cam.window.decorView.findViewWithTag<View>("is17_key_picture23")).performClick())}
                    waitFor("3D dials over "+profile.page){find("pic23_camera")?.isShown==true && engine.preview.isShown}
                    shot("Picture23"+profile.page.name)
                    ui{
                        check(engine.mode()==running)
                        check(requireNotNull(cam.window.decorView.findViewWithTag<View>("live21_close")).performClick())
                    }
                    ui{
                        val button=cam.window.decorView.findViewWithTag<View>("engine20_open")
                        if(button!=null)check(button.performClick()) else check(requireNotNull(cam.window.decorView.findViewWithTag<View>("is17_key_engine20")).performClick())
                    }
                    waitFor("Engine over preview"){engine.visible && engine.list.isShown && engine.list.width>0}
                    shot("Engine"+profile.page.name)
                    if(profile.page==main){
                        for(stage in 0..4){
                            ui{engine.stage=stage;engine.show(0)}
                            shot("Engine"+EngineIndex.stages[stage])
                            for(i in EngineIndex.groups[stage]){
                                ui{
                                    check(requireNotNull(engine.list.findViewWithTag<View>("engine20_card"+i)).performClick())
                                    check(engine.n==i)
                                    val was=engine.on()
                                    if(!was && i!=56)check(requireNotNull(engine.list.findViewWithTag<View>("engine20_switch")).performClick())
                                    check(engine.list.findViewWithTag<View>("engine20_restore")!=null)
                                }
                                if(i in listOf(42,46,51,53,60,68,69,74,78))shot("Engine"+i)
                                ui{
                                    val key=Studio19.key(app,profile.page,"on"+i)
                                    if(prefs.contains(key) && i!=56)requireNotNull(engine.list.findViewWithTag<View>("engine20_restore")).performClick()
                                    engine.show(0)
                                }
                            }
                        }
                        val value=engine.on(42)
                        val other=EngineIndex.on(app,Cam19.INTERVIEW,42)
                        ui{engine.show(42);check(requireNotNull(engine.list.findViewWithTag<View>("engine20_switch")).performClick())}
                        check(value!=engine.on(42) && EngineIndex.on(app,Cam19.INTERVIEW,42)==other)
                        ui{requireNotNull(engine.list.findViewWithTag<View>("engine20_restore")).performClick()}
                        check(value==engine.on(42))
                        if(!fold){
                            val chart=java.io.File(cam.cacheDir,"engine20_chart.mp4")
                            test.context.assets.open("clarity-chart.mp4").use{ins->chart.outputStream().use{out->ins.copyTo(out)}}
                            val source=android.net.Uri.fromFile(chart)
                            try{
                                val rendered=EngineMedia.render(engine,source,EngineMedia.shadowGraph(.45,false),"TestClean",true)
                                val copy=android.net.Uri.parse(engine.read("videoOut"))
                                val measured=ClarityExport.info(app,copy)
                                check(measured.audio && measured.duration in 1900L..2100L)
                                check(EngineMedia.times(app,copy).size==EngineMedia.times(app,source).size)
                                engine.put("clip0",source.toString());engine.put("clip1",copy.toString())
                                ui{engine.show(74);requireNotNull(engine.list.findViewWithTag<View>("engine20_wipe")).performClick()}
                                waitFor("Synchronous comparison reading"){!engine.working && engine.status.text.toString().contains("Detail")}
                                shot("EngineCompare")
                                android.util.Log.i("DU_Island","Engine 60 and 74 • "+rendered+" • "+measured.duration+" ms • all frames and audio retained")
                                app.contentResolver.delete(copy,null,null)
                            }finally{
                                chart.delete();engine.put("clip0","");engine.put("clip1","");engine.put("videoOut","")
                            }
                        }
                    }
                    ui{engine.close()}
                    android.util.Log.i("DU_Island","Camera Engine "+profile.page.name+" • "+suffix+" opened and closed")
                    if(profile.page==main){
                        val desk=ui{requireNotNull(cam.window.decorView.findViewWithTag<LiveIsland>("is17_layer")).desk}
                        fun touch21(id:String){ui{check(requireNotNull(cam.window.decorView.findViewWithTag<View>(id)){id}.performClick())}}
                        val oldLevel=CameraLayout21.level(app)
                        try{
                            val original=engine.mode()
                            for(i in 0..2){
                                touch21("is17_key_level21")
                                touch21("live21_level"+i)
                                check(CameraLayout21.level(app)==i)
                                waitFor("Layout "+i+" on the original camera"){
                                    find(if(i==0)"layout21_tools" else if(i==1)"layout21_detail" else "engine20_open")?.isShown==true &&
                                        original==engine.mode() && engine.preview.isShown
                                }
                                SystemClock.sleep(550)
                                shot("Layout"+i)
                                if(i==0){
                                    touch21("layout21_tools");touch21("live21_goLight")
                                    waitFor("Basic light control"){find("live21_screen")?.isShown==true}
                                    shot("Light21");touch21("live21_close")
                                }
                                if(i==1){
                                    touch21("layout21_more");touch21("live21_goWorkflow")
                                    touch21("live21_goPrepare");touch21("live21_goEngine · Prepare")
                                    shot("Nested21")
                                    touch21("live21_engine46");check(engine.visible && engine.n==46)
                                    ui{engine.close()}
                                }
                            }
                            touch21("layout21_dials")
                            waitFor("Dials above camera"){find("live21_sheet")?.isShown==true && engine.preview.isShown}
                            shot("Dials21")
                            touch21("live21_close")
                            touch21("is17_key_adjust21")
                            touch21("live21_goIsland");touch21("live21_goIsland · Prepare")
                            val before=local.on("heat")
                            touch21("live21_flagheat")
                            check(before!=local.on("heat"))
                            touch21("live21_flagheat")
                            check(before==local.on("heat"))
                            shot("Signals21");touch21("live21_close")
                            val sample=FieldWidgets.views(app,FieldWidgetKind.CAMERA,android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
                            val demo=ui{
                                val host=android.widget.FrameLayout(cam)
                                val widget=WidgetDeck.inflate(sample,host)
                                check(widget.findViewById<View>(R.id.widget21_keys).visibility==View.VISIBLE)
                                android.app.AlertDialog.Builder(cam).setTitle("Camera shortcuts").setView(widget).setPositiveButton("Done",null).show()
                            }
                            shot("Widget21")
                            ui{demo.dismiss()}
                            waitFor("Return from widget"){cam.hasWindowFocus()}
                            android.util.Log.i("DU_Island","Three layouts share the same preview, Engine 46 opens and heat toggle restores • "+suffix)
                        }finally{ui{desk.close();CameraLayout21.choose(cam,oldLevel)}}
                        SystemClock.sleep(650)
                        fun press(action:Int,t:Long,dx:Float=0f,dy:Float=0f)=ui{
                            val v=requireNotNull(find(pill))
                            val e=MotionEvent.obtain(t,SystemClock.uptimeMillis(),action,v.width*.5f+dx,v.height*.5f+dy,0)
                            try{check(v.dispatchTouchEvent(e))}finally{e.recycle()}
                        }
                        fun slide(dx:Float,dy:Float){
                            val t=SystemClock.uptimeMillis()
                            press(MotionEvent.ACTION_DOWN,t)
                            press(MotionEvent.ACTION_MOVE,t,dx,dy)
                            press(MotionEvent.ACTION_UP,t,dx,dy)
                        }
                        val t=SystemClock.uptimeMillis()
                        press(MotionEvent.ACTION_DOWN,t)
                        waitFor("Hold opens island"){find("is17_panel")?.isShown==true}
                        press(MotionEvent.ACTION_UP,t)
                        waitFor("Expanded controls"){find("is17_key_settings")?.isShown==true}
                        check(ui{find("is17_key_review")!=null && find("is17_key_up")!=null})
                        shot("Open")
                        slide(0f,-app.px15(50).toFloat())
                        waitFor("Swipe collapses"){find("is17_panel")?.visibility==View.GONE}
                        slide(-app.px15(50).toFloat(),0f)
                        waitFor("Swipe changes reading"){(find(pill) as? IslandMeter)?.line?.startsWith("Zoom")==true}
                        ui{check(requireNotNull(find(pill)).performClick())}
                        waitFor("Tap expands"){find("is17_panel")?.isShown==true}
                        ui{check(requireNotNull(find(pill)).performClick())}
                        local.advance("timeout",4)
                        waitFor("An idle island shrinks"){(find(pill) as? IslandMeter)?.minimal==true}
                        shot("Idle")
                        ui{check(requireNotNull(find(pill)).performClick())}
                        waitFor("Expansion from minimal"){find("is17_key_pick")?.isShown==true}
                        ui{check(requireNotNull(find("is17_key_pick")).performClick())}
                        waitFor("Subject selection prompt"){(find(pill) as? IslandMeter)?.line=="Tap a detail below"}
                        local.choose("enabled",false)
                        waitFor("Disabled locally"){find(pill)?.isShown==false}
                        local.restore()
                        waitFor("Restored defaults"){find(pill)?.isShown==true}
                    }
                }finally{finish(cam)}
            }
        }finally{
            prefs.edit().apply {
                prefs.all.keys.filter{it.startsWith("is17.")}.forEach{remove(it)}
                for((key,v) in old)when(v){is Boolean->putBoolean(key,v);is Int->putInt(key,v)}
            }.commit()
        }
    }
}
