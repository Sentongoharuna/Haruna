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
                        if(op=="page"||op=="camera")Panel58.advance(c,id,op)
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
        if(i.action?.startsWith(prefix)==true)send(c,intArrayOf(i.getIntExtra("id",-1)),i.action.orEmpty().removePrefix(prefix))
        else super.onReceive(c,i)
    }
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{Panel58.clear(c,it)}}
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
    fun page(c:Context,id:Int)=WorkflowSetup.prefs(c).getInt(prefix(id)+"page",0).coerceIn(0,2)
    fun set(c:Context,id:Int,cam:Cam19,n:Int){
        WorkflowSetup.prefs(c).edit().putInt(prefix(id)+"camera",cam.ordinal).putInt(prefix(id)+"page",n).apply()
    }
    fun clear(c:Context,id:Int){
        WorkflowSetup.prefs(c).edit().remove(prefix(id)+"camera").remove(prefix(id)+"page").apply()
    }
    fun advance(c:Context,id:Int,op:String){
        val cam=camera(c,id);val n=page(c,id)
        set(c,id,if(op=="camera") Field58.cameras[(cam.ordinal+1)%5] else cam,if(op=="page")(n+1)%3 else n)
    }
    fun pin(a:Activity){
        val m=AppWidgetManager.getInstance(a)
        val supported=Build.VERSION.SDK_INT>=26 && m.isRequestPinAppWidgetSupported &&
            runCatching{m.requestPinAppWidget(ComponentName(a,MonitorWidget58::class.java),null,null)}.getOrDefault(false)
        if(!supported)Toast.makeText(a,"Hold the home screen and open Widgets → DU Camera 58 → Field Monitor",Toast.LENGTH_LONG).show()
    }
    fun refresh(c:Context){
        val app=c.applicationContext
        FieldWidgets.worker.execute{
            runCatching{
                val m=AppWidgetManager.getInstance(app)
                m.getAppWidgetIds(ComponentName(app,MonitorWidget58::class.java)).forEach{update(app,m,it)}
            }.onFailure{android.util.Log.w("DU58","Widget refresh",it)}
        }
    }
    fun size(w:Int,h:Int)=if(w>=300 && h>=274)2 else if(w>=250 && h>=202)1 else 0
    fun update(c:Context,m:AppWidgetManager,id:Int){
        val cam=camera(c,id);val n=page(c,id);val data=Field58.read(c,cam)
        fun card(s:Int)=views(c,id,cam,n,s,data)
        val remote=if(Build.VERSION.SDK_INT>=31){
            RemoteViews(mapOf(SizeF(224f,160f) to card(0),SizeF(250f,202f) to card(1),SizeF(300f,274f) to card(2)))
        }else{
            val opts=m.getAppWidgetOptions(id)
            card(size(opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)))
        }
        m.updateAppWidget(id,remote)
    }
    fun views(c:Context,id:Int,cam:Cam19,n:Int,size:Int,d:Field58.Data):RemoteViews{
        val v=RemoteViews(c.packageName,R.layout.fm58_widget)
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
        fun launch(key:Int,i:Intent){
            i.setAction(c.packageName+".panelOpen.$id.$key."+cam.name+"."+n).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(key,PendingIntent.getActivity(c,id,i,flags))
        }
        fun press(key:Int,op:String){
            val i=Intent(c,MonitorWidget58::class.java).setAction(c.packageName+".panel58."+op).putExtra("id",id)
            v.setOnClickPendingIntent(key,PendingIntent.getBroadcast(c,id,i,flags))
        }
        val hot=d.warning
        val rolling=d.active!=null
        val value=when(n){1->d.plan;2->d.export?.takeIf{it in 0..100};else->if(display("power"))d.power else d.ready}
        val kind=when(n){1->"SHOTS";2->"EXPORT";else->if(display("power"))"POWER" else "READY"}
        val colour=if(hot!=null)Field58.amber else tint
        val stat=when(n){
            1->listOf("SHOT PLAN",if(d.plan==100)"Plan complete" else "Scene ${shot?.scene?:"—"}   /   Take ${shot?.take?:"—"}",
                if(display("count"))"${shot?.clipCount?:"—"} takes   ·   ${shot?.bestCount?:"—"} best" else "Open shot planner",
                if(display("coverage"))"Coverage  ·  ${shot?.coverage?.let{"$it%"}?:"—"}" else "Director")
            2->listOf("DELIVERY",if(display("queue"))"Queue   ${d.queue?:"—"}" else "Deliver",
                if(display("exports"))d.output else "Open delivery tools",if(display("latest") && d.last)"Latest take available" else "Check media files")
            else->listOf(if(hot!=null)"ATTENTION" else "READINESS",
                hot ?: if(d.ready!=null)"${d.ready}% ready" else "Check camera",
                listOfNotNull(d.space.takeIf{display("space")},d.hw.thermal.takeIf{display("thermal")}).joinToString("   ·   ").ifEmpty{"Camera health"},
                if(display("time"))"Budget   ${d.time}" else "Open run sheet")
        }
        set(R.id.fm58_title,(if(size==0)"58  ·  " else "DU 58   /   ")+name.uppercase(Locale.ROOT))
        set(R.id.fm58_stamp,if(rolling)"● REC" else d.stamp)
        v.setTextColor(R.id.fm58_stamp,if(rolling)SignalLights.RED else Field58.muted)
        v.setContentDescription(R.id.fm58_stamp,if(rolling)"Recording at refresh" else "Updated "+d.stamp)
        v.setTextColor(R.id.fm58_title,tint);v.setTextColor(R.id.fm58_refresh,tint)
        v.setTextColor(R.id.fm58_kicker,colour)
        v.setContentDescription(R.id.fm58_refresh,"Refresh readings")
        v.setImageViewBitmap(R.id.fm58_dial,Field58.dial(if(n==2 && !display("exports"))null else value,kind,colour))
        v.setContentDescription(R.id.fm58_dial,kind+" "+(if(n==2 && !display("exports"))"Off" else value?.let{"$it percent"} ?: "Unavailable"))
        if(Build.VERSION.SDK_INT>=31)v.setViewLayoutWidth(R.id.fm58_dial,floatArrayOf(51f,88f,100f)[size],android.util.TypedValue.COMPLEX_UNIT_DIP)
        visible(R.id.fm58_kicker,size>0)
        set(R.id.fm58_kicker,stat[0]+"   /   0"+(n+1))
        set(R.id.fm58_value,stat[1]);set(R.id.fm58_detail,stat[2]);set(R.id.fm58_extra,stat[3])
        visible(R.id.fm58_extra,size>0)
        visible(R.id.fm58_quick,full && display("quick"))
        set(R.id.fm58_camera,"Camera ›");set(R.id.fm58_next,listOf("Shots ›","Export ›","Power ›")[n])
        set(R.id.fm58_launch,if(rolling)"Recording" else mode.title)
        v.setContentDescription(R.id.fm58_camera,"Next camera. Current camera is $name")
        press(R.id.fm58_camera,"camera");press(R.id.fm58_next,"page");press(R.id.fm58_refresh,"refresh")
        for((key,step) in listOf(R.id.fm58_title to 0,R.id.fm58_stamp to 0,R.id.fm58_body to intArrayOf(1,3,5)[n],
                R.id.fm58_prepare to 1,R.id.fm58_direct to 3,R.id.fm58_review to 4)){
            launch(key,Field58.open(c,cam,step,id))
        }
        if(rolling)press(R.id.fm58_launch,"refresh")else launch(R.id.fm58_launch,ModeManager.intent(c,cam,mode))
        return v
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
                for((k,op)in listOf(R.id.fm58_camera to "camera",R.id.fm58_refresh to "refresh",R.id.fm58_next to "page")){
                    panel.findViewById<View>(k).setOnClickListener{WorkflowTouch.action(it);advance(a,id,op);workspace(a,holder)}
                }
                holder.removeAllViews()
                holder.addView(panel,FrameLayout.LayoutParams(-1,a.px15(278)))
            }
        }
    }
}
