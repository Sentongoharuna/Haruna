package com.sentongoharuna.pulse

import android.Manifest.permission.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telecom.TelecomManager
import java.util.concurrent.ConcurrentHashMap

/** In-memory receipts only. Android accepting a render is distinct from a source update. */
internal object Delivery1071 {
    data class Receipt(val at:Long,val accepted:Boolean)
    private val latest=ConcurrentHashMap<Int,Receipt>()
    fun read(id:Int)=latest[id]
    fun clear(id:Int){latest.remove(id)}
    fun send(id:Int,post:()->Unit){
        var sent=false
        try{post();sent=true}
        finally{if(id>0)latest[id]=Receipt(System.currentTimeMillis(),sent)}
    }
}

internal object WidgetChecks1071 {
    data class Copy(val number:Int,val owner:ComponentName,val id:Int){
        val name get()=Ids126.names[number-1]
    }
    data class Report(val copy:Copy,val issues:List<String>,val info:List<String>,val size:Frame108){
        val attention get()=issues.isNotEmpty()
    }
    fun copies(c:Context):List<Copy>{
        val m=AppWidgetManager.getInstance(c)
        val known=m.installedProviders.filter{it.provider.packageName==c.packageName}
            .associateBy{it.provider.className.substringAfterLast('.')}
        return Ids126.providers.flatMapIndexed{i,name->
            val owner=known[name]?.provider?:return@flatMapIndexed emptyList()
            val ids=m.getAppWidgetIds(owner).sorted()
            ids.ifEmpty{listOf(0)}.map{Copy(i+1,owner,it)}
        }
    }
    fun permissions(n:Int,sdk:Int,dialer:Boolean):List<String> = buildList {
        when(n){
            15,16,17,18->{
                add(READ_CONTACTS)
                if(n==15){add(READ_PHONE_STATE);add(CALL_PHONE)}
                if(n in 15..16 && dialer)add(READ_CALL_LOG)
                if(n in 15..16 && sdk>=31)add(BLUETOOTH_CONNECT)
                if(n!=17)add(RECORD_AUDIO)
                if(n!=17 && sdk>=33)add(POST_NOTIFICATIONS)
            }
            in 19..27->{add(CAMERA);add(RECORD_AUDIO)}
            29->{add(ACCESS_COARSE_LOCATION);add(ACCESS_FINE_LOCATION);add(READ_PHONE_STATE)
                if(sdk>=33)add(NEARBY_WIFI_DEVICES)}
            31,33,36,37,40->add(READ_CALENDAR)
            39->add(RECORD_AUDIO)
            28,35,38->if(sdk>=33)add(POST_NOTIFICATIONS)
        }
    }
    fun relevant(c:Context,n:Int)=permissions(n,Build.VERSION.SDK_INT,
        c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage==c.packageName)
    fun scan(c:Context,only:Copy?=null):List<Report>{
        val net=c.getSystemService(ConnectivityManager::class.java)
        val online=net?.getNetworkCapabilities(net.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true
        val now=System.currentTimeMillis()
        val cache=mutableMapOf<String,Bulletin103>()
        return (only?.let{listOf(it)}?:copies(c)).map{copy->
            val n=copy.number
            val id=copy.id
            if(id<=0)return@map Report(copy,emptyList(),emptyList(),Frame108(0,0))
            val issues=mutableListOf<String>()
            val info=mutableListOf<String>()
            val frame=Frame108.read(c,id)
            val held=Monitor125.busy()
            if(held)info+="Optional work paused for recording or calls"
            if(!frame.known)info+="Waiting for launcher dimensions"
            val permissions=relevant(c,n)
            val missing=permissions.filter{c.checkSelfPermission(it)!=PackageManager.PERMISSION_GRANTED}
            if(missing.isNotEmpty()){
                val labels=WidgetAccess107Activity.groups(Build.VERSION.SDK_INT,READ_CALL_LOG in permissions)
                issues+="Limited access · "+labels.filterValues{group->group.any{it in missing}}.keys.joinToString(", ")
            }
            info+=Audit1078.line(n)
            if(Device1078.sources(n).isNotEmpty() && !held){
                if(!PhoneLinks1078.enabled(c,id,n))info+="Phone totals off · Open Access to link this copy"
                else for(source in Device1078.sources(n)){
                    val issue=Device1078.access(c,source)
                    if(issue!=null)issues+=source.label+" · "+issue
                    else info+=source.label+" · "+PhoneLinks1078.reading(c,id,n,source).summary
                }
            }
            if(n in 15..16 && READ_CALL_LOG !in permissions)info+="Phone history requires the default phone role"
            if(n in 15..18 && Cloud84.me.isBlank())issues+="Sign in for DU communications"
            if(n in listOf(15,17,18,31) && Contact110.sealed(c,id))info+="Confidential mode is on"
            fun age(at:Long)=if(at>0)Journal111.stamp(at,"d MMM · HH:mm") else "No update"
            fun sky(city:String,time:Long,error:Boolean){
                if(!online)issues+="Internet not verified"
                if(error)issues+="Weather refresh failed"
                if(time<=0)issues+="Waiting for weather"
                else if(now-time>5400000L)issues+="Weather is over 90 minutes old"
                info+="$city · "+age(time)
            }
            when(n){
                in 1..14->{
                    if(!online)issues+="Internet not verified"
                    if(!held){
                        val feeds=if(n==1){
                            val p=Monitor125.prefs(c,id)
                            val section=p.getInt("section",Monitor125.HOME)
                            MonitorData125.sources(if(section<0)Monitor125.HOME else section,p.getInt("region",0).coerceIn(WorldFeeds103.regions.indices))
                        }else World103.feeds(c,id,n-2)
                        val selected=feeds.distinct().map{cache.getOrPut(it){WorldFeeds103.read(c,it)}}
                        val failed=selected.filter{it.failed}
                        val ready=selected.count{it.at>0}
                        val late=selected.count{it.at>0 && now-it.at>7200000L}
                        if(failed.isNotEmpty())issues+="Failed · "+failed.joinToString(", ",limit=3){it.source}
                        if(ready<selected.size)issues+="${selected.size-ready} sources awaiting data"
                        if(late>0)issues+="$late sources over 2 hours old"
                        info+="$ready / ${selected.size} cached · Latest "+age(selected.maxOfOrNull{it.at}?:0L)
                        if(n==6)info+="Aircraft · "+age(selected.firstOrNull{it.source==WorldFeeds103.AIR}?.at?:0)
                    }
                }
                28->{
                    val v=Vpn107.reading
                    if(!Profile107.exists(c))issues+="Set up a WireGuard profile or DU gateway"
                    else if(v.active && !v.verified)issues+="Waiting for a verified handshake"
                    info+="VPN · "+v.title
                }
                29->if(!online)issues+="Internet not verified"
                31,32,33->{
                    val city=Deck104.style(c,id).city
                    val p=Deck104.prefs(c)
                    if(city>0)sky(Deck104.cities[city],p.getLong("weatherAt.$city",0),p.getBoolean("weatherFailed.$city",false))
                    else if(n!=32)info+="Weather disabled · Choose a city in settings"
                }
                34,40->{
                    val p=Journal111.prefs(c)
                    val r=Sky111.region(p,id)
                    sky(Sky111.cities[r],p.getLong("fetched$r",0),p.getBoolean("error$r",false))
                }
                36->if(!Tiles106.read(c,id).counts)info+="Event counts hidden · Change in calendar settings"
                39->if(!Journal111.prefs(c).getBoolean("show$id",false))info+="Private note · Contents hidden"
            }
            val receipt=Delivery1071.read(id)
            if(receipt?.accepted==false)issues.add(0,"Android rejected the last update")
            info+=if(receipt==null)"No update observed this session"
                else (if(receipt.accepted)"Sent to Android · " else "Failed · ")+age(receipt.at)
            Report(copy,issues,info,frame)
        }
    }
    /** Keep user data, themes, privacy, timers, game and VPN state intact. */
    fun home(c:Context,id:Int,n:Int){
        Deck104.prefs(c).edit().also{e->
            Trail1071.clear(e,id)
            e.remove("tools126.$id")
            if(n in 15..20 || n in 29..33)e.remove("page$id").remove("offset$id")
        }.apply()
        when(n){
            1->Monitor125.prefs(c,id).edit().putInt("section",Monitor125.HOME)
                .remove("offset").remove("detail").remove("map").apply()
            in 2..14->WorldFeeds103.prefs(c).edit().remove("page$id").remove("fullScope$id").apply()
            34,in 37..40->Journal111.prefs(c).edit().remove("page$id").apply()
            36->c.duSharedPreferences("tiles106",0).edit().remove("offset$id").apply()
        }
    }
    fun update(c:Context,copy:Copy,repair:Boolean=false,manual:Boolean=true):Boolean{
        val id=copy.id
        val n=copy.number
        if(id<=0 || Monitor125.busy() || copy.owner.packageName!=c.packageName ||
            AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider!=copy.owner)return false
        if(manual)PhoneLinks1078.invalidate(id)
        if(repair)home(c,id,n)
        fun redraw()=c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .setComponent(copy.owner).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
        when(n){
            1->Monitor125.queue.execute{
                if(!Monitor125.busy() && Monitor125.installed(c,id))Monitor125(c,id).apply{
                    if(manual)refresh()
                    draw()
                }
            }
            in 2..14->if(manual)World103.refresh(c,id,n-2,false) else World103.draw(c,id,n-2)
            34,40->c.sendBroadcast(Intent("du.personal111.sync").setComponent(copy.owner).putExtra("id",id))
            else->{
                if(manual && n in 31..33)Deck104.request(c)
                if(manual && n in 15..18)Contact110.refresh(c,id)
                redraw()
            }
        }
        return true
    }
}
