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
        check(Panel58.size(224,160)==0 && Panel58.size(250,202)==1 && Panel58.size(330,290)==2)
        for(id in listOf(-501,-502))Panel58.clear(app,id)
        Panel58.advance(app,-501,"camera");Panel58.advance(app,-501,"page")
        check(Panel58.camera(app,-501)==Cam19.LIVE && Panel58.page(app,-501)==1)
        check(Panel58.camera(app,-502)==Cam19.MAIN && Panel58.page(app,-502)==0)
        Panel58.clear(app,-501)
        Log.i("DU_DESIGN","58 Android registration and independent widget choices passed")
        val monitor=test.addMonitor(FieldMonitor58Activity::class.java.name,null,false)
        val camera=start(DevelopUgandaModeProfiles.forPage(Cam19.MAIN).destination){
            putExtra(ModeManager.PAGE,"MAIN");putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            waitFor("Camera monitor shortcut"){shown("monitor58") && shown("power58") && shown("mode57_handle")}
            shot("Finder")
            click("monitor58")
            val a=requireNotNull(test.waitForMonitorWithTimeout(monitor,18000)){"Monitor did not open from camera"}
            try{
                waitFor("Camera 60 dashboard"){shown("fm58_readings") && shown("fm58_stage_5")}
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
                        val keys=mutableListOf(R.id.fm58_camera,R.id.fm58_launch,R.id.fm58_next,R.id.fm58_refresh)
                        if(i==2)keys.addAll(listOf(R.id.fm58_prepare,R.id.fm58_direct,R.id.fm58_review))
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
                for(i in 1..4){
                    press(R.id.fm58_camera)
                    waitFor("Camera "+i){title().contains(Field58.names[i].uppercase(java.util.Locale.ROOT))}
                    shot("WidgetCamera"+i)
                }
                press(R.id.fm58_next);shot("WidgetPlan")
                press(R.id.fm58_next);shot("WidgetDelivery")
                for(i in 3..5){
                    press(R.id.fm58_next)
                    waitFor("Widget page "+i){
                        find("fm58_preview")?.findViewById<View>(R.id.fm58_body)?.contentDescription?.toString()?.endsWith(Field58.steps[Widget60.stages[i]])==true
                    }
                    shot("Widget"+Widget60.pages[i])
                }
                press(R.id.fm58_next)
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
                Log.i("DU_DESIGN","60 six widget pages, three gauges, shortcuts and reset passed")
                press(R.id.fm58_refresh)
                waitFor("Still on Interview after refresh"){title().contains("INTERVIEW")}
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
                waitFor("Workspace data page"){find("fm58_workspace")?.findViewById<TextView>(R.id.fm58_kicker)?.text?.contains("SHOT PLAN")==true}
                shot("WorkspacePlan")
                Log.i("DU_DESIGN","58 all five cameras and widget actions passed")
            }finally{finish(a)}
        }finally{test.removeMonitor(monitor);finish(camera)}
    }
}
