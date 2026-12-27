package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.*
import android.security.keystore.*
import android.util.Base64
import com.sentongoharuna.du.Device75
import org.json.*
import java.net.URL
import java.security.KeyStore
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection

internal object Cloud84 {
    const val ENDPOINT="https://du-call-network.haruna52.chatgpt.site"
    private const val alias="du84.recovery"
    private val io=Executors.newSingleThreadExecutor()
    private val inbox=Executors.newSingleThreadExecutor()
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var app:Context
    private val prefs get()=app.duSharedPreferences("network84",Context.MODE_PRIVATE)
    private var event:((JSONObject)->Unit)?=null
    private var lost:(()->Unit)?=null
    private var pollPending=false
    private var gen=0
    private var clear=false
    private var failures=0
    private var heartbeat=0L
    private var pulse=0L
    var live=false
    var listener=false
    val me get()=prefs.getString("me","").orEmpty()
    val number get()=if(me.isEmpty())"" else label(me)
    fun label(h:String)=if(h.matches(Regex("d[1-9][0-9]{8}")))"DU-"+h.drop(1) else h
    fun handle(raw:String):String{
        val n=raw.trim().lowercase(java.util.Locale.ROOT).removePrefix("@").replace(Regex("[ -]"),"").removePrefix("du").removePrefix("d")
        return if(n.matches(Regex("[1-9][0-9]{8}")))"d"+n else ""
    }
    fun init(c:Context){app=c.applicationContext}
    fun privateHost(c:Context)=c.duSharedPreferences("network84",0).getBoolean("private",false)
    fun alerts(c:Context)=c.duSharedPreferences("network84",0).getBoolean("listen",false)
    fun local(on:Boolean){prefs.edit().putBoolean("private",on).apply();if(on)listen(false)}
    fun launch(a:Activity){
        init(a)
        if(privateHost(a))return
        if(alerts(a)&&me.isNotBlank())listen(true)
        ensure({},{})
        if(alerts(a))listen(true)
    }
    fun listen(on:Boolean){
        prefs.edit().putBoolean("listen",on).apply()
        WakeRenewal90.schedule(app,on&&!privateHost(app))
        val i=Intent(app,CloudReceiver84::class.java)
        if(!on){
            Signal92.close();Relay85.push=false
            if(me.isNotBlank())api("push",JSONObject(),{Relay85.push=false},{})
            app.stopService(i);return
        }
        if(me.isNotBlank())Relay85.refresh(app,true)
        runCatching{if(Build.VERSION.SDK_INT>=26)app.startForegroundService(i) else app.startService(i)}
            .onFailure{Pulse87.event(app,"Listener start blocked") }
    }
    private fun secret(key:String,new:String?=null):String{
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        val k=ks.getKey(alias,null) as? SecretKey ?:KeyGenerator.getInstance("AES","AndroidKeyStore").run{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        if(new!=null){
            cipher.init(Cipher.ENCRYPT_MODE,k)
            check(prefs.edit().putString(key,Base64.encodeToString(cipher.iv+cipher.doFinal(new.toByteArray()),Base64.NO_WRAP)).commit())
            return new
        }
        val raw=Base64.decode(requireNotNull(prefs.getString(key,null)),Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE,k,GCMParameterSpec(128,raw,0,12))
        return String(cipher.doFinal(raw,12,raw.size-12),Charsets.UTF_8)
    }
    // Android KeyStore returns a DER signature. Web Crypto transports fixed-width r and s.
    internal fun vaultProof103(text:String):String{require(JSONObject(text).getString("action")=="vault103");return signature(text)}
    private fun signature(text:String):String{
        val der=Device75.bytes(Device75.sign("DU84\n"+text))
        check(der.size in 8..72&&der[0].toInt()==48)
        var pos=2
        val raw=ByteArray(64)
        for(i in 0..1){
            check(der[pos++].toInt()==2)
            val length=der[pos++].toInt()
            check(length in 1..33 && pos+length<=der.size)
            val n=minOf(32,length)
            System.arraycopy(der,pos+length-n,raw,(i+1)*32-n,n)
            pos+=length
        }
        check(pos==der.size)
        return Device75.hex(raw)
    }
    private class ServiceError(val description:String):Exception(description)
    @Volatile var serverMs93:Long?=null
        private set
    internal fun chat86(data:JSONObject)=request(data)
    private fun request(data:JSONObject):JSONObject{
        val settings=app.duSharedPreferences("du.private75",0)
        if(settings.getBoolean("wifi77",false)){
            val cm=app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            if(cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)!=true)
                throw ServiceError("Wi-Fi only · waiting for Wi-Fi")
        }
        val body=data.put("nonce",UUID.randomUUID().toString()).put("time",System.currentTimeMillis()).toString()
        val payload=JSONObject().put("body",body).put("pub",Device75.public84()).put("sig",signature(body)).toString().toByteArray()
        if(data.optString("action")=="poll" && !data.optBoolean("wait85") && prefs.getBoolean("socket92",true)){
            runCatching{Signal92.poll(payload)}.getOrNull()?.let{return it}
        }
        val c=URL(ENDPOINT+"/v5").openConnection() as HttpsURLConnection
        try{
            c.connectTimeout=8500;c.readTimeout=16000;c.instanceFollowRedirects=false
            c.doOutput=true;c.requestMethod="POST";c.useCaches=false
            c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(payload.size)
            c.outputStream.use{it.write(payload)}
            val ok=c.responseCode==200
            if(ok&&data.optString("action")!="poll"){
                c.getHeaderField("Server-Timing")?.substringAfter("du;dur=","")?.substringBefore(",")?.toLongOrNull()?.let{serverMs93=it}
            }
            val result=JSONObject((if(ok)c.inputStream else c.errorStream).bufferedReader().use{it.readText()})
            if(!ok)throw ServiceError(result.optString("error","Check your DU account"))
            return result
        }finally{c.disconnect()}
    }
    private fun error(t:Throwable)=(t as? ServiceError)?.description?:"Network unavailable · try again"
    private fun async(work:()->JSONObject,ok:(JSONObject)->Unit,fail:(String)->Unit){
        io.execute{
            try{val v=work();handler.post{ok(v)}}catch(t:Exception){handler.post{fail(error(t))}}
        }
    }
    private fun remember(v:JSONObject):JSONObject{
        val h=v.getString("h");check(handle(h)==h)
        val e=prefs.edit()
        if(h!=me)e.remove("ack").remove("recent").remove("saved")
        check(e.putString("me",h).putString("card",v.toString()).commit())
        handler.post{Mail86.ready(app)}
        return v
    }
    private fun verifier(s:String)=Device75.digest(("DU84:"+s).toByteArray())
    fun settings92(payload:JSONObject,ok:(JSONObject)->Unit,fail:(String)->Unit){
        val user=me
        async({check(me==user && user.isNotBlank() && !privateHost(app));request(payload)},
            {if(me==user)ok(it)},{if(me==user)fail(it)})
    }
    fun api(op:String,v:JSONObject,ok:(JSONObject)->Unit,fail:(String)->Unit)=async({
        request(v.put("action","plus85").put("op",op))
    },ok,fail)
    fun ensure(ok:(JSONObject)->Unit,fail:(String)->Unit)=async({
        if(me.isNotBlank())remember(request(JSONObject().put("action","me")))
        else{
            val s=if(prefs.contains("secret"))secret("secret")else secret("secret",Device75.random())
            remember(request(JSONObject().put("action","enrol").put("recovery",verifier(s))))
        }
    },ok,fail)
    fun recover(h:String,code:String,ok:(JSONObject)->Unit,fail:(String)->Unit)=async({
        val s=secret("new",Device75.random())
        val res=request(JSONObject().put("action","recover").put("target",h).put("code",code).put("recovery",verifier(s)))
        secret("secret",s);prefs.edit().remove("new").apply();remember(res)
    },ok,fail)
    fun showKey(ok:(String)->Unit,fail:(String)->Unit)=async({JSONObject().put("code",secret("secret"))},{ok(it.getString("code"))},fail)
    fun card():JSONObject=JSONObject(prefs.getString("card","{}")?:"{}")
    fun update(name:String,photo:String,quiet:Boolean,ok:(JSONObject)->Unit,fail:(String)->Unit)=async({
        remember(request(JSONObject().put("action","profile").put("name",name).put("photo",photo).put("quiet",quiet)))
    },ok,fail)
    fun find(h:String,ok:(JSONObject)->Unit,fail:(String)->Unit)=async({request(JSONObject().put("action","find").put("target",h))},ok,fail)
    fun block(h:String,on:Boolean,report:Boolean,ok:(JSONObject)->Unit,fail:(String)->Unit)=async({
        remember(request(JSONObject().put("action",if(report)"report" else "block").put("target",h).put("on",on)))
    },ok,fail)
    fun save(h:String,n:String){
        val list=saved()
        if(n.isBlank())list.remove(h)else list.put(h,n.trim().take(65))
        prefs.edit().putString("saved",list.toString()).apply()
    }
    fun saved()=JSONObject(prefs.getString("saved","{}")?:"{}")
    fun history()=JSONArray(prefs.getString("recent","[]")?:"[]")
    fun record(h:String,key:String,what:String,at:Long=System.currentTimeMillis(),video:Boolean=false){
        if(handle(h).isBlank())return
        val old=history();val list=JSONArray()
        list.put(JSONObject().put("h",h).put("id",key).put("when",at).put("what",what).put("video86",video||what=="Video"))
        for(i in 0 until minOf(old.length(),499)){
            val v=old.getJSONObject(i)
            if(v.optString("id")==key&&v.optBoolean("video86"))list.getJSONObject(0).put("video86",true)
            if(v.optString("id")!=key)list.put(v)
            else if(what=="Missed"&&v.optString("what")!="Missed")return
        }
        prefs.edit().putString("recent",list.toString()).apply();DeskWidget86.refresh(app,true)
    }
    fun finish85(id:String,seconds:Long,bytes:Long,path:String,breaks:Int=0,gap:Long=0L,switches:Int=0){
        val list=history()
        for(i in 0 until list.length()){
            val row=list.getJSONObject(i)
            if(row.optString("id")==id){
                row.put("seconds87",seconds).put("bytes87",bytes).put("route87",path)
                row.put("drops88",breaks).put("gap88",gap).put("routes88",switches)
                row.put("details","   ·   "+seconds+" s   ·   "+(bytes/1024)+" KiB media   ·   "+path+
                    "\n"+switches+" switches   ·   "+breaks+" interruptions   ·   "+gap+" ms offline")
                prefs.edit().putString("recent",list.toString()).apply();DeskWidget86.refresh(app,true)
                break
            }
        }
    }
    fun remove86(id:String){
        val old=history();val next=JSONArray()
        for(i in 0 until old.length())if(old.getJSONObject(i).str("id")!=id)next.put(old.getJSONObject(i))
        prefs.edit().putString("recent",next.toString()).apply()
        DeskWidget86.refresh(app,true)
    }
    fun clearHistory(){prefs.edit().remove("recent").apply();DeskWidget86.refresh(app,true)}
    fun attach(receive:(JSONObject)->Unit,offline:()->Unit){
        event=receive;lost=offline;gen++;failures=0;speed()
    }
    fun detach(){Signal92.close();gen++;event=null;lost=null;live=false}
    private val tick=Runnable{poll()}
    fun speed(){pulse=SystemClock.elapsedRealtime()+9000;handler.removeCallbacks(tick);handler.post(tick)}
    private fun schedule(ms:Long){handler.removeCallbacks(tick);handler.postDelayed(tick,ms)}
    // The device can discover several candidate routes while the call is already up.
    // Once it ends, discard any unsent candidates and allow the ordered bye to go next.
    private val ending=java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    internal fun finishing84()=ending.isNotEmpty()
    fun send(e:JSONObject,deliver:(JSONObject)->Unit,failure:(String)->Unit):Boolean{
        val type=e.optString("type")
        if(type !in setOf("plan80","rtc","group79","progress90"))return false
        if(type!="plan80")speed()
        val clone=JSONObject(e.toString())
        val owner=me
        val id=clone.optString("id")
        val kind=if(type=="rtc")clone.optString("kind")else ""
        if(kind=="bye")ending.add(id)
        async({
            check(me==owner)
            if(kind=="ice"&&ending.contains(id))JSONObject()
            else{
                val payload=JSONObject().put("action","send").put("event",clone)
                try{request(payload)}catch(t:java.io.IOException){
                    if(kind!="bye"||owner!=me)throw t
                    request(payload)
                }
            }
        },{r->
            if(kind=="bye")ending.remove(id)
            if(owner==me){
                if(kind=="offer"&&clone.optString("mode")=="call")Receipts952.event(id,"sent",true)
                events(r,deliver)
            }
        },{why->
            if(kind=="bye")ending.remove(id)
            failure(why)
        })
        return true
    }
    private fun events(r:JSONObject,action:(JSONObject)->Unit){
        val stream=r.optJSONArray("events")?:return
        for(i in 0 until stream.length())action(stream.getJSONObject(i))
    }
    private fun poll(){
        if(pollPending||privateHost(app)||(!listener&&event==null))return
        if(me.isBlank()){schedule(5000);return}
        val seq=prefs.getLong("ack",0L);val epoch=gen;val account92=me
        val beat=live&&SystemClock.elapsedRealtime()-heartbeat>25000
        val b=JSONObject().put("action","poll").put("ack",seq).put("clear",clear).put("live",beat).put("wait85",listener&&event==null&&SystemClock.elapsedRealtime()>=pulse)
        if(b.optBoolean("wait85"))Signal92.close()
        else if(!live && pulse<=SystemClock.elapsedRealtime() && event!=null && Signal92.connected())b.put("stream93",true)
        pollPending=true
        inbox.execute{
            val r=runCatching{request(b)}.getOrNull()
            handler.post{
                pollPending=false
                if(epoch!=gen||me!=account92||privateHost(app)){schedule(120);return@post}
                if(r==null){
                    if(++failures==2)lost?.invoke()
                    schedule((if(failures<3)750L else if(failures<5)2500L else 8000L)+kotlin.random.Random.nextLong(50,450));return@post
                }
                if(r.optString("account85",me)!=me){
                    prefs.edit().remove("ack").apply()
                    ensure({lost?.invoke();speed()},{schedule(8000)})
                    return@post
                }
                failures=0
                Pulse87.beat(app)
                if(beat)heartbeat=SystemClock.elapsedRealtime()
                val callback=event
                val next=r.optLong("ack",seq)
                var hold=false
                events(r){v->
                    val kind=v.optString("kind")
                    val h=v.optString("from")
                    if(v.str("type")=="settled88"){
                        val id=v.str("id")
                        if(Pulse87.prefs(app).getString("ring","")==id)CloudReceiver84.dismiss(app)
                        val old=history()
                        if((0 until old.length()).none{old.getJSONObject(it).let{row->row.str("id")==id&&row.str("what")!="Missed"}})
                            record(h,id,if(v.optBoolean("answered"))"Answered elsewhere" else "Declined elsewhere",v.optLong("at"))
                        callback?.invoke(JSONObject().put("kind","bye").put("type","rtc").put("from",h).put("id",id))
                    }else if(v.optString("type")=="sync86"){Mail86.ready(app)}else if(v.optString("type")=="history84"){
                        val key=v.str("id")
                        val old=history()
                        if((0 until old.length()).none{old.getJSONObject(it).str("id")==key}){
                            record(h,key,"Missed",v.optLong("at"),v.optBoolean("video"))
                            if(callback==null&&alerts(app))CloudReceiver84.incoming(app,v)
                        }
                    }else if(callback!=null){
                        if(kind!="offer"||v.optLong("until")>System.currentTimeMillis())callback(v)
                    }else{
                        if(kind=="offer"||kind=="ice"||v.optString("op")=="invite")hold=true
                        CloudReceiver84.incoming(app,v)
                    }
                }
                clear=next>seq&&!hold
                if(clear)prefs.edit().putLong("ack",next).apply()
                schedule(when{
                    pulse>SystemClock.elapsedRealtime()->280L
                    live->480L
                    b.optBoolean("stream93")&&Signal92.connected()->850L
                    callback!=null->1900L
                    hold->2600L
                    else->750L
                })
            }
        }
    }
}
