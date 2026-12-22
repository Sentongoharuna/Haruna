package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import org.json.*
import java.util.*

/** External links never select a server, switch accounts or join a call. */
class MeetingLink80:Activity(){
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val token=MeetingReminder80.token(intent.dataString.orEmpty())
        if(token!=null)startActivity(MeetingReminder80.open(this).putExtra("private80",token))
        finish()
    }
}

class MeetingReminder80:BroadcastReceiver(){
    companion object {
        private const val channel="du_meetings80"
        private fun prefs(c:Context)=c.getSharedPreferences("du.agenda80",Context.MODE_PRIVATE)
        fun token(value:String)=Regex("du-meet://private/([a-f0-9]{48})").matchEntire(value.trim())?.groupValues?.get(1)
        fun open(c:Context)=Intent(c,IslandLanCallActivity::class.java).putExtra("page","meetings")
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        fun enabled(c:Context)=prefs(c).getBoolean("on",true)
        fun set(c:Context,on:Boolean){
            prefs(c).edit().putBoolean("on",on).apply()
            schedule(c)
        }
        fun update(c:Context,rows:List<JSONObject>){
            // No names, titles, links or identifiers in local reminder storage.
            val clean=JSONArray()
            for(item in rows)clean.put(JSONObject().apply{
                for(key in listOf("wall","zone","at","repeat"))put(key,item.get(key))
            })
            prefs(c).edit().putString("times",clean.toString()).apply()
            schedule(c)
        }
        fun countdown(c:Context):String?{
            val next=prefs(c).getLong("next",0L)
            val s=(next-System.currentTimeMillis())/1000L
            if(s !in -300L..900L)return null
            return if(s<=0)"DU meeting now" else "Meeting  %02d:%02d".format(Locale.ROOT,s/60,s%60)
        }
        private fun next(item:JSONObject,after:Long):Long{
            val at=item.getLong("at")
            if(at>after)return at
            val step=when(item.getString("repeat")){
                "monthly"->Calendar.MONTH
                "weekly"->Calendar.WEEK_OF_YEAR
                "daily"->Calendar.DAY_OF_MONTH
                else->return 0L
            }
            val d=item.getString("wall").split("-","T",":").map{it.toInt()}
            val base=Calendar.getInstance(TimeZone.getTimeZone(item.getString("zone")),Locale.ROOT)
            base.clear();base.set(d[0],d[1]-1,d[2],d[3],d[4])
            var lo=1;var hi=36525
            fun tick(n:Int)=(base.clone() as Calendar).apply{add(step,n)}.timeInMillis
            while(lo<hi){val mid=(lo+hi)/2;if(tick(mid)>after)hi=mid else lo=mid+1}
            return tick(lo)
        }
        private fun schedule(c:Context){
            val p=prefs(c)
            val manager=requireNotNull(c.getSystemService(AlarmManager::class.java))
            val alarm=PendingIntent.getBroadcast(c,8080,Intent(c,MeetingReminder80::class.java),PendingIntent.FLAG_IMMUTABLE)
            manager.cancel(alarm)
            val nm=requireNotNull(c.getSystemService(NotificationManager::class.java))
            if(!enabled(c)){p.edit().remove("next").apply();nm.cancel(8080);return}
            val list=JSONArray(p.getString("times","[]") ?: "[]")
            val now=System.currentTimeMillis()
            var soon=Long.MAX_VALUE;var target=Long.MAX_VALUE
            val notified=p.getLong("notified",0L)
            for(i in 0 until list.length()){
                val row=list.getJSONObject(i)
                val at=next(row,now-300000L)
                if(at==0L)continue
                soon=minOf(soon,at)
                if(at>notified)target=minOf(target,at-600000L)
                target=minOf(target,at+300001L)
            }
            p.edit().putLong("next",if(soon==Long.MAX_VALUE)0L else soon).apply()
            if(soon==Long.MAX_VALUE || soon!=notified)nm.cancel(8080)
            if(target==Long.MAX_VALUE)return
            if(target<=now){
                val due=(0 until list.length()).map{next(list.getJSONObject(it),now-300000L)}
                    .filter{it>notified && it<=now+600000L}.minOrNull()
                if(due!=null){
                    p.edit().putLong("notified",due).apply()
                    if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel(channel,"Meeting reminders",NotificationManager.IMPORTANCE_HIGH))
                    val action=PendingIntent.getActivity(c,8080,open(c),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    val note=androidx.core.app.NotificationCompat.Builder(c,channel)
                        .setSmallIcon(android.R.drawable.ic_menu_today).setContentTitle("DU meeting")
                        .setContentText(if(due>now)"Open to check your camera and sound" else "Meeting scheduled now")
                        .setWhen(due).setShowWhen(true).setTimeoutAfter((due+300000L-now).coerceAtLeast(1000L))
                        .setAutoCancel(true).setContentIntent(action).setVisibility(Notification.VISIBILITY_PRIVATE).build()
                    runCatching{nm.notify(8080,note)}
                    target=now+15000L
                }
            }
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,maxOf(now+1000L,target),alarm)
        }
    }
    override fun onReceive(context:Context,intent:Intent){schedule(context)}
}
