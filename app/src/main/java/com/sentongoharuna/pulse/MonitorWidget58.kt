package com.sentongoharuna.pulse

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import java.util.Locale
import android.view.View
import android.widget.*

class MonitorWidget58:AppWidgetProvider(){
    private fun send(c:Context,ids:IntArray,op:String){
        val pending=goAsync()
        FieldWidgets.worker.execute{
            try{
                val m=AppWidgetManager.getInstance(c)
                ids.filter{it>0 && m.getAppWidgetInfo(it)?.provider==ComponentName(c,MonitorWidget58::class.java)}.forEach{id->
                    runCatching{
                        if(op=="page"||op=="camera"||op=="back")Panel58.advance(c,id,op)
                        if(op.startsWith("pin.")){
                            val key=op.substringAfter("pin.").toIntOrNull()
                            if(key!=null && key in 0..49)Panel58.set(c,id,Field58.cameras[key/10],key%10)
                        }
                        Panel58.update(c,m,id)
                    }.onFailure{android.util.Log.e("DU58","Widget refresh",it)}
                }
            }finally{pending?.finish()}
        }
    }
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=send(c,ids,"refresh")
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle)=send(c,intArrayOf(id),"refresh")
    override fun onReceive(c:Context,i:Intent){
        val prefix=c.packageName+".panel58."
        if(i.action?.startsWith(prefix)==true){
            val op=i.action.orEmpty().removePrefix(prefix)
            send(c,intArrayOf(i.getIntExtra(if(op.startsWith("pin."))AppWidgetManager.EXTRA_APPWIDGET_ID else "id",-1)),op)
        }
        else super.onReceive(c,i)
    }
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids);ids.forEach{Panel58.clear(c,it)}}
    override fun onRestored(c:Context,old:IntArray,replaced:IntArray){
        for((x,y) in old.zip(replaced)){
            Panel58.set(c,y,Panel58.camera(c,x),Panel58.page(c,x))
            Panel58.clear(c,x)
        }
    }
}

internal object Panel58{
    private const val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    private fun prefix(id:Int)="panel58.$id."
    fun camera(c:Context,id:Int)=Field58.cameras[WorkflowSetup.prefs(c).getInt(prefix(id)+"camera",0).coerceIn(0,4)]
    fun page(c:Context,id:Int)=WorkflowSetup.prefs(c).getInt(prefix(id)+"page",0).coerceIn(0,9)
    fun set(c:Context,id:Int,cam:Cam19,n:Int){
        WorkflowSetup.prefs(c).edit().putInt(prefix(id)+"camera",cam.ordinal).putInt(prefix(id)+"page",n).apply()
    }
    fun clear(c:Context,id:Int){
        WorkflowSetup.prefs(c).edit().remove(prefix(id)+"camera").remove(prefix(id)+"page").apply()
    }
    fun advance(c:Context,id:Int,op:String){
        val cam=camera(c,id);val n=page(c,id)
        set(c,id,if(op=="camera") Field58.cameras[(cam.ordinal+1)%5] else cam,when(op){"page"->(n+1)%10;"back"->(n+9)%10;else->n})
    }
    fun pin(a:Activity,cam:Cam19=Cam19.MAIN,page:Int=0){
        val m=AppWidgetManager.getInstance(a)
        val supported=Build.VERSION.SDK_INT>=26 && m.isRequestPinAppWidgetSupported &&
            runCatching{
                // The system fills in the allocated ID. The receiver is private and verifies its provider.
                val key=cam.ordinal*10+page.coerceIn(0,9)
                val result=Intent(a,MonitorWidget58::class.java).setAction(a.packageName+".panel58.pin."+key)
                val callback=PendingIntent.getBroadcast(a,key,result,PendingIntent.FLAG_UPDATE_CURRENT or
                    (if(Build.VERSION.SDK_INT>=31)PendingIntent.FLAG_MUTABLE else 0))
                m.requestPinAppWidget(ComponentName(a,MonitorWidget58::class.java),null,callback)
            }.getOrDefault(false)
        if(!supported)Toast.makeText(a,"Hold the home screen and open Widgets → DU Camera 94.3 → Field Monitor",Toast.LENGTH_LONG).show()
    }
    private val refreshQueued=java.util.concurrent.atomic.AtomicBoolean()
    fun refresh(c:Context){
        if(!refreshQueued.compareAndSet(false,true))return
        val app=c.applicationContext
        FieldWidgets.worker.execute{
            refreshQueued.set(false)
            runCatching{
                val m=AppWidgetManager.getInstance(app)
                m.getAppWidgetIds(ComponentName(app,MonitorWidget58::class.java)).forEach{update(app,m,it)}
            }.onFailure{android.util.Log.w("DU58","Widget refresh",it)}
        }
    }
    fun size(w:Int,h:Int)=if(w>=350 && h>=335)4 else if(h in 1..159)3 else if(w>=300 && h>=274)2 else if(w>=250 && h>=202)1 else 0
    fun update(c:Context,m:AppWidgetManager,id:Int){
        val cam=camera(c,id);val n=page(c,id);val data=Field58.read(c,cam)
        fun card(s:Int)=views(c,id,cam,n,s,data)
        val remote=if(Deck104.prefs(c).contains("inside$id") || Deck104.prefs(c).getBoolean("tools126.$id",false)
            || Frame108.fixed(m.getAppWidgetOptions(id))){
            // The scrolling layout adapts to the bound size without a separate map.
            val frame=Frame108.read(c,id)
            card(size(frame.w,frame.h))
        }else if(Build.VERSION.SDK_INT>=31 && Studio112.saved(c,id)==null){
            RemoteViews(mapOf(SizeF(224f,108f) to card(3),SizeF(224f,160f) to card(0),SizeF(250f,202f) to card(1),SizeF(300f,274f) to card(2),SizeF(350f,335f) to card(4)))
        }else{
            val opts=m.getAppWidgetOptions(id)
            card(size(opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)))
        }
        try{Delivery1071.send(id){m.updateAppWidget(id,remote)}}catch(e:IllegalArgumentException){
            if(e.message?.contains("bitmap",true)==true){
                val frame=Frame108.read(c,id)
                m.post112(id){card(size(frame.w,frame.h))}
            }
        }
    }
    fun views(c:Context,id:Int,cam:Cam19,n:Int,size:Int,d:Field58.Data):RemoteViews{
        val signals=n>=6 || size>=3 || Field58.on(c,cam,"signals61")
        val v=if(signals)SignalPanel61.watch(c,cam,n,size,d) else RemoteViews(c.packageName,R.layout.fm58_widget)
        val type106=Rings104.read(c)
        Orbit107.mark(v,Mark107.MONITOR,type106)
        type106.text(v,11,R.id.fm58_kicker)
        type106.text(v,12,R.id.fm58_stamp,R.id.fm58_extra,R.id.fm58_prepare,R.id.fm58_direct,R.id.fm58_review)
        type106.text(v,13,R.id.fm58_detail)
        type106.text(v,14,R.id.fm58_camera,R.id.fm58_launch,R.id.fm58_next)
        type106.text(v,15,R.id.fm58_title)
        type106.text(v,18,R.id.fm58_value)
        type106.text(v,25,R.id.fm58_refresh)
        val name=Field58.names[cam.ordinal]
        val shot=d.shot
        val mode=Field58.mode(c,cam)
        val tint=Field58.colour(c,cam)
        val full=size==2
        fun display(k:String)=Field58.on(c,cam,k)
        fun visible(key:Int,on:Boolean)=v.setViewVisibility(key,if(on) View.VISIBLE else View.GONE)
        fun set(key:Int,text:String){
            v.setTextViewText(key,text)
            v.setContentDescription(key,text)
        }
        val inside=Page108(c,id)
        if(!Monitor125.busy() && Deck104.prefs(c).contains("inside$id")){
            val overview=mode.title+" · "+d.stamp
            if(display("exports"))inside.focus("Delivery",d.output,"Queue · "+(d.queue?:"—")+" · "+overview)
            inside.focus("Master",overview,"Power · "+(d.power?:"—")+"%   ·   "+d.temp+"   ·   "+d.space)
            if(display("coverage"))inside.focus("Counters","Readiness · "+(d.ready?:"—")+"%","Story progress · "+(d.plan?:"—")+"%")
            inside.focus("Intelligence",d.warning?:"No reported warnings",d.hw.thermal+" · "+d.temp)
        }
        fun launch(key:Int,i:Intent,label:String=mode.title){
            i.setAction(c.packageName+".panelOpen.$id.$key."+cam.name+"."+n).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(key,inside.add("field$key",name,label,
                mode.title+"  ·  "+d.space+"  ·  "+d.time,"Open tool ↗",PendingIntent.getActivity(c,id,i,flags)))
        }
        fun press(key:Int,op:String){
            val i=Intent(c,MonitorWidget58::class.java).setAction(c.packageName+".panel58."+op).putExtra("id",id)
            v.setOnClickPendingIntent(key,PendingIntent.getBroadcast(c,id,i,flags))
        }
        val signal105=SignalPanel61.light(d,ModeFaces.session()!=null,display("exports"))
        Signal104.edge(c,v,signal105.ink)
        Alien105.animate(c,v,id,type106,signal105.ink,signals,signal105.label in listOf("EXPORT","ALERT"),compact=true,lamps=false)
        val hot=d.warning
        val session=ModeFaces.session()
        val rolling=session!=null
        if(signals){
            press(R.id.fm61_back,"back")
        }else{
        Signal63.attach(v,c,cam,n,SignalPanel61.light(d,rolling,display("exports")))
        val free=if(display("space"))Widget60.free(c) else null
        val cover=shot?.coverage?.takeIf{display("coverage") && it in 0..100}
        val power=if(display("power"))d.power else null
        val value=when(n){
            1->d.plan
            2->d.export?.takeIf{display("exports") && it in 0..100}
            3->power
            4->free
            5->cover
            else->power ?: d.ready
        }
        val kind=when(n){1->"SHOTS";2->"EXPORT";3->"POWER";4->"FREE";5->"COVER";else->if(power!=null)"POWER" else "READY"}
        val secondary=if(!display("second60") || size==0)null else when(n){
            1->cover;2->null;3->free;4->power;5->d.plan;else->if(power==null)null else d.ready
        }
        val secondTitle=listOf("Ready","Cover","","Free","Power","Plan")[n]
        val colour=if(hot!=null)Field58.amber else tint
        val stat=when(n){
            1->listOf("SHOT PLAN",if(d.plan==100)"Plan complete" else "Scene ${shot?.scene?:"—"}   /   Take ${shot?.take?:"—"}",
                if(display("count"))"${shot?.clipCount?:"—"} takes   ·   ${shot?.bestCount?:"—"} best" else "Open shot planner",
                if(display("coverage"))"Coverage  ·  ${shot?.coverage?.let{"$it%"}?:"—"}" else "Director")
            2->listOf("DELIVERY",if(display("queue"))"Queue   ${d.queue?:"—"}" else "Deliver",
                if(display("exports"))d.output else "Open delivery tools",if(display("latest") && d.last)"Latest take available" else "Check media files")
            3->listOf("POWER",if(display("thermal"))"Thermal  ·  "+d.hw.thermal else "System health",
                if(display("power"))"Battery  ·  "+d.temp else "Power reading off",
                if(!display("power"))"Open monitor" else when(d.hw.charging){true->"Charging";false->"On battery";null->"Charge state unknown"})
            4->listOf("CAPTURE",if(display("space"))d.space+" free" else mode.title,
                if(display("time"))"Record time  ·  "+d.time else "Recording estimate off",mode.title+"  ·  Open Shoot")
            5->listOf("REVIEW",if(display("latest"))if(d.last)"Last take saved" else "No recent take" else "Review takes",
                if(display("count"))"${shot?.clipCount?:"—"} takes   ·   ${shot?.bestCount?:"—"} best" else "Open review",
                shot?.storyShot?.takeIf{it.isNotBlank()}?:"Check the next shot")
            else->listOf(if(hot!=null)"ATTENTION" else "READINESS",
                hot ?: if(d.ready!=null)"${d.ready}% ready" else "Check camera",
                listOfNotNull(d.space.takeIf{display("space")},d.hw.thermal.takeIf{display("thermal")}).joinToString("   ·   ").ifEmpty{"Camera health"},
                if(display("time"))"Budget   ${d.time}" else "Open run sheet")
        }
        set(R.id.fm58_title,"DU  /  "+name.uppercase(Locale.ROOT))
        val timer=rolling && display("clock60")
        visible(R.id.fm60_clock,timer)
        visible(R.id.fm58_stamp,!timer)
        v.setChronometer(R.id.fm60_clock,session?.since ?: android.os.SystemClock.elapsedRealtime(),"● %s",timer)
        v.setContentDescription(R.id.fm60_clock,"Recording elapsed time")
        visible(R.id.fm60_track,size>0 && display("track60"))
        v.putImage112(R.id.fm60_track,Widget60.track(n,colour))
        set(R.id.fm58_stamp,if(rolling)"● REC" else d.stamp)
        v.setTextColor(R.id.fm58_stamp,if(rolling)SignalLights.RED else Field58.muted)
        v.setContentDescription(R.id.fm58_stamp,if(rolling)"Recording at refresh" else "Updated "+d.stamp)
        v.setTextColor(R.id.fm58_title,tint);v.setTextColor(R.id.fm58_refresh,tint)
        v.setTextColor(R.id.fm58_kicker,colour)
        v.setContentDescription(R.id.fm58_refresh,"Refresh readings")
        v.putImage112(R.id.fm58_dial,Widget60.gauge(value,kind,colour,Field58.index(c,cam,"gauge60",3),secondary,secondTitle))
        v.setContentDescription(R.id.fm58_dial,kind+" "+(if(n==2 && !display("exports"))"Off" else value?.let{"$it percent"} ?: "Unavailable"))
        if(Build.VERSION.SDK_INT>=31)v.setViewLayoutWidth(R.id.fm58_dial,floatArrayOf(51f,88f,100f)[size],android.util.TypedValue.COMPLEX_UNIT_DIP)
        visible(R.id.fm58_kicker,size>0)
        set(R.id.fm58_kicker,if(session!=null)"REC   /   "+Field58.names[session.page.ordinal].uppercase(Locale.ROOT)
            else if(hot!=null && n!=0)"!  "+hot else stat[0]+"   /   0"+(n+1))
        set(R.id.fm58_value,stat[1]);set(R.id.fm58_detail,stat[2]);set(R.id.fm58_extra,stat[3])
        visible(R.id.fm58_extra,size>0)
        visible(R.id.fm58_quick,full && display("quick"))
        set(R.id.fm58_camera,"Camera ›");set(R.id.fm58_next,Widget60.pages[(n+1)%10]+" ›")
        set(R.id.fm58_launch,if(rolling)"Recording" else mode.title)
        v.setContentDescription(R.id.fm58_camera,"Next camera. Current camera is $name")
        v.setContentDescription(R.id.fm58_body,stat[1]+". "+stat[2]+". Open "+Field58.steps[Widget60.stages[n]])
        v.setContentDescription(R.id.fm58_next,"Show "+Widget60.pages[(n+1)%10]+". Page "+(n+1)+" of 10")
        }
        press(R.id.fm58_camera,"camera");press(R.id.fm58_next,"page");press(R.id.fm58_refresh,"refresh")
        val links=Widget60.shortcuts(c,cam,n)
        for((k,stage)in listOf(R.id.fm58_prepare,R.id.fm58_direct,R.id.fm58_review).zip(links)){
            set(k,Field58.steps[stage])
            if(rolling)press(k,"refresh") else launch(k,Field58.open(c,cam,stage,id),Field58.steps[stage])
        }
        for((key,step) in listOf(R.id.fm58_title to 0,R.id.fm58_stamp to 0,R.id.fm58_body to Widget60.stages[n])){
            if(rolling)press(key,"refresh") else launch(key,Field58.open(c,cam,step,id),Field58.steps[step])
        }
        if(rolling)press(R.id.fm58_launch,"refresh")else launch(R.id.fm58_launch,ModeManager.intent(c,cam,mode))
        if(!rolling)inside.dashboard(21){
            productionFace(name+"   ·   "+mode.title,d.space,d.time)
        }
        return inside.finish(v)
    }
    // The workspace uses the launcher's RemoteViews and the same state transitions.
    fun workspace(a:Activity,holder:FrameLayout){
        val id=-58
        val cam=camera(a,id);val n=page(a,id)
        val tag=Any();holder.tag=tag
        FieldWidgets.worker.execute{
            val data=Field58.read(a.applicationContext,cam)
            val card=views(a.applicationContext,id,cam,n,2,data)
            holder.post{
                if(a.isDestroyed || holder.tag!==tag || !holder.isAttachedToWindow)return@post
                val panel=WidgetDeck.inflate(card,holder)
                panel.tag="fm58_workspace"
                for((k,op)in listOf(R.id.fm58_camera to "camera",R.id.fm58_refresh to "refresh",R.id.fm58_next to "page",R.id.fm61_back to "back")){
                    panel.findViewById<View>(k)?.setOnClickListener{WorkflowTouch.action(it);advance(a,id,op);workspace(a,holder)}
                }
                holder.removeAllViews()
                holder.addView(panel,FrameLayout.LayoutParams(-1,a.px15(278)))
                if(Field58.on(a,cam,"refresh60"))holder.postDelayed({
                    if(holder.tag===tag && holder.isAttachedToWindow && !a.isDestroyed && !a.isFinishing &&
                        holder.isShown && holder.hasWindowFocus() && !holder.isPressed)workspace(a,holder)
                },15000L)
            }
        }
    }
}
