package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.sentongoharuna.du.Device75
import org.json.*
import java.io.*
import java.util.*
import java.util.concurrent.*
import java.util.concurrent.atomic.*

internal fun JSONObject.str(k:String)=optString(k,"")
internal fun JSONArray.items86()=(0 until length()).map{getString(it)}
internal fun JSONObject.members86()=getJSONArray("members").items86()
internal fun peerRoom86(peers:List<String>)=peers.sorted().joinToString(".")
internal fun compose86(peers:List<String>,name:String="",room:String=peerRoom86(peers),kind:String="text")=
    JSONObject().put("members",JSONArray(peers.distinct().sorted())).put("room",room).put("title",name.take(52)).put("kind",kind)
internal class Retry86(c:Context,p:WorkerParameters):Worker(c,p){
    override fun doWork():Result {
        Mail86.init(applicationContext)
        if(Cloud84.privateHost(applicationContext)||Cloud84.me.isEmpty())return Result.success()
        return if(Mail86.sync()||runAttemptCount>=10)Result.success()else Result.retry()
    }
}

internal object Mail86 {
    private lateinit var app:Context
    private lateinit var db:android.database.sqlite.SQLiteDatabase
    private val io=Executors.newSingleThreadExecutor()
    private val chunks92=Executors.newFixedThreadPool(2)
    private val net=Executors.newSingleThreadExecutor()
    private val busy=AtomicBoolean()
    private val urgent91=AtomicInteger()
    private val resume91=Runnable{kick()}
    private fun yield91(start:Int){
        if(start!=urgent91.get()){
            main.removeCallbacks(resume91)
            main.postDelayed(resume91,350)
            throw Stopped87()
        }
    }
    private val main=Handler(Looper.getMainLooper())
    private val owner get()=Cloud84.me
    private val prefs get()=app.duSharedPreferences("mail86",0)
    private const val PART=262144
    val revision=AtomicInteger()
    @Volatile var state="Connecting"
    @Volatile var typing=emptyMap<String,String>()
    @Volatile var preview=""
    @Volatile var until=0L
    @Volatile var roomOpen=""
    @Volatile private var activeUser=""
    private val uuid=Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val downloads=ConcurrentHashMap.newKeySet<String>()
    private var nextType=0L
    fun ui(f:()->Unit){main.post(f)}
    fun async(f:()->Unit){io.execute{runCatching(f).onFailure{state=error(it);revision.incrementAndGet()}}}
    @Volatile private var last951:Triple<Long,String,String>?=null
    private fun transferFault951(t:Throwable,user:String){
        last951=Triple(android.os.SystemClock.elapsedRealtime(),user,Rules951.transfer(t))
    }
    fun transfer951():String{
        if(!::db.isInitialized)return "Open DU Messages to connect."
        if(waiting88())return "Wi-Fi only is enabled. Join an unmetered network or review your transfer preference."
        val info=last951?.takeIf{it.second==owner&&android.os.SystemClock.elapsedRealtime()-it.first<600000}
        return info?.let{"Recent transfer error • "+it.third}?: "No recent transfer error observed. Check the file status for paused or queued items."
    }
    private fun error(t:Throwable)=when(t){
        is IOException->"Offline · will retry"
        else->t.message?.takeIf{it.length<108}?:"Check connection or keys"
    }
    @Synchronized fun init(c:Context){
        if(::db.isInitialized)return
        app=c.applicationContext;Cloud84.init(app)
        db=app.openOrCreateDatabase("private86.db",0,null)
        db.execSQL("CREATE TABLE IF NOT EXISTS notes(owner TEXT,id TEXT,room TEXT,stamp INTEGER,data TEXT,pending INTEGER,visible INTEGER,PRIMARY KEY(owner,id))")
        db.execSQL("CREATE TABLE IF NOT EXISTS wanted86(owner TEXT,id TEXT,PRIMARY KEY(owner,id))")
        db.execSQL("CREATE INDEX IF NOT EXISTS folders ON notes(owner,room,stamp)")
    }
    fun ready(c:Context){
        init(c)
        if(owner.isNotBlank()&&!Cloud84.privateHost(app))kick()
    }
    private fun work(){
        runCatching{
            val rules=Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val job=OneTimeWorkRequest.Builder(Retry86::class.java).setConstraints(rules)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).build()
            WorkManager.getInstance(app).enqueueUniqueWork("mail86."+owner,ExistingWorkPolicy.KEEP,job)
        }
    }
    fun kick(){
        if(!::db.isInitialized||!busy.compareAndSet(false,true))return
        net.execute{try{sync()}finally{busy.set(false)}}
    }
    private fun api(user:String,op:String,j:JSONObject=JSONObject()):JSONObject{
        check(owner==user&&!Cloud84.privateHost(app)){"Reconnect to DU Cloud"}
        val r=Cloud84.chat86(j.put("action","chat86").put("op",op))
        check(r.optString("account",user)==user&&owner==user){"DU account changed"}
        return r
    }
    fun schedule92(j:JSONObject,at:Long,done:(Boolean)->Unit){
        val user=owner
        async{
            val success=runCatching{
                val delay=at-System.currentTimeMillis()
                check(user.isNotBlank()&&owner==user&&user in j.members86()&&delay in 1000L..31536000000L)
                val id=UUID.randomUUID().toString()
                j.put("id",id).put("from",user).put("time",at).put("queued",true)
                val job=OneTimeWorkRequest.Builder(Retry86::class.java)
                    .setInitialDelay(delay,TimeUnit.MILLISECONDS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                WorkManager.getInstance(app).enqueueUniqueWork("du92.$id",ExistingWorkPolicy.KEEP,job).result.get()
                val data=Box86.seal(Box86.local,user+id,j.toString().toByteArray())
                db.execSQL("INSERT INTO notes VALUES(?,?,?,?,?,2,0)",arrayOf<Any>(user,id,j.str("room"),at,data))
            }.isSuccess
            ui{done(success)}
        }
    }
    fun scheduled92(room:String,done:(List<JSONObject>)->Unit){
        val user=owner
        async{
            val rows=read(user,"room=? AND pending=2 ORDER BY stamp",room)
            ui{if(owner==user)done(rows)}
        }
    }
    fun cancel92(id:String)=db.delete("notes","owner=? AND id=? AND pending=2",arrayOf(owner,id))==1
    private fun save(user:String,j:JSONObject){
        val rid=j.getString("id")
        val encrypted=Box86.seal(Box86.local,user+rid,j.toString().toByteArray())
        db.execSQL("INSERT OR REPLACE INTO notes VALUES(?,?,?,?,?,?,?)",
            arrayOf<Any>(user,rid,j.str("room"),j.getLong("time"),encrypted,if(j.optBoolean("queued"))1 else 0,
                if(j.str("kind") in listOf("text","file"))1 else 0))
        revision.incrementAndGet()
        if(j.str("kind") in listOf("text","file"))Deck104.mailChanged(app)
    }
    private fun read(user:String,where:String,vararg args:String):List<JSONObject>{
        val out=mutableListOf<JSONObject>()
        db.rawQuery("SELECT id,data FROM notes WHERE owner=? AND "+where,arrayOf(user,*args)).use{r->
            while(r.moveToNext()){
                val bytes=Box86.open(Box86.local,user+r.getString(0),r.getString(1))
                out.add(JSONObject(String(bytes,Charsets.UTF_8)))
            }
        }
        return out
    }
    private fun one(user:String,id:String)=read(user,"id=?",id).firstOrNull()
    fun quoted91(room:String,id:String):JSONObject?{
        if(!uuid.matches(id))return null
        return one(owner,id)?.takeIf{it.str("room")==room && it.str("kind") in listOf("text","file") && !it.optBoolean("deleted")}
    }
    fun list(room:String="",limit:Int=100):List<JSONObject>{
        val h=owner
        return if(room.isBlank())read(h,"rowid IN (SELECT rowid FROM notes WHERE owner=? AND visible=1 GROUP BY room HAVING MAX(stamp)) ORDER BY stamp DESC",h)
        else read(h,"room=? AND visible=1 ORDER BY stamp DESC LIMIT "+limit.coerceIn(1,10000),room).reversed()
    }
    fun unread90(user:String,h:String):Int{
        if(owner!=user||Private93.hidden(app,user,peerRoom86(listOf(user,h))))return 0
        val messages=read(user,"room=? AND visible=1 ORDER BY stamp DESC LIMIT 100",peerRoom86(listOf(user,h)))
        return messages.count{it.str("from")==h && !it.optBoolean("deleted") && !it.optBoolean("seen")}
    }
    private val attempts110=ConcurrentHashMap<String,Boolean>()
    private fun record110(user:String,j:JSONObject,state:Boolean?){
        val key=user+"/"+j.str("id")
        if(state==null)attempts110.remove(key) else{
            if(attempts110.size>512)attempts110.clear()
            attempts110[key]=state
        }
        if(::app.isInitialized)Deck104.mailChanged(app)
    }
    fun failed110(row:JSONObject)=attempts110[owner+"/"+row.str("id")]==false
    fun sending110(row:JSONObject)=attempts110[owner+"/"+row.str("id")]==true
    fun recent110(user:String):List<JSONObject>{
        if(owner!=user || user.isEmpty() || Private93.hidden(app,user,""))return emptyList()
        return read(user,"visible=1 ORDER BY stamp DESC LIMIT 500").filter{
            !it.optBoolean("deleted") && !Private93.hidden(app,user,it.str("room"))
        }
    }
    fun retry110(user:String,widget:Int,id:String){
        async{
            if(owner!=user || user.isBlank() || !Contact110.allowed(app,widget) || !uuid.matches(id))return@async
            val row=one(user,id)?:return@async
            if(row.str("kind")!="file" || row.optBoolean("deleted") || Private93.hidden(app,user,row.str("room")))return@async
            if(!failed110(row) && !paused87(row) && !row.optBoolean("queued"))return@async
            if(user==owner && Contact110.allowed(app,widget))transfer87(row,"")
        }
    }
    fun files()=read(owner,"visible=1 ORDER BY stamp DESC").filter{it.str("kind")=="file"&&!it.optBoolean("deleted")}
    fun folder(user:String=owner)=File(app.filesDir,"transfer86/"+user).apply{mkdirs()}
    fun local(j:JSONObject,user:String=owner):File{
        require(uuid.matches(j.str("file")))
        return File(folder(user),j.str("file"))
    }
    private fun notify(user:String,row:JSONObject){
        if(user!=owner||roomOpen==row.str("room"))return
        val hidden=Safe103.confidential||Private93.hidden(app,user,row.str("room"))
        val show=prefs.getBoolean("show",false) && !hidden
        preview=if(show)Cloud84.label(row.str("from"))+"  ·  "+row.str("text").take(34) else "DU   •   New message"
        until=android.os.SystemClock.elapsedRealtime()+16000
        if(!Cloud84.alerts(app))return
        runCatching{
            val nm=app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("messages86","DU messages",NotificationManager.IMPORTANCE_DEFAULT))
            val code=row.str("room").hashCode()
            val target=PendingIntent.getActivity(app,code,Chat86Activity.open(app,"thread",row.str("room")).setAction("du.thread."+row.str("room")),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val note=NotificationCompat.Builder(app,"messages86").setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle("DU Camera").setContentText(preview).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true).setContentIntent(target)
                .addAction(android.R.drawable.ic_dialog_email,"Open chat",target)
                .apply{
                    if(row.members86().size==2&&!hidden){
                        if(show && Build.VERSION.SDK_INT>=24 && row.str("room")==peerRoom86(row.members86())){
                            addAction(Reply93.action(app,user,row,code))
                        }
                        val caller=row.str("from")
                        val call=PendingIntent.getActivity(app,code,address86(app,caller,false).setAction("du.callback."+caller),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        addAction(android.R.drawable.sym_action_call,"Call back",call)
                    }
                }.build()
            nm.notify(code,note)
        }
    }
    fun widgetReply104(user:String,peer:String,widget:Int,value:String,done:(Boolean)->Unit){
        async{
            val ok=runCatching{
                val members=listOf(user,peer)
                val room=peerRoom86(members)
                fun permitted()=user.isNotBlank() && user==owner && peer.isNotBlank() && peer!=user &&
                    !Private93.hidden(app,user,room) && !Cloud84.privateHost(app) && !Safe103.confidential &&
                    !Call76.locked(app) && Deck104.kind(app,widget) in listOf(1,7,8) && Contact110.allowed(app,widget)
                check(permitted() && value.isNotBlank() && value.length<=3500)
                val row=checkNotNull(list(room,1).firstOrNull())
                check(!row.optBoolean("deleted") && row.members86().sorted()==members.sorted() && row.str("room")==room)
                val next=compose86(members,row.str("title"),room).put("text",value)
                    .put("id",UUID.randomUUID().toString()).put("from",user)
                    .put("time",System.currentTimeMillis()).put("queued",true)
                check(permitted())
                save(user,next)
            }.isSuccess
            done(ok)
            if(ok){urgent91.incrementAndGet();work();kick()}
        }
    }
    fun inline93(user:String,room:String,id:String,value:String,finish:()->Unit){
        async{
            try{
                if(owner!=user || Private93.hidden(app,user,room) || !prefs.getBoolean("show",false) ||
                    app.getSystemService(KeyguardManager::class.java)?.isDeviceLocked!=false)return@async
                val row=one(user,id)?:return@async
                val people=row.members86()
                if(row.str("room")!=room||people.size!=2||user !in people||row.str("from")==user||
                    peerRoom86(people)!=room||row.optBoolean("deleted")||value.length !in 1..3500)return@async
                val j=compose86(people,row.str("title"),room).put("text",value)
                    .put("id",UUID.randomUUID().toString()).put("from",user)
                    .put("time",System.currentTimeMillis()).put("queued",true)
                if(user!=owner||Private93.hidden(app,user,room))return@async
                save(user,j);urgent91.incrementAndGet();work();kick()
                if(list(room,1).firstOrNull()?.str("id")==j.str("id"))
                    app.getSystemService(NotificationManager::class.java)?.cancel(room.hashCode())
            }finally{finish()}
        }
    }
    fun send(j:JSONObject,file:File?=null){
        val user=owner
        async{
            check(user.isNotEmpty()&&user==owner&&j.members86().contains(user))
            j.put("id",UUID.randomUUID().toString()).put("from",user).put("time",System.currentTimeMillis()).put("queued",true)
            if(file!=null){
                require(file.length() in 1L..268435456L){"Select a file up to 256 MiB"}
                j.put("file",UUID.randomUUID().toString()).put("size",file.length()).put("secret",Box86.b64(Box86.key().encoded))
                file.copyTo(local(j,user))
                if(file.parentFile==app.cacheDir&&file.name.startsWith("send86-"))file.delete()
            }
            save(user,j);if(file==null)urgent91.incrementAndGet();work();kick()
        }
    }
    fun change(row:JSONObject,op:String,text:String=""){
        val j=compose86(row.members86(),row.str("title"),row.str("room"),op).put("target",row.str("id")).put("text",text.take(3500))
        send(j)
    }
    fun seen(rows:List<JSONObject>){
        val user=owner
        async{
            for(j in rows.filter{it.str("from")!=user&&!it.optBoolean("seen")}.takeLast(40)){
                val v=one(user,j.str("id"))?:continue
                if(v.optBoolean("seen"))continue
                v.put("seen",true);save(user,v);change(v,"read")
            }
        }
    }
    private fun apply86(user:String,j:JSONObject){
        val kind=j.str("kind")
        if(kind in listOf("text","file")){
            if(one(user,j.str("id"))!=null)return
            save(user,j)
            if(j.str("from")!=user){
                notify(user,j)
                change(j,"delivered")
            }
            return
        }
        val item=one(user,j.str("target"))?:return
        if(item.str("room")!=j.str("room")||item.members86()!=j.members86()||item.optBoolean("deleted"))return
        val who=j.str("from")
        when(kind){
            "delivered","read"->{
                if(who==item.str("from"))return
                if(item.str("ack."+who)!="read")item.put("ack."+who,kind)
            }
            "edit"->if(item.str("from")==who&&item.str("kind")=="text"&&!item.has("choices91"))item.put("text",j.str("text")).put("edited",true)
            "delete"->if(item.str("from")==who){
                if(item.str("kind")=="file"){local(item,user).delete();item.remove("secret")}
                item.remove("choices91");item.remove("replyId")
                item.put("deleted",true).put("text","Message deleted").put("pinned",false).remove("reply")
            }
            "react"->item.put("emoji."+who,j.str("text").take(12))
            "pin"->item.put("pinned",j.str("text")=="on")
            else->return
        }
        save(user,item)
    }
    private fun receive(user:String,row:JSONObject){
        val packet=row.getString("packet")
        Box86.verify(row.getString("device"),packet,row.getString("proof"))
        val p=JSONObject(packet)
        require(p.getInt("v")==1&&p.str("author")==row.str("author")&&uuid.matches(p.str("id")))
        val people=p.members86()
        require(people.size in 2..8&&people.contains(user)&&people.contains(p.str("author"))&&people.all{it==Cloud84.handle(it)&&it.isNotEmpty()})
        val sealed=p.getJSONObject("keys").str(Device75.public84())
        if(sealed.isEmpty())return
        val raw=Box86.open(Box86.unwrap(sealed),p.str("id"),p.getString("body"))
        val j=JSONObject(String(raw,Charsets.UTF_8))
        require(j.str("room")==peerRoom86(people)||uuid.matches(j.str("room")))
        if(uuid.matches(j.str("room"))){
            val first=read(user,"room=? LIMIT 1",j.str("room")).firstOrNull()
            require(first==null||first.members86()==people)
        }
        if(j.str("kind")=="file"){
            require(uuid.matches(j.str("file"))&&j.getLong("size") in 1L..268435456L&&Box86.raw(j.str("secret")).size==32)
        }
        val v=compose86(people,j.str("title"),j.str("room"),j.str("kind"))
        for(k in listOf("text","file","secret","size","mime","reply","replyId","rich92","choices91","target","forward"))if(j.has(k))v.put(k,j.get(k))
        v.put("from",row.str("author")).put("id",p.str("id")).put("time",row.getLong("created"))
        apply86(user,v)
    }
    private val key87 get()="strict87."+owner
    var verifiedOnly:Boolean
        get()=prefs.getBoolean(key87,false)
        set(v){prefs.edit().putBoolean(key87,v).apply();kick()}
    private data class Sample87(val start:Long,val base:Long,val now:Long,val bytes:Long)
    private val samples87=ConcurrentHashMap<String,Sample87>()
    @Volatile private var lastDraw110=0L
    private fun progress87(id:String,bytes:Long){
        val now=android.os.SystemClock.elapsedRealtime()
        if(now-lastDraw110>=5500 && !Load104.busy()){
            lastDraw110=now
            Deck104.mailChanged(app)
        }
        val old=samples87[id]
        samples87[id]=if(old==null||old.bytes>bytes||now-old.now>25000)Sample87(now,bytes,now,bytes)else old.copy(now=now,bytes=bytes)
    }
    fun rate93(j:JSONObject):String?{
        val s=samples87[j.str("file")]?:return null
        val delta=s.now-s.start
        if(delta<500||s.bytes<=s.base||paused87(j)||android.os.SystemClock.elapsedRealtime()-s.now>4500)return null
        val mbps=(s.bytes-s.base)*.008/delta
        return String.format(java.util.Locale.US,"%.2f Mbps",mbps)
    }
    fun meter87(j:JSONObject):Pair<Int,String>{
        val f=local(j);val len=j.optLong("size").coerceAtLeast(1)
        if(!j.optBoolean("queued")&&f.exists())return 100 to "Saved"
        val old=samples87[j.str("file")]
        val n=old?.bytes?:if(!j.optBoolean("queued"))File(f.path+".part").length()else 0L
        val seconds=if(old!=null&&n>old.base&&(android.os.SystemClock.elapsedRealtime()-old.now)<25000)
            ((len-n)*((old.now-old.start).coerceAtLeast(1L))/(n-old.base)/1000).coerceAtLeast(1)else 0
        val pc=(100*n/len).toInt().coerceIn(0,99)
        return pc to when{
            paused87(j)->"Paused"
            waiting88()&&j.optBoolean("queued")->"Waiting for Wi-Fi"
            n==len->"Confirming"
            seconds>0->if(seconds>=60)"About "+((seconds+59)/60)+" min left" else "About "+seconds+" s left"
            j.optBoolean("queued")->"Queued"
            else->"Ready to download"
        }
    }
    private class Stopped87:Exception()
    private fun action87(j:JSONObject)="transfer."+j.str("file")
    fun priority89(j:JSONObject)=prefs.getBoolean(action87(j)+".priority."+owner,false)
    fun toggle89(j:JSONObject){prefs.edit().putBoolean(action87(j)+".priority."+owner,!priority89(j)).apply();kick()}
    fun paused87(j:JSONObject)=prefs.getString(action87(j),"")=="pause"
    fun wifi88()=prefs.getBoolean("transfers.wifi."+owner,false)
    fun setWifi88(on:Boolean){
        prefs.edit().putBoolean("transfers.wifi."+owner,on).apply()
        if(on)workWifi88()
        kick()
    }
    private fun workWifi88(){
        val req=OneTimeWorkRequest.Builder(Retry86::class.java).setConstraints(
            Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()).build()
        WorkManager.getInstance(app).enqueueUniqueWork("du.files.wifi."+owner,ExistingWorkPolicy.KEEP,req)
    }
    private fun waiting88():Boolean{
        if(!wifi88())return false
        val manager=app.getSystemService(android.net.ConnectivityManager::class.java)?:return true
        val cap=manager.getNetworkCapabilities(manager.activeNetwork)?:return true
        return !cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
    }
    @Volatile private var pauseUntil90=0L
    fun prioritiseVoice90(congested:Boolean){
        if(congested){
            pauseUntil90=android.os.SystemClock.elapsedRealtime()+6000
            main90.removeCallbacks(resume90)
            main90.postDelayed(resume90,6100)
        }
    }
    private val main90 by lazy{android.os.Handler(android.os.Looper.getMainLooper())}
    private val resume90=Runnable{kick()}
    private fun allow87(j:JSONObject){
        if(android.os.SystemClock.elapsedRealtime()<pauseUntil90)throw Stopped87()
        if(waiting88()){workWifi88();throw Stopped87()}
        if(!prefs.getString(action87(j),"").isNullOrEmpty())throw Stopped87()
    }
    fun transfer87(j:JSONObject,op:String){
        val id=j.str("file");val user=owner
        if(!uuid.matches(id))return
        prefs.edit().putString(action87(j),op).apply()
        revision.incrementAndGet()
        if(op=="pause")return
        if(op=="cancel"){
            async{
                synchronized(syncLock86){
                    val v=one(user,j.str("id"))?:return@synchronized
                    if(v.optBoolean("queued")){
                        db.delete("notes","owner=? AND id=? AND pending=1",arrayOf(user,v.str("id")))
                        local(v,user).delete()
                        net.execute{runCatching{api(user,"cancel87",JSONObject().put("id",id))}}
                    }else{
                        db.delete("wanted86","owner=? AND id=?",arrayOf(user,v.str("id")))
                        File(local(v,user).path+".part").delete()
                    }
                    samples87.remove(id)
                    revision.incrementAndGet()
                }
            }
        }else{
            if(j.optBoolean("queued")){work();kick()}else fetch(j){}
        }
    }
    fun quota87(done:(String)->Unit){
        val user=owner
        net.execute{
            val msg=runCatching{val r=api(user,"quota87")
                val left=(r.getInt("max")-r.getInt("used")).coerceAtLeast(0)/4
                "$left MiB available   /   512 MiB per 30 days"
            }.getOrDefault("Quota unavailable   •   Reconnect to check")
            ui{if(user==owner)done(msg)}
        }
    }
    fun ids88(user:String):Set<String>{
        require(user.isNotBlank()&&user==owner)
        val ids=mutableSetOf<String>()
        db.rawQuery("SELECT id FROM notes WHERE owner=? AND visible=1",arrayOf(user)).use{while(it.moveToNext())ids.add(it.getString(0))}
        return ids
    }
    fun archive87(user:String):JSONArray{
        require(user.isNotBlank()&&owner==user)
        val rows=read(user,"visible=1 AND pending=0 ORDER BY stamp ASC LIMIT 10001")
        check(rows.size<=10000){"Archive limit is 10,000 saved entries"}
        return JSONArray(rows)
    }
    fun merge87(user:String,rows:JSONArray):Int{
        require(user==owner&&rows.length()<=10000&&user.isNotBlank())
        var count=0
        db.beginTransaction()
        try{
            for(i in 0 until rows.length()){
                val j=rows.getJSONObject(i)
                require(uuid.matches(j.str("id"))&&j.str("kind") in listOf("text","file")&&!j.optBoolean("queued")&&user in j.members86())
                if(j.str("kind")=="file"&&!j.optBoolean("deleted"))require(uuid.matches(j.str("file")))
                if(one(user,j.str("id"))==null){save(user,j);count++}
            }
            require(owner==user)
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
        return count
    }

    private fun upload(user:String,j:JSONObject)=FileMotion105.transfer(app){uploadBody105(user,j)}
    private fun uploadBody105(user:String,j:JSONObject){
        val file=local(j,user)
        val size=j.getLong("size")
        require(file.length()==size){"Original is missing"}
        val id=j.str("file")
        val count=((size+PART-1)/PART).toInt()
        allow87(j)
        val res=api(user,"begin",JSONObject().put("members",j.getJSONArray("members")).put("id",id).put("parts",count))
        val key=Box86.aes(j.str("secret"))
        RandomAccessFile(file,"r").use{source->
            val ticket=urgent91.get()
            var index=res.getInt("cursor")
            val dual=res.optBoolean("parallel92") && prefs.getBoolean("parallel92",true)
            progress87(id,index.toLong()*PART)
            Task992.set("file","Upload  "+(100L*index/maxOf(1,count))+"%")
            while(index<count){
                yield91(ticket);allow87(j)
                val end=minOf(count,index+if(dual && !Cloud84.live)2 else 1)
                val tasks=(index until end).map{i->
                    val offset=i.toLong()*PART;source.seek(offset)
                    val data=ByteArray(minOf(PART.toLong(),size-offset).toInt());source.readFully(data)
                    Callable {
                        yield91(ticket);allow87(j)
                        api(user,"part",JSONObject().put("id",id).put("part",i).put("parallel92",dual)
                            .put("data",Box86.seal(key,"file86/"+id+"/"+i,data))).getInt("cursor")
                    }
                }
                state="Sending file   "+(100*index/count)+"%"
                val confirmed=chunks92.invokeAll(tasks).maxOf{
                    try{it.get()}catch(e:ExecutionException){throw (e.cause?:e)}
                }
                check(confirmed in end..count){"Resume from last confirmed part"}
                index=confirmed
                progress87(id,minOf(size,index.toLong()*PART))
                Task992.set("file",if(index<count)"Upload  "+(100L*index/count)+"%" else null)
            }
        }
    }
    private fun post(user:String,j:JSONObject){
        val people=j.members86()
        val members=JSONArray(people)
        val reply=api(user,"keys",JSONObject().put("members",members)).getJSONObject("keys")
        val key=Box86.key();val wrapped=JSONObject()
        for(h in people){
            val keys=reply.getJSONArray(h)
            check(keys.length()>0){Cloud84.label(h)+" needs to open Camera 92 or later"}
            for(k in 0 until keys.length()){
                val info=keys.getJSONObject(k)
                val device=info.str("device");val box=info.str("box")
                val hash=Box86.fingerprint(device,box)
                val pin="pin."+user+"."+h+"."+device
                check(prefs.getString(pin,hash)==hash){"Key mismatch. Verify the device."}
                if(!prefs.contains(pin))prefs.edit().putString(pin,hash).apply()
                wrapped.put(device,Box86.wrap(key,box))
            }
            val set=(0 until keys.length()).map{keys.getJSONObject(it).str("device")}.sorted().joinToString()
            if(verifiedOnly&&h!=user&&j.str("kind") in listOf("text","file","edit","reaction")){
                check(prefs.getString("checked87."+user+"."+h,"")==set){"Verify devices before sending"}
            }
            check(prefs.getString("approved."+user+"."+h,set)==set){"Device changed. Compare keys in chat."}
            prefs.edit().putString("approved."+user+"."+h,set).apply()
        }
        if(j.str("kind")=="file"){upload(user,j);allow87(j)}
        val id=j.str("id")
        val data=JSONObject()
        for(k in listOf("room","title","kind","text","file","secret","size","mime","reply","replyId","rich92","choices91","target","forward"))if(j.has(k))data.put(k,j.get(k))
        if(j.str("kind")=="file")allow87(j)
        val packet=JSONObject().put("v",1).put("id",id).put("author",user).put("members",members)
            .put("keys",wrapped).put("body",Box86.seal(key,id,data.toString().toByteArray())).toString()
        api(user,"post",JSONObject().put("members",members).put("packet",packet).put("proof",Device75.sign("DU86\n"+packet)))
        if(j.str("kind") in listOf("text","file")){
            j.remove("queued");save(user,j)
            samples87.remove(j.str("file"))
        }else{
            apply86(user,j);db.delete("notes","owner=? AND id=?",arrayOf(user,id))
        }
    }
    fun keyList(people:List<String>,show:(String,String,Boolean,()->Unit)->Unit){
        val user=owner
        net.execute{
            runCatching{
                val reply=api(user,"keys",JSONObject().put("members",JSONArray(people))).getJSONObject("keys")
                val edit=prefs.edit()
                var complete=people.distinct().size==2&&user in people
                var changed=false
                val text=people.sorted().joinToString("\n\n"){h->
                    val keys=reply.getJSONArray(h)
                    val list=(0 until keys.length()).map{keys.getJSONObject(it)}.sortedBy{it.str("device")}
                    if(list.isEmpty() || h==user&&list.none{it.str("device")==Device75.public84()&&it.str("box")==Box86.public})complete=false
                    val set=list.map{it.str("device")}.sorted().joinToString()
                    if(prefs.getString("checked87."+user+"."+h,set)!=set)changed=true
                    for(dev in list){
                        val k="pin."+user+"."+h+"."+dev.str("device")
                        val f=Box86.fingerprint(dev.str("device"),dev.str("box"))
                        if(prefs.getString(k,f)!=f)changed=true
                    }
                    if(list.isNotEmpty()){
                        edit.putString("approved."+user+"."+h,set).putString("checked87."+user+"."+h,set)
                        list.forEach{v->edit.putString("pin."+user+"."+h+"."+v.str("device"),Box86.fingerprint(v.str("device"),v.str("box")))}
                    }
                    Cloud84.label(h)+"\n"+list.joinToString("\n\n"){Box86.fingerprint(it.str("device"),it.str("box"))}.ifBlank{"No chat device"}
                }
                val code=if(complete)"DU-VERIFY-88/"+Device75.digest(text.toByteArray())else ""
                ui{if(owner==user)show(text,code,changed,{if(owner==user){edit.apply();kick()}})}
            }.onFailure{state=error(it)}
        }
    }
    private val syncLock86=Any()
    fun sync():Boolean=synchronized(syncLock86){batch86()}
    private fun batch86():Boolean{
        val user=owner
        if(user.isBlank()||Cloud84.privateHost(app))return true
        return runCatching{
            if(activeUser!=user){
                api(user,"register",JSONObject().put("box",Box86.public))
                activeUser=user
            }
            var err=""
            val cursor="since."+user
            val result=api(user,"mail",JSONObject().put("since",prefs.getLong(cursor,0)))
            val rows=result.getJSONArray("rows")
            val typed=result.getJSONArray("typing")
            typing=(0 until typed.length()).associate{val r=typed.getJSONObject(it);r.str("room") to r.str("author")}
            for(i in 0 until rows.length()){
                val row=rows.getJSONObject(i)
                runCatching{receive(user,row)}.onFailure{err="An unverified message was skipped"}
                prefs.edit().putLong(cursor,row.getLong("seq")).apply()
            }
            db.execSQL("UPDATE notes SET pending=1,visible=1 WHERE owner=? AND pending=2 AND stamp<=?",arrayOf<Any>(user,System.currentTimeMillis()))
            val wait=waiting88()
            val ready=read(user,"pending=1 ORDER BY stamp ASC").filterNot{paused87(it)}
            if(wait&&ready.any{it.str("kind")=="file"})workWifi88()
            val pending=ready.filterNot{wait&&it.str("kind")=="file"}.sortedBy{if(it.str("kind")!="file")0 else if(priority89(it))1 else 2}.take(48)
            for(j in pending){
                try{
                    if(j.str("kind")=="file")allow87(j)
                    record110(user,j,true);post(user,j);record110(user,j,null)
                }catch(stop:Stopped87){record110(user,j,null)}catch(t:Exception){record110(user,j,false);if(j.str("kind")=="file")transferFault951(t,user);err=error(t);if(t is IOException)break}
            }
            for(v in read(user,"id IN (SELECT id FROM wanted86 WHERE owner=?)",user).filter{!it.optBoolean("deleted")}.sortedByDescending{priority89(it)})if(!paused87(v)&&downloads.add(v.str("file"))){try{record110(user,v,true);download(user,v);record110(user,v,null)}catch(stop:Stopped87){record110(user,v,null)}catch(e:Exception){record110(user,v,false);transferFault951(e,user);err=error(e)}finally{downloads.remove(v.str("file"))}}
            state=err.ifBlank{"Connected"}
            val more=rows.length()==24||pending.size>=48
            if(more&&err.isBlank())main.postDelayed({kick()},500)
            err.isBlank()&&!more
        }.getOrElse{state=error(it);false}
    }
    fun typing(members:List<String>,room:String){
        val now=android.os.SystemClock.elapsedRealtime()
        if(now<nextType)return
        nextType=now+3100
        net.execute{runCatching{api(owner,"typing",JSONObject().put("members",JSONArray(members)).put("room",room))}}
    }
    fun fetch(j:JSONObject,done:(File)->Unit){
        val user=owner;val f=local(j,user)
        if(f.exists()){done(f);return}
        val id=j.str("file")
        if(!downloads.add(id))return
        prefs.edit().remove(action87(j)).apply()
        async{
            db.execSQL("INSERT OR IGNORE INTO wanted86 VALUES(?,?)",arrayOf<Any>(user,j.str("id")))
            work()
            net.execute{
                try{record110(user,j,true);download(user,j);record110(user,j,null);ui{if(user==owner)done(f)}}catch(e:Exception){record110(user,j,if(e is Stopped87)null else false);transferFault951(e,user);state=error(e);work()}finally{downloads.remove(id)}
            }
        }
    }
    private fun download(user:String,j:JSONObject)=FileMotion105.transfer(app){downloadBody105(user,j)}
    private fun downloadBody105(user:String,j:JSONObject){
        val f=local(j,user);val id=j.str("file")
        val tmp=File(f.path+".part")
        val size=j.getLong("size")
        require(size in 1L..268435456L){"Invalid file size"}
        if(!f.exists()){
            RandomAccessFile(tmp,"rw").use{out->
                if(out.length()>size)out.setLength(0)
                val start=(out.length()/PART).toInt()
                out.seek(start.toLong()*PART)
                val count=((size+PART-1)/PART).toInt()
                val key=Box86.aes(j.str("secret"))
                val ticket=urgent91.get()
                for(i in start until count){
                    if(Thread.holdsLock(syncLock86))yield91(ticket)
                    allow87(j);progress87(id,i.toLong()*PART)
                    Task992.set("file","Download  "+(100L*i/count)+"%")
                    state="Downloading   "+(100*i/count)+"%"
                    val block=api(user,"read",JSONObject().put("id",id).put("part",i))
                    val data=Box86.open(key,"file86/"+id+"/"+i,block.getString("data"))
                    require(data.size==minOf(PART.toLong(),size-i.toLong()*PART).toInt());out.write(data)
                }
                allow87(j);require(out.length()==size)
            }
            check(tmp.renameTo(f))
        }
        db.delete("wanted86","owner=? AND id=?",arrayOf(user,j.str("id")))
        if(one(user,j.str("id"))?.optBoolean("deleted")!=false){
            f.delete();throw IOException("Removed")
        }
        Task992.set("file",null);samples87.remove(id);revision.incrementAndGet();state="Connected"
    }
}
