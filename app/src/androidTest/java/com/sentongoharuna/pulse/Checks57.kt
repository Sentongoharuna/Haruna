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
            // Pin individually for repeatable screenshot timing. Verify default hide and reveal separately below.
            for(id in listOf("AF","Mode","Monitor","LUT","Q"))prefs.edit().putInt("edge62.$page.$id.time",6).commit()
            prefs.edit().putInt("edge62.$page.Lens.time",6).commit()
            val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                putExtra(ModeManager.PAGE,key);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
            }
            fun openQuick103(){
                click("cam62_Q")
                if((cam as? DevelopUgandaCameraActivity)?.mainVision101()?.quick?.covers103==true){
                    click("q14.tab2")
                    click("q14.allNow")
                }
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
                    while(!ui{!camera.studioRecording() && !feed.recording && shown("cam62_Mode")}){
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
                waitFor("$key auto fold"){shown("cam62_Mode") && shown("cam62_AF") && !shown("m4_current") && !shown("f12_status_strip")}
                // Live has a separate preview startup path. Verify the stream before
                // saving the reference shot instead of capturing an empty Surface.
                if(cam is DevelopUgandaLiveActivity){
                    waitFor("Live preview stream"){
                        cam.detailPreview().previewStreamState.value==androidx.camera.view.PreviewView.StreamState.STREAMING
                            && shown("cam62_Mode") && shown("cam62_AF")
                    }
                    Log.i("DU_DESIGN","59 LIVE "+suffix+" preview streaming")
                }
                val lenses=listOf("lens63_Zoom","lens63_Iris","lens63_Light")
                waitFor("Three lens controls in "+key){lenses.all{shown(it)}}
                shot(key+"Idle")
                ui{
                    for(key in listOf("cam62_AF","cam62_Mode","cam62_Monitor","cam62_Q")+lenses+(if(wide)listOf("cam62_LUT") else emptyList<String>())){
                        val v=requireNotNull(find(key))
                        check(v.isShown && v.width>0 && v.height>0){"Control missing on $suffix · $key"}
                        val image=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888)
                        val surface=android.graphics.Canvas(image)
                        surface.translate(-v.scrollX.toFloat(),-v.scrollY.toFloat())
                        v.draw(surface)
                        var painted=0;var lettering=0;var clear=0;var glyph=0;var rim=0;var pixels=0
                        for(y in 0 until v.height step 2)for(x in 0 until v.width step 2){
                            val color=image.getPixel(x,y)
                            pixels++
                            if(android.graphics.Color.alpha(color)==0)clear++
                            else if(android.graphics.Color.alpha(color)>90){
                                if(x<cam.px15(5) || x>=v.width-cam.px15(5))rim++
                                else if(kotlin.math.abs(y-v.height/2)<cam.px15(8) && android.graphics.Color.red(color)>195)glyph++
                            }
                            if(android.graphics.Color.alpha(color)>70){
                                painted++
                                // The camera accent can be violet, amber or red.
                                if(android.graphics.Color.alpha(color)>150 && maxOf(android.graphics.Color.red(color),android.graphics.Color.green(color),
                                        android.graphics.Color.blue(color))>175)lettering++
                            }
                        }
                        image.recycle()
                        Log.i("DU_DESIGN","59 paint "+key+" "+painted+" "+lettering)
                        Log.i("DU_DESIGN","63 transparent "+key+" clear="+clear+" total="+pixels+" rim="+rim+" text="+glyph)
                        check(clear*100>pixels*62 && rim>14 && glyph>6 && lettering>15){"Check frame or text on "+key}
                    }
                    val dock=requireNotNull(find("field58_dock") as? ViewGroup)
                    check(dock.background==null && dock.childCount==7)
                    for(i in 0 until dock.childCount){
                        val item=dock.getChildAt(i)
                        check(item.background==null && item.width>=cam.px15(48) && item.height>=cam.px15(48))
                    }
                    Log.i("DU_DESIGN","59 $key $suffix seven transparent controls")
                    val removed=listOf("camera_mode_settings","du.live.coach","power58","key60_jump","monitor58","v287_main_q_button","develop_uganda_v235_live_grade_panel")
                    check(removed.none{shown(it)}){"Legacy shortcut visible "+removed.filter{shown(it)}}
                    val top=mutableListOf("cam62_AF","cam62_Mode","cam62_Monitor","cam62_Q")
                    if(wide)top.add("cam62_LUT")
                    val coach=requireNotNull(find("cam62_Coach"))
                    check(coach.isShown && coach.width>=cam.px15(48) && coach.height>=cam.px15(48)){"Live Coach touch area on $suffix"}
                    noOverlap("is17_pill",trigger,"cam62_Coach",*(top+lenses).toTypedArray())
                    for(k in lenses){
                        val v=requireNotNull(find(k))
                        check(v.width>=cam.px15(48) && v.height>=cam.px15(48))
                    }
                    fun origin(v:View)=IntArray(2).also{v.getLocationOnScreen(it)}
                    val pill=requireNotNull(find("is17_pill"))
                    for(k in top){
                        val item=requireNotNull(find(k))
                        check(origin(item)[1]==origin(pill)[1]){"$k off top row"}
                        check(item.width>=cam.px15(48) && item.height>=cam.px15(48))
                    }
                    Log.i("DU_DESIGN","62 $key $suffix aligned controls")
                    check(!shown("m4_wheel") && !shown("m4_strip"))
                }
                if(page==Cam19.MAIN && suite.startsWith("touch")){
                    ui{check(requireNotNull(find("cam62_Coach")).performClick())}
                    waitFor("Searchable coach on Main"){Coach87.current.get()?.isShowing==true}
                    ui{
                        val dialog=requireNotNull(Coach87.current.get())
                        val decor=requireNotNull(dialog.window).decorView
                        check(decor.findViewWithTag<TextView>("topic87").text.toString()=="Steady the camera")
                        dialog.dismiss()
                    }
                    waitFor("Camera restored after help"){cam.hasWindowFocus()&&shown("cam62_Monitor")&&shown("cam62_Coach")}
                    val dock=ui{find("field58_dock") as FoldDock63}
                    val lens=ui{find("lens63_row") as Lens63}
                    fun topPosition()=IntArray(2).also{requireNotNull(find("cam62_Q")).getLocationInWindow(it)}.toList()
                    val original=ui{topPosition()}
                    ui{
                        val target=requireNotNull(find("lens63_Zoom"))
                        val x=lens.translationX
                        val y=lens.translationY
                        val start=SystemClock.uptimeMillis()
                        fun pointer(action:Int,dx:Float,dy:Float,after:Long){
                            val event=android.view.MotionEvent.obtain(start,start+after,action,40f+dx,50f+dy,0)
                            try{check(target.onTouchEvent(event))}finally{event.recycle()}
                        }
                        pointer(0,0f,0f,0L)
                        pointer(2,-x,-y*.4f,200L)
                        pointer(1,-x,-y*.4f,240L)
                        check(lens.translationX<x && lens.translationY<y && original==topPosition())
                    }
                    shot("Dragged")
                    ui{
                        val left=lens.translationX
                        lens.preview(cam.resources.displayMetrics.widthPixels-32f,cam.px15(240).toFloat())
                        check(lens.translationX>left && original==topPosition())
                        lens.reset()
                    }
                    Log.i("DU_DESIGN","63 drag, recall and fixed top row "+suffix)
                    for(n in listOf(1,2,3,4,5,0)){
                        ui{
                            prefs.edit().putInt(Field58.pref(page)+"pro59Fold",n).commit()
                            dock.requestLayout()
                        }
                        waitFor("Fold dock "+n){dock.arrangement==(if(wide)n else 0) && !dock.isLayoutRequested}
                        ui{
                            val rects=(0 until dock.childCount).map{Rect().also{r->check(dock.getChildAt(it).getGlobalVisibleRect(r))}}
                            for((i,rect)in rects.withIndex()){
                                check(rect.width()>=cam.px15(48) && rect.height()>=cam.px15(48))
                                check(rects.drop(i+1).none{Rect.intersects(rect,it)})
                            }
                            val mid=cam.resources.displayMetrics.widthPixels/2
                            if(wide)when(n){
                                1->check(rects.all{it.right<=mid})
                                2->check(rects.all{it.left>=mid})
                                3->check(rects.take(3).all{it.right<=mid} && rects.takeLast(4).all{it.left>=mid})
                                4->check(rects.take(5).all{it.right<=mid} && rects.takeLast(2).all{it.left>=mid})
                                5->check(rects.take(5).all{it.left>=mid} && rects.takeLast(2).all{it.right<=mid})
                                else->check(rects.first().left<mid && rects.last().right>mid)
                            }
                            Log.i("DU_DESIGN","63 dock "+n+" "+suffix+" "+rects)
                        }
                        if(wide && n!=0)shot("Dock"+n)
                    }
                    prefs.edit().putInt("edge62.$page.AF.time",1).commit()
                    waitFor("Individual auto-hide"){!shown("cam62_AF") && shown("cam62_Q")}
                    prefs.edit().putInt("edge62.$page.AF.time",6).commit()
                    ui{(find("is17_layer") as LiveIsland).reveal62()}
                    waitFor("Recall control"){shown("cam62_AF")}
                    openQuick103()
                    waitFor("QMAIN routes"){shown("q62_Settings") && shown("q62_Coach") && shown("q62_Widget")}
                    shot("Quick")
                    click("q62_Edge")
                    waitFor("Layout editor"){shown("edge62_Q.opacity")}
                    shot("Edges")
                    click("edge63_dock");ui{check(Field58.index(cam,page,"pro59Fold",6)==1)}
                    prefs.edit().remove(Field58.pref(page)+"pro59Fold").commit()
                    close("edge62_Q.opacity")
                    waitFor("Camera after customisation"){cam.hasWindowFocus()}
                    ui{dock.requestLayout()}
                    click("lens63_Zoom")
                    waitFor("Lens zoom editor"){shown("live21_sheet")}
                    ui{(find("is17_layer") as LiveIsland).desk.close()}
                    click("lens63_Light")
                    waitFor("Lens exposure editor"){shown("live21_sheet")}
                    ui{(find("is17_layer") as LiveIsland).desk.close()}
                    click("lens63_Iris")
                    waitFor("Camera aperture panel"){shown("main_aperture_done") || shown("live21_sheet")}
                    if(ui{shown("main_aperture_done")})click("main_aperture_done") else ui{(find("is17_layer") as LiveIsland).desk.close()}
                    Log.i("DU_DESIGN","63 lens editors opened "+suffix)
                    // Verify both ways into the live mixer with the old chip hidden.
                    if(wide)click("cam62_LUT") else {openQuick103();click("q62_LUT")}
                    waitFor("LUT mixer from top row"){shown("camera_open_lut_editor")}
                    ui{
                        val previous=requireNotNull(find("develop_uganda_v235_live_grade_panel"))
                        previous.visibility=View.VISIBLE
                        check(!previous.isShown){"A legacy refresh restored the old LUT control"}
                    }
                    if(wide)click("cam62_LUT") else {openQuick103();click("q62_LUT")}
                    waitFor("LUT mixer dismissed"){!shown("camera_open_lut_editor") && cam.hasWindowFocus()}
                    Log.i("DU_DESIGN","62 LUT routing and legacy suppression verified "+suffix)
                }
                // PNG encoding can take several seconds on a cold software GPU.
                // Use the operator's 15-second option for the detailed inspections.
                prefs.edit().putInt("is17.all.delay57",4).commit()
                click("cam62_AF")
                waitFor("Upper panel"){shown("f12_status_strip") && !shown("status57_handle")}
                SystemClock.sleep(500)
                ui{
                    val secondary=listOf("is17_bubble","is18_mini").filter{shown(it)}
                    noOverlap("upper57","is17_pill",*secondary.toTypedArray())
                }
                shot(key+"Status")
                click("status57_hide")
                waitFor("Fold status"){shown("cam62_AF")}
                click("cam62_Mode")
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
                val before=ui{requireNotNull(find("is17_pill")).width}
                ui{check(requireNotNull(find("is17_pill")).performLongClick())}
                waitFor("Live activities"){shown("is17_key_options57") && !shown("m4_current")}
                waitFor("Three device signals on "+key){shown("is61_channels")}
                Log.i("DU_DESIGN","61 "+key+" "+suffix+" Island signals attached")
                waitFor("Island open to safe bottom"){shown("is62_footer")}
                ui{
                    val bar=requireNotNull(find("is17_pill"))
                    val panel=requireNotNull(find("is17_panel"))
                    val footer=requireNotNull(find("is62_footer"))
                    val parent=bar.parent as View
                    check(bar.width==before && panel.width==bar.width-2*cam.px15(1))
                    check(panel.x==bar.x+cam.px15(1) && footer.width==panel.width)
                    check(footer.y+footer.height>=parent.height-cam.px15(72))
                    check(!shown("lens63_row"))
                    Log.i("DU_DESIGN","62 $key $suffix closed=$before open="+bar.width+" content="+panel.width+" height="+panel.height)
                }
                shot(key+"Live")
                click("is17_key_options57")
                click("is17_key_islands63")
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
                    waitFor("Mode "+m.name){cam.hasWindowFocus() && shown("cam62_Mode")}
                    prefs.edit().putInt("is17.all.delay57",4).commit()
                    click("cam62_Mode")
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
