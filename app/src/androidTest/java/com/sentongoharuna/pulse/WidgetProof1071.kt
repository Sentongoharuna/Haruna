package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.io.File

/** Empty, disposable emulator only. Bind Android widget IDs, then exercise real broadcast routes. */
internal fun widgetProof1071(test:Instrumentation,c:Context,launchTools:Boolean=false,cycleCameras:Boolean=false){
    check(Build.MODEL.contains("sdk",true) || Build.HARDWARE in listOf("ranchu","goldfish"))
    val m=AppWidgetManager.getInstance(c)
    val catalog=WidgetChecks1071.copies(c)
    check(catalog.size==41 && catalog.all{it.id==0})
    val dir=File(c.filesDir,"control1071").apply{mkdirs()}
    val log=File(dir,"actions.txt").apply{writeText("")}
    val host=AppWidgetHost(c,1071)
    fun waitFor(label:String,cond:()->Boolean){
        val end=SystemClock.elapsedRealtime()+12000
        while(!cond()){
            check(SystemClock.elapsedRealtime()<end){label}
            SystemClock.sleep(65)
        }
    }
    fun save(name:String,view:View){
        val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        File(dir,"$name.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        b.recycle()
    }
    val options=Bundle().apply{
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,if(c.resources.configuration.screenWidthDp>=640)620 else 366)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,if(c.resources.configuration.screenWidthDp>=640)620 else 366)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,385)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,385)
        putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,1)
    }
    fun bind(n:Int):Int{
        val id=host.allocateAppWidgetId()
        if(n==1)Monitor125.prefs(c,id).edit().putBoolean("initialized",true).apply()
        if(n in 2..14)WorldFeeds103.prefs(c).edit().putBoolean("auto$id",false).apply()
        check(m.bindAppWidgetIdIfAllowed(id,catalog[n-1].owner,options)){"Cannot bind $n"}
        return id
    }
    fun tap(remote:RemoteViews,key:Int){
        test.runOnMainSync{
            val v=remote.apply(c,AppWidgetHostView(c))
            val button=requireNotNull(v.findViewById<View>(key)){"Missing view $key on ${remote.layoutId}"}
            check(button.performClick()){"Unbound control $key"}
        }
    }
    fun hit(r:Int,j:Int)=Ids126.hits[r][j]
    try{
        val copies=mutableMapOf<Int,Int>()
        for(n in 1..41){
            val id=bind(n)
            copies[n]=id
            waitFor("No Android delivery for $n"){Delivery1071.read(id)?.accepted==true}
            log.appendText("$n  ${catalog[n-1].name}  accepted\n")
        }
        val reports=WidgetChecks1071.scan(c)
        check(reports.size==41 && reports.all{it.copy.id>0})
        val clock=copies.getValue(32)
        val prefs=Deck104.prefs(c)
        val other=bind(32)
        fun face()=Deck104.render(c,clock,2,Deck104.style(c,clock))
        tap(face(),hit(4,1))
        waitFor("24 hour clock"){prefs.getInt("clock112.$clock",0)==2}
        check(!prefs.contains("clock112.$other"))
        tap(face(),hit(5,1))
        fun page()=prefs.getString("inside$clock","")
        waitFor("London details"){page()=="zone10711"}
        val zone=page()
        tap(face(),R.id.next108)
        waitFor("Next city"){page()=="zone10712"}
        tap(face(),R.id.prev108)
        waitFor("Previous city"){page()==zone}
        for(dest in listOf("city","units","layout")){
            Page108.key(c,clock,"go",dest).send()
            waitFor("Open $dest"){page()==dest}
        }
        tap(face(),R.id.refresh108)
        for(dest in listOf("units","city",zone)){
            tap(face(),R.id.back108)
            waitFor("Back to $dest"){page()==dest}
        }
        tap(face(),R.id.home1071)
        waitFor("Return home"){!prefs.contains("inside$clock")}
        log.appendText("Clock format, copy isolation, city selection, previous, next, nested Back, refresh, home passed\n")
        val timer=copies.getValue(35)
        val calendar=copies.getValue(36)
        fun tile(id:Int,k:Int)=Tiles106.render(c,id,k,Tiles106.read(c,id),TileSize106(366,385))
        tap(tile(timer,1),hit(1,0))
        waitFor("Start countdown"){Tiles106.read(c,timer).end>0}
        tap(tile(timer,1),hit(1,0))
        waitFor("Pause countdown"){Tiles106.read(c,timer).pause112>0}
        val paused=Tiles106.read(c,timer)
        WidgetChecks1071.home(c,timer,35)
        check(paused==Tiles106.read(c,timer))
        tap(tile(timer,1),hit(1,0))
        waitFor("Resume countdown"){Tiles106.read(c,timer).end>0}
        tap(tile(timer,1),hit(1,2))
        waitFor("Cancel countdown"){Tiles106.read(c,timer).end==0L}
        for(j in 0..2){
            tap(tile(calendar,2),hit(3,j))
            waitFor("Calendar view $j"){Tiles106.read(c,calendar).view111==j+1}
        }
        tap(tile(calendar,2),hit(3,3))
        waitFor("Agenda"){prefs.getString("inside$calendar","")=="agenda1071"}
        check(WidgetChecks1071.update(c,reports.first{it.copy.id==calendar}.copy,true))
        check(!prefs.contains("inside$calendar") && Tiles106.read(c,calendar).view111==3)
        log.appendText("Countdown start, pause, repair, resume, cancel and calendar day, week, month, agenda and repair passed\n")
        val wm=copies.getValue(1)
        tap(Monitor125(c,wm).view(),hit(0,2))
        waitFor("Monitor sections"){Monitor125(c,wm).section==Monitor125.MENU}
        val game=copies.getValue(41)
        val fruit=c.resources.getIdentifier("fr124_0","id",c.packageName)
        tap(FruitRush124.turn(c,game,-1),fruit)
        waitFor("Fruit selection"){c.duSharedPreferences("orchard124",0).getInt("selected$game",-1)==0}
        val busy=Any()
        Load104.cinema(busy,true)
        try{check(!WidgetChecks1071.update(c,reports.first().copy,true))}
        finally{Load104.cinema(busy,false)}
        check(Monitor125(c,wm).section==Monitor125.MENU)
        log.appendText("World Monitor menu, Fruit Rush selection and recording priority passed\n")
        Monitor125(c,wm).apply{press(16);draw()}
        val underTest = if (cycleCameras) copies.filterKeys { it == 24 } else copies
        provePages1072(test,c,host,underTest,dir,launchTools,cycleCameras)
        if(launchTools)return
        if(!cycleCameras && c.resources.configuration.screenWidthDp<640){
            val at=System.currentTimeMillis()
            val id=copies.getValue(17)
            val people=Device1078.Source.PEOPLE
            check(!PhoneLinks1078.enabled(c,id,17))
            check(Device1078.access(c,people)==null)
            val expected=Device1078.read(c,people,at)
            check(expected.ready){"Android address book unavailable"}
            if(!Device1078.dialer(c))check(Device1078.access(c,Device1078.Source.CALL)!=null)
            check(!Device1078.sms(c) && !Device1078.alerts(c) && !Device1078.mail(c))
            val access=test.startActivitySync(Intent(c,WidgetAccess107Activity::class.java)
                .putExtra("number",18).putExtra("id",copies.getValue(18)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try{
                SystemClock.sleep(700)
                test.runOnMainSync{save("Pages/Phone-access",access.window.decorView)}
            }finally{test.runOnMainSync{access.finish()}}
            for((n,source) in listOf(17 to people,36 to Device1078.Source.CAL,30 to Device1078.Source.USE)){
                val copy=copies.getValue(n)
                PhoneLinks1078.set(c,copy,n,true)
                try{
                    PhoneLinks1078.request(c,copy,n)
                    fun reading()=PhoneLinks1078.reading(c,copy,n,source)
                    waitFor("Provider $n did not respond"){reading().summary!="Checking…"}
                    if(n==17)check(reading().summary==expected.summary){"Contact count mismatch "+reading().summary}
                    log.appendText("Provider $n  "+reading().summary+"\n")
                    check(!PhoneLinks1078.enabled(c,copies.getValue(16),16))
                    Page108.key(c,copy,"go",source.key).send()
                    waitFor("Phone page $n"){prefs.getString("inside$copy",null)==source.key}
                    SystemClock.sleep(650)
                    test.runOnMainSync{
                        val view=host.createView(c,copy,m.getAppWidgetInfo(copy))
                        val w=c.dp76(366);val h=c.dp76(385)
                        fun exact(size:Int)=View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY)
                        view.measure(exact(w),exact(h));view.layout(0,0,w,h)
                        save("Pages/Provider-$n",view)
                    }
                    Load104.cinema(busy,true)
                    try{check(!reading().ready)}finally{Load104.cinema(busy,false)}
                }finally{
                    PhoneLinks1078.set(c,copy,n,false)
                    check(!PhoneLinks1078.reading(c,copy,n,source).ready)
                    WidgetChecks1071.home(c,copy,n)
                }
            }
        }
        val activity=test.startActivitySync(Intent(c,WidgetControl1071Activity::class.java)
            .putExtra("id",clock).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try{
            SystemClock.sleep(2300)
            test.runOnMainSync{save("Control-centre",activity.window.decorView)}
        }finally{test.runOnMainSync{activity.finish()}}
    }finally{host.deleteHost()}
}
