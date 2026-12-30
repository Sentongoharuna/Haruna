package com.sentongoharuna.pulse

import android.content.Context
import android.net.*
import android.os.*
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.Locale

internal object Servers111 {
    private fun prefs(c:Context)=c.duSharedPreferences("du.servers111",0)
    fun managed(c:Context)=!Profile107.exists(c) || prefs(c).getBoolean("duGateway",false)
    fun current(c:Context)=if(managed(c))"DU gateway" else name(c)
    fun useGateway(c:Context){
        if(Vpn107.reading.active)return
        prefs(c).edit().putBoolean("duGateway",true).apply()
        Vpn107.set(c,VpnReading107());Vpn107.redraw(c)
    }
    fun selected(c:Context)=prefs(c).getInt("active",0).coerceIn(0,15)
    fun file(c:Context,n:Int=selected(c))=File(c.noBackupFilesDir,if(n==0)"du-tunnel.bin" else "du-tunnel-$n.bin")
    fun slots(c:Context)=(0..15).filter{file(c,it).isFile}
    fun select(c:Context,n:Int){
        require(n in 0..15 && file(c,n).isFile && !Vpn107.reading.active)
        prefs(c).edit().putInt("active",n).remove("duGateway").apply()
        Vpn107.set(c,VpnReading107());Vpn107.redraw(c)
    }
    fun label(c:Context,n:Int=selected(c))=prefs(c).getString("name$n",null)?:"Server "+(n+1)
    fun country(c:Context,n:Int=selected(c))=prefs(c).getString("country$n","").orEmpty()
    fun tint(c:Context,n:Int=selected(c))=prefs(c).getInt("tint$n",1).coerceIn(1,6)
    fun name(c:Context,n:Int=selected(c))=listOf(country(c,n),label(c,n)).filter{it.isNotBlank()}.joinToString(" · ")
    fun describe(c:Context,n:Int,title:String,region:String,tone:Int){
        prefs(c).edit().putString("name$n",title.trim().take(24).ifEmpty{"Server "+(n+1)})
            .putString("country$n",region.trim().take(24)).putInt("tint$n",tone).apply()
        Vpn107.redraw(c)
    }
    fun forget(c:Context,n:Int){
        val e=prefs(c).edit()
        listOf("name","country","tint","retry","success","time","https","delay","failure").forEach{e.remove(it+n)}
        e.putInt("active",slots(c).firstOrNull()?:0).apply()
    }
    private fun retryKey(c:Context)=if(managed(c))"retryDU" else "retry"+selected(c)
    fun auto(c:Context)=prefs(c).getBoolean(retryKey(c),false)
    fun toggle(c:Context)=prefs(c).edit().putBoolean(retryKey(c),!auto(c)).apply()

    // Changing selection never starts a tunnel. Android consent is handled on explicit Connect.
    fun cycle(c:Context){
        if(Vpn107.reading.active || Monitor125.busy() || Call76.locked(c))return
        val slots=slots(c)
        val index=if(managed(c))-1 else slots.indexOf(selected(c))
        val next=slots.getOrNull(index+1)
        if(next==null)useGateway(c) else select(c,next)
    }
    fun measured(c:Context,ok:Boolean,ms:Long=0){
        if(managed(c))return
        val n=selected(c)
        val e=prefs(c).edit().putLong((if(ok)"success" else "failure")+n,System.currentTimeMillis())
        if(ok && ms>0)e.putLong("delay$n",ms)
        e.apply()
    }
    fun score(now:Long,success:Long,failed:Long,delay:Long):Long?{
        if(success<=0L || failed>=success || now-success !in 0L..86400000L)return null
        return delay.coerceIn(1L,180000L)+(now-success)/60000L
    }
    fun best(c:Context):Int?{
        val p=prefs(c)
        val now=System.currentTimeMillis()
        val candidates=slots(c).filter{n->score(now,p.getLong("success$n",0),p.getLong("failure$n",0),1)!=null}
        val metric=if(candidates.all{now-p.getLong("time$it",0) in 0L..86400000L})"https" else "delay"
        return candidates.minByOrNull{n->score(now,p.getLong("success$n",0),p.getLong("failure$n",0),p.getLong(metric+n,180000))?:Long.MAX_VALUE}
    }
    fun history(c:Context,n:Int):String{
        val p=prefs(c)
        val t=p.getLong("success$n",0)
        val fail=p.getLong("failure$n",0)
        return when{
            fail>t->"Last attempt failed"
            t<=0->"Untested"
            else->"Handshake "+Readings104.age(t,System.currentTimeMillis())+" · first seen after "+p.getLong("delay$n",0)+" ms"+
                if(System.currentTimeMillis()-p.getLong("time$n",0) in 0L..86400000L)" · HTTPS "+p.getLong("https$n",0)+" ms" else ""
        }
    }
    // Never fall back to the underlying route when a VPN-specific check fails.
    fun inspect(c:Context,external:Boolean):String{
        val n=selected(c)
        val session=Vpn107.reading.start
        val manager=c.getSystemService(ConnectivityManager::class.java)
        val net=manager.activeNetwork?:return "No active network"
        fun active()=session!=0L && session==Vpn107.reading.start && n==selected(c) && Vpn107.reading.active && net==manager.activeNetwork &&
            manager.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true
        if(!active())return "DU is outside the active VPN route or disconnected."
        val dns=manager.getLinkProperties(net)?.dnsServers.orEmpty().joinToString{it.hostAddress?:"—"}
        if(!external)return "Android VPN DNS · "+dns.ifBlank{"Not reported"}+". This does not test for DNS leaks."
        val start=SystemClock.elapsedRealtime()
        val conn=net.openConnection(URL("https://api64.ipify.org")) as HttpsURLConnection
        try{
            conn.connectTimeout=6000;conn.readTimeout=6000;conn.instanceFollowRedirects=false
            check(conn.responseCode==200)
            val ip=conn.inputStream.bufferedReader().use{it.readLine().trim()}
            check(ip.matches(Regex("[0-9a-fA-F.:]{3,45}")) && active())
            val elapsed=SystemClock.elapsedRealtime()-start
            if(!managed(c) && Vpn107.reading.verified)prefs(c).edit().putLong("time$n",System.currentTimeMillis()).putLong("https$n",elapsed).apply()
            return "Public IP for DU · $ip  ·  $elapsed ms HTTPS including DNS and TLS. Split routes may differ."
        }finally{conn.disconnect()}
    }
    fun clock(ms:Long)=String.format(Locale.US,"%02d:%02d:%02d",ms/3600000,ms/60000%60,ms/1000%60)
}
