package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.*

internal fun monitor58(test:Instrumentation,app:Context,wide:Boolean)=with(GuideChecks(test,app)){
    isolated{
        val suffix=if(wide)"Fold" else "Phone"
        size(if(wide)"1800x1920" else "1080x1920")
        fun shot(k:String){
            SystemClock.sleep(400)
            saveWorkflowScreenshot(test,app,"DU58"+k+suffix)
        }
        fun shown(tag:String)=find(tag)?.let{it.isShown && it.width>0 && it.height>0}==true
        val comp=ComponentName(app,MonitorWidget58::class.java)
        check(AppWidgetManager.getInstance(app).installedProviders.any{it.provider==comp}){"Widget missing from Android"}
        check(Panel58.size(224,108)==3 && Panel58.size(224,160)==0 && Panel58.size(250,202)==1 && Panel58.size(330,290)==2)
        for(id in listOf(-501,-502))Panel58.clear(app,id)
        Panel58.advance(app,-501,"camera");Panel58.advance(app,-501,"page")
        check(Panel58.camera(app,-501)==Cam19.LIVE && Panel58.page(app,-501)==1)
        check(Panel58.camera(app,-502)==Cam19.MAIN && Panel58.page(app,-502)==0)
        Panel58.clear(app,-501)
        Panel58.advance(app,-501,"back")
        check(Panel58.page(app,-501)==9 && Panel58.page(app,-502)==0)
        Panel58.clear(app,-501)
        val sample=Field58.read(app,Cam19.MAIN)
        val good=sample.copy(shot=null,hw=SignalLights.Sample(75,9000000000L,0,false,280))
        check(SignalPanel61.light(good,false,false).ink==SignalPanel61.mint)
        check(SignalPanel61.light(good,true,false).ink==SignalPanel61.red)
        check(SignalPanel61.light(good.copy(export=22),false,true).ink==SignalPanel61.violet)
        check(SignalPanel61.light(good.copy(hw=good.hw.copy(heat=3)),false,false).ink==SignalPanel61.gold)
        check(SignalPanel61.light(good.copy(hw=good.hw.copy(free=120000L)),false,false).label=="ALERT")
        check(SignalPanel61.light(good.copy(hw=good.hw.copy(percent=8)),true,false).label=="ALERT")
        Log.i("DU_DESIGN","61 colour priority and reverse page passed")
        Log.i("DU_DESIGN","58 Android registration and independent widget choices passed")
        // Keep the shortcut pinned for the Monitor flow. The touch suites exercise automatic hiding.
        WorkflowSetup.prefs(app).edit().putInt("edge62.MAIN.Monitor.time",6).putInt("edge62.MAIN.Mode.time",6).commit()
        val monitor=test.addMonitor(FieldMonitor58Activity::class.java.name,null,false)
        val camera=start(DevelopUgandaModeProfiles.forPage(Cam19.MAIN).destination){
            putExtra(ModeManager.PAGE,"MAIN");putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            waitFor("Ready for viewfinder touch"){camera.hasWindowFocus() && shown("is17_pill")}
            ui{(find("is17_layer") as LiveIsland).reveal62()}
            waitFor("Camera monitor shortcut"){shown("cam62_Monitor") && !shown("power58") && shown("cam62_Mode")}
            shot("Finder")
            click("cam62_Monitor")
            val a=requireNotNull(test.waitForMonitorWithTimeout(monitor,18000)){"Monitor did not open from camera"}
            try{
                waitFor("Camera 62 dashboard"){shown("fm58_readings") && shown("fm58_stage_5")}
                for(i in 0..5){
                    click("fm58_stage_"+i)
                    waitFor("Selected stage "+i){find("fm58_stage_"+i)?.isSelected==true}
                    shot("Monitor"+Field58.steps[i])
                }
                click("fm58_stage_0")
                click("fm58_appearance59")
                waitFor("Appearance"){shown("fm58_cycle_pro59Size")}
                shot("Appearance")
                click("fm58_cycle_pro59Place")
                click("fm58_cycle_pro59Quick")
                click("fm58_cycle_pro59Surface")
                check(Pro59.read(app,Cam19.MAIN).let{it.edge==1 && it.quick==1 && it.surface==1})
                click("fm58_cycle_pro59Size")
                click("fm58_cycle_pro59Release")
                click("fm58_cycle_pro59Labels")
                click("fm58_option_pro59Jumps")
                check(Pro59.read(app,Cam19.MAIN).let{it.size==1 && it.release==1 && it.names==1 && !it.jumps})
                check(Pro59.read(app,Cam19.LIVE)==Pro59.Spec())
                click("fm58_reset")
                check(Pro59.read(app,Cam19.MAIN)==Pro59.Spec())
                click("fm58_scope")
                click("fm58_cycle_pro59Icon")
                check(Field58.cameras.all{Pro59.read(app,it).glyph==1})
                click("fm58_reset")
                click("fm58_scope")
                check(Field58.cameras.all{Pro59.read(app,it)==Pro59.Spec()})
                click("fm58_widget")
                waitFor("Field Monitor home"){shown("fm58_option_tiles")}
                Log.i("DU_DESIGN","59 Appearance overrides, shared settings and restore passed")
                click("fm58_option_tiles")
                check(!Field58.on(app,Cam19.MAIN,"tiles") && Field58.on(app,Cam19.LIVE,"tiles"))
                click("fm58_reset")
                check(Field58.on(app,Cam19.MAIN,"tiles"))
                click("fm58_scope")
                click("fm58_option_tiles")
                check(!Field58.on(app,Cam19.TIKTOK,"tiles"))
                click("fm58_reset")
                check(Field58.on(app,Cam19.TIKTOK,"tiles"))
                click("fm58_scope")
                Log.i("DU_DESIGN","58 six stages, overrides and shared restore passed")
                click("fm58_widget")
                waitFor("Widget preview"){shown("fm58_preview")}
                fun press(key:Int){
                    ui{
                        val tile=requireNotNull(find("fm58_preview"))
                        check(tile.findViewById<View>(key).performClick())
                    }
                }
                fun title()=find("fm58_preview")?.findViewById<TextView>(R.id.fm58_title)?.text?.toString().orEmpty()
                for(i in 0..2){
                    click("fm58_size_"+i)
                    waitFor("Widget form "+i){shown("fm58_preview") && find("fm58_size_"+i)?.isSelected==true}
                    shot("Widget"+listOf("Compact","Standard","Expanded")[i])
                    ui{
                        val tile=requireNotNull(find("fm58_preview"))
                        val keys=mutableListOf(R.id.fm61_back,R.id.fm58_camera,R.id.fm58_launch,R.id.fm58_next,R.id.fm58_refresh)
                        check(!tile.findViewById<View>(R.id.fm58_quick).isShown)
                        val rects=keys.map{id->
                            val v=tile.findViewById<View>(id)
                            val r=Rect()
                            check(v.isShown && v.getGlobalVisibleRect(r) && r.width()>=a.px15(48) && r.height()>=a.px15(48)){"Widget key $id clipped $r"}
                            r
                        }
                        for((n,r)in rects.withIndex())check(rects.drop(n+1).none{Rect.intersects(r,it)})
                        Log.i("DU_DESIGN","58 widget layout $i $rects")
                    }
                }
                fun flip(key:Int)=requireNotNull(find("fm58_preview")).findViewById<ViewFlipper>(key)
                click("fm58_option_refresh60")
                click("fm58_size_2")
                val initial=ui{
                    val lamp=flip(R.id.fm61_lamp)
                    val text=flip(R.id.fm61_reel)
                    check(lamp.childCount==2 && text.childCount>=2){"Motion disabled or readings absent"}
                    val frames=(0..1).map{(lamp.getChildAt(it) as ImageView).drawable as android.graphics.drawable.BitmapDrawable}
                    check(!frames[0].bitmap.sameAs(frames[1].bitmap))
                    check(lamp.flipInterval==790)
                    Log.i("DU_DESIGN","63 distinct digital light phases")
                    lamp.displayedChild to text.displayedChild
                }
                waitFor("Lamp alternates"){flip(R.id.fm61_lamp).displayedChild!=initial.first}
                waitFor("Reading rotates"){flip(R.id.fm61_reel).displayedChild!=initial.second}
                shot("Signals")
                click("fm58_cycle_w62_0_spectrum")
                ui{check(Field58.index(a,Cam19.MAIN,"w62_0_spectrum",4)==1)}
                shot("Ice")
                press(R.id.fm61_back)
                waitFor("Reverse to Interview"){find("fm58_preview")?.findViewById<TextView>(R.id.fm58_kicker)?.text?.startsWith("INTERVIEW")==true}
                press(R.id.fm58_next)
                click("fm58_option_pulse61");click("fm58_option_rotate61")
                ui{check(flip(R.id.fm61_lamp).childCount==1 && flip(R.id.fm61_reel).childCount==1)}
                click("fm58_widgetReset")
                if(wide){
                    ui{check(requireNotNull(find("stack61_1")).findViewById<View>(R.id.fm58_body).performClick())}
                    waitFor("Stack chooses shot plan"){find("fm58_page60_1")?.isSelected==true}
                    click("fm58_page60_0")
                }
                click("fm58_size_3")
                shot("WidgetSlim")
                ui{
                    val tile=requireNotNull(find("fm58_preview"))
                    check(!tile.findViewById<View>(R.id.fm58_base).isShown && tile.findViewById<View>(R.id.fm58_body).height>=a.px15(48))
                }
                click("fm58_size_2")
                Log.i("DU_DESIGN","61 live pulse, rotating text, static mode and slim passed")
                for(i in 1..4){
                    press(R.id.fm58_camera)
                    waitFor("Camera "+i){title().contains(Field58.names[i].uppercase(java.util.Locale.ROOT))}
                    shot("WidgetCamera"+i)
                }
                press(R.id.fm58_next);shot("WidgetPlan")
                press(R.id.fm58_next);shot("WidgetDelivery")
                for(i in 3..9){
                    press(R.id.fm58_next)
                    waitFor("Widget page "+i){
                        find("fm58_preview")?.findViewById<View>(R.id.fm58_body)?.contentDescription?.toString()?.endsWith(Field58.steps[Widget60.stages[i]])==true
                    }
                    shot("Widget"+Widget60.pages[i])
                }
                press(R.id.fm58_next)
                click("fm58_option_signals61")
                ui{check(requireNotNull(find("fm58_preview")).findViewById<View>(R.id.fm58_dial).isShown)}
                click("fm58_cycle_gauge60")
                check(Field58.index(app,Cam19.INTERVIEW,"gauge60",3)==1)
                shot("WidgetRing")
                click("fm58_cycle_gauge60")
                check(Field58.index(app,Cam19.INTERVIEW,"gauge60",3)==2)
                shot("WidgetScale")
                click("fm58_cycle_row60")
                check(Widget60.shortcuts(app,Cam19.INTERVIEW,0)==listOf(0,2,5))
                click("fm58_cycle_row60")
                check(Widget60.shortcuts(app,Cam19.INTERVIEW,0)==listOf(0,1,2))
                click("fm58_option_track60")
                check(!Field58.on(app,Cam19.INTERVIEW,"track60"))
                click("fm58_widgetReset")
                check(Field58.on(app,Cam19.INTERVIEW,"track60") && Field58.index(app,Cam19.INTERVIEW,"gauge60",3)==0)
                Log.i("DU_DESIGN","62 ten widget pages, three gauges, shortcuts and reset passed")
                press(R.id.fm58_refresh)
                waitFor("Still on Interview after refresh"){title().contains("INTERVIEW")}
                click("fm58_size_4")
                shot("WidgetDashboard")
                ui{check(requireNotNull(find("fm58_preview")).findViewById<View>(R.id.fm58_quick).isShown)}
                press(R.id.fm58_review)
                waitFor("Shortcut to Review"){find("fm58_stage_4")?.isSelected==true}
                shot("InterviewReview")
                val host=FrameLayout(a)
                ui{
                    host.setBackgroundColor(Field58.bg)
                    a.addContentView(host,FrameLayout.LayoutParams(-1,-1))
                    val mount=FrameLayout(a)
                    host.addView(mount,FrameLayout.LayoutParams((a.resources.displayMetrics.widthPixels-a.px15(32)).coerceAtMost(a.px15(456)),a.px15(278),android.view.Gravity.CENTER))
                    Panel58.workspace(a,mount)
                }
                waitFor("Workspace widget"){shown("fm58_workspace")}
                shot("Workspace")
                ui{check(requireNotNull(find("fm58_workspace")).findViewById<View>(R.id.fm58_next).performClick())}
                waitFor("Workspace data page"){find("fm58_workspace")?.findViewById<TextView>(R.id.fm58_kicker)?.text?.contains("PRODUCTION")==true}
                shot("WorkspacePlan")
                Log.i("DU_DESIGN","58 all five cameras and widget actions passed")
                // Exercise Android host inflation and reapplication for three independent live cards.
                val info=AppWidgetManager.getInstance(app).installedProviders.first{it.provider==comp}
                val cards=ArrayList<android.appwidget.AppWidgetHostView>()
                fun panels(d:Field58.Data)=listOf(0,1,3).map{Panel58.views(app,-550-it,Cam19.MAIN,it,if(it==0)1 else 3,d)}
                val inputs=panels(sample)
                // Each host has its own root namespace. Inspect the views inside that host.
                fun locate(v:View,id:Int):View?{
                    if(v.id==id)return v
                    if(v is android.view.ViewGroup){
                        for(i in 0 until v.childCount)locate(v.getChildAt(i),id)?.let{return it}
                    }
                    return null
                }
                fun rendered()=cards.size==3 && cards.all{card->
                    val lamp=locate(card,R.id.fm61_lamp) as? ViewFlipper
                    val reel=locate(card,R.id.fm61_reel) as? ViewFlipper
                    card.isShown && lamp!=null && lamp.childCount==2 && lamp.width>0 && lamp.isFlipping &&
                        reel!=null && reel.childCount>=2 && reel.height>0 && reel.isFlipping
                }
                ui{
                    host.removeAllViews()
                    val column=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
                    host.addView(column,FrameLayout.LayoutParams((a.resources.displayMetrics.widthPixels-a.px15(24)).coerceAtMost(a.px15(460)),-2,android.view.Gravity.CENTER))
                    for((i,rv)in inputs.withIndex()){
                        val card=android.appwidget.AppWidgetHostView(a)
                        cards.add(card)
                        card.setAppWidget(650+i,info)
                        column.addView(card,LinearLayout.LayoutParams(-1,a.px15(if(i==0)244 else 146)))
                        card.updateAppWidget(rv)
                    }
                }
                waitFor("Host rendered three panels"){rendered()}
                val current=Field58.read(app,Cam19.MAIN)
                val updates=panels(current)
                ui{for((card,rv)in cards.zip(updates))card.updateAppWidget(rv)}
                waitFor("Fresh data on every card"){
                    rendered() && cards.all{(locate(it,R.id.fm58_stamp) as? TextView)?.text?.toString()==current.stamp}
                }
                fun positions()=cards.map{(locate(it,R.id.fm61_reel) as ViewFlipper).displayedChild}
                val first=ui{positions()}
                shot("Host")
                waitFor("All three hosts cycle after refresh"){positions().zip(first).all{it.first!=it.second}}
                SystemClock.sleep(550)
                shot("HostCycle")
                Log.i("DU_DESIGN","61 Android host inflation and reapply passed")
            }finally{finish(a)}
        }finally{test.removeMonitor(monitor);finish(camera)}
    }
}
