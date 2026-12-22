package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract.Instances
import org.json.*
import java.util.*

internal object Slots83{
    const val hour=3600000L
    fun clashes(at:Long,busy:List<Pair<Long,Long>>)=busy.any{it.first<at+hour && it.second>at}
    fun alternatives(at:Long,zone:TimeZone,busy:List<Pair<Long,Long>>):List<Long>{
        val c=Calendar.getInstance(zone).apply{timeInMillis=at}
        val results=mutableListOf<Long>()
        repeat(7*48){
            c.add(Calendar.MINUTE,30)
            if(c.get(Calendar.HOUR_OF_DAY) in 8..17 && !clashes(c.timeInMillis,busy))results.add(c.timeInMillis)
            if(results.size==4)return results
        }
        return results
    }
    fun read(c:Context,at:Long,skip:Long?):List<Pair<Long,Long>>{
        val busy=mutableListOf<Pair<Long,Long>>()
        val uri=Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uri,at);ContentUris.appendId(uri,at+8*24*hour)
        val cols=arrayOf(Instances.BEGIN,Instances.END,Instances.EVENT_ID,Instances.AVAILABILITY,Instances.STATUS,Instances.SELF_ATTENDEE_STATUS)
        requireNotNull(c.contentResolver.query(uri.build(),cols,null,null,null)).use{cursor->
            while(cursor.moveToNext()){
                if(skip==cursor.getLong(2) || cursor.getInt(3)==Instances.AVAILABILITY_FREE ||
                    cursor.getInt(4)==Instances.STATUS_CANCELED || cursor.getInt(5)==android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED)continue
                busy.add(cursor.getLong(0) to cursor.getLong(1))
            }
        }
        return busy
    }
}

/** One OS alarm for all open tasks. Only opaque IDs, deadlines and alert times persist. */
class Follow83:BroadcastReceiver(){
    companion object{
        private const val hour=3600000L
        private fun db(c:Context)=c.duSharedPreferences("du.actions83",Context.MODE_PRIVATE)
        fun enabled(c:Context)=db(c).getBoolean("follow",true)
        fun next(c:Context)=db(c).getLong("next",0L)
        fun toggle(c:Context,on:Boolean){db(c).edit().putBoolean("follow",on).apply();schedule(c)}
        fun update(c:Context,me:String,plans:List<JSONObject>){
            val entries=JSONObject()
            for(p in plans)for(t in items83(p,"tasks83")){
                if(!t.optBoolean("done") && me==t.optString("assignee"))entries.put(t.getString("key"),t.getLong("due"))
            }
            db(c).edit().putString("pending",entries.toString()).apply()
            schedule(c)
        }
        internal fun nextTime(due:Long,since:Long):Long{
            for(i in -1..7){
                val stamp=if(i<0)due-hour else due+i*24*hour
                if(stamp>since)return stamp
            }
            return Long.MAX_VALUE
        }
        private fun schedule(c:Context){
            val p=db(c);val now=System.currentTimeMillis()
            val tasks=JSONObject(p.getString("pending","{}") ?: "{}")
            val am=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val nm=c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alarm=PendingIntent.getBroadcast(c,830,Intent(c,Follow83::class.java),PendingIntent.FLAG_IMMUTABLE)
            am.cancel(alarm)
            var next=Long.MAX_VALUE
            val fresh=JSONObject()
            val prev=JSONObject(p.getString("sent","{}") ?: "{}")
            val allowed=enabled(c) && androidx.core.app.NotificationManagerCompat.from(c).areNotificationsEnabled()
            for(id in prev.keys().asSequence())if(!tasks.has(id) || !allowed || prev.getJSONObject(id).getLong("due")!=tasks.optLong(id))nm.cancel(id,830)
            if(enabled(c))for(id in tasks.keys().asSequence()){
                val due=tasks.getLong(id)
                val old=prev.optJSONObject(id)?.takeIf{it.optLong("due")==due}?.optLong("at") ?:0L
                var sent=old
                if(allowed && now>=nextTime(due,old) && now<due+8*24*hour){
                    val label=when{
                        now<due->"A meeting task is due within an hour"
                        now<due+hour->"A meeting task is due"
                        else->"An assigned task is overdue"
                    }
                    if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("tasks83","Task follow-ups",NotificationManager.IMPORTANCE_DEFAULT))
                    val n=androidx.core.app.NotificationCompat.Builder(c,"tasks83").setSmallIcon(android.R.drawable.ic_menu_today)
                        .setContentTitle(label).setContentText("Open Meetings and review your tasks")
                        .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
                        .setContentIntent(PendingIntent.getActivity(c,830,MeetingReminder80.open(c),PendingIntent.FLAG_IMMUTABLE)).build()
                    runCatching{nm.notify(id,830,n);sent=now}
                }
                fresh.put(id,JSONObject().put("due",due).put("at",sent))
                next=minOf(next,nextTime(due,now))
            }
            p.edit().putString("sent",fresh.toString()).putLong("next",if(next==Long.MAX_VALUE)0 else next).apply()
            if(next!=Long.MAX_VALUE)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm)
        }
    }
    override fun onReceive(context:Context,intent:Intent){schedule(context)}
}

internal fun items83(p:JSONObject,key:String):List<JSONObject>{
    val rows=p.optJSONArray(key) ?:return emptyList()
    return (0 until rows.length()).map{rows.getJSONObject(it)}
}
