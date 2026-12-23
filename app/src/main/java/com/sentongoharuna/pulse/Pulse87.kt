package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.net.*
import android.os.*
import androidx.work.*
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

/** A wake message conveys no caller data. Re-read the signed mailbox without acknowledging it. */
internal class RingWork87(c:Context,p:WorkerParameters):Worker(c,p){
    override fun doWork():Result{
        val c=applicationContext
        Cloud84.init(c)
        if(!Cloud84.alerts(c)||Cloud84.privateHost(c)||Cloud84.me.isBlank())return Result.success()
        return runCatching{
            val user=Cloud84.me
            val cursor=c.duSharedPreferences("network84",0).getLong("ack",0L)
            val stream=Cloud84.chat86(JSONObject().put("action","poll").put("clear",false).put("ack",cursor)).getJSONArray("events")
            if(!Cloud84.alerts(c)||user!=Cloud84.me||Cloud84.privateHost(c))return Result.success()
            for(i in 0 until stream.length()){
                val e=stream.getJSONObject(i)
                if(e.str("kind")=="offer"&&e.optLong("until")>System.currentTimeMillis()&&IslandAppCallState.stage !in listOf(IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.ACTIVE))CloudReceiver84.incoming(c,e)
                if(e.str("type")=="settled88"||e.str("kind")=="bye")CloudReceiver84.incoming(c,e)
                if(e.str("type")=="sync86")Mail86.ready(c)
            }
            Pulse87.beat(c)
            Result.success()
        }.getOrElse{if(runAttemptCount<1)Result.retry()else Result.failure()}
    }
}
/** Renew the 28-day registration even when the call screen stays closed. */
internal class WakeRenewal90(c:Context,p:WorkerParameters):Worker(c,p){
    companion object {
        fun schedule(c:Context,on:Boolean){
            val work=WorkManager.getInstance(c)
            val id="du.push.renew90"
            if(!on){work.cancelUniqueWork(id);return}
            val task=PeriodicWorkRequestBuilder<WakeRenewal90>(1,java.util.concurrent.TimeUnit.DAYS)
                .setInitialDelay(1,java.util.concurrent.TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            work.enqueueUniquePeriodicWork(id,ExistingPeriodicWorkPolicy.KEEP,task)
        }
    }
    override fun doWork():Result{
        val c=applicationContext
        Cloud84.init(c)
        val owner=Cloud84.me
        fun allowed()=!isStopped && owner.isNotBlank() && owner==Cloud84.me && Cloud84.alerts(c)&&!Cloud84.privateHost(c)
        if(!allowed())return Result.success()
        return runCatching{
            fun request(op:String,data:JSONObject=JSONObject())=Cloud84.chat86(data.put("action","plus85").put("op",op))
            val config=request("services").optJSONObject("push")?:return Result.success()
            if(!allowed())return Result.success()
            Relay85.initialise90(c,config)
            val token=com.google.android.gms.tasks.Tasks.await(
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token,25,java.util.concurrent.TimeUnit.SECONDS)
            if(!allowed())return Result.success()
            request("push",JSONObject().put("token",token))
            if(owner==Cloud84.me&&!Cloud84.alerts(c))request("push")
            Result.success()
        }.getOrElse{if(runAttemptCount<3 && allowed())Result.retry() else Result.success()}
    }
}

internal object Pulse87{
    fun prefs(c:Context)=c.duSharedPreferences("continuity87",0)
    private fun key()=Cloud84.me+"."
    fun route(c:Context):String=runCatching{
        val m=c.getSystemService(ConnectivityManager::class.java)
        val cap=m?.let{it.getNetworkCapabilities(it.activeNetwork)}
        when{
            cap==null->"Offline"
            !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)->"Checking internet"
            cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
            cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
            cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile data"
            else->"Connected"
        }
    }.getOrDefault("Check data")
    fun readiness(c:Context):String{
        val nm=c.getSystemService(NotificationManager::class.java)
        val channel=if(Build.VERSION.SDK_INT>=26)nm?.getNotificationChannel("du84.calls")else null
        return when{
            Cloud84.privateHost(c)->"Private host"
            !Cloud84.alerts(c)->"Alerts off"
            nm?.areNotificationsEnabled()!=true->"Notifications blocked"
            channel?.importance==0->"Ring channel muted"
            channel!=null&&(channel.importance<NotificationManager.IMPORTANCE_DEFAULT||channel.sound==null)->"Check ring sound"
            Cloud84.listener->"Listener active"
            Relay85.push->"Push registered"
            else->"Check listener"
        }
    }
    fun wake(c:Context){
        val req=OneTimeWorkRequestBuilder<RingWork87>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST).build()
        WorkManager.getInstance(c).enqueueUniqueWork("du87.ring",ExistingWorkPolicy.KEEP,req)
    }
    @Synchronized fun event(c:Context,s:String){
        val p=prefs(c);val k=key()+"events"
        val line=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.MEDIUM).format(Date())+"    "+s
        p.edit().putString(k,(listOf(line)+p.getString(k,"").orEmpty().lines()).take(24).joinToString("\n")).apply()
    }
    fun records(c:Context)=prefs(c).getString(key()+"events","").orEmpty()
    fun clear(c:Context)=prefs(c).edit().remove(key()+"events").apply()
    fun beat(c:Context){
        val now=System.currentTimeMillis()
        if(now-prefs(c).getLong(key()+"last",0L)>15000)prefs(c).edit().putLong(key()+"last",now).apply()
    }
    fun last(c:Context):String{
        val t=prefs(c).getLong(key()+"last",0L)
        return if(t==0L)"Waiting for first check" else longTime86(t)
    }
    @Synchronized fun timeline89(c:Context,id:String,stage:String){
        if(id.isBlank())return
        val p=prefs(c);val now=System.currentTimeMillis()
        val marker=key()+"invite89"
        if(p.getString(marker,"")!=id||now-p.getLong(marker+".at",0)>90000){
            p.edit().putString(marker,id).putLong(marker+".at",now).apply()
            event(c,"Invitation received")
        }
        val elapsed=now-p.getLong(marker+".at",now)
        if(stage.isNotEmpty())event(c,stage+"   +"+elapsed.coerceAtLeast(0)+" ms")
    }
    @Synchronized fun fresh(c:Context,id:String):Boolean{
        if(id.isBlank()||!Cloud84.alerts(c))return false
        val p=prefs(c)
        val now=System.currentTimeMillis()
        val prefix=key()+"rings89."
        val slot=prefix+id
        if(now-p.getLong(slot,0L) in 0..58000L)return false
        val editor=p.edit()
        for((k,v)in p.all)if(k.startsWith(prefix)&&v is Long&&now-v>58000L)editor.remove(k)
        editor.putLong(slot,now).putString("ring",id).putLong("stamp",now).apply()
        timeline89(c,id,"Delivered")
        return true
    }
    @Synchronized fun failed90(c:Context,id:String){
        val p=prefs(c)
        val edit=p.edit().remove(key()+"rings89."+id)
        if(p.getString("ring","")==id)edit.remove("ring")
        edit.apply()
        event(c,"Incoming alert failed · retry enabled")
    }
    fun posted(c:Context,id:String){
        if(id.isEmpty())return
        val locked=c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true
        timeline89(c,id,if(locked)"Alert posted · locked" else "Alert posted · unlocked")
    }
    fun fav(c:Context)=prefs(c).getString(key()+"fav","").orEmpty().split(",").filter{Cloud84.handle(it).isNotEmpty()&&it!=Cloud84.me}.distinct().take(3)
    fun saveFav(c:Context,list:List<String>){
        prefs(c).edit().putString(key()+"fav",list.distinct().take(3).joinToString(",")).apply()
        DeskWidget86.refresh(c,true)
    }
    fun unseen(c:Context):Int{
        val t=prefs(c).getLong(key()+"read",0L);val h=Cloud84.history()
        return (0 until h.length()).count{h.getJSONObject(it).let{j->j.str("what")=="Missed"&&j.optLong("when")>t}}
    }
    fun mark(c:Context){prefs(c).edit().putLong(key()+"read",System.currentTimeMillis()).apply();DeskWidget86.refresh(c,true)}
}
