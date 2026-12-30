package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import androidx.work.*
import org.json.JSONObject
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class Sky111(c:Context,p:WorkerParameters):Worker(c,p){
    companion object{
        val cities=listOf("Kampala","Nairobi","Addis Ababa","London","Dar es Salaam","Delhi","New York")
        private val loc=listOf(0,1,2,3,5,7,8).map{WorldFeeds103.centres[it]}
        fun region(p:SharedPreferences,id:Int)=p.getInt("city$id",0).coerceIn(cities.indices)
        fun request(c:Context,id:Int,manual:Boolean){
            if(Personal111.kind(c,id) !in listOf(0,4))return
            val p=Journal111.prefs(c)
            val r=region(p,id)
            if(System.currentTimeMillis()-p.getLong("fetched$r",0) in 0..(if(manual)59999L else 1799000L))return
            val work=OneTimeWorkRequest.Builder(Sky111::class.java)
                .setInputData(Data.Builder().putInt("region",r).build())
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(c).enqueueUniqueWork("sky111.$r",ExistingWorkPolicy.KEEP,work)
        }
        fun condition(n:Int)=when(n){
            0->"Clear";1->"Mostly clear";2->"Partly cloudy";3->"Overcast";45,48->"Fog"
            in 51..57->"Drizzle";in 61..67->"Rain";in 71..77,85,86->"Snow";in 80..82->"Showers"
            in 95..99->"Thunderstorm";else->"Conditions unavailable"
        }
        fun hour(j:JSONObject,now:Long):Int{
            val values=j.getJSONArray("time")
            return (0 until values.length()).firstOrNull{values.optLong(it)*1000+3600000L>now}?:-1
        }
        fun value(n:Double,unit:String)=if(n.isFinite())n.roundToInt().toString()+unit else "—"
        fun icon(g:Canvas,x:Float,y:Float,code:Int,day:Boolean){
            val p=Paint(Paint.ANTI_ALIAS_FLAG)
            if(code<3){
                p.color=if(day)0xffffcd66.toInt() else 0xffd3e0ff.toInt()
                g.drawCircle(x-4,y,13f,p)
                if(!day){p.color=0xff192449.toInt();g.drawCircle(x+2,y-4,11f,p)}
            }
            if(code>0){
                p.color=0xffd7eafa.toInt()
                g.drawCircle(x+3,y-1,12f,p);g.drawRoundRect(x-19,y,x+22,y+12,8f,8f,p)
            }
            if(code>=50){
                p.color=0xff83dfff.toInt();p.strokeWidth=3f
                for(i in -1..1)g.drawLine(x+i*10,y+16,x+i*10-3,y+23,p)
            }
        }
        fun timeline(hours:JSONObject?,i:Int,zone:TimeZone,day:Boolean):Bitmap{
            val b=Bitmap.createBitmap(660,176,Bitmap.Config.ARGB_8888)
            val g=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER}
            for(j in 0..4){
                val x=66f+132*j;val t=i+j
                fun number(k:String,f:Int)=if(hours==null)f.toDouble() else hours.optJSONArray(k)?.optDouble(t)?:Double.NaN
                if(hours!=null && t>=hours.getJSONArray("time").length())break
                p.color=0xffbdd7ff.toInt();p.textSize=20f
                val clock=if(hours==null)"${j+9}:00" else Journal111.stamp(number("time",0).toLong()*1000,"HH:mm",zone)
                g.drawText(clock,x,23f,p)
                icon(g,x,52f,number("weather_code",listOf(2,3,61,1,0)[j]).toInt(),day)
                p.color=Color.WHITE;p.textSize=29f
                g.drawText(value(number("temperature_2m",22+j),"°"),x,104f,p)
                p.color=0xff98dbff.toInt();p.textSize=18f
                g.drawText(value(number("precipitation_probability",j*10),"% rain"),x,134f,p)
                g.drawText(value(number("wind_speed_10m",10+j)," km/h"),x,161f,p)
            }
            return b
        }
    }
    override fun doWork():Result{
        if(Load104.busy())return Result.retry()
        val c=applicationContext;val region=inputData.getInt("region",0)
        val (x,y)=loc[region]
        val q="latitude=$x&longitude=$y"
        val client=okhttp3.OkHttpClient.Builder().callTimeout(12,TimeUnit.SECONDS).build()
        fun fetch(url:String)=client.newCall(okhttp3.Request.Builder().url(url).build()).execute().use{
            require(it.isSuccessful);JSONObject(it.peekBody(160000).string())
        }
        val data=runCatching{
            val root=fetch("https://api.open-meteo.com/v1/forecast?$q&hourly=temperature_2m,relative_humidity_2m,precipitation_probability,weather_code,is_day,cloud_cover,surface_pressure,visibility,wind_speed_10m,uv_index&daily=sunrise,sunset&current=is_day,temperature_2m,weather_code&timezone=auto&forecast_days=2&timeformat=unixtime")
            root.getJSONObject("hourly").getJSONArray("time");root.getJSONObject("current")
            if(!Load104.busy())runCatching{
                val aqi=fetch("https://air-quality-api.open-meteo.com/v1/air-quality?$q&current=us_aqi").getJSONObject("current").getInt("us_aqi")
                root.put("aqi",aqi)
            }
            root
        }.getOrNull()
        val e=Journal111.prefs(c).edit().putBoolean("error$region",data==null)
        if(data!=null)e.putString("sky$region",data.toString()).putLong("fetched$region",System.currentTimeMillis())
        e.apply()
        Personal111.installed(c).filter{it.second==0 || it.second==4}.forEach{Personal111.update(c,it.first)}
        return Result.success()
    }
}
