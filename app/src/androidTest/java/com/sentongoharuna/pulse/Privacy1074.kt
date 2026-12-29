package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import java.io.File

internal fun Instrumentation.key1074(code:Int){
    val now=SystemClock.uptimeMillis()
    for(action in listOf(KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP)){
        check(uiAutomation.injectInputEvent(KeyEvent(now,now,action,code,0,0,
            KeyCharacterMap.VIRTUAL_KEYBOARD,0,0,InputDevice.SOURCE_KEYBOARD),true))
    }
}

/** Only the throwaway AVD in ci/actions1074.sh has this test PIN. No auth bypass. */
internal fun privacy1074(t:Instrumentation,c:Context){
    check(Build.HARDWARE in setOf("ranchu","goldfish") && c.getSystemService(KeyguardManager::class.java).isDeviceSecure)
    val manager=AppWidgetManager.getInstance(c)
    val host=AppWidgetHost(c,1074)
    val dir=File(c.filesDir,"control1071").apply{mkdirs()}
    val file=File(dir,"privacy.csv").apply{writeText("widget,hidden,staleTapBlocked,isolated,cancelled,authenticated,restored\n")}
    fun foreground()=t.startActivitySync(Intent(c,WidgetControl1071Activity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    var owner=foreground()
    fun active()=t.uiAutomation.rootInActiveWindow?.packageName?.toString()
    fun credential()=active() in setOf("com.android.systemui","com.android.settings")
    val prefs=Deck104.prefs(c)
    val catalog=WidgetChecks1071.copies(c)
    val params=Bundle().apply{
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,366)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,366)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,385)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,385)
        putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,1)
    }
    fun bind(n:Int):Int{
        val id=host.allocateAppWidgetId()
        check(manager.bindAppWidgetIdIfAllowed(id,catalog[n-1].owner,params))
        await1074("Bind $n"){Delivery1071.read(id)?.accepted==true}
        return id
    }
    fun read(id:Int,target:Int,shot:String?=null,click:Boolean=false,privacy:Boolean=false){
        var ready=false
        await1074("No ${c.resources.getResourceEntryName(target)} on $id"){
            t.runOnMainSync{
                val v=host.createView(c,id,manager.getAppWidgetInfo(id))
                fun exact(dp:Int)=View.MeasureSpec.makeMeasureSpec(c.dp76(dp),View.MeasureSpec.EXACTLY)
                v.measure(exact(366),exact(385))
                v.layout(0,0,v.measuredWidth,v.measuredHeight)
                val btn=v.findViewById<View>(target)?:return@runOnMainSync
                if(privacy && (btn as TextView).text!="Hide now")return@runOnMainSync
                if(target==R.id.private1074){
                    check(v.findViewById<View>(R.id.scroll125)==null)
                    check(v.findViewById<TextView>(R.id.text108).text=="Communications hidden")
                    check(v.findViewById<TextView>(R.id.do108).text=="Unlock")
                }
                if(shot!=null){
                    val b=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
                    v.draw(Canvas(b))
                    File(dir,"$shot.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
                    b.recycle()
                }
                if(click)check(btn.performClick())
                ready=true
            }
            ready
        }
    }
    try{
        for(n in listOf(15,17,18,31)){
            val id=bind(n)
            val other=bind(n)
            File(dir,"step.txt").writeText("Privacy $n")
            val stale=Page108.key(c,id,"go","shield")
            stale.send()
            read(id,R.id.do108,"$n-before",true,true)
            await1074("Hide $n"){Contact110.sealed(c,id)}
            read(id,R.id.private1074,"$n-private")
            val previous=Delivery1071.read(id)
            stale.send()
            Deck104.update(c,id)
            await1074("Refresh $n"){Delivery1071.read(id)!==previous}
            check(!prefs.contains("inside$id") && !Contact110.sealed(c,other))
            read(other,R.id.pages1072)
            fun prompt():Activity{
                if(!owner.hasWindowFocus())owner=foreground()
                await1074("Foreground $n"){owner.hasWindowFocus()}
                val monitor=t.addMonitor(Unlock110Activity::class.java.name,null,false)
                val auth=try{
                    read(id,R.id.private1074,click=true)
                    requireNotNull(t.waitForMonitorWithTimeout(monitor,8000)){"No unlock activity $n"}
                }finally{t.removeMonitor(monitor)}
                await1074("No system PIN for $n"){credential()}
                SystemClock.sleep(950)
                return auth
            }
            val cancel=prompt()
            // Back can dismiss just the IME. Only send the next Back if Android
            // still owns the prompt. The launcher may resume instead of our host.
            for(attempt in 1..3){
                if(cancel.isDestroyed || cancel.isFinishing || !credential())break
                t.key1074(KeyEvent.KEYCODE_BACK)
                SystemClock.sleep(750)
            }
            await1074("Cancel $n focus=${active()}"){cancel.isDestroyed || cancel.isFinishing}
            check(Contact110.sealed(c,id))
            read(id,R.id.private1074)
            val unlock=prompt()
            check(credential())
            for(digit in "7391"){
                t.key1074(KeyEvent.KEYCODE_0+digit.digitToInt())
                SystemClock.sleep(125)
            }
            t.key1074(KeyEvent.KEYCODE_ENTER)
            SystemClock.sleep(1000)
            await1074("Restore $n focus=${active()} finishing=${unlock.isFinishing}"){!Contact110.sealed(c,id)}
            read(id,R.id.pages1072,"$n-restored")
            check(!prefs.contains("inside$id") && !Contact110.sealed(c,other))
            file.appendText("$n,ok,ok,ok,ok,ok,ok\n")
            host.deleteAppWidgetId(id)
            host.deleteAppWidgetId(other)
        }
    }finally{
        host.deleteHost()
        t.runOnMainSync{owner.finish()}
    }
}
