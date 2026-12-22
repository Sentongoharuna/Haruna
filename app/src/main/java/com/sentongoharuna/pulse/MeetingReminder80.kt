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
        if(intent.action=="com.sentongoharuna.AGENDA81")startActivity(MeetingReminder80.open(this))
        else if(token!=null)startActivity(MeetingReminder80.open(this).putExtra("private80",token))
        finish()
    }
}

class MeetingReminder80:BroadcastReceiver(){
    companion object {
        private const val channel="du_meetings80"
        private fun prefs(c:Context)=c.duSharedPreferences("du.agenda80",Context.MODE_PRIVATE)
        fun token(value:String)=Regex("du-meet://private/([a-f0-9]{48})").matchEntire(value.trim())?.groupValues?.get(1)
        fun open(c:Context)=Intent(c,IslandLanCallActivity::class.java).putExtra("page","meetings")
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        fun enabled(c:Context)=prefs(c).getBoolean("on",true)
        fun set(c:Context,on:Boolean){
            prefs(c).edit().putBoolean("on",on).apply()
            schedule(c)
        }
        fun update(c:Context,rows:List<JSONObject>){
            // Store an opaque schedule ID and timing only, never handles, titles or tokens.
            val clean=JSONArray()
            for(item in rows)clean.put(JSONObject().apply{
                for(key in listOf("wall","zone","at","repeat","reply","moves","id"))if(item.has(key))put(key,item.get(key))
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
        fun offsets(c:Context)=prefs(c).getString("offsets","10").orEmpty().split(",").mapNotNull{it.toIntOrNull()}.filter{it in 1..720}.distinct().sortedDescending()
        fun custom(c:Context,id:String)=prefs(c).contains("personal.$id")
        fun choices(c:Context,id:String)=prefs(c).getString("personal.$id",null)?.split(",")?.mapNotNull{it.toIntOrNull()}
            ?.filter{it in 1..720}?.distinct()?.sortedDescending() ?: offsets(c)
        fun override82(c:Context,id:String,values:List<Int>?){
            val edit=prefs(c).edit()
            if(values==null)edit.remove("personal.$id")else edit.putString("personal.$id",values.joinToString(","))
            edit.apply();schedule(c)
        }
        fun configure(c:Context,values:List<Int>){
            prefs(c).edit().putString("offsets",values.joinToString(",")).putBoolean("on",true).apply()
            schedule(c)
        }
        fun change(c:Context,id:String,notice:String){
            val nm=requireNotNull(c.getSystemService(NotificationManager::class.java))
            if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("updates81","Meeting changes",NotificationManager.IMPORTANCE_DEFAULT))
            val note=androidx.core.app.NotificationCompat.Builder(c,"updates81")
                .setSmallIcon(android.R.drawable.ic_menu_today).setContentTitle(notice).setContentText("Review your DU agenda")
                .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c,8101,open(c),PendingIntent.FLAG_IMMUTABLE)).build()
            runCatching{nm.notify(id,8101,note)}
        }
        internal fun next(item:JSONObject,after:Long):Long{
            val at=item.getLong("at")
            val skip=if(item.optString("reply")=="declined")at else -1L
            if(at>after && at!=skip)return at
            val step=when(item.getString("repeat")){
                "monthly"->Calendar.MONTH
                "weekly"->Calendar.WEEK_OF_YEAR
                "daily"->Calendar.DAY_OF_MONTH
                else->return 0L
            }
            val d=item.getString("wall").split("-","T",":").map{it.toInt()}
            val base=Calendar.getInstance(TimeZone.getTimeZone(item.getString("zone")),Locale.ROOT)
            base.clear();base.set(d[0],d[1]-1,d[2],d[3],d[4])
            var lo=0;var hi=36525
            fun tick(n:Int)=(base.clone() as Calendar).apply{add(step,n)}.timeInMillis
            val floor=maxOf(after,at-1)
            while(lo<hi){val mid=(lo+hi)/2;if(tick(mid)>floor)hi=mid else lo=mid+1}
            val moves=item.optJSONObject("moves") ?:JSONObject()
            var best=Long.MAX_VALUE
            for(k in moves.keys()){
                val time=moves.getLong(k)
                if(time>floor && time!=skip)best=minOf(best,time)
            }
            while(lo<=36525){
                val time=tick(lo++)
                if(time!=skip && !moves.has(time.toString()))return minOf(best,time)
            }
            return if(best==Long.MAX_VALUE)0L else best
        }
        private fun notify(c:Context,nm:NotificationManager,at:Long,now:Long){
            if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel(channel,"Meeting reminders",NotificationManager.IMPORTANCE_HIGH))
            val action=PendingIntent.getActivity(c,8080,open(c),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val snooze=PendingIntent.getBroadcast(c,8081,Intent(c,MeetingReminder80::class.java)
                .setAction("snooze").setData(android.net.Uri.parse("du-snooze://time/"+at)).putExtra("at",at),PendingIntent.FLAG_IMMUTABLE)
            val mins=(at-now+59999)/60000
            val note=androidx.core.app.NotificationCompat.Builder(c,channel)
                .setSmallIcon(android.R.drawable.ic_menu_today).setContentTitle(if(mins>0)"DU meeting in $mins min" else "DU meeting now")
                .setContentText("Open to check your camera and sound")
                .setWhen(at).setShowWhen(true).setTimeoutAfter((at+300000L-now).coerceAtLeast(1000L))
                .setAutoCancel(true).setContentIntent(action).setVisibility(Notification.VISIBILITY_PRIVATE)
            if(at>now+5000L)note.addAction(android.R.drawable.ic_lock_idle_alarm,"Snooze 5 min",snooze)
            runCatching{nm.notify(at.toString(),8080,note.build())}
        }
        private fun schedule(c:Context,snoozed:Long=0L){
            val p=prefs(c)
            val manager=requireNotNull(c.getSystemService(AlarmManager::class.java))
            val alarm=PendingIntent.getBroadcast(c,8080,Intent(c,MeetingReminder80::class.java),PendingIntent.FLAG_IMMUTABLE)
            manager.cancel(alarm)
            val nm=requireNotNull(c.getSystemService(NotificationManager::class.java))
            val list=JSONArray(p.getString("times","[]") ?: "[]")
            val now=System.currentTimeMillis()
            val active=sortedMapOf<Long,MutableSet<Int>>()
            if(enabled(c))for(i in 0 until list.length()){
                val item=list.getJSONObject(i);val time=next(item,now-300000L)
                val times=choices(c,item.optString("id"))
                if(time>0L && times.isNotEmpty())active.getOrPut(time){mutableSetOf()}.addAll(times)
            }
            val edit=p.edit().putLong("next",active.keys.firstOrNull() ?:0L)
            for(key in p.all.keys.filter{it.startsWith("sent.") || it.startsWith("pause.")}){
                val at=key.substringAfter(".").toLongOrNull() ?:continue
                if(at !in active){nm.cancel(at.toString(),8080);edit.remove(key)}
            }
            var target=Long.MAX_VALUE
            for((at,choices) in active){
                val key="sent.$at";val pause="pause.$at"
                var until=p.getLong(pause,0L)
                if(at==snoozed){
                    until=minOf(at,now+300000L)
                    nm.cancel(at.toString(),8080);edit.putLong(pause,until)
                }
                target=minOf(target,at+300001L)
                if(until>now){target=minOf(target,until);continue}
                val sent=p.getLong(key,0L)
                var due=until>0L
                for(minutes in choices){
                    val trigger=at-60000L*minutes
                    if(trigger>now)target=minOf(target,trigger) else if(trigger>sent)due=true
                }
                if(due){
                    notify(c,nm,at,now);edit.putLong(key,now).remove(pause)
                }
            }
            edit.apply()
            if(target!=Long.MAX_VALUE)manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,maxOf(now+1000L,target),alarm)
        }
    }
    override fun onReceive(context:Context,intent:Intent){
        schedule(context,if(intent.action=="snooze")intent.getLongExtra("at",0L)else 0L)
    }
}
