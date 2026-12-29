package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.WindowManager
import android.widget.Toast
import org.json.*
import java.util.*
import java.util.concurrent.ConcurrentHashMap

internal object Contact110 {
    private data class Availability(val label:String,val at:Long)
    private val presence=ConcurrentHashMap<Pair<String,String>,Availability>()
    fun observed(user:String,h:String,value:String){
        val now=SystemClock.elapsedRealtime()
        presence.entries.removeIf{now-it.value.at>120000}
        if(value=="Hidden")presence.remove(user to h) else presence[user to h]=Availability(value,now)
    }
    fun status(h:String):String=presence[Cloud84.me to h]?.takeIf{SystemClock.elapsedRealtime()-it.at in 0..120000}?.label?:"Unknown"
    fun sealed(c:Context,id:Int)=Deck104.prefs(c).getBoolean("guard110.$id",false)
    fun allowed(c:Context,id:Int)=!sealed(c,id) && Deck104.style(c,id).names && Phone108.personal(c)
    // Explicit Sync only. Never send the phone address book to a presence service.
    private val checked=ConcurrentHashMap<Pair<String,String>,Long>()
    fun refresh(c:Context,id:Int){
        val app=c.applicationContext
        if(Deck104.kind(app,id) !in listOf(0,1,7,8) || !allowed(app,id))return
        Deck104.executor.execute{
            val account=Cloud84.me
            if(account.isBlank() || !allowed(app,id) || Private93.hidden(app,account,""))return@execute
            Mail86.ready(app)
            if(app.getSystemService(PowerManager::class.java).isPowerSaveMode)return@execute
            val now=SystemClock.elapsedRealtime()
            checked.entries.removeIf{now-it.value>60000}
            for(h in Pulse87.fav(app).take(4)){
                if(Cloud84.me!=account || !allowed(app,id))break
                if(Private93.hidden(app,account,peerRoom86(listOf(account,h))))continue
                if(checked.putIfAbsent(account to h,now)!=null)continue
                fun publish(value:String){
                    if(Cloud84.me==account && allowed(app,id)){
                        observed(account,h,value)
                        Deck104.mailChanged(app)
                    }
                }
                Cloud84.find(h,{publish(it.optString("presence92","Hidden"))},{publish("Hidden")})
            }
        }
    }
    fun delivery(j:JSONObject,user:String,peer:String):String=when{
        j.str("from")!=user->if(j.optBoolean("seen"))"Opened" else "Unread"
        j.str("ack."+peer)=="read"->"Read"
        j.str("ack."+peer)=="delivered"->"Delivered"
        Mail86.failed110(j)->"Failed · retry pending"
        Mail86.sending110(j)->"Sending"
        j.optBoolean("queued")->"Queued"
        else->"Sent"
    }
    fun linked(c:Context):Map<String,Person76>{
        if(Phone108.option(c,"portraits")==1)return emptyMap()
        return runCatching{Data76.contacts(c).asSequence().filter{!it.work}.mapNotNull{p->
            val h=Cloud84.handle(IslandPhone67.get(c,"appHandle",p.phone))
            if(h.isBlank())null else h to p
        }.toMap()}.getOrDefault(emptyMap())
    }
    fun badge(image:Bitmap?,label:String,unread:Int,state:String):Bitmap{
        val b=Bitmap.createBitmap(84,84,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=0xff2e4053.toInt();canvas.drawCircle(41f,41f,36f,p)
        if(image!=null){
            canvas.save();canvas.clipPath(Path().apply{addCircle(41f,41f,35f,Path.Direction.CW)})
            canvas.drawBitmap(image,null,RectF(6f,6f,76f,76f),p);canvas.restore()
        }else{
            p.textSize=32f;p.textAlign=Paint.Align.CENTER;p.color=0xffe3f1fc.toInt()
            canvas.drawText(label.trim().take(1).uppercase(Locale.ROOT),41f,52f,p)
        }
        p.color=0xff15212e.toInt();canvas.drawCircle(68f,68f,13f,p)
        p.color=if(state.equals("Online",true))0xff54deb0.toInt() else 0xff93a8b9.toInt()
        canvas.drawCircle(68f,68f,9f,p)
        if(unread>0){p.color=0xffffad69.toInt();canvas.drawCircle(67f,15f,10f,p)}
        return b
    }
    // A background redraw may have started before "Hide now". Check again
    // at delivery, under the same lock as the final privacy replacement.
    private val gate=Any()
    fun post(c:Context,m:android.appwidget.AppWidgetManager,id:Int,make:()->android.widget.RemoteViews){
        fun publish(view:android.widget.RemoteViews){
            synchronized(gate){
                m.updateAppWidget(id,if(sealed(c,id))lockView(c,id) else view)
            }
        }
        m.post112(id,::publish,make)
    }
    fun hide(c:Context,id:Int){
        val m=android.appwidget.AppWidgetManager.getInstance(c)
        synchronized(gate){
            val e=Deck104.prefs(c).edit().putBoolean("guard110.$id",true)
            Trail1071.clear(e,id)
            e.remove("tools126.$id").remove("offset$id").apply()
            Scroll125.legacy.remove(id)
            DialWidget103.clearPrivate(id)
            Delivery1071.send(id){m.updateAppWidget(id,lockView(c,id))}
        }
    }
    fun lockView(c:Context,id:Int)=android.widget.RemoteViews(c.packageName,R.layout.private1074).apply{
        val f=Frame108.read(c,id)
        val tiny=f.known && (f.h<100 || f.w<115)
        val name=when(Deck104.kind(c,id)){0->"Favourite People";1->"Messages";7->"Smart Stack";else->"DU Phone"}
        setTextViewText(R.id.title108,name)
        fun show(k:Int,visible:Boolean)=setViewVisibility(k,if(visible)android.view.View.VISIBLE else android.view.View.GONE)
        show(R.id.title108,!tiny)
        show(R.id.sub108,!tiny && f.h>=190)
        show(R.id.text108,!tiny && f.h>=154)
        val action=unlock(c,id)
        setOnClickPendingIntent(R.id.private1074,action)
        setOnClickPendingIntent(R.id.do108,action)
        setContentDescription(R.id.do108,"Unlock "+name)
    }
    fun guard(c:Context,id:Int,pages:Page108):PendingIntent{
        val locked=sealed(c,id)
        return pages.add("shield","Privacy",if(locked)"Confidential" else "Hide communications",
            "Hide this copy until device authentication. Other widgets keep their own privacy choices.",
            if(locked)"Authenticate ↗" else "Hide now",if(locked)unlock(c,id) else Page108.key(c,id,"seal"))
    }
    fun unlock(c:Context,id:Int)=Instrument108.open(c,id,904,Intent(c,Unlock110Activity::class.java).putExtra("id",id))
    fun pages(c:Context,id:Int,pages:Page108,user:String,s:Skin104):PendingIntent{
        val open=Page108.key(c,id,"go","activity")
        val refresh=Page108.key(c,id,"refresh")
        val summary=pages.add("centre","Communications","Missed calls, unread messages, invitations and transfers",
            "Use the arrows to browse recent activity. Message totals cover visible DU conversations.","Today",open)
        // Do not decrypt history merely to redraw the idle widget.
        if(!Deck104.prefs(c).contains("inside$id"))return summary
        val day=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
        val canLog=Data76.allow(c,android.Manifest.permission.READ_CALL_LOG) && !IslandPhone78.boolean(c,"hideHistory",false)
        val calls=if(canLog)runCatching{Data76.log(c).filter{it.at>=day}}.getOrNull() else null
        val history=Cloud84.history()
        val du=if(IslandPhone78.boolean(c,"hideHistory",false))null else (0 until history.length()).mapNotNull{history.optJSONObject(it)}.filter{it.optLong("when")>=day}
        val rows=Mail86.recent110(user).filter{!it.optBoolean("deleted") && !Private93.hidden(c,user,it.str("room"))}
        val today=rows.filter{it.optLong("time")>=day}
        val unread=rows.count{it.str("from")!=user && !it.optBoolean("seen")}
        val files=rows.filter{it.str("kind")=="file" && it.str("file").isNotBlank()}
        val errors=files.count(Mail86::failed110)
        val schedule=runCatching{JSONArray(c.duSharedPreferences("du.agenda80",0).getString("times","[]"))}.getOrDefault(JSONArray())
        val invites=(0 until schedule.length()).count{index->schedule.optJSONObject(index)?.let{it.optString("reply")=="pending" && it.optLong("at")>=System.currentTimeMillis()}==true}
        val inbound=today.count{it.str("from")!=user}
        pages.add("activity","Today · local time","SIM calls  ${calls?.size?:"—"}     DU calls  ${du?.size?:"—"}\nMessages  ${today.size} · $inbound received",
            "SIM talk "+(calls?.let{Rules76.clock(it.sumOf{v->v.seconds}*1000)}?:"unavailable")+" · Recent local records only","Missed",Page108.key(c,id,"go","missed"))
        pages.add("missed","Follow up","Missed today  SIM ${calls?.count{it.kind==3}?:"—"} · DU ${du?.count{it.str("what")=="Missed"}?:"—"}\n$unread unread · $errors failed transfers",
            "$invites pending in saved agenda · latest 500 visible message records","Transfers",Page108.key(c,id,"go","files"))
        pages.add("files","File transfers","${files.size} recent · $errors failed","Use the arrows for individual transfers. Rate and time left require active samples.","Refresh",refresh)
        files.sortedByDescending{Mail86.failed110(it)||it.optBoolean("queued")}.take(10).forEachIndexed{i,j->
            val (pc,note)=Mail86.meter87(j)
            val name=if(s.snippets)j.str("text").take(54) else "File "+(i+1)
            val rate=Mail86.rate93(j)
            val failed=Mail86.failed110(j)
            val retry=failed || Mail86.paused87(j) || j.optBoolean("queued") && rate==null
            pages.add("file$i",name,"$pc%   ·   "+(if(failed)"Last attempt failed" else note),
                (rate?:"No active rate")+"  ·  "+Data76.stamp(j.optLong("time")),
                if(retry)"Retry / resume" else "Refresh",if(retry)Page108.key(c,id,"retry",j.str("id")) else refresh)
        }
        pages.add("limits","Local history","Latest 1,500 cellular calls, 500 DU calls and 500 messages.",
            "Private rooms are excluded. Transfer failures are tracked for this session.")
        return summary
    }
}

/** A private transparent prompt. No personal data is put in its intent or in recents. */
class Unlock110Activity:Activity(){
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val id=intent.getIntExtra("id",-1)
        val owner=Deck104.kind(this,id)
        if(owner !in listOf(0,1,7,8) || !Contact110.sealed(this,id)){finish();return}
        ChatGuard92.verify(this,{
            if(Deck104.kind(this,id)==owner && !Call76.locked(this)){
                Deck104.prefs(this).edit().remove("guard110.$id").remove("inside$id").remove("turn$id").apply()
                Deck104.executor.execute{Deck104.update(applicationContext,id)}
            }
            finish()
        },{
            Toast.makeText(this,"Authentication unavailable or cancelled. Widget remains hidden.",0).show()
            finish()
        })
    }
}
