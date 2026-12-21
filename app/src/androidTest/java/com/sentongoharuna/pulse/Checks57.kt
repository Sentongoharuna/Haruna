package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.*
import android.graphics.Rect
import android.util.Log

internal fun islands57(test:Instrumentation,app:Context,suite:String)=with(GuideChecks(test,app)){
    isolated{
        val prefs=WorkflowSetup.prefs(app)
        val wide=suite=="touchfold"
        val suffix=if(wide)"Fold" else "Phone"
        size(if(wide)"1800x1920" else "1080x1920")
        fun shot(name:String){
            SystemClock.sleep(400)
            saveWorkflowScreenshot(test,app,"DU57"+name+suffix)
        }
        fun shown(tag:String)=find(tag)?.let{it.isShown && it.width>0 && it.height>0}==true
        fun noOverlap(vararg ids:String){
            val boxes=ids.associateWith{key->
                val v=requireNotNull(find(key)){key}
                Rect().also{check(v.isShown && v.getGlobalVisibleRect(it)){"$key is not visible"}}
            }
            for((id,l)in boxes)for((other,r)in boxes)if(id<other)check(!Rect.intersects(l,r)){"$id $l overlaps $other $r"}
            Log.i("DU_DESIGN","57 bounds $boxes")
        }
        val pages=if(suite.startsWith("touch"))DevelopUgandaCameraPage.entries.toList() else listOf(DevelopUgandaCameraPage.MAIN)
        var supported=listOf(ShootMode.VIDEO)
        for(page in pages){
            // First exercise the actual three-second default, including all five pages.
            prefs.edit().remove("is17.all.delay57").commit()
            val key=page.name
            val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                putExtra(ModeManager.PAGE,key);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
            }
            val trigger=if(page==DevelopUgandaCameraPage.LIVE)"du_live_shutter" else "gi4_professional_record_tally"
            try{
                waitFor("Opening $key"){
                    if(page==DevelopUgandaCameraPage.INTERVIEW){
                        for(w in WindowInspector.getGlobalWindowViews()){
                            val msg=w.findViewById<TextView>(android.R.id.message)
                            if(msg?.text?.startsWith("Tell the subject")!=true)continue
                            val close=w.findViewById<Button>(android.R.id.button2)
                            if(close?.isShown==true && close.text.toString().equals("Close",true))close.performClick()
                            return@waitFor false
                        }
                    }
                    cam.hasWindowFocus() && shown("is17_pill") && shown(trigger)
                }
                if(suite=="record57"){
                    val camera=cam as DevelopUgandaCameraActivity
                    val feed=IslandFeed.forHost(cam)
                    // Exposure can arrive before CameraX marks the preview as streaming.
                    waitFor("Camera ready"){camera.mainApertureState().ready && camera.exposureControl.fresh!=null && find(trigger)?.isEnabled==true}
                    ui{camera.pressStudioRecord()}
                    waitFor("Confirmed recording"){camera.studioRecording() && feed.recording && feed.duration>1300 && !shown("mode57_handle") && !shown("m4_current") && !shown("monitor58") && !shown("power58")}
                    ui{noOverlap("is17_pill",trigger);check(!shown("m4_strip"))}
                    // Stop before compressing the full-resolution frame. Competing
                    // with the video encoder here was extending the emulator take.
                    val captured=requireNotNull(test.uiAutomation.takeScreenshot())
                    ui{check(find(trigger)?.isEnabled==true);camera.pressStudioRecord()}
                    saveCommittedFrame57(app,"DU57RecordingPhone",captured)
                    val end=SystemClock.elapsedRealtime()+120000L
                    while(!ui{!camera.studioRecording() && !feed.recording && shown("mode57_handle")}){
                        check(SystemClock.elapsedRealtime()<end){"Stop did not restore camera controls"}
                        SystemClock.sleep(240)
                    }
                    shot("AfterStop")
                    while(!ui{feed.event?.saved!=null || VideoReport.lastUri(cam,page)!=null}){
                        check(SystemClock.elapsedRealtime()<end){"Video not saved after Stop"}
                        SystemClock.sleep(240)
                    }
                    Log.i("DU_DESIGN","57 saved main recording after Stop")
                    continue
                }
                if(page==DevelopUgandaCameraPage.MAIN)shot("Start")
                waitFor("$key auto fold"){shown("mode57_handle") && shown("status57_handle") && !shown("m4_current") && !shown("f12_status_strip")}
                // Live has a separate preview startup path. Verify the stream before
                // saving the reference shot instead of capturing an empty Surface.
                if(cam is DevelopUgandaLiveActivity){
                    waitFor("Live preview stream"){
                        cam.detailPreview().previewStreamState.value==androidx.camera.view.PreviewView.StreamState.STREAMING
                            && shown("mode57_handle") && shown("status57_handle")
                    }
                    Log.i("DU_DESIGN","59 LIVE "+suffix+" preview streaming")
                }
                shot(key+"Idle")
                ui{
                    for(key in listOf("power58","mode57_handle","monitor58","camera_mode_settings")){
                        val v=requireNotNull(find(key))
                        check(v.isShown && v.width>0 && v.height>0)
                        val image=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888)
                        val surface=android.graphics.Canvas(image)
                        surface.translate(-v.scrollX.toFloat(),-v.scrollY.toFloat())
                        v.draw(surface)
                        var painted=0;var lettering=0
                        for(y in 0 until v.height step 2)for(x in 0 until v.width step 2){
                            val color=image.getPixel(x,y)
                            if(android.graphics.Color.alpha(color)>120){
                                painted++
                                // The camera accent can be violet, amber or red.
                                if(maxOf(android.graphics.Color.red(color),android.graphics.Color.green(color),
                                        android.graphics.Color.blue(color))>175)lettering++
                            }
                        }
                        image.recycle()
                        Log.i("DU_DESIGN","59 paint "+key+" "+painted+" "+lettering)
                        check(painted>80 && lettering>4){"Missing label "+key}
                    }
                    val dock=requireNotNull(find("field58_dock") as? ViewGroup)
                    check(dock.background==null && dock.childCount==6)
                    for(i in 0 until 6){
                        val item=dock.getChildAt(i)
                        check(item.background==null && item.width>=cam.px15(48) && item.height>=cam.px15(48))
                    }
                    Log.i("DU_DESIGN","59 $key $suffix six transparent controls")
                    val top=listOf("camera_mode_settings","v287_main_q_button","develop_uganda_v235_live_grade_panel").filter{shown(it)}
                    noOverlap("status57_handle","power58","mode57_handle","monitor58","key60_jump","is17_pill",trigger,*top.toTypedArray())
                    val tray=find("tray58") as EdgeTray60
                    check(tray.docked)
                    for(k in listOf("power58","mode57_handle","monitor58","key60_jump")){
                        val item=requireNotNull(find(k))
                        check(item.left==0 || item.right==tray.width){"Not on edge: $k"}
                        check(item.width>=cam.px15(48) && item.height>=cam.px15(48))
                    }
                    Log.i("DU_DESIGN","60 $key $suffix four edge controls")
                    check(!shown("m4_wheel") && !shown("m4_strip"))
                }
                // PNG encoding can take several seconds on a cold software GPU.
                // Use the operator's 15-second option for the detailed inspections.
                prefs.edit().putInt("is17.all.delay57",4).commit()
                click("status57_handle")
                waitFor("Upper panel"){shown("f12_status_strip") && !shown("status57_handle")}
                SystemClock.sleep(500)
                ui{
                    val secondary=listOf("is17_bubble","is18_mini").filter{shown(it)}
                    noOverlap("upper57","is17_pill",*secondary.toTypedArray())
                }
                shot(key+"Status")
                click("status57_hide")
                waitFor("Fold status"){shown("status57_handle")}
                click("mode57_handle")
                waitFor("Shooting modes"){shown("m4_strip") && shown("m4_current") && shown("m4_pick_VIDEO")}
                ui{
                    val dial=find("m4_console") as ShootingDial
                    supported=dial.choices21()
                    check(supported.all{find("m4_pick_"+it.name)!=null})
                    check(supported.contains(ShootMode.VIDEO))
                    Log.i("DU_DESIGN","57 $key $suffix available $supported")
                }
                SystemClock.sleep(360)
                ui{noOverlap("m4_strip","m4_current",trigger,"is17_pill")}
                shot(key+"Modes")
                if(suite=="modes57")continue
                click("m4_current")
                waitFor("Close rail"){!shown("m4_strip")}
                ui{check(requireNotNull(find("is17_pill")).performLongClick())}
                waitFor("Live activities"){shown("is17_key_options57") && !shown("m4_current")}
                waitFor("Three device signals on "+key){shown("is61_channels")}
                Log.i("DU_DESIGN","61 "+key+" "+suffix+" Island signals attached")
                shot(key+"Live")
                click("is17_key_options57")
                waitFor("Customise"){shown("du57_upper57")}
                if(page==DevelopUgandaCameraPage.MAIN){
                    for(stage in ProductionPath56.stages){
                        click("du57_stage_"+stage)
                        shot("Settings"+stage)
                    }
                    click("du57_stage_Home")
                    click("du57_upper57")
                    check(IslandOptions(prefs,page).index("upper57",3)==1)
                    click("du57_restore")
                    check(IslandOptions(prefs,page).index("upper57",3)==0)
                }
                close("du57_upper57")
                waitFor("Camera restored"){cam.hasWindowFocus() && shown(trigger)}
                if(page==Cam19.MAIN && cam is DevelopUgandaCameraActivity){
                    ui{cam.revealLensKeys60(cam.studioPreview().height*.56f)}
                    SystemClock.sleep(450)
                    shot("Edge60")
                }
            }finally{finish(cam)}
        }
        if(suite=="modes57"){
            for(m in supported.filter{it!=ShootMode.VIDEO}){
                prefs.edit().remove("is17.all.delay57").commit()
                val cam=start(if(m.motion)MotionActivity::class.java else DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).destination){
                    putExtra(ModeManager.PAGE,"MAIN");putExtra(ModeManager.MODE,m.name)
                    if(m.still)putExtra(PhotoLab.EXTRA,"MAIN")else if(!m.motion)putExtra(Footage.VIDEO,true)
                }
                try{
                    waitFor("Mode "+m.name){cam.hasWindowFocus() && shown("mode57_handle")}
                    prefs.edit().putInt("is17.all.delay57",4).commit()
                    click("mode57_handle")
                    waitFor("Centre "+m.name){shown("m4_pick_"+m.name) && find("m4_pick_"+m.name)?.isSelected==true}
                    SystemClock.sleep(500)
                    ui{
                        val item=requireNotNull(find("m4_pick_"+m.name))
                        val rail=requireNotNull(find("m4_strip"))
                        val pt=IntArray(2);val start=IntArray(2);item.getLocationOnScreen(pt);rail.getLocationOnScreen(start)
                        val delta=pt[0]+item.width/2-start[0]-rail.width/2
                        check(kotlin.math.abs(delta)<cam.px15(5)){m.title+" off centre by $delta"}
                        Log.i("DU_DESIGN","57 "+m.title+" centred within $delta px")
                    }
                    shot("Mode"+m.name)
                }finally{finish(cam)}
            }
        }
    }
}
