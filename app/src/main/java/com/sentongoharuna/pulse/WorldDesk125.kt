package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.net.Uri
import android.widget.RemoteViews
import androidx.work.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class WorldDesk125:AppWidgetProvider(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action!=Monitor125.ACTION){super.onReceive(c,i);return}
        val parts=i.data?.pathSegments?:return
        val id=parts.getOrNull(0)?.toIntOrNull()?:return
        val key=parts.getOrNull(1)?.toIntOrNull()?:return
        if(key in 0..34)dispatch(c,intArrayOf(id),key,i.getStringExtra("destination125"))
    }
    private fun dispatch(c:Context,ids:IntArray,key:Int,dest:String?=null){
        val pending=goAsync()
        Monitor125.queue.execute{
            try{
                for(id in ids)if(Monitor125.installed(c,id)){
                    val desk=Monitor125(c,id)
                    if(key<0)desk.initialize() else if(key==20)desk.choose(dest) else desk.press(key)
                    desk.draw()
                }
            }finally{pending.finish()}
        }
    }
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=dispatch(c,ids,-1)
    override fun onDeleted(c:Context,ids:IntArray){
        for(id in ids){
            Studio112.forget(c,intArrayOf(id))
            Monitor125.prefs(c,id).edit().clear().apply()
            WorkManager.getInstance(c).cancelAllWorkByTag("monitor125.$id")
            MonitorData125.picture(c,id).delete()
            if(WorldAudio125.owner==id)c.stopService(Intent(c,WorldAudio125::class.java))
        }
    }
}

internal data class Entry125(val n:News103,val source:String,val at:Long,val failed:Boolean=false){
    fun encode()=n.json().put("source",source).put("at",at).put("failed",failed)
    val key get()=source+"|"+n.title
    val media get()=source==MonitorData125.TV || source==MonitorData125.RADIO
    val photo get()=source==MonitorData125.CITY || source==MonitorData125.EPIC
    companion object{
        fun decode(row:JSONObject)=Entry125(News103.from(row),row.getString("source"),row.optLong("at"),row.optBoolean("failed"))
    }
}

internal class Monitor125(val c:Context,val id:Int,private val fixtures:List<Bulletin103>?=null){
    companion object {
        const val ACTION="com.sentongoharuna.pulse.WORLD125"
        const val HOME= -1
        const val MENU= -2
        const val OPTIONS= -3
        const val SAVED= -4
        val queue=Executors.newSingleThreadExecutor{r->Thread(r,"World Monitor").apply{priority=Thread.MIN_PRIORITY}}
        fun prefs(c:Context,id:Int)=c.duSharedPreferences("wm125.$id",0)
        fun installed(c:Context,id:Int)=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider==ComponentName(c,WorldDesk125::class.java)
        fun busy()=Load104.busy() || InterviewMaster116.capturing
        fun redraw(c:Context,id:Int){
            if(id>0)queue.execute{if(installed(c,id))Monitor125(c,id).draw()}
        }
    }
    val p=prefs(c,id)
    val preview=id<0
    val section get()=if(preview)HOME else p.getInt("section",HOME)
    val region get()=p.getInt("region",0).coerceIn(WorldFeeds103.regions.indices)
    val longitude get()=p.getInt("lon",30)
    val map get()=p.getInt("map",0)
    val sort get()=p.getInt("sort",0)
    val auto get()=p.getBoolean("auto",true)
    val sortNames=listOf("Recent","A → Z","Altitude","Speed","Alerts")
    val selected get()=p.getString("detail",null)?.let{Entry125.decode(JSONObject(it))}
    val saved get()=JSONArray(p.getString("saved","[]")).let{a->List(a.length()){Entry125.decode(a.getJSONObject(it))}}
    val sources get()=MonitorData125.sources(section,region)
    val feeds get()=fixtures?.filter{it.source in sources}?:sources.map{WorldFeeds103.read(c,it)}
    val offset get()=p.getInt("offset",0)
    fun entries(data:List<Bulletin103>):List<Entry125>{
        if(section==SAVED)return saved
        if(section==11)return data.map{Entry125(News103(it.source+"  ·  "+it.records.size+" records"),it.source,it.at,it.failed)}
        val all=data.flatMap{b->b.records.map{Entry125(it,b.source,b.at,b.failed)}}.distinctBy{it.key}
        fun number(row:Entry125,unit:String)=row.n.title.split(" · ").firstOrNull{it.endsWith(" $unit")}?.substringBefore(' ')?.toDoubleOrNull()?:-1.0
        return when(sort){
            1->all.sortedBy{it.n.title.lowercase()}
            2->all.sortedByDescending{number(it,"m")}
            3->all.sortedByDescending{maxOf(number(it,"km/h"),number(it,"kn"))}
            4->all.sortedByDescending{it.n.level}
            else->all.sortedByDescending{it.n.published}
        }
    }
    fun initialize(){
        if(!p.contains("initialized")){
            p.edit().putBoolean("initialized",true).apply()
            schedule()
            refresh()
        }
    }
    private fun schedule(){
        val wm=WorkManager.getInstance(c)
        val name="monitor125.$id"
        if(!auto)wm.cancelUniqueWork(name)
        else wm.enqueueUniquePeriodicWork(name,ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequest.Builder(MonitorWork125::class.java,60,TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(workDataOf("widget" to id,"periodic" to true))
                .setInitialDelay(60,TimeUnit.MINUTES).addTag(name).build())
    }
    fun refresh(){
        if(preview || fixtures!=null || section==SAVED || section==OPTIONS || section==MENU)return
        val token=System.currentTimeMillis()
        p.edit().putLong("pending",token).remove("error").apply()
        WorkManager.getInstance(c).enqueueUniqueWork("monitor125.$id.now",ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequest.Builder(MonitorWork125::class.java).setInputData(workDataOf("widget" to id,"token" to token))
                .addTag("monitor125.$id").build())
    }
    private fun page(s:Int){
        p.edit().putInt("section",s).putInt("offset",0).remove("detail").remove("error").remove("pending").apply()
        if(s in 0..11 && feeds.any{it.at==0L})refresh()
    }
    private fun open(row:Entry125?){
        p.edit().putString("detail",row?.encode()?.toString()).remove("error").apply()
        if(row?.photo==true && section!=SAVED)refresh()
    }
    private fun pin(row:Entry125){
        val list=saved.toMutableList()
        if(!list.removeAll{it.key==row.key})list.add(0,row)
        p.edit().putString("saved",JSONArray(list.take(48).map{it.encode()}).toString()).apply()
        if(section==SAVED)open(null)
    }
    fun choose(dest:String?){
        if(selected==null && (section>=0 || section==SAVED))
            entries(feeds).firstOrNull{"$section|"+it.key==dest}?.let{open(it)}
    }
    fun press(key:Int){
        if(key in 22..34 || key in 16..19){
            if(key==34){
                Deck104.prefs(c).edit().also{Trail1071.clear(it,id)}.apply()
                page(HOME)
                p.edit().putInt("map",1).apply()
                return
            }
            Deck104.prefs(c).edit().also{Trail1071.clear(it,id)}.apply()
            if(key>=22){page(key-22);return}
        }
        val current=section
        val row=selected
        val e=p.edit()
        when(key){
            16->page(HOME)
            17->page(MENU)
            18->page(SAVED)
            19->page(OPTIONS)
            else->when{
                row!=null->when(key){
                    12->open(null)
                    13->pin(row)
                    14->if(row.media && fixtures==null)WorldAudio125.toggle(c,id,row)
                        else if(section==SAVED)page((0..10).firstOrNull{row.source in MonitorData125.sources(it,region)}?:11)
                        else refresh()
                    15->{
                        val list=entries(feeds)
                        if(list.isNotEmpty())open(list[(list.indexOfFirst{it.key==row.key}+1)%list.size])
                    }
                    else->if(row.n.lat!=null)e.putBoolean("local",!p.getBoolean("local",false)).apply()
                }
                key in 12..15 && (current==MENU || current==OPTIONS)->page(listOf(9,10,8,11)[key-12])
                current==MENU->if(key in 0..11)page(key) else page(HOME)
                current==OPTIONS->when(key){
                    in 0..8->{e.putInt("region",key).apply();page(10)}
                    9->{e.putBoolean("auto",!auto).apply();schedule()}
                    10->e.putInt("sort",(sort+1)%5).apply()
                    11->if(WorldAudio125.owner>=0)c.stopService(Intent(c,WorldAudio125::class.java))
                    else->page(HOME)
                }
                current==HOME->when(key){
                    21->entries(feeds).firstOrNull()?.let{open(it)}?:refresh()
                    12,15->e.putInt("lon",Math.floorMod(longitude+180+(if(key==12)-30 else 30),360)-180).putInt("map",0).apply()
                    13->refresh()
                    14->e.putInt("map",(map+1)%3).apply()
                    8,9,10,11->page(listOf(0,1,2,9)[key-8])
                    else->e.putInt("map",(map+1)%3).apply()
                }
                else->{
                    val list=entries(feeds)
                    val pages=maxOf(1,(list.size+5)/6)
                    val start=Math.floorMod(offset,pages)*6
                    when(key){
                        12,15->e.putInt("offset",Math.floorMod(offset+(if(key==12)-1 else 1),pages)).apply()
                        13->if(current==SAVED)page(MENU) else refresh()
                        14->{
                            val order=when(current){0->listOf(0,1,2,3);1->listOf(0,1,3);else->listOf(0,1,4)}
                            e.putInt("sort",order[(order.indexOf(sort)+1)%order.size]).putInt("offset",0).apply()
                        }
                        else->list.getOrNull(start+key/2)?.let{open(it)}
                    }
                }
            }
        }
    }
    fun view():RemoteViews{
        if(preview)return dashboard()
        if(Deck104.prefs(c).contains("inside$id")){
            val pages=Page108(c,id)
            fun go(i:Int)=PendingIntent.getBroadcast(c,0,Intent(c,WorldDesk125::class.java).setAction(ACTION)
                .setData(Uri.parse("duworld://desk/$id/$i")),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val cache=mutableMapOf<String,Bulletin103>()
            MonitorData125.names.forEachIndexed{i,title->
                val names=MonitorData125.sources(i,region)
                val data=if(busy())emptyList() else names.map{cache.getOrPut(it){WorldFeeds103.read(c,it)}}
                val count=data.sumOf{it.records.size}
                val newest=data.maxOfOrNull{it.at}?:0L
                val summary=when{
                    busy()->"Updates paused during recording or calls"
                    newest==0L->"No cached reports · Open to load"
                    else->"$count records · "+Journal111.stamp(newest,"d MMM, HH:mm")
                }
                pages.add("world$i",title,summary,data.joinToString("\n"){it.source+"  ·  "+Atlas110.status(it,System.currentTimeMillis())},
                    "View "+title,go(22+i))
            }
            pages.add("saved","Saved reports","${saved.size} bookmarks","Available offline","View saved",go(18))
            pages.add("options","Region & feeds",WorldFeeds103.regions[region],"Sort by "+sortNames[sort],"Options",go(19))
            pages.add("globe","World map","Global overview","Map, globe and regional controls","Show map",go(34))
            if(!busy()){
                pages.focus("Section menu",MonitorData125.names.joinToString(" · "),WorldFeeds103.regions[region],"Sections",go(17))
                pages.focus("Sort reports",sortNames[sort],"Change sorting and feed preferences","Options",go(19))
                pages.focus("Save report","${saved.size} bookmarks","Select a report and tap Save for offline access.","Bookmarks",go(18))
                pages.focus("Map focus",WorldFeeds103.regions[region],"Rotate the globe or switch map projections.","Show map",go(34))
                pages.focus("Playback","Radio and television","Choose a channel in the media list.","Radio",go(27))
            }
            pages.browser()?.let{return it}
        }
        return Pages1072.dock(c,id,dashboard())
    }
    private fun dashboard():RemoteViews=if(section==HOME && selected==null && map==0 && !busy())
        runCatching{cover107()}.getOrElse{if(preview)throw it else WorldFace125(this).render()} else WorldFace125(this).render()
    fun draw(){
        if(installed(c,id))AppWidgetManager.getInstance(c).post112(id){view()}
    }
}

class MonitorWork125(c:Context,args:WorkerParameters):Worker(c,args){
    override fun doWork():Result {
        val c=applicationContext
        val id=inputData.getInt("widget",-1)
        if(!Monitor125.installed(c,id))return Result.success()
        val desk=Monitor125(c,id)
        val p=desk.p
        val periodic=inputData.getBoolean("periodic",false)
        val token=inputData.getLong("token",0)
        val section=desk.section
        fun active()=!isStopped && Monitor125.installed(c,id) && desk.section==section &&
            (if(periodic)desk.auto else p.getLong("pending",-1)==token)
        if(!active())return Result.success()
        if(Monitor125.busy())return Result.retry()
        val detail=desk.selected
        val sources=if(periodic && section<Monitor125.HOME)MonitorData125.sources(-1,desk.region)
            else if(detail!=null)listOf(detail.source) else desk.sources
        for(name in sources){
            if(!active())return Result.success()
            if(Monitor125.busy())return Result.retry()
            MonitorData125.acquire(c,name)
            if(sources.size>1 && active())Monitor125.redraw(c,id)
        }
        if(!active())return Result.success()
        if(detail!=null && desk.selected?.key==detail.key && section!=Monitor125.SAVED){
            val row=desk.entries(desk.feeds).firstOrNull{it.key==detail.key}
            if(row!=null)p.edit().putString("detail",row.encode().toString()).apply()
            if(detail.photo && !Monitor125.busy())runCatching{
                MonitorData125.image(c,id,detail.source,detail.n.url)
            }.onFailure{p.edit().putString("error","Image unavailable · retry refresh").apply()}
        }
        if(!periodic && active())p.edit().remove("pending").apply()
        Monitor125.redraw(c,id)
        return Result.success()
    }
}
