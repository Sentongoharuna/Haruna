package com.sentongoharuna.pulse

import android.appwidget.AppWidgetManager
import android.content.*
import android.database.ContentObserver
import android.os.*
import android.provider.*
import android.view.View
import android.widget.RemoteViews
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import com.sentongoharuna.pulse.Device1078.Source
import com.sentongoharuna.pulse.Device1078.Reading

/** Permission and visibility are independent. Each copy opts in individually.
 * Only transient totals live here. Recheck all gates before a read and before rendering. */
internal object PhoneLinks1078 {
    private data class Sample(val reading:Reading,val at:Long)
    private data class Snapshot(val n:Int,val samples:Map<Source,Sample>)
    private val cache=ConcurrentHashMap<Int,Snapshot>()
    private val pending=ConcurrentHashMap.newKeySet<Int>()
    private val worker=Executors.newSingleThreadExecutor{r->Thread(r,"DU widget totals").apply{priority=Thread.MIN_PRIORITY}}
    private val main=Handler(Looper.getMainLooper())
    private val revision=AtomicLong()
    private val observed=mutableSetOf<android.net.Uri>()
    private var receiver:BroadcastReceiver?=null
    @Volatile private var changes:Runnable?=null
    fun enabled(c:Context,id:Int,n:Int)=id>0 && Device1078.prefs(c).getInt("copy$id",0)==n
    fun set(c:Context,id:Int,n:Int,on:Boolean){
        if(id<=0 || n !in 1..41 || Device1078.sources(n).isEmpty())return
        Device1078.prefs(c).edit().putInt("copy$id",if(on)n else 0).apply()
        invalidate(id)
        redraw(c,id,n)
    }
    fun forget(c:Context,id:Int){
        Device1078.prefs(c).edit().remove("copy$id").apply()
        invalidate(id)
    }
    fun invalidate(id:Int){revision.incrementAndGet();cache.remove(id)}
    private fun safe(c:Context,id:Int,n:Int)=enabled(c,id,n) && !Monitor125.busy() &&
        !Contact110.sealed(c,id) && Journal111.safe(c) && IslandAlerts.unlocked(c) &&
        !(n in 15..18 && Cloud84.privateHost(c))
    private fun redraw(c:Context,id:Int,n:Int){
        if(Monitor125.busy())return
        val owner=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?:return
        if(owner.packageName!=c.packageName || owner.className.substringAfterLast('.')!=Ids126.providers[n-1])return
        c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(owner)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
    }
    fun changed(c:Context){
        val app=c.applicationContext
        revision.incrementAndGet()
        cache.clear()
        worker.execute{
            if(!Monitor125.busy())runCatching{
                for(copy in WidgetChecks1071.copies(app))if(enabled(app,copy.id,copy.number))redraw(app,copy.id,copy.number)
            }
        }
    }
    fun notificationChanged(c:Context){
        if(Device1078.prefs(c).getBoolean("alerts",false))schedule()
    }
    private fun schedule(){
        val task=changes?:return
        main.removeCallbacks(task)
        main.postDelayed(task,1600L)
    }
    // Register once per live process. No foreground service or periodic polling.
    private fun observe(c:Context,s:Source){
        if(receiver==null){
            changes=Runnable{if(!Monitor125.busy())changed(c)}
            val r=object:BroadcastReceiver(){
                override fun onReceive(context:Context,i:Intent){changed(context)}
            }
            val f=IntentFilter(Intent.ACTION_SCREEN_OFF).apply{addAction(Intent.ACTION_USER_PRESENT);addAction(Intent.ACTION_DATE_CHANGED)}
            if(Build.VERSION.SDK_INT>=33)c.registerReceiver(r,f,Context.RECEIVER_NOT_EXPORTED) else c.registerReceiver(r,f)
            receiver=r
        }
        val uri=when(s){
            Source.CALL->CallLog.Calls.CONTENT_URI
            Source.PEOPLE->ContactsContract.Contacts.CONTENT_URI
            Source.CAL->CalendarContract.CONTENT_URI
            Source.SMS->if(Device1078.sms(c))Telephony.Sms.CONTENT_URI else null
            else->null
        }?:return
        if(uri !in observed)runCatching{
            c.contentResolver.registerContentObserver(uri,true,object:ContentObserver(main){
                override fun onChange(selfChange:Boolean){schedule()}
            })
            observed.add(uri)
        }
    }
    fun request(c:Context,id:Int,n:Int){
        val sources=Device1078.sources(n)
        if(sources.isEmpty() || !safe(c,id,n))return
        val now=System.currentTimeMillis()
        if(cache[id]?.let{it.n==n && it.samples.isNotEmpty() && it.samples.values.all{v->now-v.at in 0..119999L}}==true)return
        if(!pending.add(id))return
        val app=c.applicationContext
        val ticket=revision.get()
        worker.execute{
            try{
                val samples=linkedMapOf<Source,Sample>()
                for(s in sources){
                    if(ticket!=revision.get() || !safe(app,id,n))return@execute
                    val time=System.currentTimeMillis()
                    val value=runCatching{
                        val gated=Device1078.access(app,s)
                        if(gated!=null)Reading(gated,"Choose Access to review Android permissions.",false)
                        else {
                            observe(app,s)
                            Device1078.read(app,s,time)
                        }
                    }.getOrDefault(Device1078.unavailable)
                    samples[s]=Sample(value,time)
                }
                if(ticket==revision.get() && safe(app,id,n)){
                    cache[id]=Snapshot(n,samples)
                    redraw(app,id,n)
                }
            }finally{
                pending.remove(id)
                if(ticket!=revision.get() && enabled(app,id,n))request(app,id,n)
            }
        }
    }
    fun reading(c:Context,id:Int,n:Int,s:Source):Reading{
        if(s !in Device1078.sources(n) || !enabled(c,id,n))return Reading("Not linked","Choose Access and turn on phone totals for this copy.",false)
        if(!safe(c,id,n))return Reading("Private","Unlock and finish recording to update.",false)
        val gate=Device1078.access(c,s)
        if(gate!=null)return Reading(gate,"Choose Access to review this source.",false)
        val value=cache[id]?.takeIf{it.n==n}?.samples?.get(s)?:return Reading("Checking…","Waiting for the phone provider",false)
        return value.reading.copy(detail=value.reading.detail+"\nChecked "+Journal111.stamp(value.at,"d MMM · HH:mm"))
    }
    fun pages(c:Context,id:Int,n:Int,pages:MutableMap<String,Page108.Section>){
        val sources=Device1078.sources(n)
        if(sources.isEmpty())return
        request(c,id,n)
        for(s in sources){
            val r=reading(c,id,n,s)
            pages[s.key]=Page108.Section(s.label,r.summary,r.detail,"Refresh",Page108.key(c,id,"refresh1078"))
        }
    }
    fun band(c:Context,r:RemoteViews,id:Int,n:Int,f:Frame108){
        val sources=Device1078.sources(n)
        val show=sources.isNotEmpty() && f.w>=215 && f.h>=240 && enabled(c,id,n)
        r.setViewVisibility(R.id.phone1078,if(show)View.VISIBLE else View.GONE)
        if(!show)return
        request(c,id,n)
        val entries=sources.map{it to reading(c,id,n,it)}
        val lines=entries.sortedByDescending{it.second.ready}.take(2)
        val caption=lines.joinToString("    •    "){(s,value)->
            val tag=when(s){Source.MAIL->"Gmail  ";Source.SMS->"SMS  ";else->""}
            tag+value.summary
        }
        r.setTextViewText(R.id.phone1078,caption)
        r.setTextColor(R.id.phone1078,Catalog1077.accent(n))
        r.setOnClickPendingIntent(R.id.phone1078,Page108.key(c,id,"go",lines.first().first.key))
    }
}
