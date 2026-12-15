package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.*

private fun GuideChecks.captureDesign(name:String) {
    SystemClock.sleep(440)
    saveWorkflowScreenshot(test,app,"Tactile"+name)
    android.util.Log.i("DU_DESIGN","Captured "+name)
}
internal fun checkTactileSwitches(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        // Exercise the original seven per-stage faces as well as the new graphite default.
        val store=InterfaceSkin.storage(app)
        val original=listOf("current","undo").associateWith { store.getString(it,null) }
        InterfaceSkin.install(app,InterfaceSkin())
        size("1080x1920")
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            click("home_widget_studio")
            waitFor("Switch samples") { (find("try_Home")?.width ?: 0)>0 }
            fun sample(stage:String)=requireNotNull(find("try_"+stage) as? FrameLayout)
            fun control(stage:String)=(sample(stage).getChildAt(0) as QMainStateTag).control
            ui {
                check(SwitchDesign.stages.map { control(it).face }.distinct().size==7)
                val bar=control("Home")
                fun lit(right:Boolean):Boolean {
                    val copy=Bitmap.createBitmap(bar.width,bar.height,Bitmap.Config.ARGB_8888)
                    bar.draw(Canvas(copy))
                    var hits=0
                    val start=if(right)bar.width/2 else 0
                    for(x in start until start+bar.width/2)for(y in 0 until bar.height) {
                        val pixel=copy.getPixel(x,y)
                        if(if(right)Color.green(pixel)>Color.red(pixel)+50 else Color.red(pixel)>Color.green(pixel)+50)hits++
                    }
                    copy.recycle()
                    return hits>bar.width*bar.height/18
                }
                check(lit(true)) { "ON green must be exposed to the right of the knob" }
                fun gesture(dx:Float,dy:Float,cancel:Boolean=false) {
                    val target=sample("Home")
                    val time=SystemClock.uptimeMillis()
                    fun event(type:Int,step:Float) {
                        val x=target.width*.5f+(step-.5f)*dx*target.width
                        val y=target.height*.5f+step*dy*target.height
                        val e=MotionEvent.obtain(time,time+(step*100).toLong(),type,x,y,0)
                        try { target.dispatchTouchEvent(e) } finally { e.recycle() }
                    }
                    event(MotionEvent.ACTION_DOWN,0f)
                    event(MotionEvent.ACTION_MOVE,.9f)
                    event(if(cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,1f)
                }
                fun state()=sample("Home").createAccessibilityNodeInfo().isChecked
                check(state())
                gesture(.8f,0f,true);check(state())
                gesture(.03f,1f);check(state())
                gesture(.8f,0f);check(!state() && lit(false)) { "OFF was not exposed on the left" }
                gesture(-.8f,0f);check(state())
            }
            captureDesign("SwitchesPhone")
            click("design_tab_1")
            click("switch.alt")
            ui { (find("adjust_switch.speed") as SeekBar).progress=200 }
            check(SwitchDesign.speed(app)==300)
            captureDesign("Motion")
            click("design_tab_0")
            click("try_Prepare")
            captureDesign("Contrast")
            close("try_Home")
            click("home_widget_studio")
            click("design_tab_1")
            ui { check(find("switch.alt")!!.createAccessibilityNodeInfo().isChecked) }
            close("switch.alt")
        } finally {
            finish(a)
            store.edit().apply{original.forEach{(k,v)->putString(k,v)}}.commit()
            InterfaceSkin.restoreCache()
        }
    }
}

internal fun checkTactileDesk(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        android.util.Log.i("DU_DESIGN","Opening wide dashboard")
        size("1384x1536")
        ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use { it.readBytes() }
        SystemClock.sleep(500)
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            fun reading()=find("monitor_value")?.contentDescription?.toString().orEmpty()
            waitFor("Device snapshot") { reading().contains("Open details") }
            // FieldMonitor pauses off screen. The new Home controls can place it below the fold.
            waitFor("Live readings on screen") {
                val card=find("home_monitor") ?: return@waitFor false
                if(card.width==0 || card.height==0)return@waitFor false
                card.requestRectangleOnScreen(android.graphics.Rect(0,0,card.width,card.height),true)
                val visible=android.graphics.Rect()
                card.hasWindowFocus() && card.getLocalVisibleRect(visible) && visible.height()==card.height
            }
            android.util.Log.i("DU_DESIGN","Wide dashboard visible")
            click("monitor_next")
            val held=ui { reading() }
            click("monitor_prev")
            check(ui { reading()!=held })
            click("monitor_next")
            check(ui { reading()==held })
            captureDesign("Hold")
            click("monitor_refresh")
            click("monitor_play")
            waitFor("Readings rotate") { reading()!=held }
            click("monitor_prev")
            click("home_widget_studio")
            captureDesign("SwitchesFold")
            click("design_tab_2")
            click("widget.queue")
            check(!WorkflowSetup.prefs(app).getBoolean("widget.queue",true))
            captureDesign("Widgets")
            close("widget.queue")
            android.util.Log.i("DU_DESIGN","Opening path")
            click("home_shot_path")
            click("path_tab_composition")
            click("path_jump_5")
            check(WorkflowSetup.prefs(app).getInt("path.MAIN.composition.stage",0)==5)
            click("path_switch_5")
            click("path_switch_2")
            check(WorkflowSetup.prefs(app).getBoolean("path.MAIN.composition.edit",false))
            captureDesign("Route")
            close("path_jump_5")
            click("home_widget_studio")
            for(step in SwitchDesign.stages) {
                val key="try_"+step
                val original=ui { find(key)!!.createAccessibilityNodeInfo().isChecked }
                click(key)
                check(ui { find(key)!!.createAccessibilityNodeInfo().isChecked!=original })
            }
            close("try_Home")
        } finally { finish(a) }
    }
}

internal fun checkReadingWidget(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        size("1080x1920")
        SystemClock.sleep(450)
        android.util.Log.i("DU_DESIGN","Starting readiness checks")
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            waitFor("Widget host") { (find("workspace_widgets_toggle")?.width ?: 0)>0 }
            android.util.Log.i("DU_DESIGN","Binding readiness views")
            val all=FieldWidgets.views(app,FieldWidgetKind.READINESS,58)
            val single=FieldWidgets.views(app,FieldWidgetKind.READINESS,58,"battery")
            ui {
                val host=android.appwidget.AppWidgetHostView(a)
                val pages=WidgetDeck.inflate(all,host).findViewById<ViewFlipper>(R.id.widget_pages)
                check(pages.childCount==4)
                check(pages.getChildAt(0).findViewById<View>(R.id.reading_ahead).hasOnClickListeners())
                val held=WidgetDeck.inflate(single,host)
                val value=held.findViewById<ViewFlipper>(R.id.widget_pages)
                check(value.childCount==1 && value.findViewById<TextView>(R.id.reading_metric).text.startsWith("Battery"))
                check(held.findViewById<TextView>(R.id.widget_refresh).text=="Resume")
            }
            android.util.Log.i("DU_DESIGN","Verified launcher pages")
            val toggle="workspace_widgets_toggle"
            val wasOpen=ui { (find(toggle) as Button).text.startsWith("Hide") }
            if(!wasOpen)click(toggle)
            try {
                waitFor("Workspace readings") { (find("workspace_widget_READINESS")?.height ?: 0)>0 }
                ui {
                    val widget=find("workspace_widget_READINESS")!!
                    val flipper=widget.findViewById<ViewFlipper>(R.id.widget_pages)
                    val before=flipper.displayedChild
                    check(requireNotNull(flipper.currentView).findViewById<View>(R.id.reading_ahead).performClick())
                    check(flipper.displayedChild!=before && !flipper.isFlipping)
                    check(widget.findViewById<TextView>(R.id.field_widget_title).text.contains("Held"))
                    check(requireNotNull(flipper.currentView).findViewById<View>(R.id.reading_back).performClick())
                    check(flipper.displayedChild==before)
                    widget.requestRectangleOnScreen(android.graphics.Rect(0,0,widget.width,widget.height),true)
                }
                captureDesign("Workspace")
            } finally { if(!wasOpen)click(toggle) }
        } finally { finish(a) }
    }
}
