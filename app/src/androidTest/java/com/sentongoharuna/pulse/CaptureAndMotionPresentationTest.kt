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
internal fun checkCornerSensor(runner:Instrumentation,app:Context){
    val parser=CornerRows()
    val row={ i:Int -> "$i 0 820 "+List(48){(it+i).toString()}.joinToString(" ")+"\n" }
    val lines=(0..15).joinToString("") { row(it) }
    val bytes=("D\n"+lines+"Sensor configuration applied and ranging started.\r\nD\n"+row(0)+row(0)+lines+"D\n"+lines).toByteArray()
    var parsed=0
    bytes.asList().chunked(19).forEach { chunk ->
        val part=chunk.toByteArray()
        parser.bytes(part,part.size){d,h->check(d.size==16&&d[15]==820&&h[15][47]==62);parsed++}
    }
    check(parsed==1)
    val packet=java.nio.ByteBuffer.wrap(CornerUsb.configuration(30)).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    check(List(13){packet.short.toInt()}==listOf(16,1,30,10,30,48,1,0,0,1,1,4,4))
    val t=PresentationCheck(runner,app)
    t.withTool(1){camera,view->
        t.waitFor("live sensor action"){t.ui{view("du_corner_sensor_action")?.isShown==true}}
        t.ui{check(view("du_corner_sensor_action")!!.performClick())}
        fun web()=(camera.supportFragmentManager.findFragmentByTag("du_corner_sensor") as? CornerSensorDialog)?.dialog?.window?.decorView?.let { root ->
            fun find(v:View):WebView?{
                if(v is WebView)return v
                if(v is ViewGroup)for(i in 0 until v.childCount){find(v.getChildAt(i))?.let{return it}}
                return null
            }
            find(root)
        }
        fun eval(s:String):String{
            val latch=CountDownLatch(1);var answer=""
            t.ui{web()?.evaluateJavascript(s){answer=it;latch.countDown()}?:latch.countDown()}
            check(latch.await(6,TimeUnit.SECONDS));return answer
        }
        t.waitFor("sensor screen"){eval("Boolean(window.CornerUIReady)")=="true"}
        eval("document.getElementById('connect').click()")
        t.waitFor("honest missing USB"){eval("document.getElementById('detail').textContent").contains("No compatible board")}
        saveWorkflowScreenshot(runner,app,"CornerOffline")
        val fixture=runner.context.assets.open("corner/input.js").bufferedReader().use { it.readText() }
        eval(fixture)
        fun shot(name:String,state:String){
            eval("cornerBench.label()")
            check(eval("document.getElementById('status').textContent").contains(state))
            SystemClock.sleep(160);saveWorkflowScreenshot(runner,app,"Corner"+name)
        }
        eval("cornerBench.start();cornerBench.feed('wall',12)")
        shot("Wall","Mapping")
        eval("cornerBench.feed('wall',20);cornerBench.feed('background',12)")
        shot("Background","Measuring")
        eval("cornerBench.feed('background',36);cornerBench.feed('track')")
        shot("Tracking","Position estimated")
        val coord=eval("document.getElementById('position').textContent")
        eval("document.getElementById('hold').click();cornerBench.feed('track',1,-.55)")
        check(eval("document.getElementById('position').textContent")==coord)
        eval("document.getElementById('hold').click();cornerBench.feed('track',1,-.55)")
        check(eval("document.getElementById('position').textContent")!=coord)
        eval("cornerBench.feed('weak')")
        shot("Weak","Insufficient signal")
        check(eval("document.getElementById('position').textContent").contains("unresolved"))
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
