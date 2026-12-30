package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.*

class AlertBeacon103 : WorldPanel103(0)
class LiveCounters103 : WorldPanel103(1)
class LocalWatch103 : WorldPanel103(2)
class BreakingWire103 : WorldPanel103(3)
class AirSeaTracker103 : WorldPanel103(4)
class HazardsWeather103 : WorldPanel103(5)
class MediaWatch103 : WorldPanel103(6)
class WorldPulse103 : WorldPanel103(7)
class OrbitWatch103 : WorldPanel103(8)
class SourceMatrix103 : WorldPanel103(9)
class MonitorStories103 : WorldPanel103(10)
class LocalNews103 : WorldPanel103(11)
class CommandCentre103 : WorldPanel103(12)

abstract class WorldPanel103(private val kind:Int) : AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        ids.forEach{World103.refresh(c,it,kind,true)}
        World103.schedule(c)
    }
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,b:Bundle){
        World103.draw(c,id,kind)
    }
    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.world103.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("widget",-1)
        if(World103.kind(c,id)!=kind)return
        val op=i.action.orEmpty().substringAfterLast('.')
        if(kind==4 && (op=="expand" || op=="collapse")){
            WorldFeeds103.prefs(c).edit().putBoolean("fullScope$id",op=="expand").apply()
            World103.draw(c,id,kind)
        }else if(kind in listOf(4,8) && (op=="watch" || op=="endwatch")){
            World103.watch(c,id,op=="watch")
        }else if(op=="refresh"){
            World103.refresh(c,id,kind,false)
        }else{
            val p=WorldFeeds103.prefs(c)
            val count=i.getIntExtra("count",1).coerceIn(1,1000)
            val page=Math.floorMod(p.getInt("page$id",0)+if(op=="next")1 else -1,count)
            p.edit().putInt("page$id",page).apply()
            World103.draw(c,id,kind)
        }
    }
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids);
        ids.forEach{Format108.clear(c,it)}
        val e=WorldFeeds103.prefs(c).edit()
        if(kind==4 || kind==8)ids.forEach{WorkManager.getInstance(c).apply{cancelUniqueWork("watch115.$it");cancelUniqueWork("expire115.$it")}}
        for(id in ids)for(k in listOf("atlas1076.","fullScope","watch","scope","map110","region","page","label","level","auto","pending","include","exclude","latest","signals","blink"))e.remove(k+id)
        e.apply()
    }
    override fun onDisabled(c:Context){World103.schedule(c)}
}

internal object World103 {
    val labels=listOf("Alert Beacon",
        "Live Counters",
        "Local Watch",
        "Breaking Wire",
        "Air & Sea Tracker",
        "Hazards & Weather",
        "Media Watch",
        "World Pulse",
        "Orbit Watch",
        "Source Matrix",
        "Monitor Stories",
        "Local News",
        "Command Centre")
    val panels=listOf(AlertBeacon103::class.java,
        LiveCounters103::class.java,
        LocalWatch103::class.java,
        BreakingWire103::class.java,
        AirSeaTracker103::class.java,
        HazardsWeather103::class.java,
        MediaWatch103::class.java,
        WorldPulse103::class.java,
        OrbitWatch103::class.java,
        SourceMatrix103::class.java,
        MonitorStories103::class.java,
        LocalNews103::class.java,
        CommandCentre103::class.java)
    fun kind(c:Context,id:Int):Int{
        val owner=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?:return -1
        return panels.indexOfFirst{ComponentName(c,it)==owner}
    }
    fun installed(c:Context):List<Pair<Int,Int>>{
        val m=AppWidgetManager.getInstance(c)
        return panels.flatMapIndexed{k,cls->m.getAppWidgetIds(ComponentName(c,cls)).map{it to k}}
    }
    fun feeds(c:Context,id:Int,kind:Int)=WorldFeeds103.sources(kind,WorldFeeds103.prefs(c).getInt("region$id",0))
    private val online=Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    fun schedule(c:Context){
        Signal104.schedule(c)
        val w=WorkManager.getInstance(c)
        val enabled=installed(c).any{WorldFeeds103.prefs(c).getBoolean("auto"+it.first,true)}
        if(!enabled){w.cancelUniqueWork("world103.periodic");return}
        val task=PeriodicWorkRequest.Builder(WorldFetch103::class.java,60,TimeUnit.MINUTES)
            .setInitialDelay(60,TimeUnit.MINUTES).setConstraints(online).build()
        w.enqueueUniquePeriodicWork("world103.periodic",ExistingPeriodicWorkPolicy.KEEP,task)
    }
    fun refresh(c:Context,id:Int,k:Int,automatic:Boolean){
        val p=WorldFeeds103.prefs(c)
        val request=!automatic || p.getBoolean("auto$id",true)
        if(request)p.edit().putLong("pending$id",System.currentTimeMillis()).apply()
        draw(c,id,k)
        if(request){
            val job=OneTimeWorkRequest.Builder(WorldFetch103::class.java).setConstraints(online)
                .setInputData(workDataOf("id" to id,"automatic" to automatic)).build()
            WorkManager.getInstance(c).enqueueUniqueWork("world103.$id",ExistingWorkPolicy.KEEP,job)
        }
    }
    fun watch(c:Context,id:Int,enable:Boolean){
        val key="watch115.$id"
        val manager=WorkManager.getInstance(c)
        val until=if(enable)System.currentTimeMillis()+600000L else 0L
        WorldFeeds103.prefs(c).edit().putLong("watch$id",until).apply()
        if(!enable)manager.cancelUniqueWork(key)
        else{
            // Unique, finite sequence. Every step checks expiry, deletion and recording status.
            var sequence=manager.beginUniqueWork(key,ExistingWorkPolicy.REPLACE,watchStep(id,until,0))
            repeat(9){sequence=sequence.then(watchStep(id,until,61))}
            manager.enqueueUniqueWork("expire115.$id",ExistingWorkPolicy.REPLACE,watchStep(id,until,601))
            sequence.enqueue()
        }
        draw(c,id,kind(c,id))
    }
    private fun watchStep(id:Int,until:Long,delay:Long)=OneTimeWorkRequest.Builder(WorldFetch103::class.java)
        .setInitialDelay(delay,TimeUnit.SECONDS)
        .setInputData(workDataOf("id" to id,"watch" to until,"expire" to (delay>600)))
        .apply{if(delay<=600)setConstraints(online)}.build()
    fun draw(c:Context,id:Int,k:Int){
        if(kind(c,id)!=k)return
        val data=feeds(c,id,k).map{WorldFeeds103.read(c,it)}
        AppWidgetManager.getInstance(c).post112(id){render(c,id,k,data)}
    }
    private fun globe(points:List<News103>,centre:Double):Bitmap{
        val b=Bitmap.createBitmap(152,152,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=0xff123749.toInt()
        canvas.drawCircle(76f,76f,70f,p)
        p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.color=0xff43848e.toInt()
        canvas.drawCircle(76f,76f,70f,p)
        for(width in listOf(28f,54f))canvas.drawOval(76-width,6f,76+width,146f,p)
        for(y in -2..2){
            val dy=y*25f;val dx=sqrt(4900f-dy*dy)
            canvas.drawLine(76-dx,76+dy,76+dx,76+dy,p)
        }
        p.style=Paint.Style.FILL
        for(n in points){
            val lat=Math.toRadians(n.lat?:continue)
            val lon=Math.toRadians((n.lon?:continue)-centre)
            if(cos(lon)<0)continue
            p.color=if(n.level>0)0xffffb673.toInt()else 0xff74efd5.toInt()
            canvas.drawCircle((76+70*cos(lat)*sin(lon)).toFloat(),(76-70*sin(lat)).toFloat(),4f,p)
        }
        return b
    }
    internal fun render(c:Context,id:Int,k:Int,data:List<Bulletin103>,sample:Boolean=false,previewHeight:Int=245):RemoteViews{
        val p=WorldFeeds103.prefs(c)
        val page=p.getInt("page$id",0)
        val area=WorldFeeds103.regions.getOrElse(p.getInt("region$id",0)){"Uganda"}
        val radar=k==4 && p.getBoolean("scope$id",true)
        val level=p.getInt("level$id",if(k==0)1 else 0)
        val now=System.currentTimeMillis()
        val updating=now-p.getLong("pending$id",0) in 0L..180000L
        fun stamp(t:Long,utc:Boolean=false)=SimpleDateFormat("dd MMM HH:mm",Locale.US).apply{
            if(utc)timeZone=TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(t))
        val good=data.count{!it.failed&&it.at>0}
        val include=p.getString("include$id","").orEmpty()
        val exclude=p.getString("exclude$id","").orEmpty()
        val newest=p.getBoolean("latest$id",false)
        val rows=data.flatMap{b->b.records.mapIndexed{index,n->Triple(n,b,index)}}
            .filter{it.first.level>=level && Instruments104.allowed(it.first.title,include,exclude)}
            .sortedWith(compareByDescending<Triple<News103,Bulletin103,Int>>{if(!newest && (k==0||k==7))it.first.level else 0}
                .thenBy{if(radar && !newest)when(it.second.source){WorldFeeds103.AIR->0;WorldFeeds103.AIS->1;else->2} else 0}
                .thenByDescending{if(newest || k in listOf(3,11,2))it.first.published else 0}.thenBy{it.third})
            .distinctBy{it.first.title.lowercase(Locale.ROOT)}
        val summary=k==1||k==9
        val count=if(summary)data.size else rows.size
        val ix=Math.floorMod(page,count.coerceAtLeast(1))
        val n=if(summary)null else rows.getOrNull(ix)?.first
        val b=if(summary)data.getOrNull(ix)else rows.getOrNull(ix)?.second
        if(!sample && id>0 && Deck104.prefs(c).getString("inside$id",null)==Map1076.PAGE)
            return Map1076.render(c,id,k,rows.map{it.first to it.second},data,now)
        val r=RemoteViews(c.packageName,R.layout.du_world103)
        r.setViewVisibility(R.id.map110,View.GONE)
        r.setViewVisibility(R.id.scope115,View.GONE)
        r.setViewVisibility(R.id.full115,View.GONE)
        r.setViewVisibility(R.id.worldBody115,View.VISIBLE)
        r.setViewVisibility(R.id.storyWrap115,View.VISIBLE)
        val type106=Rings104.read(c)
        val symbol=Orbit107.world[k]
        Orbit107.mark(r,symbol,type106)
        if(type106.emblems)r.setTextColor(R.id.wm103title,Orbit107.tone(symbol))
        type106.text(r,9,R.id.signal_bars)
        type106.text(r,11,R.id.signal_label,R.id.signal_reading,R.id.wm103meta)
        type106.text(r,12,R.id.wm103set,R.id.wm103page)
        type106.text(r,13,R.id.wm104nextStory,R.id.wm103refresh)
        type106.text(r,18,R.id.wm103title,R.id.wm103story)
        type106.text(r,22,R.id.wm103prev,R.id.wm103next)
        val state=when{
            sample->"DEMO"
            updating->"SYNC"
            b!=null && (Atlas110.status(b,now)!="Fetched")->"SAVED"
            n!=null && n.level>=2->"ALERT"
            good==0->"NO FEED"
            data.any{it.failed}->"PARTIAL"
            else->""
        }
        Signal104.bind(c,r,id,Skin104(signals=p.getBoolean("signals$id",true),blink=p.getBoolean("blink$id",true)),12,sample=sample,feed=state,panel=symbol,summary=when{
            updating->"Refresh requested"
            sample->"Preview · example reports"
            good==0->"Check sources in Setup"
            else->"$good/${data.size} feeds · ${rows.size} reports"
        })
        val name=p.getString("label$id","").orEmpty().ifBlank{labels[k]}
        val where=if(k in listOf(2,11))" · $area" else ""
        val fetch=when{
            sample->"SAMPLE DATA"
            b==null && updating->"Queued · needs internet"
            b==null->"$good/${data.size} sources · tap Refresh"
            b.at==0L->b.source+" · unavailable"
            else->{
                val state=when{
                    Atlas110.status(b,now)!="Fetched"->"SAVED"
                    b.source==WorldFeeds103.WITNESS->"UNVERIFIED"
                    else->"REPORTED"
                }
                "$state · ${b.source} · "+stamp(b.at)
            }
        }
        val region=p.getInt("region$id",0).coerceIn(WorldFeeds103.regions.indices)
        val orbit=if(!sample && (k==8 || k==12) && !Load104.busy())runCatching{
            Atlas110.Orbit(org.json.JSONObject(p.getString("issElements110","{}")!!)).takeIf{abs(now-it.epoch)<86400000L}
        }.getOrNull() else null
        fun reading(source:String):String{
            val feed=data.firstOrNull{it.source==source}?:return "—"
            if(feed.at==0L)return "—"
            return feed.records.size.toString()+(if(Atlas110.status(feed,now)=="Fetched")"" else "*")
        }
        val stats="Air "+reading(WorldFeeds103.AIR)+"   ·   AIS "+reading(WorldFeeds103.AIS)+"   ·   Orbit "+reading(WorldFeeds103.ORBIT)+"   ·   Quakes "+reading(WorldFeeds103.QUAKE)
        val climate=data.find{it.source.startsWith("Open-Meteo")}?.records?.firstOrNull()?.title
        val story=when{
            k==10 && p.getString("stories","").isNullOrBlank()->"Set your Monitor server in Setup to read public reports"
            summary && b!=null->{
                val total=data.sumOf{it.records.size}
                if(k==1)"$total saved items · ${b.source} · ${b.records.size} items"
                else "$good/${data.size} feeds OK · ${b.source} · "+when{b.failed->"last refresh failed";b.at==0L->"waiting";else->"${b.records.size} items received"}
            }
            n==null && updating->"Waiting for a public feed…"
            n==null && good==0->"No current reports · Tap refresh\n"+data.take(2).joinToString(" · "){it.source+" "+if(it.failed)"offline" else "pending"}
            n==null->"No matching reports · Check filters in Setup"
            k==12->stats+"\n"+n.title
            k==0->"${rows.size} flagged · "+n.title
            else->n.title
        }
        r.setTextViewText(R.id.wm103title,if(where.isEmpty())name else "$name$where")
        if(where.isNotEmpty())type106.text(r,14,R.id.wm103title)
        val age=Readings104.age(n?.published?:0L,now)
        val meta=if(age.isNotEmpty() && !sample && b!=null && Atlas110.status(b,now)=="Fetched")
            (if(b.source==WorldFeeds103.WITNESS)"UNVERIFIED · " else "")+b.source+" · "+age+" · checked "+stamp(b.at).takeLast(5) else fetch
        r.setTextViewText(R.id.wm103meta,meta)
        val frame=if(sample)Frame108(0,0) else Frame108.read(c,id)
        val height=if(sample)previewHeight else frame.h
        // For two-row launchers, keep attribution, status lamp, the story and all navigation.
        val slim=height in 1..165
        if(slim)r.setViewVisibility(R.id.signal_line,View.GONE)
        r.setInt(R.id.wm103story,"setMaxLines",when{slim->2;height>=300->5;else->3})
        val fmt=Format108.read(c,id)
        val another=height>=226 && count>1 && type106.headlines
        val nextIndex=(ix+1)%count.coerceAtLeast(1)
        val next=if(!another)"" else if(summary){
            val feed=data[nextIndex]
            feed.source+"  ·  "+when{feed.failed->"Saved";feed.at==0L->"Waiting";else->"${feed.records.size} reports"}
        }else{
            val entry=rows[nextIndex]
            val source=entry.second
            val flag=when{
                sample->"Demo"
                source.failed || source.at<=0 || now-source.at>5400000L->"Saved"
                source.source==WorldFeeds103.WITNESS->"Unverified"
                else->source.source
            }
            flag+"  ·  "+entry.first.title
        }
        r.setViewVisibility(R.id.wm104nextStory,if(another)View.VISIBLE else View.GONE)
        r.setTextViewText(R.id.wm104nextStory,if(another)"NEXT   ›   $next" else "")
        r.setContentDescription(R.id.wm104nextStory,"Show next report. $next")
        val related=if(!summary && another && height>=245 && fmt.density>=2)
            (2..minOf(count-1,if(fmt.density==4)5 else if(height<330)2 else 3)).joinToString(""){"\n›  "+rows[(ix+it)%count].first.title} else ""
        if(height>=245 && fmt.density>=2)r.setInt(R.id.wm103story,"setMaxLines",(height/23-6).coerceIn(5,13))
        fmt.put(r,R.id.wm103story,story+related,15+type106.shift)
        if(fmt.heading!=0)fmt.put(r,R.id.wm103title,name+where,15+type106.shift,true)
        if(fmt.tint>0)r.setTextColor(R.id.wm103title,Deck104.colors[fmt.tint-1])
        r.setTextViewText(R.id.wm103page,if(count>0)"${ix+1} / $count" else "—")
        r.setTextViewText(R.id.wm103refresh,if(updating)"Queued" else "Refresh")
        r.setViewVisibility(R.id.wm103globe,View.GONE)
        if(!slim && k in listOf(7,8,12)){
            r.setViewVisibility(R.id.wm103globe,View.VISIBLE)
            r.putImage112(R.id.wm103globe,globe(rows.map{it.first},n?.lon?:ix*35.0))
        }
        val atlas=!slim && (height>=210 || radar && height>=178) && k in listOf(0,2,4,5,7,8,12) && !Load104.busy()
        val zoomed=p.getBoolean("map110$id",k==2)
        if(atlas){
            r.setViewVisibility(R.id.wm103globe,View.GONE)
            if(radar){
                val sea=b?.source==WorldFeeds103.AIS
                val src=if(sea)WorldFeeds103.AIS else WorldFeeds103.AIR
                val fixes=rows.filter{it.second.source==src}.map{it.first}
                val expanded=!sample && p.getBoolean("fullScope$id",false)
                val image=if(expanded)R.id.full115 else R.id.scope115
                r.setViewVisibility(R.id.worldBody115,if(expanded)View.GONE else View.VISIBLE)
                r.setViewVisibility(image,View.VISIBLE)
                if(b?.source==src || n==null){
                    r.setViewVisibility(R.id.storyWrap115,View.GONE)
                    r.setViewVisibility(R.id.wm104nextStory,View.GONE)
                    if(n==null)r.setTextViewText(R.id.wm103meta,if(updating)"Refreshing positions…" else "No matches · Refresh or check filters")
                }
                r.putImage112(image,Scope115.plot(c,sea,fixes,data.find{it.source==src},n,now,sample,expanded))
                val description=if(b?.source==src)"$src · "+n?.title+" · course "+(n?.course?.toInt()?.toString()?:"unknown")+" · "+Tracks115.clock(n,now) else "$src · ${fixes.size} fixes"
                r.setContentDescription(image,description+if(expanded)". Tap to return" else ". Tap to enlarge radar")
            }else{
            r.setViewVisibility(R.id.map110,View.VISIBLE)
            r.putImage112(R.id.map110,Atlas110.chart(c,rows.map{it.first},n,region,orbit,now,zoomed))
            r.setContentDescription(R.id.map110,if(zoomed)"$area · map options" else "World map · map options")
            }
            if(height<330){
                r.setViewVisibility(R.id.signal_line,View.GONE)
                r.setViewVisibility(R.id.wm104nextStory,View.GONE)
            }
            fmt.put(r,R.id.wm103story,if(radar)story else story+related,if(height<300)12 else 14)
            if(k==12){
                r.setTextViewText(R.id.wm103meta,if(sample)"SAMPLE DATA" else "$area  ·  $good/${data.size} feeds  ·  "+(b?.source?:"Waiting"))
                if(height>=330 && climate!=null){
                    r.setViewVisibility(R.id.wm104nextStory,View.VISIBLE)
                    r.setTextViewText(R.id.wm104nextStory,climate)
                }
            }
        }
        val rolling=k==3 && height>=198 && !Ticker113.fits(c,r,Frame108.read(c,id)) && count>1 && !sample && Ticker113.moving(c,id) &&
            p.getBoolean("blink$id",true) && Alien105.motion(c,id).pattern!=4 &&
            !c.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode
        if(rolling){
            r.setViewVisibility(R.id.wm104nextStory,View.GONE)
            r.setViewVisibility(R.id.wire110,View.VISIBLE)
            r.removeAllViews(R.id.wire110)
        }
        val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        fun button(view:Int,op:String){
            val i=Intent(c,panels[k]).setAction("du.world103.$id.$op").putExtra("widget",id).putExtra("count",count)
            r.setOnClickPendingIntent(view,PendingIntent.getBroadcast(c,id,i,flags))
        }
        val watching=Tracks115.isWatching(p.getLong("watch$id",0L),now)
        if(k==4 && (sample || frame.w>=264 || watching)){
            r.setViewVisibility(R.id.watch115,View.VISIBLE)
            r.setTextViewText(R.id.watch115,if(watching)"Stop" else "Watch 10m")
            r.setContentDescription(R.id.watch115,if(watching)"Stop position updates" else "Check air and sea positions for ten minutes")
            button(R.id.watch115,if(watching)"endwatch" else "watch")
        }
        if(radar){
            button(R.id.scope115,"expand")
            button(R.id.full115,"collapse")
        }
        button(R.id.wm104nextStory,"next")
        button(R.id.wm103prev,"prev");button(R.id.wm103next,"next");button(R.id.wm103refresh,"refresh")
        val config=Intent(c,WorldMonitor103Activity::class.java).putExtra("widget",id)
            .setAction("du.world103.$id.setup").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val setup=PendingIntent.getActivity(c,id,config,flags)
        r.setOnClickPendingIntent(R.id.wm103set,setup)
        r.setOnClickPendingIntent(R.id.wm103title,setup)
        val url=WorldFeeds103.safe(n?.url.orEmpty())
        val link=if(url.isBlank())setup else PendingIntent.getActivity(c,id,
            Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),flags)
        val inside=Page108(c,id)
        val place=if(n?.lat!=null && n.lon!=null)String.format(Locale.US,"%.3f°, %.3f°",n.lat,n.lon) else ""
        val report=inside.add("report",name,story,listOf(n?.excerpt.orEmpty().take(600),fetch,age,place).filter{it.isNotBlank()}.joinToString("  ·  "),
            if(url.isNotBlank())"Source ↗" else "",link.takeIf{url.isNotBlank()})
        if(n!=null && b!=null){
            inside.add("summary","Report check",Atlas110.category(n)+" · "+Atlas110.summary(n,b,data),
                b.source+" · "+if(n.published>0)stamp(n.published) else "No publication time supplied")
        }
        rows.drop(ix+1).plus(rows.take(ix)).take(8).forEachIndexed{j,(article,feed,_)->
            val source=WorldFeeds103.safe(article.url)
            val articlePage=inside.add("article$j",feed.source,article.title,listOf(article.excerpt.take(400),Readings104.age(article.published,now)).filter{it.isNotBlank()}.joinToString("\n"),"Source ↗",
                source.takeIf{it.isNotBlank()}?.let{Instrument108.open(c,id,500+j,Intent(Intent.ACTION_VIEW,Uri.parse(it)))})
            if(rolling && j<5){
                val wire=RemoteViews(c.packageName,R.layout.ticker110)
                val tag=if(article.level>0)"Alert words" else Atlas110.category(article)
                val at=if(article.published>0)stamp(article.published) else "Undated"
                wire.setTextViewText(R.id.headline110,"$tag  ·  "+feed.source+"  ·  "+at+"\n"+article.title)
                wire.setOnClickPendingIntent(R.id.headline110,articlePage)
                r.addView(R.id.wire110,wire)
            }
        }
        if(k in Map1076.panels)inside.add("explore1076","Interactive map","Explore positions · pan and zoom",
            "Step between available fixes. Focus follows the selected point. Positions are snapshots, with source and age.",
            "Explore",Page108.key(c,id,"go",Map1076.PAGE))
        val mapPage=if(radar)inside.add("map","Radar · north up",
            "Gold highlights the selected fix. The cyan sector points along the reported course. A circle has no course.",
            "OpenSky · East Africa. AIS · Helsinki. Positions are snapshots. Check the fix age. Use Setup to restore the world map.",
            "Setup",setup) else inside.add("map","Map  ·  "+if(zoomed)area else "World",
            "Amber and red mark flagged events. Mint marks other positions.",
            "White ring · selected report. Blue ring · regional centre. Only geolocated records appear.",
            if(zoomed)"Show world" else "Focus on $area",Page108.key(c,id,"map"))
        r.setOnClickPendingIntent(R.id.map110,if(k in Map1076.panels)Page108.key(c,id,"go",Map1076.PAGE) else mapPage)
        if(radar){
            r.setOnClickPendingIntent(R.id.wm103page,mapPage)
            r.setContentDescription(R.id.wm103page,"Report ${ix+1} of $count. Radar key and setup")
        }
        val regionPage=inside.add("region","Area",area,"Selects headlines, weather city or map focus where available. Aircraft and vessel coverage is fixed.",
            "Next region",Page108.key(c,id,"region"))
        if(k in listOf(2,5,8,11,12))r.setOnClickPendingIntent(R.id.wm103title,regionPage)
        if(k==8)r.setOnClickPendingIntent(R.id.wm103title,Page108.key(c,id,"go","pass"))
        if(k in listOf(4,12)){
            val vessels=data.find{it.source==WorldFeeds103.AIS}
            val moving=vessels?.records?.count{n->Regex("""([0-9.]+) kn""").find(n.title)?.groupValues?.get(1)?.toDoubleOrNull()?.let{it>=1}==true}
            inside.add("port","Helsinki approaches","AIS records · "+reading(WorldFeeds103.AIS),
                if(vessels==null || vessels.at<=0)"No positions yet" else "$moving reporting ≥ 1 kn · "+stamp(vessels.at)+" · Sample only")
            inside.add("coverage","Coverage","OpenSky · East Africa. AIS · Helsinki only. Maritime news is separate.",
                "Sample counts, up to 40 records per feed. * indicates cached or delayed data.")
            inside.add("licence","Fintraffic / digitraffic.fi","AIS · CC BY 4.0","Positions filtered and movement summarised by DU",
                "View licence ↗",Instrument108.open(c,id,480,Intent(c,Reference1074Activity::class.java).setAction("licence1074")))
        }
        if(k==8 || k==12){
            val pass=orbit?.pass(now,WorldFeeds103.centres[region])
            inside.add("pass","ISS · "+WorldFeeds103.cities[region],
                when{orbit==null->"Recent CelesTrak elements needed";pass==null->"No pass above 15° estimated in 12 hours";else->"Approx. "+stamp(pass,true)+" UTC · above 15°"},
                "Purple · estimated orbit. Geometry only. Sunlight, clouds and actual visibility are unknown.")
        }
        val sources=inside.add("sources","Source status","$good of ${data.size} feeds fetched without errors",
            "Use arrows for individual fetch times. Delayed readings can still be displayed.","Refresh",Page108.key(c,id,"refresh"))
        if(!radar)r.setOnClickPendingIntent(R.id.wm103page,sources) else r.setOnClickPendingIntent(R.id.wm103meta,sources)
        data.forEachIndexed{j,d->inside.add("feed$j",d.source,Atlas110.status(d,now)+" · "+d.records.size+" saved",
            if(d.at<=0)"No successful fetch" else "Last success "+stamp(d.at)+" · "+Readings104.age(d.at,now),
            "Refresh",Page108.key(c,id,"refresh"))}
        if(!sample && !Monitor125.busy() && Deck104.prefs(c).contains("inside$id")){
            val currentKey=Deck104.prefs(c).getString("inside$id",null)
            val detailName=Catalog1077.cards(c,k+2).find{it.key==currentKey}?.title
            fun includeFeed(title:String,source:String){
                val subset=rows.filter{it.second.source==source}
                val current=subset.firstOrNull{it.first==n}?:subset.firstOrNull()
                val feed=data.firstOrNull{it.source==source}
                val row=current?.first
                val more=listOfNotNull(source,feed?.let{Atlas110.status(it,now)},row?.excerpt?.take(250),
                    row?.lat?.let{"$it°, ${row.lon}°"},row?.course?.let{"Course ${it.toInt()}°"},
                    row?.published?.takeIf{it>0}?.let{stamp(it)}).filter{it.isNotBlank()}
                if(title==detailName && source in listOf(WorldFeeds103.AIR,WorldFeeds103.AIS)){
                    inside.graph=Scope115.plot(c,source==WorldFeeds103.AIS,subset.map{it.first},feed,row,now,false,false)
                }
                val canMap=k in Map1076.panels && row?.lat!=null
                val go=if(canMap)Map1076.PAGE else if(current!=null && current.first!=n){
                    val j=rows.drop(ix+1).plus(rows.take(ix)).take(8).indexOf(current)
                    if(j>=0)"article$j" else "sources"
                }else if(current!=null)"report" else "sources"
                inside.focus(title,row?.title?:"No matching reports",more.joinToString(" · "),
                    if(canMap)"Map" else if(go=="sources")"Sources" else "Read",Page108.key(c,id,"go",go))
            }
            when(k){
                2->includeFeed("City forecast",WorldFeeds103.weather(region))
                4,12->{
                    includeFeed(if(k==4)"Selected aircraft" else "Flight board",WorldFeeds103.AIR)
                    includeFeed(if(k==4)"Vessel details" else "Port activity",WorldFeeds103.AIS)
                    if(k==4)inside.focus("Watch timer",if(watching)"Tracking enabled" else "Watch stopped",
                        "Check available positions for up to ten minutes.",if(watching)"Stop" else "Watch 10 min",
                        Page108.key(c,id,"watch1076",if(watching)"stop" else "start"))
                }
                5->{
                    includeFeed("Storm cell",WorldFeeds103.WEATHER)
                    includeFeed("Earthquake detail",WorldFeeds103.QUAKE)
                    includeFeed("Rain forecast",WorldFeeds103.weather(region))
                }
                6->{
                    includeFeed("Radio player",WorldFeeds103.RADIO)
                    includeFeed("TV schedule",WorldFeeds103.TV)
                    includeFeed("City camera",WorldFeeds103.CAM)
                }
                8->includeFeed("Track position",WorldFeeds103.ISS)
            }
            if(k in Map1076.panels && (detailName in listOf("Map focus","Track position","Interactive map","Regional overview") || currentKey=="map")){
                inside.graph=Atlas110.chart(c,rows.map{it.first},n,region,orbit,now,false)
            }
            if(k in Map1076.panels)inside.focus("Map focus",place.ifBlank{area},story,"Explore",Page108.key(c,id,"go",Map1076.PAGE))
            inside.focus("Source link",if(url.isEmpty())"No link supplied" else Uri.parse(url).host.orEmpty(),
                if(url.isEmpty())fetch else url,"Report",report)
            inside.focus("Related report",rows.getOrNull((ix+1)%rows.size.coerceAtLeast(1))?.first?.title?.takeIf{rows.size>1}?:"No second report",fetch,
                if(rows.size>1)"Read" else "Sources",if(rows.size>1)Page108.key(c,id,"go","article0") else sources)
        }
        val configure=inside.settings(setup)
        val net=inside.network(Instrument108.open(c,id,495,Intent(c,Network104Activity::class.java)))
        r.setOnClickPendingIntent(R.id.wm103story,report)
        if(k !in listOf(2,5,8,11,12))r.setOnClickPendingIntent(R.id.wm103title,report)
        r.setOnClickPendingIntent(R.id.wm103set,configure)
        r.setOnClickPendingIntent(R.id.signal_lamp,net)
        r.setOnClickPendingIntent(R.id.signal_line,net)
        if(!radar || !p.getBoolean("fullScope$id",false)){
            inside.dashboard(k+2){
                val filtered=rows.map{it.first to it.second}
                val command={op:String->PendingIntent.getBroadcast(c,id,Intent(c,panels[k])
                    .setAction("du.world103.$id.$op").putExtra("widget",id).putExtra("count",count),flags)}
                newsFace(name,state,story,fetch,area,data,filtered,ix,b,n,watching,radar,orbit,command)
            }
        }
        if(frame.known && (frame.h<126 || frame.w<205 || fmt.density<2)){
            fun op108(op:String)=PendingIntent.getBroadcast(c,id,Intent(c,panels[k]).setAction("du.world103.$id.$op")
                .putExtra("widget",id).putExtra("count",count),flags)
            return inside.finish(Instrument108.draw(c,id,frame,fmt,symbol,Skin104(signals=p.getBoolean("signals$id",true),blink=p.getBoolean("blink$id",true)),
                name,story,fetch,report,configure,"Sync" to op108("refresh"),"Next" to op108("next"),Link104.read(c).light(feed=state).second))
        }
        return inside.finish(r)
    }
}

class WorldFetch103(c:Context,args:WorkerParameters):Worker(c,args){
    override fun doWork():Result{
        val c=applicationContext
        val p=WorldFeeds103.prefs(c)
        val target=inputData.getInt("id",-1)
        val until=inputData.getLong("watch",0)
        if(until>0L){
            val panel=World103.kind(c,target)
            if(p.getLong("watch$target",0L)!=until || panel !in listOf(4,8))return Result.success()
            if(!inputData.getBoolean("expire",false))synchronized(lock){
                for(src in if(panel==8)listOf(WorldFeeds103.ISS) else listOf(WorldFeeds103.AIR,WorldFeeds103.AIS)){
                    if(isStopped || Monitor125.busy() || !Map1076.awake(c) || p.getLong("watch$target",0L)!=until ||
                        !Tracks115.isWatching(until,System.currentTimeMillis()))break
                    WorldFeeds103.acquire(c,src)
                }
            }
            if(!isStopped)World103.draw(c,target,panel)
            return Result.success()
        }
        if(Load104.busy())return Result.retry()
        val auto=inputData.getBoolean("automatic",true)
        val active=World103.installed(c).filter{(id,_)->(target<0 || id==target) && (!auto||p.getBoolean("auto$id",true))}
        synchronized(lock){
            val needed=active.flatMap{(id,k)->World103.feeds(c,id,k)}.distinct()
            for(source in needed){
                if(isStopped)return Result.success()
                if(Load104.busy())return Result.retry()
                WorldFeeds103.acquire(c,source)
            }
        }
        active.forEach{(id,k)->
            p.edit().remove("pending$id").apply()
            World103.draw(c,id,k)
        }
        return Result.success()
    }
    companion object{private val lock=Any()}
}
