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
        val views=render(c)
        ids.forEach{m.updateAppWidget(it,views)}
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
        internal fun render(c:Context):RemoteViews{
            Cloud84.init(c)
            val r=RemoteViews(c.packageName,R.layout.du_desk86)
            val history=Cloud84.history()
            val missed=(0 until history.length()).count{history.getJSONObject(it).str("what")=="Missed"}
            val stage=IslandAppCallState.stage
            val live=stage in listOf(IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.ACTIVE,IslandAppCallState.Stage.CONNECTING)||IslandInCallService.active()!=null
            val status=when{
                live->"Call in progress  ›  Controls"
                missed>0->"$missed missed   ·   "+history.length()+" in DU log"
                Cloud84.me.isBlank()->"Open DU to get a number"
                else->"DU log   ·   "+history.length()+" calls"
            }
            r.setTextViewText(R.id.w86status,status)
            fun bind(id:Int,k:String){
                val i=launch(c,k).setAction("com.sentongoharuna.du.desk."+k)
                r.setOnClickPendingIntent(id,PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            bind(R.id.w86head,if(live)"active" else "log");bind(R.id.w86more,"tools")
            listOf(if(live)"active" else "calls","video","home","keypad","contacts","log","phone","meetings","settings").forEachIndexed{i,s->bind(buttons[i],s)}
            if(live)r.setTextViewText(buttons[0],"Return to call")
            return r
        }
        private var last=""
        internal fun refresh(c:Context,force:Boolean=false){
            val key=IslandAppCallState.stage.toString()+"/"+(IslandInCallService.active()!=null)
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
            a.info76("Add DU Phone","Long press a blank part of your Home screen. Choose Widgets, then DU Camera 86 and drag DU Phone to your Home screen.")
        }
    }
}
