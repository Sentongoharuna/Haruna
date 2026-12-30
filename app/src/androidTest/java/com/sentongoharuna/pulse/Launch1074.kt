package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import android.view.View
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

internal data class Launch1074(val number:Int,val id:Int,val key:String,val button:PendingIntent)

internal fun await1074(label:String,timeout:Long=9000,condition:()->Boolean){
    val until=SystemClock.elapsedRealtime()+timeout
    while(!condition()){
        check(SystemClock.elapsedRealtime()<until){label}
        SystemClock.sleep(40)
    }
}

/** A foreground owner is essential on Android 15. Observe actual resumed activities,
 * including redirects for a signed-out user. Never press record, send or place a call. */
internal fun proveLaunch1074(test:Instrumentation,c:Context,entries:List<Launch1074>,dir:File,cycleCameras:Boolean=false){
    check(Build.HARDWARE in setOf("ranchu","goldfish") && Cloud84.me.isBlank())
    val output=File(dir,"launches.csv").apply{writeText("widget,key,destination,result\n")}
    val app=c.applicationContext as Application
    val seen=CopyOnWriteArrayList<Activity>()
    val callbacks=object:Application.ActivityLifecycleCallbacks{
        override fun onActivityResumed(a:Activity){if(a !is WidgetControl1071Activity)seen.add(a)}
        override fun onActivityPaused(a:Activity){}
        override fun onActivityStopped(a:Activity){}
        override fun onActivityStarted(a:Activity){}
        override fun onActivityCreated(a:Activity,state:Bundle?){}
        override fun onActivitySaveInstanceState(a:Activity,state:Bundle){}
        override fun onActivityDestroyed(a:Activity){}
    }
    // No host reset, app restart or forced collection between launches.
    val heap = File(dir,"memory.csv").apply {
        writeText("widget,key,heapBeforeBytes,heapLimitBytes\n")
    }
    val runtime = Runtime.getRuntime()
    val cameras = mutableListOf<java.lang.ref.WeakReference<Activity>>()
    var peak = 0L
    val failures=mutableListOf<String>()
    fun foreground()=test.startActivitySync(Intent(c,WidgetControl1071Activity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    // Return from the frame that owns the active Activity and the closing list
    // before sampling weak references. ART may keep the final iteration's
    // stack slots alive for the entire lifetime of a method in debug builds.
    fun openAndCloseAll() {
        var base=foreground()
        app.registerActivityLifecycleCallbacks(callbacks)
        try{
            for((index,e) in entries.withIndex()){
                val used = runtime.totalMemory() - runtime.freeMemory()
                peak = maxOf(peak, used)
                heap.appendText("${e.number},${e.key},$used,${runtime.maxMemory()}\n")
                val label="${e.number} ${e.key}"
                try{
                    if(base.isFinishing || base.isDestroyed || !base.hasWindowFocus()){
                        SystemClock.sleep(130)
                        if(!base.hasWindowFocus())base=foreground()
                    }
                    await1074("No foreground for $label"){base.hasWindowFocus()}
                    seen.clear()
                    File(dir,"step.txt").writeText(label)
                    e.button.send(base,0,null,null,null,null,ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle())
                    var os:String?=null
                    val start=SystemClock.elapsedRealtime()
                    await1074("$label no activity"){
                        if(seen.isEmpty() && SystemClock.elapsedRealtime()-start>500){
                            val pkg=test.uiAutomation.rootInActiveWindow?.packageName?.toString().orEmpty()
                            if(pkg=="com.android.settings" || pkg.contains("calendar"))os=pkg
                        }
                        seen.isNotEmpty() || os!=null
                    }
                    if(os!=null){
                        check(e.number in setOf(29,31,32,33,36)){"$label unexpected $os"}
                        test.key1074(android.view.KeyEvent.KEYCODE_BACK)
                        output.appendText("${e.number},${e.key},$os,opened\n")
                    }else{
                        val first=seen.first()
                        val dest=first.javaClass.simpleName
                        check(seen.none{it is DevelopUgandaGeneralHubActivity}){"$label opened hub"}
                        val expected=when(e.key){
                            "permissions107"->WidgetAccess107Activity::class.java
                            "studio112"->Studio112Activity::class.java
                            "networkTools"->Network104Activity::class.java
                            "licence"->Reference1074Activity::class.java
                            else->null
                        }
                        if(expected!=null)check(first.javaClass==expected){"$label expected ${expected.simpleName} got $dest"}
                        val copy=when(first){
                            is Studio112Activity->"copy"
                            is WidgetStudio104Activity,is WorldMonitor103Activity->"widget"
                            is JournalEditor111,is TileStudio106->"id"
                            else->null
                        }
                        if(copy!=null)check(first.intent.getIntExtra(copy,-1)==e.id){"$label wrong copy $dest"}
                        await1074("$label no visible tool $dest"){
                            seen.any{!it.isFinishing && !it.isDestroyed && it.window.decorView.isShown && it.window.decorView.width>0}
                        }
                        check(seen.none{it is DevelopUgandaGeneralHubActivity}){"$label redirected to hub"}
                        if (cycleCameras) {
                            check(first is DevelopUgandaCameraActivity || first is DevelopUgandaLiveActivity)
                            SystemClock.sleep(if (index < 5) 4000 else 1250)
                            check(!first.isFinishing && !first.isDestroyed)
                            if (index < 5) {
                                if (first is DevelopUgandaLiveActivity) {
                                    await1074("Live preview stream", 30000L) {
                                        first.detailPreview().previewStreamState.value ==
                                            androidx.camera.view.PreviewView.StreamState.STREAMING
                                    }
                                    SystemClock.sleep(1200)
                                }
                                val shot = requireNotNull(test.uiAutomation.takeScreenshot())
                                try {
                                    File(dir,"$dest.png").outputStream().use {
                                        check(shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
                                    }
                                } finally {
                                    shot.recycle()
                                }
                            }
                        }
                        output.appendText("${e.number},${e.key},$dest,opened\n")
                    }
                }catch(ex:Exception){
                    val msg=label+" "+ex.message
                    failures.add(msg)
                    output.appendText("${e.number},${e.key},unconfirmed,failed\n")
                    android.util.Log.e("DU1074",msg)
                }finally{
                    val closing=seen.distinct().asReversed()
                    closing.forEach { activity ->
                        if (activity is DevelopUgandaCameraActivity || activity is DevelopUgandaLiveActivity) {
                            cameras.add(java.lang.ref.WeakReference(activity))
                        }
                    }
                    test.runOnMainSync{closing.forEach{if(!it.isDestroyed && !it.isFinishing)it.finish()}}
                    // Let Android dispatch destruction and release camera surfaces
                    // before launching a new task, even when animations are off.
                    val end=SystemClock.elapsedRealtime()+2500
                    while(closing.any{!it.isDestroyed} && SystemClock.elapsedRealtime()<end)SystemClock.sleep(40)
                    seen.clear()
                }
            }
        }finally{
            app.unregisterActivityLifecycleCallbacks(callbacks)
            test.runOnMainSync{base.finish()}
        }
    }
    openAndCloseAll()
    // Test-only collection after all measurements. Give the platform time
    // to drain pending camera close callbacks before checking old screens.
    test.waitForIdleSync()
    repeat(3) {
        SystemClock.sleep(500)
        runtime.gc()
        System.runFinalization()
    }
    fun alive() = cameras.mapIndexedNotNull { i, ref -> if (ref.get() != null) i+1 else null }
    val early = alive()
    if (early.isNotEmpty()) {
        SystemClock.sleep(12000)
        runtime.gc()
        System.runFinalization()
        SystemClock.sleep(800)
        runtime.gc()
    }
    val remaining = alive()
    val idle = "Screens after initial collection $early, after cleanup $remaining"
    File(dir, "idle.txt").writeText(idle)
    android.util.Log.i("DU1074", idle)
    val retained = remaining.size
    val after = runtime.totalMemory() - runtime.freeMemory()
    val result = "launched=${entries.size} cameras=${cameras.size} retained=$retained peakBefore=$peak after=$after limit=${runtime.maxMemory()}"
    File(dir,"retention.txt").writeText(result+"\n")
    android.util.Log.i("DU1074", result)
    check(cameras.size >= (if (cycleCameras) 50 else 27) && retained == 0) { result }
    check(peak < runtime.maxMemory() * 4 / 5) { result }
    check(failures.isEmpty()){failures.take(12).joinToString(" / ")}
}
