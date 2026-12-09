package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.TextView
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private class PresentationCheck(val runner:Instrumentation,val app:Context){
    fun <T> ui(block:()->T):T {
        var result:Result<T>?=null
        runner.runOnMainSync { result=runCatching(block) }
        return requireNotNull(result).getOrThrow()
    }
    private fun shell(s:String)=ParcelFileDescriptor.AutoCloseInputStream(runner.uiAutomation.executeShellCommand(s)).bufferedReader().use { it.readText() }
    fun waitFor(name:String, block:()->Boolean){
        val until=SystemClock.uptimeMillis()+18000
        do { if(block())return;SystemClock.sleep(100) }while(SystemClock.uptimeMillis()<until)
        error("Timed out waiting for $name")
    }
    fun withTool(num:Int, test:(DevelopUgandaCameraActivity,(String)->View?)->Unit){
        val oldSize=Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
        val oldDensity=Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
        val timeout=CameraOptionTimeout.seconds(app)
        try{
            shell("wm density 160");shell("wm size 390x870");SystemClock.sleep(450)
            CameraOptionTimeout.setSeconds(app,30)
            val cam=runner.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
            fun view(tag:String)=cam.window.decorView.findViewWithTag<View>(tag)
            try{
                waitFor("viewfinder"){ui{view("viewfinder_controls")?.isAttachedToWindow==true}}
                ui{(view("viewfinder_controls") as ViewfinderControls).openToolList()}
                waitFor("tool $num"){ui{view("numbered_tool_$num")?.isShown==true}}
                ui{check(view("numbered_tool_$num")!!.performClick())}
                test(cam,::view)
            }finally{ui{cam.finish()};runner.waitForIdleSync()}
        }finally{
            shell("wm size "+(oldSize?:"reset"));shell("wm density "+(oldDensity?:"reset"))
            CameraOptionTimeout.setSeconds(app,timeout);SystemClock.sleep(300)
        }
    }
}
internal fun checkStereoPresentation(runner:Instrumentation,app:Context){
    val t=PresentationCheck(runner,app)
    t.withTool(1){camera,view->
        t.waitFor("studio action"){t.ui{view("du_corner_studio_action")?.isShown==true}}
        t.ui{check(view("du_corner_studio_action")!!.performClick())}
        fun browser(v:View?):WebView?{
            if(v is WebView)return v
            if(v is ViewGroup)for(i in 0 until v.childCount){val candidate=browser(v.getChildAt(i));if(candidate!=null)return candidate}
            return null
        }
        fun web()=browser((camera.supportFragmentManager.findFragmentByTag("du_corner_scene") as? SpatialSceneDialog)?.dialog?.window?.decorView)
        t.waitFor("studio webview"){t.ui{web()!=null}}
        fun eval(s:String):String{
            val latch=CountDownLatch(1);var result=""
            t.ui{web()!!.evaluateJavascript(s){value->result=value;latch.countDown()}}
            check(latch.await(5,TimeUnit.SECONDS));return result
        }
        t.waitFor("example has measured points"){eval("Number(document.getElementById('capturePresentation')?.dataset.points||0)") .toIntOrNull()?.let{it>=24}==true}
        eval("el('capturePresentation').scrollIntoView({block:'center'});document.querySelectorAll('[data-lesson]')[0].click()")
        val labels=listOf("PhotoA","PhotoB","Matches","Points")
        labels.forEachIndexed{index,name->
            eval("document.querySelectorAll('[data-lesson]')[$index].click()")
            t.waitFor("active $name"){eval("document.querySelectorAll('[data-lesson]')[$index].getAttribute('aria-pressed')")=="\"true\""}
            SystemClock.sleep(160);saveWorkflowScreenshot(runner,app,"Studio$name")
        }
        var selected=-1
        val studioMovie=captureScopeSequence(runner,app,"Studio-Presentation.zip"){ elapsed->
            val index=(elapsed/2650L).toInt().coerceAtMost(3)
            if(index!=selected){
                eval("document.querySelectorAll('[data-lesson]')[$index].click();el('presentationPlay').click()")
                selected=index
            }
            val name=eval("el('presentationTitle').textContent").trim('"')
            "Architectural example" to name
        }
        check(listOf("Capture photo A","Slide sideways for photo B","Match shared features","Inspect reconstructed depth").all{it in studioMovie})
        eval("el('checkExample').click()")
        t.waitFor("measured photo pair"){eval("Boolean(importedPhotos && el('pairCheck').dataset.quality==='ready' && !report)")=="true"}
        eval("el('pairCheck').scrollIntoView({block:'center'})")
        check(eval("el('pairRegions').textContent").contains(" / 12"))
        SystemClock.sleep(180);saveWorkflowScreenshot(runner,app,"StudioPairCheck")
        eval("el('deskNext').click();el('capturePresentation').scrollIntoView({block:'center'})")
        t.waitFor("exportable worked example"){eval("Boolean(report && points.length>=24 && !el('save').disabled)")== "true"}
        t.waitFor("live build display"){eval("el('presentationKind').textContent")== "\"Example reconstruction\""}
        SystemClock.sleep(250);saveWorkflowScreenshot(runner,app,"StudioBuilt")
        fun review(stage:Int,label:String,value:Int,shot:String){
            eval("document.querySelectorAll('[data-lesson]')[$stage].click()")
            t.waitFor(label){eval("el('deskLabel').textContent")==("\""+label+"\"")}
            eval("el('deskSlider').value='$value';el('deskSlider').dispatchEvent(new Event('input'))")
            t.waitFor("selected value $value"){eval("el('deskValue').textContent").trim('"').startsWith(value.toString())}
            SystemClock.sleep(140);saveWorkflowScreenshot(runner,app,shot)
        }
        review(1,"Photo split",32,"StudioSplit")
        review(2,"Feature pair",9,"StudioLink")
        review(3,"Orbit angle",55,"StudioOrbit")
        check(eval("Boolean(report && points.length>=24 && !el('save').disabled)")=="true")
        eval("el('deskNext').click()")
        t.waitFor("full 3D inspection"){eval("el('reconstructionProcess').dataset.stage")=="\"final\""}
        // Acquire a real frame through the activity's preview bridge on the emulator.
        eval("el('live').click()")
        t.waitFor("native camera frame in Studio"){eval("Boolean(live && latestPreview && presented && previewReadings.count>0 && !left.disabled)")=="true"}
        eval("left.click();el('pairCheck').scrollIntoView({block:'center'})")
        t.waitFor("held first camera photo"){eval("Boolean(live && first && !el('pairCheck').hidden && el('pairSource').textContent==='LIVE CAMERA')")=="true"}
        SystemClock.sleep(240);saveWorkflowScreenshot(runner,app,"StudioCameraA")
        eval("stopLive()")
    }
}
internal fun checkMotionPresentation(runner:Instrumentation,app:Context){
    val t=PresentationCheck(runner,app)
    val pass=MotionPass()
    val phases=mutableSetOf<String>()
    for(at in 0L..9800L step 100L){pass.update(at,.28f);phases.add(pass.history.phase(at,"BOTH"))}
    check(phases.containsAll(listOf("Activity now","Trail fading","Frame-wide change","Scene quiet")))
    val events=MotionHistory()
    val sample=ByteArray(MotionHistory.CELLS)
    sample[27]=1;events.add(1000,sample);sample.fill(0);events.add(1300,sample)
    check(events.phase(1300,"BRIGHTER")=="Trail fading" && events.phase(1300,"DARKER")=="Scene quiet")
    events.add(5000,sample);check(events.stamps[27]<0)
    t.withTool(4){_,view->
        t.waitFor("motion action"){t.ui{view("tool04_open_history")?.isShown==true}}
        t.ui{check(view("tool04_open_history")!!.performClick())}
        fun status()=t.ui{(view("tool04_history_status") as? TextView)?.text.toString()}
        t.waitFor("motion deck"){t.ui{view("tool04_history_canvas")?.isShown==true}}
        t.ui{if(view("tool04_enable_live")!!.isEnabled) check(view("tool04_enable_live")!!.performClick())}
        t.waitFor("live event samples"){status().startsWith("Live") && t.ui{(view("tool04_event_counts") as TextView).text.contains("brighter")}}
        saveWorkflowScreenshot(runner,app,"MotionLive")
        t.ui{check(view("tool04_filter_darker")!!.performClick())}
        t.waitFor("polarity filter"){t.ui{view("tool04_filter_darker")!!.isSelected}}
        t.ui{check(view("tool04_filter_both")!!.performClick());check(view("tool04_motion_demo")!!.performClick())}
        val recorded=captureScopeSequence(runner,app,"MotionHistory-Pass.zip"){
            t.ui{(view("tool04_event_counts") as TextView).text.toString() to (view("tool04_history_status") as TextView).text.toString()}
        }
        check(listOf("Activity now","Trail fading","Frame-wide change","Scene quiet").all{it in recorded})
        t.waitFor("back to live"){status().startsWith("Live")}
        t.ui{check(view("tool04_history_done")!!.performClick())}
        t.waitFor("closed"){t.ui{view("tool04_history_canvas")==null}}
    }
}
