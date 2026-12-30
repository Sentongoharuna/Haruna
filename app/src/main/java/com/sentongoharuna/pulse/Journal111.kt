package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.PackageManager
import android.os.*
import android.provider.CalendarContract
import android.widget.RemoteViews
import androidx.work.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

internal object Journal111{
    fun prefs(c:Context)=c.duSharedPreferences("du.personal111",0)
    fun stamp(time:Long,format:String="EEE d MMM · HH:mm",zone:TimeZone=TimeZone.getDefault())=
        SimpleDateFormat(format,Locale.getDefault()).apply{timeZone=zone}.format(Date(time))
    fun day(time:Long)=SimpleDateFormat("yyyyMMdd",Locale.US).format(Date(time))
    fun shift(time:Long,days:Int)=Calendar.getInstance().apply{timeInMillis=time;add(Calendar.DATE,days)}.timeInMillis
    fun next(start:Long,end:Long,now:Long,every:Int):Pair<Long,Long>{
        if(end<=0L || end>now || every !in 1..3)return start to end
        val date=Calendar.getInstance().apply{timeInMillis=end}
        val field=if(every==3)Calendar.MONTH else Calendar.DATE
        val amount=if(every==2)7 else 1
        if(field==Calendar.DATE){
            val n=((now-end)/86400000L/amount).coerceIn(0,1000000).toInt()
            date.add(field,n*amount)
        }
        while(date.timeInMillis<=now)date.add(field,amount)
        val until=date.timeInMillis
        date.add(field,-amount)
        return date.timeInMillis to until
    }
    data class Entry(val at:Long,val end:Long,val name:String,val place:String,val alarm:Boolean,val allDay:Boolean,val eventId:Long)
    fun events(c:Context,from:Long,to:Long,detail:Boolean):List<Entry>?{
        if(Load104.busy() || c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)return null
        val u=CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(u,from-86400000L);ContentUris.appendId(u,to+86400000L)
        val names=arrayOf("begin","end","allDay","hasAlarm","event_id")+if(detail)arrayOf("title","eventLocation") else emptyArray<String>()
        return runCatching{c.contentResolver.query(u.build(),names,"visible=1 AND (eventStatus IS NULL OR eventStatus!=2)",null,"begin ASC")?.use{rows->
            val list=mutableListOf<Entry>()
            while(rows.moveToNext() && list.size<512){
                val allDay=rows.getInt(2)!=0
                fun local(i:Int):Long{
                    val t=rows.getLong(i)
                    return if(allDay)t-TimeZone.getDefault().getOffset(t) else t
                }
                val start=local(0);val end=local(1)
                if(start>=to || end<=from)continue
                list.add(Entry(start,end,if(detail)rows.getString(5).orEmpty() else "Busy",if(detail)rows.getString(6).orEmpty() else "",rows.getInt(3)!=0,allDay,rows.getLong(4)))
            }
            list
        }}.getOrNull()
    }
    fun reminder(c:Context,e:Entry):String{
        if(!e.alarm)return ""
        if(!safe(c))return "Reminder set"
        val lead=runCatching{
            c.contentResolver.query(CalendarContract.Reminders.CONTENT_URI,arrayOf("minutes"),"event_id=?",arrayOf(e.eventId.toString()),null)?.use{cursor->
                val times=sortedSetOf<Int>()
                while(cursor.moveToNext())cursor.getInt(0).takeIf{it>=0}?.let{times.add(it)}
                times.take(3).joinToString(", ")
            }
        }.getOrNull()
        return if(lead.isNullOrEmpty())"Reminder set" else "Alert · $lead min before"
    }
    fun habitDays(p:SharedPreferences,id:Int,now:Long):List<Int> = (6 downTo 0).map{p.getInt("h$id."+day(shift(now,-it)),0)}
    fun streak(p:SharedPreferences,id:Int,target:Int,now:Long):Int{
        var n=if(p.getInt("h$id."+day(now),0)>=target)0 else 1
        val first=n
        while(n<366 && p.getInt("h$id."+day(shift(now,-n)),0)>=target)n++
        return n-first
    }
    fun rows(p:SharedPreferences,id:Int)=p.getString("list$id","").orEmpty().lines().filter{it.isNotBlank()}.take(30)
    fun done(p:SharedPreferences,id:Int)=p.getInt("done$id",0)
    fun safe(c:Context)=!Load104.busy() && !Safe103.confidential && !Call76.locked(c) &&
        !c.getSystemService(KeyguardManager::class.java).isDeviceLocked
    fun schedule(c:Context,id:Int){
        val p=prefs(c);val minute=p.getInt("alarm$id",-1)
        val wm=WorkManager.getInstance(c)
        val key="habit111.$id"
        if(minute<0){wm.cancelUniqueWork(key);return}
        val now=System.currentTimeMillis()
        val at=Calendar.getInstance().apply{
            set(Calendar.HOUR_OF_DAY,minute/60);set(Calendar.MINUTE,minute%60);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
            if(timeInMillis<=now)add(Calendar.DATE,1)
        }
        wm.enqueueUniqueWork(key,ExistingWorkPolicy.REPLACE,OneTimeWorkRequest.Builder(Reminder111::class.java)
            .setInputData(Data.Builder().putInt("id",id).build()).setInitialDelay(at.timeInMillis-now,TimeUnit.MILLISECONDS).build())
    }
}
class Reminder111(c:Context,params:WorkerParameters):Worker(c,params){
    override fun doWork():Result{
        val c=applicationContext;val id=inputData.getInt("id",-1)
        if(Personal111.kind(c,id)!=2)return Result.success()
        if(Load104.busy())return Result.retry()
        val p=Journal111.prefs(c)
        if(p.getInt("alarm$id",-1)<0)return Result.success()
        if(Journal111.habitDays(p,id,System.currentTimeMillis()).last()<p.getInt("goal$id",1)){
            val m=c.getSystemService(NotificationManager::class.java)
            if(Build.VERSION.SDK_INT>=26)m.createNotificationChannel(NotificationChannel("habit111","Habit reminders",NotificationManager.IMPORTANCE_DEFAULT))
            runCatching{m.notify("habit111",id,androidx.core.app.NotificationCompat.Builder(c,"habit111")
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("DU · Daily routine").setContentText("Your goal is still open today.")
                .setAutoCancel(true).setContentIntent(Personal111.edit(c,id)).build())}
        }
        Personal111.update(c,id);Journal111.schedule(c,id)
        return Result.success()
    }
}
class Forecast111:Panel111()
class Agenda111:Panel111()
class Habits111:Panel111()
class Notes111:Panel111()
class Today111:Panel111()

open class Panel111:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Tiles106.enqueue(this,c){ids.forEach{Personal111.update(c,it);Sky111.request(c,it,false)}}
    }
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle){
        Tiles106.enqueue(this,c){Personal111.update(c,id)}
    }
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids);
        for(id in ids){
            val p=Journal111.prefs(c)
            val e=p.edit()
            p.all.keys.filter{it.matches(Regex("(name|tone|surface|list|show|page|done|pin|goal|h|alarm|city)$id(\\..+)?"))}.forEach{e.remove(it)}
            e.apply();Journal111.schedule(c,id)
            Personal111.audio(c,id).delete();Personal111.photo(c,id).delete()
        }
    }
    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.personal111.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("id",-1)
        val k=Personal111.kind(c,id)
        if(k<0 || Personal111.types[k]!=javaClass)return
        val op=i.action!!.substringAfterLast(".")
        Tiles106.enqueue(this,c){
            val p=Journal111.prefs(c);val e=p.edit()
            val at=p.getInt("page$id",0)
            val key="h$id."+Journal111.day(System.currentTimeMillis())
            when{
                k==4 && op=="follow" -> e.putInt("page$id",3)
                op=="sync"->Sky111.request(c,id,true)
                op=="next" || op=="prev"->e.putInt("page$id",at+if(op=="next")1 else -1)
                op=="home"->e.putInt("page$id",0)
                k==1 && op.startsWith("event")->{
                    val index=op.removePrefix("event").toIntOrNull()
                    if(index!=null && index in 0..31){
                        e.putInt("page$id",index)
                        Deck104.prefs(c).edit().remove("inside$id").remove("turn$id").remove("parent125.$id").apply()
                    }
                }
                k==3 && op.startsWith("task") && Journal111.safe(c) && p.getBoolean("show$id",false)->{
                    val index=op.removePrefix("task").toIntOrNull()
                    if(index!=null && index in Journal111.rows(p,id).indices)
                        e.putInt("done$id",Journal111.done(p,id) xor (1 shl index))
                }
                k==2 && Journal111.safe(c) && op in listOf("add","undo")->
                    e.putInt(key,(p.getInt(key,0)+if(op=="add")1 else -1).coerceIn(0,p.getInt("goal$id",1)))
                k==3 && op=="check" && Journal111.safe(c) && p.getBoolean("show$id",false)->{
                    val n=Journal111.rows(p,id).size
                    if(n>0)e.putInt("done$id",Journal111.done(p,id) xor (1 shl Math.floorMod(at,n)))
                }
            }
            e.apply();Personal111.update(c,id)
            if(k==2 || k==3)Personal111.refreshToday(c)
        }
    }
}
