package com.sentongoharuna.pulse

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** One job for all copies. Weather uses only a manually chosen public city centre. */
class DeckWork104(c:Context,params:WorkerParameters):Worker(c,params){
    override fun doWork():Result{
        val c=applicationContext
        if(Load104.busy())return Result.retry()
        val installed=Deck104.installed(c).filter{it.second!=8 && it.second!=9}
        val skins=installed.filter{it.second in listOf(2,6,7)}.map{Deck104.style(c,it.first)}
        if(!Cloud84.privateHost(c)){
            for(source in skins.filter{it.news}.map{Instruments104.sources[it.source]}.distinct()){
                if(isStopped || Load104.busy())return Result.retry()
                runCatching{WorldFeeds103.acquire(c,source)}
            }
            for(city in skins.map{it.city}.distinct().filter{it>0}){
                if(isStopped || Load104.busy())return Result.retry()
                runCatching{fetch(c,city)}.onFailure{Deck104.prefs(c).edit().putBoolean("weatherFailed.$city",true).apply()}
            }
        }
        for((id,_) in installed){
            if(isStopped || Load104.busy())return Result.retry()
            Deck104.update(c,id)
        }
        return Result.success()
    }
    private fun fetch(c:Context,city:Int){
        val p=Deck104.prefs(c)
        val stamp=System.currentTimeMillis()
        if(stamp-p.getLong("attempt$city",0) in 0..300000L)return
        p.edit().putLong("attempt$city",stamp).apply()
        val (lat,lon)=Deck104.coords[city].split(',')
        val url="https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,wind_speed_10m,weather_code,relative_humidity_2m,precipitation"
        http.newCall(okhttp3.Request.Builder().url(url).build()).execute().use{
            check(it.isSuccessful)
            val current=JSONObject(it.peekBody(32768L).string()).getJSONObject("current")
            val temperature=current.getDouble("temperature_2m")
            check(temperature in -90.0..65.0)
            val time=java.text.SimpleDateFormat("dd MMM HH:mm",java.util.Locale.getDefault()).format(java.util.Date(stamp))
            val fahrenheit="%.1f".format(java.util.Locale.US,temperature*1.8+32)
            p.edit().putString("weather$city","$temperature°C · $time").putString("weatherF$city","$fahrenheit°F · $time")
                .putString("air112$city",listOfNotNull(
                    current.optInt("relative_humidity_2m",-1).takeIf{it in 0..100}?.let{"Humidity $it%"},
                    current.optDouble("precipitation").takeIf{it in 0.0..999.0}?.let{"Rain $it mm"}
                ).joinToString(" · "))
                .putLong("weatherAt.$city",stamp).remove("weatherFailed.$city")
                .putString("conditions$city",Instruments104.conditions(current)).apply()
        }
    }
    companion object{
        private val http by lazy{okhttp3.OkHttpClient.Builder().callTimeout(6,TimeUnit.SECONDS).followRedirects(false).build()}
    }
}
