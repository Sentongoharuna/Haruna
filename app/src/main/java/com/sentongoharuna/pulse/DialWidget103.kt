package com.sentongoharuna.pulse

import android.app.KeyguardManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews

/** The launcher never gets a contact list, a reusable CALL intent or a complete number. */
class DialWidget103 : AppWidgetProvider() {
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        ids.forEach{
            if(Deck104.prefs(c).getInt("page$it",0)%4==0)m.updateAppWidget(it,render(c,it,current(it)))
            else Deck104.executor.execute{Deck104.update(c.applicationContext,it)}
        }
    }

    override fun onDeleted(c:Context,ids:IntArray){ ids.forEach{ forget(it); Deck104.clear(c,it) } }

    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.deck104.")==true){
            forget(i.getIntExtra("widget",-1))
            if(Deck104.receive(this,c,i))return
        }
        if(i.action?.startsWith("du.dial103.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("widget",-1)
        val m=AppWidgetManager.getInstance(c)
        if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,javaClass))return
        val locked=c.getSystemService(KeyguardManager::class.java)?.isDeviceLocked!=false
        val updated=if(locked)"" else edit(current(id),i.action.orEmpty().substringAfterLast('.'))
        forget(id)
        if(updated.isNotEmpty()){
            val clear=Runnable{
                forget(id)
                if(m.getAppWidgetInfo(id)?.provider==ComponentName(c,javaClass))
                    m.updateAppWidget(id,render(c,id,""))
            }
            drafts[id]=Draft(updated,SystemClock.elapsedRealtime()+60000,clear)
            timer.postDelayed(clear,60000)
        }
        m.updateAppWidget(id,render(c,id,updated))
    }

    companion object {
        private data class Draft(val number:String,val until:Long,val clear:Runnable)
        private val drafts=mutableMapOf<Int,Draft>()
        private val timer by lazy { Handler(Looper.getMainLooper()) }
        private fun forget(id:Int){ drafts.remove(id)?.let{timer.removeCallbacks(it.clear)} }
        private fun current(id:Int)=drafts[id]?.takeIf{it.until>SystemClock.elapsedRealtime()}?.number.orEmpty()
        internal fun take(c:Context,id:Int):String{
            val m=AppWidgetManager.getInstance(c)
            val n=current(id)
            forget(id)
            if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,DialWidget103::class.java))return ""
            m.updateAppWidget(id,render(c,id,""))
            return n
        }
        internal fun edit(raw:String,key:String)=when{
            key=="clear"->""
            key=="delete"->raw.dropLast(1)
            key=="+" && raw.isEmpty()->"+"
            key.length==1 && key[0] in "0123456789*#" && raw.length<32->raw+key
            else->raw
        }
        internal fun render(c:Context,id:Int,n:String):RemoteViews{
            val r=RemoteViews(c.packageName,R.layout.du_phone103)
            val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            fun key(view:Int,key:String){
                val i=Intent(c,DialWidget103::class.java).setAction("du.dial103.$id.$key").putExtra("widget",id)
                r.setOnClickPendingIntent(view,PendingIntent.getBroadcast(c,id,i,flags))
            }
            fun open(view:Int,dest:String,pinned:Boolean=false,transfer:Boolean=false){
                val i=DeskWidget86.launch(c,dest).setAction("du.desk103.$id.$view")
                    .putExtra("stars103",pinned)
                if(transfer)i.putExtra("transfer103",id)
                r.setOnClickPendingIntent(view,PendingIntent.getActivity(c,id,i,flags))
            }
            val keys=intArrayOf(R.id.d103k0,R.id.d103k1,R.id.d103k2,R.id.d103k3,R.id.d103k4,R.id.d103k5,
                R.id.d103k6,R.id.d103k7,R.id.d103k8,R.id.d103k9,R.id.d103k10,R.id.d103k11)
            keys.forEachIndexed{j,v->key(v,"123456789*0#"[j].toString())}
            key(R.id.d103plus,"+")
            key(R.id.d103del,"delete")
            key(R.id.d103clear,"clear")
            val masked=if(n.length<=3)n else "•".repeat((n.length-3).coerceAtMost(9))+n.takeLast(3)
            r.setTextViewText(R.id.d103number,masked.ifEmpty{"Enter number"})
            r.setTextViewText(R.id.d103call,if(n.isBlank())"Dial  ›" else "Review & call")
            open(R.id.d103call,"keypad",transfer=true)
            open(R.id.d103number,"keypad",transfer=true)
            r.setTextViewText(R.id.d103phone,"Pages  ›")
            r.setOnClickPendingIntent(R.id.d103phone,Deck104.button(c,id,8,"next"))
            open(R.id.d103contacts,"contacts")
            open(R.id.d103pin,"contacts",true)
            open(R.id.d103log,"phone")
            open(R.id.d103tools,"settings")
            return r
        }
    }
}
