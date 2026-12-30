package com.sentongoharuna.pulse

import android.Manifest.permission.*
import android.app.AppOpsManager
import android.app.Notification
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.*
import android.telecom.TelecomManager
import java.util.Calendar

/** Only aggregate counts and timestamps leave this reader. Never request mail bodies,
 * message text, phone numbers, notification extras or app usage lists for these panels. */
internal object Device1078 {
    const val GMAIL="com.google.android.gm"
    const val LABELS="com.google.android.gm.permission.READ_CONTENT_PROVIDER"
    enum class Source(val label:String){
        CALL("Phone history"), PEOPLE("Device contacts"), SMS("Phone messages"), MAIL("Gmail"),
        CAL("Synced calendars"), USE("Phone activity");
        val key get()="phone1078."+name
    }
    data class Reading(val summary:String,val detail:String,val ready:Boolean=true)
    fun sources(n:Int):List<Source> = when(n){
        15 -> listOf(Source.CALL,Source.PEOPLE)
        16 -> listOf(Source.CALL,Source.SMS,Source.MAIL,Source.PEOPLE)
        17 -> listOf(Source.PEOPLE)
        18 -> listOf(Source.SMS,Source.MAIL)
        30 -> listOf(Source.USE)
        31,40 -> listOf(Source.CAL,Source.MAIL,Source.USE)
        33 -> listOf(Source.CAL,Source.MAIL)
        36,37 -> listOf(Source.CAL)
        else -> emptyList()
    }
    fun prefs(c:Context)=c.duSharedPreferences("device1078",Context.MODE_PRIVATE)
    fun account(c:Context)=prefs(c).getString("mail","").orEmpty()
    fun dialer(c:Context)=c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage==c.packageName
    fun usage(c:Context)=runCatching{
        val ops=c.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.packageName)==AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
    fun access(c:Context,s:Source):String?=when(s){
        Source.CALL -> when{
            IslandPhone78.boolean(c,"hideHistory",false)->"History hidden in DU Phone"
            !dialer(c)->"Choose DU as default phone"
            !Data76.allow(c,READ_CALL_LOG)->"Allow recent calls"
            else->null
        }
        Source.PEOPLE -> if(Data76.allow(c,READ_CONTACTS))null else "Allow contacts"
        Source.CAL -> if(Data76.allow(c,READ_CALENDAR))null else "Allow calendar access"
        Source.USE -> if(usage(c))null else "Allow usage access"
        Source.SMS -> if(sms(c) || alerts(c))null else "Connect SMS or notifications"
        Source.MAIL -> if(alerts(c) || mail(c))null else "Choose Gmail or notifications"
    }
    fun sms(c:Context)=prefs(c).getBoolean("sms",false) && Data76.allow(c,READ_SMS)
    fun mail(c:Context)=account(c).isNotBlank() && Data76.allow(c,LABELS)
    fun alerts(c:Context)=prefs(c).getBoolean("alerts",false) && IslandAlerts.granted(c) && !IslandAlerts.on(c,"paused")
    fun eligible(flags:Int,visibility:Int,ongoing:Boolean)=flags and Notification.FLAG_GROUP_SUMMARY==0 &&
        visibility!=Notification.VISIBILITY_SECRET && !ongoing
    private fun notice(c:Context,s:Source,reason:String):Reading {
        if(!alerts(c))return Reading(reason,"Review notification access or the inbox connection.",false)
        val pkg=if(s==Source.MAIL)GMAIL else Telephony.Sms.getDefaultSmsPackage(c)
        if(pkg.isNullOrBlank())return Reading("No default SMS app",reason,false)
        if(!IslandAlerts.appOn(c,pkg))return Reading("App notifications hidden",reason,false)
        val live=IslandAlerts.service?.activeNotifications
            ?:return Reading("Waiting for notification service",reason,false)
        val alerts=live.filter{it.packageName==pkg && it.user==android.os.Process.myUserHandle() &&
            eligible(it.notification.flags,it.notification.visibility,it.isOngoing)}
        val at=alerts.maxOfOrNull{it.postTime}
        return Reading("${alerts.size} active alerts",listOfNotNull(reason,"Notification count only · dismissed alerts disappear",
            at?.let{"Latest · "+Data76.stamp(it)}).joinToString("\n"))
    }
    fun inbox(c:Context)=Uri.Builder().scheme("content").authority(GMAIL).appendPath(account(c)).appendPath("labels").build()
    private fun unread(c:Context,s:Source):Reading{
        if(s==Source.MAIL && mail(c)){
            val result=runCatching{
                c.contentResolver.query(inbox(c),arrayOf("canonicalName","numUnreadConversations","numConversations"),null,null,null)?.use{r->
                    while(r.moveToNext()){
                        if(r.getString(0)=="^i" && !r.isNull(1) && r.getInt(1)>=0)
                            return@use Reading("${r.getInt(1)} unread threads","Gmail inbox · ${r.getInt(2)} conversations\nLocal Gmail label counts")
                    }
                    null
                }
            }.getOrNull()
            if(result!=null)return result
        }
        if(s==Source.SMS && sms(c)){
            val result=runCatching{
                c.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,arrayOf("date"),"read=0",null,"date DESC")?.use{r->
                    Reading("${r.count} unread SMS","Android SMS inbox · excludes RCS and MMS"+
                        if(r.moveToFirst())"\nLatest unread · "+Data76.stamp(r.getLong(0)) else "")
                }
            }.getOrNull()
            if(result!=null)return result
        }
        return notice(c,s,if(s==Source.MAIL)"Inbox count unavailable" else "SMS inbox unavailable")
    }
    fun midnight(now:Long)=Calendar.getInstance().apply{
        timeInMillis=now;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
    }.timeInMillis
    class ActivityDay(val start:Long){
        private var on:Long?=null
        private var duration=0L
        var wakes=0
        var unlocks=0
        fun accept(time:Long,type:Int){
            when(type){
                UsageEvents.Event.SCREEN_INTERACTIVE->{if(on==null)on=time.coerceAtLeast(start);if(time>=start)wakes++}
                UsageEvents.Event.SCREEN_NON_INTERACTIVE->{on?.let{duration+=(time-it).coerceAtLeast(0)};on=null}
                UsageEvents.Event.KEYGUARD_HIDDEN->if(time>=start)unlocks++
            }
        }
        fun total(now:Long)=(duration+(on?.let{(now-it).coerceAtLeast(0)}?:0L)).coerceIn(0L,(now-start).coerceAtLeast(0))
    }
    private fun active(c:Context,start:Long,now:Long):Reading{
        val service=c.getSystemService(UsageStatsManager::class.java)
        if(Build.VERSION.SDK_INT<28){
            val stats=service.queryAndAggregateUsageStats(start,now)
            return Reading("${stats.values.count{it.lastTimeUsed in start..now}} apps used","Android usage records since midnight")
        }
        val day=ActivityDay(start)
        val events=service.queryEvents(start-86400000L,now)?:return unavailable
        val e=UsageEvents.Event()
        var i=0
        while(events.hasNextEvent() && events.getNextEvent(e)){
            if(++i%128==0 && Monitor125.busy())return unavailable
            day.accept(e.timeStamp,e.eventType)
        }
        if(i==0)return Reading("No usage events","Android has not reported screen activity yet.",false)
        return Reading(Rules76.clock(day.total(now))+" screen time","Today · ${day.wakes} screen wakes · ${day.unlocks} unlocks\nAndroid interactive intervals · may be delayed")
    }
    val unavailable=Reading("Source unavailable","Check Android access and refresh.",false)
    fun read(c:Context,s:Source,now:Long):Reading{
        val start=midnight(now)
        return when(s){
            Source.CALL->c.contentResolver.query(CallLog.Calls.CONTENT_URI,arrayOf("type","duration","date"),
                "date>=? AND date<=?",arrayOf(start.toString(),now.toString()),"date DESC")?.use{r->
                var seconds=0L;val types=mutableMapOf<Int,Int>();var last=0L
                while(r.moveToNext()){
                    val kind=r.getInt(0)
                    types[kind]=(types[kind]?:0)+1;seconds+=r.getLong(1);if(last==0L)last=r.getLong(2)
                }
                Reading("${r.count} calls today","In ${types[1]?:0} · Out ${types[2]?:0} · Missed ${types[3]?:0} · Rejected ${types[5]?:0}\nTalk time "+Rules76.clock(seconds*1000)+
                    if(last>0)"\nLatest · "+Data76.stamp(last) else "")
            }?:unavailable
            Source.PEOPLE->c.contentResolver.query(ContactsContract.Contacts.CONTENT_URI,arrayOf("starred"),"has_phone_number=1",null,null)?.use{r->
                var stars=0
                while(r.moveToNext()){if(r.getInt(0)==1)stars++}
                Reading("${r.count} contacts","$stars starred · contacts with phone numbers\nAndroid address book · separate from DU favourites")
            }?:unavailable
            Source.SMS,Source.MAIL->unread(c,s)
            Source.USE->active(c,start,now)
            Source.CAL->{
                val next=Journal111.shift(start,1)
                val events=Journal111.events(c,start,next,false)?:return unavailable
                val calendars=c.contentResolver.query(CalendarContract.Calendars.CONTENT_URI,arrayOf("account_type","sync_events"),"visible=1",null,null)?.use{r->
                    var google=0
                    while(r.moveToNext())if(r.getString(0)=="com.google" && r.getInt(1)!=0)google++
                    "${r.count} visible calendars · $google Google with sync enabled"
                }?:"Calendar list unavailable"
                val upcoming=events.firstOrNull{it.at>=now && !it.allDay}
                Reading("${events.size}${if(events.size>=512)"+" else ""} events today",calendars+
                    "\n${events.count{it.end>now}} ongoing or upcoming"+(upcoming?.let{" · Next "+Journal111.stamp(it.at,"HH:mm")}?: ""))
            }
        }
    }
}
