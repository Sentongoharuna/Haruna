package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.io.File
import java.util.*

internal object Personal111{
    val types=listOf(Forecast111::class.java,Agenda111::class.java,Habits111::class.java,Notes111::class.java,Today111::class.java)
    val labels=listOf("Weather","Agenda","Habits","Notes","Today dashboard")
    val surfaces=listOf("Atmosphere","Ink","Glass","Pill","Instruments","Paper","Neon","Photograph")
    fun audio(c:Context,id:Int)=File(c.noBackupFilesDir,"journal$id.m4a")
    fun photo(c:Context,id:Int)=File(c.noBackupFilesDir,"journal$id.jpg")
    fun kind(c:Context,id:Int)=types.indexOfFirst{it.name==AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?.className}
    fun installed(c:Context)=types.flatMapIndexed{k,cl->AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,cl)).map{it to k}}
    fun edit(c:Context,id:Int,voice:Boolean=false)=PendingIntent.getActivity(c,id,Intent(c,JournalEditor111::class.java)
        .setAction(if(voice)"voice" else "edit").putExtra("id",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),Tiles106.flags)
    fun refreshToday(c:Context){installed(c).filter{it.second==4}.forEach{update(c,it.first)}}
    fun update(c:Context,id:Int){
        val k=kind(c,id)
        if(k<0)return
        if(kind(c,id)==k){
            val m=AppWidgetManager.getInstance(c)
            // Retry the same dashboard at reduced bitmap resolution before dropping artwork.
            try{m.post112(id){render(c,id,k)}}catch(ex:IllegalArgumentException){
                if(ex.message?.contains("bitmap",true)!=true)return
                // Keep the actual labels and buttons, even on a low-memory widget host.
                m.post112(id){render(c,id,k,lean=true)}
            }
        }
    }
    fun surface(c:Context,id:Int,tone:Int,style:Int,night:Boolean):Bitmap{
        val b=Bitmap.createBitmap(378,256,Bitmap.Config.ARGB_8888);val g=Canvas(b);g.scale(b.width/540f,b.height/365f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG);val rr=if(style==3)152f else 40f
        val box=RectF(2f,2f,538f,363f)
        val sky=if(night)0xff242446.toInt() else 0xff1f4058.toInt()
        val start=when(style){1->Color.BLACK;2->0x81273542.toInt();5->tone;6->0xff151125.toInt();else->sky}
        val end=when(style){2->0x91101722.toInt();5->tone;else->0xff0b121c.toInt()}
        p.shader=LinearGradient(0f,0f,518f,338f,start,end,Shader.TileMode.CLAMP)
        g.drawRoundRect(box,rr,rr,p);p.shader=null
        if(style==7 && Journal111.safe(c) && photo(c,id).isFile)BitmapFactory.decodeFile(photo(c,id).path)?.let{
            g.save();g.clipPath(Path().apply{addRoundRect(box,rr,rr,Path.Direction.CW)})
            val factor=maxOf(540f/it.width,365f/it.height)
            val x=(540-factor*it.width)/2;val y=(365-factor*it.height)/2
            p.isFilterBitmap=true;g.drawBitmap(it,null,RectF(x,y,540-x,365-y),p)
            g.drawColor(0x9503111e.toInt());g.restore();it.recycle()
        }
        p.style=Paint.Style.STROKE;p.strokeWidth=if(style==6)3f else 1.5f;p.color=tone;p.alpha=165
        g.drawRoundRect(box,rr,rr,p)
        return b
    }
    private fun matrix(now:Long,days:List<Int>,goal:Int):Bitmap{
        val bitmap=Bitmap.createBitmap(480,154,Bitmap.Config.ARGB_8888)
        val g=Canvas(bitmap)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;textSize=17f}
        val tones=intArrayOf(0xff976cff.toInt(),0xffff4747.toInt(),0xffffb700.toInt(),0xff00cf78.toInt())
        for(i in days.indices){
            val x=97f+57*(i%7)
            val y=43f+30*(i/7)
            val dt=Journal111.shift(now,i-27)
            p.style=Paint.Style.FILL
            p.color=0xffacbdcd.toInt()
            if(i<7)g.drawText(Journal111.stamp(dt,"EEE"),x,17f,p)
            if(i%7==0)g.drawText(Journal111.stamp(dt,"d MMM"),35f,y+6f,p)
            p.color=0x55798ba1
            g.drawCircle(x,y,9f,p)
            p.color=tones[i/7]
            if(days[i]>0)g.drawArc(x-9,y-9,x+9,y+9,-90f,360f*minOf(days[i],goal)/goal,true,p)
            if(i==27){
                p.style=Paint.Style.STROKE;p.strokeWidth=2f
                g.drawCircle(x,y,13f,p)
            }
        }
        return bitmap
    }
    fun week(now:Long,counts:List<Int>,goal:Int,color:Int):Bitmap{
        val b=Bitmap.createBitmap(630,104,Bitmap.Config.ARGB_8888);val g=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG);p.textAlign=Paint.Align.CENTER
        counts.forEachIndexed{i,n->
            val x=45f+90*i
            p.style=Paint.Style.STROKE;p.strokeWidth=5f;p.color=0x44c3d8ee
            g.drawCircle(x,36f,28f,p)
            p.color=color;g.drawArc(x-28,8f,x+28,64f,-90f,360f*n.coerceAtMost(goal)/goal,false,p)
            p.style=Paint.Style.FILL;p.color=Color.WHITE;p.textSize=23f
            g.drawText(if(n>=goal)"✓" else n.toString(),x,44f,p)
            p.textSize=18f;g.drawText(Journal111.stamp(Journal111.shift(now,i-6),"EEE"),x,96f,p)
        }
        return b
    }
    fun render(c:Context,id:Int,k:Int,sample:Boolean=false,lean:Boolean=false):RemoteViews{
        val p=Journal111.prefs(c);val now=System.currentTimeMillis()
        val f=if(sample)Frame108(366,244) else Frame108.read(c,id)
        val small=f.known && (f.h<150 || f.w<200)
        val mini=f.known && (f.h<82 || f.w<128)
        val visible=!sample && Journal111.safe(c) && p.getBoolean("show$id",false)
        val v=RemoteViews(c.packageName,R.layout.tile106)
        val pos=if(sample)0 else p.getInt("page$id",0)
        val style=if(sample)0 else p.getInt("surface$id",0)
        val accent=if(style==1)Color.WHITE else intArrayOf(0xff1baaff.toInt(),0xffb672ff.toInt(),0xff00cf78.toInt(),0xffffb700.toInt(),0xff00cba5.toInt(),0xffff3786.toInt())[p.getInt("tone$id",k).coerceIn(0,5)]
        val ink=if(style==5)0xff13232f.toInt() else Color.WHITE
        val color=if(style==5)ink else accent
        val title=if(sample)labels[k]+"  ·  Sample" else labels[k]
        var heading=title
        var a="";var b="";var image:Bitmap?=null
        val pages=Page108(c,id)
        val details=Page108.key(c,id,"go","personal")
        val config=edit(c,id)
        fun cmd(name:String)=PendingIntent.getBroadcast(c,id,Intent(c,types[k]).setAction("du.personal111.$name").putExtra("id",id),Tiles106.flags)
        var buttons=listOf("‹ Prev" to cmd("prev"),"Refresh" to cmd("sync"),"Next ›" to cmd("next"))
        var body=cmd("next")
        val feed=mutableListOf<Ticker113.Entry>()
        val roomy=!sample && !lean && Ticker113.fits(c,v,f)
        fun item(line:String,tap:PendingIntent=details,code:Int?=null,day:Boolean=true){
            if(!sample)feed+=Ticker113.Entry(line,tap,code,day)
        }
        var night=false
        val r=Sky111.region(p,id)
        val data=if(sample || k!=0 && k!=4)null else runCatching{JSONObject(p.getString("sky$r","")!!)}.getOrNull()
        val current=data?.optJSONObject("current")
        val city=Sky111.cities[r]
        val weather=if(sample)"24°C · Partly cloudy" else if(current==null)"Waiting for weather" else
            Sky111.value(current.optDouble("temperature_2m"),"°C")+" · "+Sky111.condition(current.optInt("weather_code",-1))
        val whenFetched=p.getLong("fetched$r",0)
        val tag=when{sample->"Demo";p.getBoolean("error$r",false)->"Refresh failed";whenFetched==0L->"Tap refresh";now-whenFetched>5400000L->"Cached";else->"Updated"}
        val sampleDate=if(whenFetched>0 && !sample)" "+Journal111.stamp(whenFetched,"HH:mm") else ""
        when(k){
            0->{
                heading=if(sample)"Kampala · Sample" else city+"  ·  "+tag+sampleDate
                night=current?.optInt("is_day")==0
                val zone=TimeZone.getTimeZone(data?.optString("timezone")?:"Africa/Kampala")
                val hours=data?.optJSONObject("hourly")
                val i=if(hours==null)-1 else Sky111.hour(hours,now)
                fun n(key:String,units:String)=Sky111.value(hours?.optJSONArray(key)?.optDouble(i)?:Double.NaN,units)
                if(hours!=null && i>=0 && !sample && Deck104.prefs(c).contains("inside$id")){
                    fun sunTime(key:String):String{
                        val at=data?.optJSONObject("daily")?.optJSONArray(key)?.optLong(0)?:0L
                        return if(at<=0)"—" else Journal111.stamp(at*1000,"HH:mm",zone)
                    }
                    val source="Open-Meteo · "+tag+sampleDate
                    pages.focus("Weather instruments","Humidity "+n("relative_humidity_2m","%")+" · UV "+n("uv_index",""),
                        "Pressure "+n("surface_pressure"," hPa")+" · Clouds "+n("cloud_cover","%")+"\nVisibility "+n("visibility"," m")+" · Wind "+n("wind_speed_10m"," km/h")+"\n"+source)
                    pages.focus("Sun & air","Sunrise "+sunTime("sunrise")+" · Sunset "+sunTime("sunset"),
                        "US AQI "+(data?.optString("aqi","—")?:"—")+" · CAMS\n"+source)
                    pages.focus("Hourly chart",weather,city+" · "+source)
                    val nightHours=(i until i+24).filter{hours.optJSONArray("is_day")?.optInt(it,-1)==0}.take(8)
                    pages.focus("Night forecast",city+" · "+source,nightHours.joinToString("\n"){j->
                        Journal111.stamp((hours.optJSONArray("time")?.optLong(j)?:0)*1000,"HH:mm",zone)+"    "+
                            Sky111.value(hours.optJSONArray("temperature_2m")?.optDouble(j)?:Double.NaN,"°C")+"   Rain "+
                            Sky111.value(hours.optJSONArray("precipitation_probability")?.optDouble(j)?:Double.NaN,"%")
                    }.ifBlank{"No overnight forecast available"})
                    for(j in i until i+24){
                        val at=hours.optJSONArray("time")?.optLong(j)?:0L
                        if(at<=0L)continue
                        fun reading(key:String,unit:String)=Sky111.value(hours.optJSONArray(key)?.optDouble(j)?:Double.NaN,unit)
                        pages.add("forecast1072$at",Journal111.stamp(at*1000,"EEE HH:mm",zone)+"  ·  "+city,
                            reading("temperature_2m","°C")+"    Rain "+reading("precipitation_probability","%"),
                            "Wind "+reading("wind_speed_10m"," km/h")+" · Clouds "+reading("cloud_cover","%")+"\n"+
                            "Humidity "+reading("relative_humidity_2m","%")+" · UV "+reading("uv_index","")+"\n"+
                            "Open-Meteo · "+tag+sampleDate,"Refresh",cmd("sync"))
                    }
                }
                if(roomy){
                    item("$city · $weather · $tag$sampleDate",cmd("next"),current?.optInt("weather_code",-1),!night)
                    if(hours!=null && i>=0)for(j in i..i+4){
                        val at=hours.optJSONArray("time")?.optLong(j)?:0L
                        if(at<=0L)continue
                        fun value(key:String,units:String)=Sky111.value(hours.optJSONArray(key)?.optDouble(j)?:Double.NaN,units)
                        item(Journal111.stamp(at*1000,"HH:mm",zone)+" · "+value("temperature_2m","°C")+
                            " · Rain "+value("precipitation_probability","%")+" · Wind "+value("wind_speed_10m"," km/h"),
                            Page108.key(c,id,"go","forecast1072$at"),
                            hours.optJSONArray("weather_code")?.optInt(j,-1),
                            (hours.optJSONArray("is_day")?.optInt(j,-1)?:-1).let{if(it<0)!night else it==1})
                    }else item("Open-Meteo · Tap here to refresh",cmd("sync"))
                }
                when(Math.floorMod(pos,3)){
                    0->{a=weather;b=if(!sample && current==null)"$city · Open-Meteo\nTap Refresh and check your connection" else "Open-Meteo · city time"
                        if(sample || i>=0)image=Sky111.timeline(hours,i,zone,!night)
                    }
                    1->{a="Humidity "+n("relative_humidity_2m","%")
                        b="Pressure "+n("surface_pressure"," hPa")+"   ·   Clouds "+n("cloud_cover","%")+"\nVisibility "+n("visibility"," m")+"   ·   UV "+n("uv_index","")
                    }
                    else->{
                        fun sun(key:String):String{
                            val time=data?.optJSONObject("daily")?.optJSONArray(key)?.optLong(0)?:0
                            return if(time<=0)"—" else Journal111.stamp(time*1000,"HH:mm",zone)
                        }
                        a="Sunrise "+sun("sunrise")+"   ·   Sunset "+sun("sunset")
                        b="US AQI "+(data?.optString("aqi","—")?:"—")+" · CAMS via Open-Meteo\nModel estimates · "+city
                    }
                }
            }
            1->{
                val list=if(sample)null else Journal111.events(c,now,Journal111.shift(now,14),visible)
                item(Journal111.stamp(now,"EEEE, d MMMM")+" · "+(list?.let{"${it.size} appointments in 14 days"}?:"Allow calendar access"))
                list.orEmpty().take(32).forEachIndexed{index,event->
                    pages.add("event$index",Journal111.stamp(event.at),event.name.ifBlank{"Appointment"},
                        listOf(event.place,if(event.allDay)"All day" else "${(event.end-event.at)/60000} min").filter{it.isNotBlank()}.joinToString(" · "),
                        "Show on widget",cmd("event$index"))
                }
                list.orEmpty().take(5).forEach{
                    item(Journal111.stamp(it.at,if(it.allDay)"EEE d MMM · 'All day'" else "EEE d MMM · HH:mm")+
                        (if(it.allDay)"" else " · ${(it.end-it.at)/60000} min")+(if(it.alarm)" · Reminder" else ""))
                }
                if(list.isNullOrEmpty())item("Google and device calendars · Check sync in Android settings")
                if(sample){a="10:30   Studio rehearsal";b="In 45 min  ·  1 hour\nStage 2  ·  Reminder set"}
                else if(list.isNullOrEmpty()){
                    a=if(list==null)"Calendar access" else "No upcoming events"
                    b=if(list==null)"Edit to allow calendar access\nGoogle and device calendars · next 14 days" else "Next 14 days · "+Journal111.stamp(now,"d MMM")+" – "+Journal111.stamp(Journal111.shift(now,14),"d MMM")+"\nCheck visible calendars and account sync"
                    val date=Calendar.getInstance()
                    val start=Calendar106Model.anchor(date,false,true,0)
                    image=TileArt106.calendar(start,date,false,true,accent,0)
                    body=config
                }else{
                    val index=Math.floorMod(pos,list.size)
                    val e=list[index];heading="Agenda   ·   "+(index+1)+" / "+list.size
                    pages.focus("Event location",e.place.ifBlank{if(visible)"Location not supplied" else "Private appointment"},Journal111.stamp(e.at),"Next",cmd("next"))
                    pages.focus("Reminder",Journal111.reminder(c,e),Journal111.stamp(e.at),"Next",cmd("next"))
                    pages.focus("Appointment",e.name.ifBlank{"Appointment"},Journal111.stamp(e.at)+" · "+if(e.allDay)"All day" else "${(e.end-e.at)/60000} min","Next",cmd("next"))
                    a=e.name.ifBlank{"Appointment"}
                    val span=if(e.allDay)"All day" else ((e.end-e.at)/60000).toString()+" min"
                    val minutes=((e.at-now+59999)/60000)
                    val left=when{
                        e.at<=now->"Now"
                        minutes<60->"In $minutes min"
                        minutes<1440->"In "+minutes/60+" h "+minutes%60+" min"
                        else->"In "+minutes/1440+" d"
                    }
                    if(e.at<=now && e.end>e.at && !e.allDay)image=Dials111.rings(listOf("Appointment" to ((now-e.at)*100/(e.end-e.at)).toInt()),accent)
                    b=Journal111.stamp(e.at)+"  ·  "+span+"  ·  "+left+"\n"+listOf(e.place,Journal111.reminder(c,e)).filter{it.isNotBlank()}.joinToString(" · ")
                }
                buttons=listOf("‹ Prev" to cmd("prev"),"First" to cmd("home"),"Next ›" to cmd("next"))
            }
            2->{
                val goal=p.getInt("goal$id",1).coerceIn(1,99)
                val days=if(sample)listOf(1,0,1,1,1,1,0) else Journal111.habitDays(p,id,now)
                a=if(sample)"Read 10 pages" else if(visible)p.getString("name$id","Daily routine").orEmpty() else "Daily routine"
                b="${days.last()} / $goal today   ·   "+(if(sample)4 else Journal111.streak(p,id,goal,now))+" day streak"
                item("Past week · ${days.count{it>=goal}} of 7 days on target")
                item("Today · "+if(days.last()>=goal)"Goal complete" else "${goal-days.last()} more to reach your goal")
                item("7 days · ${days.sum()} entries · Daily target $goal")
                if(f.h>=238 && f.w>=265 && !Load104.busy() && !lean){
                    val recent=if(sample)List(21){if(it%5==1 || it%7==4)0 else 1}+days
                        else (27 downTo 7).map{p.getInt("h$id."+Journal111.day(Journal111.shift(now,-it)),0)}+days
                    b+="   ·   ${recent.count{it>=goal}} / 28 days"
                    image=matrix(now,recent,goal)
                }else image=week(now,days,goal,if(style==5)night76 else accent)
                buttons=listOf("Undo" to cmd("undo"),"+ Log" to cmd("add"),"Goal" to config)
                body=cmd("add")
            }
            3->{
                val list=Journal111.rows(p,id)
                val done=Journal111.done(p,id)
                val ix=Math.floorMod(pos,list.size.coerceAtLeast(1))
                if(visible){
                    list.forEachIndexed{index,line->
                        val checked=done and (1 shl index)!=0
                        pages.add("task$index","Checklist   ·   ${index+1} / ${list.size}",line,
                            if(checked)"Completed" else "To do",if(checked)"Reopen" else "Complete",cmd("task$index"))
                    }
                    item("Checklist · ${Integer.bitCount(done)} completed · ${list.size-Integer.bitCount(done)} left")
                    item(if(audio(c,id).exists())"Voice note saved · Tap to review" else "Tap to add a voice note",edit(c,id,true))
                }else item("Private · Tap to edit note visibility")
                item("Notes · Pin ideas and manage your checklist")
                val pinned=p.getBoolean("pin$id",false)
                heading=if(sample)"Pinned note · Sample" else if(pinned)"Pinned note" else "DU Notes"
                a=if(sample)"Prepare for filming" else if(visible)p.getString("name$id","My note").orEmpty() else "Private note"
                b=when{sample->"○   Pack microphone\n1 / 3 complete";!visible->"Contents hidden · Edit for preview access\nAdd a checklist or use Voice to record"
                    list.isEmpty()->"Add a line or record a note"
                    else->(if(done and (1 shl ix)!=0)"✓  " else "○  ")+list[ix]+"\n"+Integer.bitCount(done)+" / "+list.size+" complete"}
                if(visible && list.isNotEmpty())image=TileArt106.progress(Integer.bitCount(done)*100/list.size,accent)
                if(visible && list.isNotEmpty())buttons=listOf("Voice" to edit(c,id,true),"Check" to cmd("check"),"Next ›" to cmd("next"))
                else{buttons=listOf("Voice" to edit(c,id,true),"Edit" to config,"Refresh" to cmd("sync"));body=config}
            }
            else->{
                val all=if(sample)emptyList() else installed(c)
                val habits=all.filter{it.second==2}.map{it.first}
                val notes=all.filter{it.second==3}.sortedByDescending{p.getBoolean("pin"+it.first,false)}.map{it.first}
                val timers=if(sample)emptyList() else Tiles106.installed(c).filter{it.second==1}.map{Tiles106.read(c,it.first)}.filter{it.end>now}.sortedBy{it.end}
                val event=if(sample)null else Journal111.events(c,now,Journal111.shift(now,1),visible)?.firstOrNull()
                val tasks=notes.sumOf{Journal111.rows(p,it).size}
                val completed=notes.sumOf{Integer.bitCount(Journal111.done(p,it))}
                val goals=habits.count{Journal111.habitDays(p,it,now).last()>=p.getInt("goal$it",1)}
                item("$city · $weather · $tag$sampleDate",cmd("next"),current?.optInt("weather_code",-1),!night)
                item("Goals · $goals of ${habits.size} reached today",cmd("next"))
                item("Checklist · $completed of $tasks complete",cmd("next"))
                item("Timers · ${timers.size} running"+(timers.firstOrNull()?.let{" · Next "+Journal111.stamp(it.end,"EEE HH:mm")}?: ""),cmd("next"))
                if(!sample && Deck104.prefs(c).contains("inside$id")){
                    pages.focus("Appointments",event?.let{Journal111.stamp(it.at)}?:"No visible appointment in the next 24 hours",
                        event?.name?.takeIf{visible && it.isNotBlank()}?:"Check calendar visibility and permissions.")
                    pages.focus("Pinned tasks","$completed of $tasks complete",notes.mapNotNull{n->
                        if(visible && p.getBoolean("show$n",false) && p.getBoolean("pin$n",false))
                            Journal111.rows(p,n).firstOrNull() else null
                    }.take(5).joinToString("\n").ifBlank{"${notes.size} notes · ${tasks-completed} tasks remain"})
                    pages.focus("Daily goals","$goals of ${habits.size} reached today","Tracked from your habit widgets")
                }
                when(Math.floorMod(pos,4)){
                    0->{
                        heading=if(sample)"Today · Sample" else Journal111.stamp(now,"EEE, d MMM")+" · $tag"+sampleDate
                        a="$city  ·  $weather"
                        b=if(sample)"10:30  Rehearsal   ·   2 tasks" else (event?.let{Journal111.stamp(it.at,"HH:mm")+"  "+it.name}?:"Agenda · —")+"   ·   "+(tasks-completed)+" tasks"
                        image=Dials111.rings(listOf("Habits" to if(sample)75 else if(habits.isEmpty())-1 else goals*100/habits.size,
                            "Tasks" to if(sample)50 else if(tasks==0)-1 else completed*100/tasks,
                            "Timer" to if(sample)30 else timers.firstOrNull()?.progress(now).let{it?:-1}),accent)
                    }
                    1->{a="Priorities · $goals / ${habits.size} goals";b=notes.mapNotNull{n->
                        if(visible && p.getBoolean("show$n",false))Journal111.rows(p,n).filterIndexed{i,_->Journal111.done(p,n) and (1 shl i)==0}.firstOrNull() else null
                    }.take(3).joinToString("\n").ifBlank{"$completed / $tasks tasks complete"}}
                    2->{a="Countdowns · "+timers.size;b=timers.take(3).joinToString("\n"){(if(visible)it.caption+"  " else "")+Journal111.stamp(it.end)}.ifBlank{"Set a Countdown widget"}}
                    else->{
                        a="Follow up"
                        b=if(!visible)"Edit to allow communication totals" else{
                            val midnight=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
                            val calls=if(Data76.allow(c,android.Manifest.permission.READ_CALL_LOG) && !IslandPhone78.boolean(c,"hideHistory",false))
                                runCatching{Data76.log(c).count{it.kind==3 && it.at>=midnight}}.getOrNull() else null
                            val unread=if(Phone108.personal(c) && Cloud84.me.isNotEmpty() && !Private93.hidden(c,Cloud84.me,""))runCatching{
                                Mail86.init(c);Mail86.recent110(Cloud84.me).count{it.str("from")!=Cloud84.me && !it.optBoolean("seen")}
                            }.getOrNull() else null
                            "Missed SIM today · "+(calls?:"—")+"\nDU unread · "+(unread?:"—")
                        }
                    }
                }
            }
        }
        if(k==4)pages.focus("Follow up",if(Math.floorMod(pos,4)==3)b else "Missed calls and unread messages",
            if(visible)"Personal totals visible" else "Enable communication totals in Edit","Review",cmd("follow"))
        pages.add("personal",heading,a,b,"Refresh",cmd("sync"))
        if(k==2){
            pages.add("log","Daily routine",b,"Log one entry for today","+ Log",cmd("add"))
            pages.add("undo","Daily routine",b,"Remove one entry for today","Undo",cmd("undo"))
        }
        feed.forEachIndexed{i,row->
            pages.add("info$i",heading,row.line,if(k==0)city else title,"Refresh",cmd("sync"))
        }
        buttons=buttons.map{(name,tap)->
            when{
                tap==config -> name to pages.add("editor1073",name,heading,b,"Edit ↗",tap)
                name=="Voice" -> name to pages.add("voice1073","Voice note",heading,
                    "Recording needs microphone access. Finish camera recording first.","Voice ↗",tap)
                else -> name to tap
            }
        }
        val settings=pages.settings(config)
        val pad=c.dp76(if(mini)3 else if(style==3)22 else 13)
        v.setViewPadding(R.id.tile_content,pad,c.dp76(7),pad,c.dp76(7))
        if(lean){
            image=null
            v.setInt(R.id.tile_root,"setBackgroundColor",night76)
        }else if(Studio112.saved(c,id)==null)v.putImage112(R.id.tile_bg,surface(c,id,accent,style,night))
        v.setViewVisibility(R.id.tile_actions,if(small)View.GONE else View.VISIBLE)
        if(mini){a=when(k){0->weather.substringBefore(" ·");1->"Agenda";2->"Log +";3->"Notes";else->"Today"};body=if(k==2)cmd("add") else config}
        v.setViewVisibility(R.id.tile_detail,if(mini)View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.tile_edit,if(mini)View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.tile_figure,if(!small && image!=null && (!f.known || f.h>=187))View.VISIBLE else View.GONE)
        v.putImage112(R.id.tile_figure,image)
        v.setContentDescription(R.id.tile_figure,if(k==0)"Hourly temperature, rain chance and wind" else b)
        fun text(key:Int,s:String,size:Int,c:Int=ink){
            v.setTextViewText(key,s);v.setTextColor(key,c);v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_SP,size.toFloat())
        }
        text(R.id.tile_label,heading,12,color);text(R.id.tile_value,a,if(small)13 else 17)
        text(R.id.tile_detail,b,12);text(R.id.tile_edit,"Edit",12,color)
        v.setInt(R.id.tile_detail,"setMaxLines",if(small)1 else 3)
        v.setOnClickPendingIntent(R.id.tile_edit,settings);v.setOnClickPendingIntent(R.id.tile_label,details)
        v.setOnClickPendingIntent(R.id.tile_body,if(body==config)details else body)
        buttons.forEachIndexed{i,(name,intent)->
            val key=listOf(R.id.tile_btn0,R.id.tile_btn1,R.id.tile_btn2)[i]
            text(key,name,12,if(i==1)color else ink);v.setOnClickPendingIntent(key,intent)
        }
        val rings=Rings104.read(c)
        Orbit107.mark(v,listOf(Mark107.SUN,Mark107.CAL,Mark107.PULSE,Mark107.FILE,Mark107.STACK)[k],rings,!mini)
        Signal104.illuminate(c,v,if(k==0 && p.getBoolean("error$r",false))warm76 else accent,false,rings,id,false)
        v.setOnClickPendingIntent(R.id.signal_lamp,cmd("sync"))
        if(roomy)Ticker113.bind(c,v,feed,Ticker113.moving(c,id))
        else if(!sample)v.setViewVisibility(R.id.band113,View.GONE)
        if(style==0 && !lean)pages.dashboard(listOf(34,37,38,39,40)[k]){
            journalFace(k,heading,a,b,image,feed,buttons,if(body==config)details else body,cmd("sync"),data,pos,weather)
        }
        return pages.finishPersonal(v,if(lean)emptyList() else feed)
    }
}
