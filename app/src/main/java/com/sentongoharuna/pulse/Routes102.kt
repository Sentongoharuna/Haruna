package com.sentongoharuna.pulse

import android.content.Context
import android.os.SystemClock

/** Advisory capture pressure only. Never controls the recorder or the camera. */
internal object Routes102 {
    private val live=mutableMapOf<String,Long>()
    private fun prefs(c:Context)=c.duSharedPreferences("capture.health102",0)
    @Synchronized fun busy():Boolean{
        val now=SystemClock.elapsedRealtime()
        return live.values.any{now-it in 0L..12000L}
    }
    @Synchronized fun beat(route:String){live[route]=SystemClock.elapsedRealtime()}
    @Synchronized fun start(c:Context,route:String){
        beat(route)
        runCatching{
            val p=prefs(c)
            val change=p.edit()
            if(p.contains("open.$route"))change.putBoolean("check.$route",true)
            change.putBoolean("open.$route",true).apply()
        }
    }
    @Synchronized fun finish(c:Context,route:String,ms:Long,bytes:Long,ok:Boolean){
        live.remove(route)
        runCatching{
            val edit=prefs(c).edit().remove("open.$route")
            if(!ok)edit.putBoolean("check.$route",true)
            edit.putString("last.$route",(if(ok)"Output reported" else "Check output")+"   ·   "+ms/1000+" s   ·   "+bytes/1024+" KiB").apply()
        }
    }
    @Synchronized fun report(c:Context):String{
        val all=prefs(c).all
        val now=SystemClock.elapsedRealtime()
        return all.keys.map{it.substringAfter('.')}.distinct().sorted().joinToString("\n\n"){route->
            val hot=live[route]?.let{now-it in 0L..12000L}==true
            listOfNotNull(route,if(hot)"Capture active" else null,
                if(all["check.$route"]==true||(!hot&&all["open.$route"]==true))"Unconfirmed finish · check Recovery" else null,
                all["last.$route"] as? String).joinToString("\n")
        }.ifEmpty{"No recording events yet. Record a short clip and return here."}
    }
    @Synchronized fun clear(c:Context){
        if(live.isEmpty())prefs(c).edit().clear().apply()
        else if(!busy()){
            prefs(c).edit().clear().apply()
            live.clear()
        }
    }
}
