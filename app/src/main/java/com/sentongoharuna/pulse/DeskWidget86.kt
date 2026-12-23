package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.os.*
import android.widget.*
import android.view.View

/** Widget operations route through explicit, immutable intents. No phone numbers on the launcher. */
class DeskWidget86:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Cloud84.init(c)
        ids.forEach{id->
            val o=m.getAppWidgetOptions(id)
            val h=o.getInt(if(c.resources.configuration.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,195)
            m.updateAppWidget(id,render(c,if(h<153)0 else if(h<236)1 else 2))
        }
    }
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,o:Bundle){onUpdate(c,m,intArrayOf(id))}
    companion object {
        private val buttons=intArrayOf(R.id.w86b0,R.id.w86b1,R.id.w86b2,R.id.w86b3,R.id.w86b4,R.id.w86b5,R.id.w86b6,R.id.w86b7,R.id.w86b8)
        internal fun launch(c:Context,dest:String)=when(dest){
            "keypad","contacts","phone","settings"->Intent(c,DuPhone76::class.java).putExtra("tab",listOf("keypad","contacts","phone","settings").indexOf(dest))
            "calls","video","meetings"->Intent(c,IslandLanCallActivity::class.java).putExtra("page",if(dest=="video")"pickVideo86" else dest)
            "active"->if(IslandInCallService.active()!=null)Intent(c,IslandInCallActivity::class.java)else Intent(c,IslandLanCallActivity::class.java)
            else->Chat86Activity.open(c,dest)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or (if(dest=="active")Intent.FLAG_ACTIVITY_REORDER_TO_FRONT else 0))
        internal fun render(c:Context,size:Int=2):RemoteViews{
            Cloud84.init(c)
            val r=RemoteViews(c.packageName,R.layout.du_desk86)
            val history=Cloud84.history()
            val missed=Pulse87.unseen(c)
            val stage=IslandAppCallState.stage
            val live=stage in listOf(IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.ACTIVE,IslandAppCallState.Stage.CONNECTING)||IslandInCallService.active()!=null
            val status=when{
                live->"Call in progress  ›  Controls"
                missed>0->"$missed missed   ·   "+history.length()+" in DU log"
                Cloud84.me.isBlank()->"Open DU to get a number"
                else->"DU log   ·   "+history.length()+" calls"
            }
            r.setTextViewText(R.id.w86status,status)
            val start=IslandAppCallState.startedAt
            val timer=stage==IslandAppCallState.Stage.ACTIVE&&start>0
            r.setViewVisibility(R.id.clock89,if(timer)View.VISIBLE else View.GONE)
            r.setChronometer(R.id.clock89,SystemClock.elapsedRealtime()-if(timer)(System.currentTimeMillis()-start).coerceAtLeast(0) else 0L,null,timer)
            val route=Pulse87.route(c)
            val signal=when{route.contains("Wi-Fi")->"● Wi-Fi";route.contains("Mobile")->"● Data";route=="Offline"->"○ Off";else->"◇ Net"}
            r.setTextViewText(R.id.signal89,if(missed>0)"● "+missed else signal)
            r.setTextColor(R.id.signal89,if(missed>0||route=="Offline")warm76 else mint76)
            r.setViewVisibility(R.id.signal89,if(!timer&&Island89.prefs(c).getBoolean("widget89",true))View.VISIBLE else View.GONE)
            fun bind(id:Int,k:String){
                val i=launch(c,k).setAction("com.sentongoharuna.du.desk."+k)
                r.setOnClickPendingIntent(id,PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            bind(R.id.signal89,if(missed>0)"log" else "network")
            bind(R.id.clock89,"active")
            bind(R.id.w86head,if(live)"active" else "log");bind(R.id.w86more,"tools")
            listOf(if(live)"active" else "calls","video","home","keypad","contacts","log","phone","meetings","settings").forEachIndexed{i,s->bind(buttons[i],s)}
            val fav=Pulse87.fav(c)
            val names=Pulse87.prefs(c).getBoolean("names",false)
            r.setViewVisibility(R.id.row872,if(size>0)View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row873,if(size>0)View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row874,if(size==2||fav.isNotEmpty())View.VISIBLE else View.GONE)
            for((i,b)in listOf(R.id.f870,R.id.f871,R.id.f872).withIndex()){
                val h=fav.getOrNull(i)
                r.setTextViewText(b,if(h==null)"+ Favourite" else if(names)h.duName86() else "★  "+(i+1))
                r.setTextColor(b,sky76)
                if(h==null)bind(b,"tools")else{
                    val i87=Chat86Activity.direct(c,h).setAction("du.favourite."+i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    r.setOnClickPendingIntent(b,PendingIntent.getActivity(c,b,i87,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                }
            }
            if(live)r.setTextViewText(buttons[0],"Controls")
            if(stage==IslandAppCallState.Stage.ACTIVE||stage==IslandAppCallState.Stage.RINGING){
                val ringing=stage==IslandAppCallState.Stage.RINGING
                val op=if(ringing)"silence" else "mute"
                r.setTextViewText(buttons[1],if(ringing)"Silence" else if(IslandAppCallState.muted)"Unmute" else "Mute")
                val i=Intent(c,Action87::class.java).setAction(op).putExtra("session",if(ringing)IslandAppCallState.ringingAt else IslandAppCallState.startedAt)
                r.setOnClickPendingIntent(buttons[1],PendingIntent.getBroadcast(c,8701,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                r.setTextViewText(buttons[2],"Return")
                bind(buttons[2],"active")
            }
            return r
        }
        private var last=""
        internal fun refresh(c:Context,force:Boolean=false){
            val key=IslandAppCallState.stage.toString()+IslandAppCallState.muted+"/"+IslandAppCallState.startedAt+"/"+(IslandInCallService.active()!=null)
            if(!force&&last==key)return
            last=key
            runCatching{
                val m=AppWidgetManager.getInstance(c)
                val ids=m.getAppWidgetIds(ComponentName(c,DeskWidget86::class.java))
                if(ids.isNotEmpty())DeskWidget86().onUpdate(c,m,ids)
            }
        }
        internal fun pin(a:Activity){
            val m=AppWidgetManager.getInstance(a)
            if(Build.VERSION.SDK_INT>=26&&m.isRequestPinAppWidgetSupported&&m.requestPinAppWidget(ComponentName(a,DeskWidget86::class.java),null,null))return
            a.info76("Add DU Phone","Long press a blank part of your Home screen. Choose Widgets, then DU Camera 89 and drag DU Phone to your Home screen.")
        }
    }
}

class Action87:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val when87=i.getLongExtra("session",0L)
        if(when87<=0L)return
        with(IslandAppCallState){
            if(i.action=="mute"&&stage==IslandAppCallState.Stage.ACTIVE&&startedAt==when87)toggleMute()
            if(i.action=="silence"&&stage==IslandAppCallState.Stage.RINGING&&ringingAt==when87)silence()
        }
        DeskWidget86.refresh(c,true)
    }
}
