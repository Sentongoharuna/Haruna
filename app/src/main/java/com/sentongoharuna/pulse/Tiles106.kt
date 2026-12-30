package com.sentongoharuna.pulse

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Vpn106:TileProvider106()
class Countdown106:TileProvider106()
class Calendar106:TileProvider106()

open class TileProvider106:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Signal104.schedule(c)
        Tiles106.enqueue(this,c){ids.forEach{Tiles106.update(c,it)}}
    }
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids);
        ids.forEach{Format108.clear(c,it);Tiles106.clear(c,it)}
        Signal104.schedule(c)
    }
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle){
        Tiles106.enqueue(this,c){Tiles106.update(c,id)}
    }
    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.tiles106.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("id",-1)
        val k=Tiles106.kind(c,id)
        if(k<0 || Tiles106.providers[k]!=javaClass)return
        Tiles106.enqueue(this,c){
            val old=Tiles106.read(c,id)
            val s=Tiles106.size(c,id,old)
            val op=i.action.orEmpty().substringAfterLast('.')
            val next=when{
                k==2 && op in listOf("day107","week107","month107")->old.copy(view111=listOf("day107","week107","month107").indexOf(op)+1,offset=0)
                k==2 && op=="view"->Calendar112.cycle(old,s.month)
                k==2 && op=="today"->old.copy(offset=0)
                k==2 && op in listOf("prev","next")->old.move(if(op=="prev")-1 else 1,old.view111==3 || old.view111==0 && s.month)
                k==1 && op=="restart" && old.end>old.start && old.start>0L->{
                    val now=System.currentTimeMillis()
                    old.copy(start=now,end=now+(old.end-old.start))
                }
                k==1->old.timer(op,System.currentTimeMillis())
                else->old
            }
            if(k==2 && op in listOf("day107","week107","month107"))Deck104.prefs(c).edit().also{Trail1071.clear(it,id)}.apply()
            if(next!=old)Tiles106.store(c,id,next)
            Tiles106.update(c,id)
        }
    }
}

class TileTick106:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        Tiles106.enqueue(this,c){
            val id=i.getIntExtra("id",-1)
            if(id>=0)Tiles106.update(c,id) else Tiles106.refresh(c)
        }
    }
}

internal object Tiles106{
    val providers=listOf(Vpn106::class.java,Countdown106::class.java,Calendar106::class.java)
    val titles=listOf("WireGuard VPN","Countdown","Calendar")
    val themes=listOf("Studio default","Midnight","Glacier","Amethyst","Sunset","Sea glass","Ink")
    val colours=intArrayOf(0xff00cf78.toInt(),0xff289aff.toInt(),0xff00bdf5.toInt(),0xffac75ff.toInt(),0xffffb700.toInt(),0xff00cf78.toInt(),0xfff5f6fa.toInt())
    val bases=intArrayOf(night76,0xff0d1d39.toInt(),0xff213848.toInt(),0xff271937.toInt(),0xff342321.toInt(),0xff07272b.toInt(),0xff0d0e12.toInt())
    val layouts=listOf("Automatic","Compact","Standard","Expanded")
    val fonts=listOf("Studio text","Small","Regular","Large")
    const val flags=PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    private fun prefs(c:Context)=c.duSharedPreferences("tiles106",0)
    fun kind(c:Context,id:Int)=providers.indexOfFirst{it.name==AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?.className}
    fun installed(c:Context)=providers.flatMapIndexed{k,cl->AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,cl)).map{it to k}}
    fun enqueue(r:BroadcastReceiver,c:Context,work:()->Unit){
        val pending=r.goAsync()
        Deck104.executor.execute{try{work()}finally{pending?.finish()}}
    }
    fun read(c:Context,id:Int):TilePrefs106{
        val p=prefs(c)
        return TilePrefs106(p.getInt("theme$id",0).coerceIn(themes.indices),p.getInt("scale$id",0).coerceIn(fonts.indices),
            p.getInt("layout$id",0).coerceIn(layouts.indices),p.getBoolean("light$id",true),p.getBoolean("pulse$id",true),
            p.getString("caption$id","").orEmpty(),p.getLong("start$id",0),p.getLong("end$id",0),
            p.getBoolean("mon$id",true),p.getBoolean("counts$id",WidgetAccess107Activity.counts(c)),p.getInt("offset$id",0),p.getBoolean("dots$id",true),p.getInt("repeat$id",0),p.getInt("view$id",0),p.getBoolean("photo$id",false),p.getLong("pause112$id",0),p.getLong("span112$id",0))
    }
    fun store(c:Context,id:Int,p:TilePrefs106){
        prefs(c).edit().putInt("theme$id",p.theme).putInt("scale$id",p.scale).putInt("layout$id",p.layout)
            .putBoolean("light$id",p.lights).putBoolean("pulse$id",p.pulse)
            .putString("caption$id",p.caption.trim().take(42)).putLong("start$id",p.start).putLong("end$id",p.end)
            .putBoolean("mon$id",p.monday).putBoolean("counts$id",p.counts).putInt("offset$id",p.offset).putBoolean("dots$id",p.dots)
            .putInt("repeat$id",p.repeat111).putInt("view$id",p.view111).putBoolean("photo$id",p.photo111)
            .putLong("pause112$id",if(p.end>0)0L else p.pause112).putLong("span112$id",if(p.end>0)0L else p.span112).apply()
    }
    fun clear(c:Context,id:Int){
        val e=prefs(c).edit()
        for(key in listOf("theme","scale","layout","light","pulse","caption","start","end","mon","counts","offset","months","pause112","span112","dots","repeat","view","photo"))e.remove(key+id)
        e.apply()
        Personal111.photo(c,id).delete()
        alarm(c,id,0)
    }
    fun size(c:Context,id:Int,p:TilePrefs106):TileSize106{
        val f=Frame108.read(c,id)
        return if(f.known)TileSize106(f.w,f.h,p.layout) else TileSize106(250,140,p.layout)
    }
    fun refresh(c:Context,vpnOnly:Boolean=false){
        installed(c).forEach{(id,k)->if(!vpnOnly || k==0)update(c,id)}
    }
    fun update(c:Context,id:Int){
        // A widget can disappear during binding or while a refresh waits on the executor.
        try{updateInstalled(c,id)}catch(e:RuntimeException){
            android.util.Log.w("DUTiles","Widget refresh failed "+e.javaClass.simpleName)
        }
    }
    private fun updateInstalled(c:Context,id:Int){
        val k=kind(c,id)
        if(k<0)return
        var p=read(c,id)
        if(k==1 && p.repeat111>0 && p.pause112==0L){
            val (from,to)=Journal111.next(p.start,p.end,System.currentTimeMillis(),p.repeat111)
            if(to!=p.end){p=p.copy(start=from,end=to);store(c,id,p)}
        }
        val s=size(c,id,p)
        val units="months$id"
        val prefs=prefs(c)
        val reset=k==2 && p.view111==0 && prefs.getBoolean(units,s.month)!=s.month
        if(k==2)prefs.edit().putBoolean(units,s.month).apply()
        val resolved=if(reset)p.copy(offset=0).also{store(c,id,it)} else p
        if(kind(c,id)!=k)return
        AppWidgetManager.getInstance(c).post112(id){render(c,id,k,resolved,s)}
        if(k==1){alarm(c,id,p.end);Personal111.refreshToday(c)}
        if(k==0)Signal104.observe(c,Link104.read(c))
    }
    private fun alarm(c:Context,id:Int,end:Long){
        val pi=PendingIntent.getBroadcast(c,id,Intent(c,TileTick106::class.java).putExtra("id",id),flags)
        val m=c.getSystemService(AlarmManager::class.java)
        val now=System.currentTimeMillis()
        val phase=PendingIntent.getBroadcast(c,id,Intent(c,TileTick106::class.java).setAction("du.countdown.finalhour").putExtra("id",id),flags)
        if(end-now>3600000L)m.set(AlarmManager.RTC,end-3600000L,phase) else m.cancel(phase)
        if(end>now)m.setAndAllowWhileIdle(AlarmManager.RTC,end,pi) else m.cancel(pi)
    }
    private fun events(c:Context,date:Calendar,month:Boolean):Int?{
        if(Load104.busy() || c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)return null
        val end=date.clone() as Calendar
        if(month)end.add(Calendar.MONTH,1) else end.add(Calendar.DATE,7)
        val url=CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(url,date.timeInMillis);ContentUris.appendId(url,end.timeInMillis)
        return runCatching{c.contentResolver.query(url.build(),arrayOf(CalendarContract.Instances.EVENT_ID),
            "visible=1 AND begin < ? AND end > ?",arrayOf(end.timeInMillis.toString(),date.timeInMillis.toString()),null)?.use{it.count}}.getOrNull()
    }
    fun render(c:Context,id:Int,k:Int,p:TilePrefs106,s:TileSize106,sample:Boolean=false):RemoteViews{
        val v=RemoteViews(c.packageName,R.layout.tile106)
        val inside=Page108(c,id)
        val now=System.currentTimeMillis()
        val today=Calendar.getInstance()
        val style=Alien105.ambient(c,Rings104.read(c))
        Orbit107.mark(v,Orbit107.tiles[k],style,s.width>=188)
        val theme=p.theme.takeIf{it>0}?:style.theme.takeIf{it>0}?:intArrayOf(1,4,5)[k]
        val fmt=Format108.read(c,id)
        val accent=if(fmt.tint>0)Deck104.colors[fmt.tint-1] else colours[theme]
        val labels108=mutableMapOf<Int,String>()
        val taps108=mutableMapOf<Int,PendingIntent>()
        val scale=if(p.scale==0)style.type else p.scale
        val inc=intArrayOf(0,-1,0,2)[scale]+fmt.size-1
        val tight=s.height<120 || s.width<185
        val small=s.width<188
        v.setViewVisibility(R.id.tile_edit,if(small)View.GONE else View.VISIBLE)
        val showActions=(s.controls || fmt.density>=3 && s.height>=150 && s.wide) && (k!=2 || s.height>=192)
        val highlight=if(s.wide)20 else 16
        fun text(key:Int,t:String,sz:Int,ink:Int=ice76){
            labels108[key]=t
            val label=fmt.styled(t,key==R.id.tile_label)
            val centred=k==1 && s.wide && key in listOf(R.id.tile_value,R.id.tile_detail)
            v.setTextViewText(key,if(!centred)label else android.text.SpannableString(label).apply{
                setSpan(android.text.style.AlignmentSpan.Standard(android.text.Layout.Alignment.ALIGN_CENTER),0,length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            })
            v.setTextViewTextSize(key,TypedValue.COMPLEX_UNIT_SP,(sz+inc).coerceAtLeast(10).toFloat())
            v.setTextColor(key,ink)
        }
        fun show(key:Int,on:Boolean)=v.setViewVisibility(key,if(on)View.VISIBLE else View.GONE)
        fun launch(i:Intent)=PendingIntent.getActivity(c,id,i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),flags)
        fun tap(key:Int,action:PendingIntent){taps108[key]=action;v.setOnClickPendingIntent(key,action)}
        val edit=launch(Intent(c,TileStudio106::class.java).putExtra("id",id))
        fun op(name:String)=PendingIntent.getBroadcast(c,id,Intent(c,providers[k]).setAction("du.tiles106.$name").putExtra("id",id),flags)
        val btn=intArrayOf(R.id.tile_btn0,R.id.tile_btn1,R.id.tile_btn2)
        fun actions(names:List<String>,a:PendingIntent,b:PendingIntent,d:PendingIntent){
            listOf(a,b,d).forEachIndexed{i,pi->text(btn[i],names[i],12,if(i==1)accent else ice76);tap(btn[i],pi)}
        }
        var graphic126:Bitmap?=null
        fun figure(bitmap:Bitmap?,description:String){
            graphic126=bitmap
            show(R.id.tile_figure,bitmap!=null)
            if(bitmap!=null){v.putImage112(R.id.tile_figure,bitmap);v.setContentDescription(R.id.tile_figure,description)}
        }
        val pad=c.resources.displayMetrics.density
        val px=(pad*(if(tight)6 else 11)).toInt()
        val x=(pad*(if(s.wide)16 else 12)).toInt()
        v.setViewPadding(R.id.tile_content,x,px,x,px)
        text(R.id.tile_edit,"Edit",11,accent);tap(R.id.tile_edit,edit);tap(R.id.tile_label,edit)
        if(small)v.setContentDescription(R.id.tile_label,titles[k]+". Edit widget")
        v.setContentDescription(R.id.tile_edit,"Edit "+titles[k])
        show(R.id.vpn114,false)
        show(R.id.vpnTrack126,false)
        show(R.id.vpn_power114,false)
        show(R.id.tile_actions,showActions)
        show(R.id.tile_detail,s.detail)
        show(R.id.tile_value,true);show(R.id.tile_timer,false);show(R.id.tile_figure,false)
        var eventDate=now
        var visibleEvents=emptyList<Journal111.Entry>()
        var scope1071=""
        var lamp=accent
        when(k){
            0->{
                val link=Link104.read(c)
                val on=link.route=="VPN"
                val state=if(sample)VpnReading107() else Vpn107.reading
                val saved=!sample && !Servers111.managed(c)
                val manage=launch(Vpn107.intent(c,Vpn107.MANAGE))
                val toggle=launch(Vpn107.intent(c,if(state.active)Vpn107.STOP else Vpn107.START))
                val action=if(state.active)"Disconnect" else "Connect"
                val status=when{
                    state.active || state.title=="Failed"->state.title
                    on->"Other VPN"
                    !saved->"DU gateway"
                    else->"VPN off"
                }
                inside.feature("WireGuard · "+status+" · "+link.route,Page108.key(c,id,"go","overview"))
                if(!saved)inside.feature("DU account · Tap Connect and allow Android VPN access",Page108.key(c,id,"go","overview"))
                lamp=when{state.verified->0xff59f5ba.toInt();state.title=="Failed" || link.status=="Offline"->0xffff737e.toInt()
                    state.active->0xffffc766.toInt();else->0xff6bc7ff.toInt()}
                text(R.id.tile_label,if(saved && s.wide)"DU  ·  "+Servers111.name(c) else "DU VPN",11,accent)
                val value=if(!showActions && saved && status=="VPN off")"Tap to connect" else status
                text(R.id.tile_value,value,if(value.length>10)highlight-3 else highlight)
                text(R.id.tile_detail,when{
                    state.active || state.title=="Failed"->state.detail
                    !saved->link.route+" · "+link.status+"\nDU account · Tap to connect"
                    else->link.route+"  ·  "+link.status+"  ·  "+link.billing
                },12)
                // Android approval and signed enrollment happen only on an explicit start.
                // Only authenticated traffic earns the green ON state.
                if(s.width>=204 && s.height>=146){
                    val verified=state.active && state.verified
                    val caption=when{verified->"ON";state.active->"WAIT";else->"OFF"}
                    show(R.id.vpn114,true)
                    show(R.id.vpnTrack126,true)
                    // AppCompat overrides the resource setters without RemoteViews annotations.
                    show(R.id.vpnPaint126,!state.active)
                    show(R.id.vpnWait126,state.active && !verified)
                    show(R.id.vpnOn126,verified)
                    v.setViewPadding(R.id.vpn114,if(state.active)0 else c.dp76(25),0,if(state.active)c.dp76(25) else 0,0)
                    v.setTextViewText(R.id.vpn114,caption)
                    v.setTextColor(R.id.vpn114,android.graphics.Color.WHITE)
                    v.setContentDescription(R.id.vpn114,"DU VPN $status. $action")
                    tap(R.id.vpn114,toggle)
                }
                tap(R.id.tile_body,toggle)
                v.setContentDescription(R.id.tile_body,"$status. $action DU VPN")
                v.setInt(R.id.tile_detail,"setMaxLines",if(s.height>=160)3 else 1)
                if(p.dots && s.width>=348 && s.height>=184){
                    show(R.id.vpn_power114,true)
                    v.putImage112(R.id.vpn_power114,Dials111.vpnPower(state.active,state.verified))
                    v.setContentDescription(R.id.vpn_power114,"$action DU VPN. $status")
                    tap(R.id.vpn_power114,toggle)
                }else if((s.chart || s.width>=135 && s.height>=175) && p.dots && (!showActions || s.height>=202)){
                    figure(if(saved || state.active)Dials111.vpnPower(state.active,state.verified)
                        else Dials111.power(lamp,false),action+" WireGuard")
                    tap(R.id.tile_figure,toggle)
                }
                actions(listOf("Profile",action,"Traffic"),manage,toggle,launch(Intent(c,Network104Activity::class.java)))
            }
            1->{
                val label=p.caption.ifBlank{"Countdown"}
                val left=p.remaining(now)
                val running=left>0
                val paused=p.end==0L && p.pause112>0L
                val unset=p.end==0L && !paused
                val finish=SimpleDateFormat("EEE d MMM  ·  HH:mm",Locale.getDefault()).format(Date(p.end))
                text(R.id.tile_label,label,12,accent)
                tap(R.id.tile_body,edit)
                show(R.id.tile_timer,running);show(R.id.tile_value,!running)
                if(running){
                    v.setTextViewTextSize(R.id.tile_timer,TypedValue.COMPLEX_UNIT_SP,(highlight+inc+if(s.wide)3 else 0).toFloat())
                    v.setChronometerCountDown(R.id.tile_timer,true)
                    v.setChronometer(R.id.tile_timer,SystemClock.elapsedRealtime()+left,null,!sample)
                    inside.feature("Ends · "+finish,Page108.key(c,id,"go","overview"))
                    text(R.id.tile_detail,"$finish   ·   ${p.progress(now)}% elapsed",12)
                    if(p.dots && (s.width<295 || s.height<188) && s.chart && (!showActions || s.height>=188))figure(Dials111.rings(listOf("Elapsed" to p.progress(now),"Remaining" to 100-p.progress(now)),accent),"${p.progress(now)} percent elapsed at refresh")
                }else{
                    v.setChronometer(R.id.tile_timer,SystemClock.elapsedRealtime(),null,false)
                    val sec=(p.pause112+999)/1000
                    val timer=when{paused->"%02d:%02d".format(Locale.US,sec/60,sec%60);unset->"15:00";else->"Time reached"}
                    text(R.id.tile_value,timer,if(s.wide && (unset || paused))28 else highlight,if(unset)accent else ice76)
                    if(p.dots && (s.width<295 || s.height<188) && s.chart && (!showActions || s.height>=185) && (unset || paused)){
                        figure(Timer112.scale(if(unset)15 else ((sec+59)/60).coerceAtMost(30).toInt(),accent),"Minutes · tap for timers")
                        tap(R.id.tile_figure,Page108.key(c,id,"go","time5"))
                    }
                    text(R.id.tile_detail,if(unset)"Quick timer   ·   Tap for custom date" else if(paused)"Paused   ·   Time remaining" else finish,12)
                }
                lamp=when{
                    unset->accent
                    left in 1..3600000L->0xffffdf52.toInt()
                    running->0xff6bc7ff.toInt()
                    else->0xff59f5ba.toInt()
                }
                val presets=Page108.key(c,id,"go","time5")
                if(p.dots && s.width>=295 && s.height>=188 && (running || unset || paused) && !Load104.busy()){
                    val until=when{running->p.end;paused->now+p.pause112;else->now+900000L}
                    val from=if(running && p.start in 1 until p.end)p.start else now
                    show(R.id.vpn_power114,true)
                    v.putImage112(R.id.vpn_power114,Meters115.timer(from,until,running))
                    val endTime=SimpleDateFormat("HH:mm",Locale.US).format(Date(until))
                    v.setContentDescription(R.id.vpn_power114,if(running)"Ends $endTime. Timer presets" else "Minutes. Tap for timer presets")
                    tap(R.id.vpn_power114,presets)
                    show(R.id.tile_figure,false)
                    if(unset || paused)text(R.id.tile_detail,if(paused)"Paused · remaining" else "Quick timer · Tap to edit",12)
                }
                when{
                    unset->actions(listOf("Presets","Start 15 min","Set date"),presets,op("start15"),edit)
                    paused->actions(listOf("Presets","▶  Resume","×  Cancel"),presets,op("resume"),op("cancel"))
                    running && p.repeat111==0->actions(listOf("Presets","Ⅱ  Pause","×  Cancel"),presets,op("pause"),op("cancel"))
                    else->actions(listOf("Presets","Refresh","Restart"),presets,op("refresh"),op("restart"))
                }

            }
            else->{
                val month=p.view111==3 || p.view111==0 && (s.month || sample)
                val daily=p.view111==1
                val date=if(daily)(today.clone() as Calendar).apply{
                    set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
                    add(Calendar.DATE,p.offset)
                } else Calendar106Model.anchor(today,month,p.monday,p.offset)
                val stop=(date.clone() as Calendar).apply{if(month)add(Calendar.MONTH,1) else add(Calendar.DATE,if(daily)1 else 7)}
                val agenda=if(p.counts && !sample)Journal111.events(c,date.timeInMillis,stop.timeInMillis,false) else null
                visibleEvents=agenda.orEmpty()
                val fmt=SimpleDateFormat("MMMM yyyy",Locale.getDefault())
                val label=if(daily)Journal111.stamp(date.timeInMillis,"EEEE, d MMM") else if(month || p.offset!=0)fmt.format(date.time) else fmt.format(today.time)
                eventDate=if(p.offset==0)now else date.timeInMillis
                val count=agenda?.size
                val todayText=SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(today.time)
                val open=launch(Reference1074Activity.calendar(c,eventDate))
                val scope=when{daily->"Day";month->"Month";else->"Week"}
                scope1071=scope
                text(R.id.tile_label,if(s.wide)"$scope  ·  $label  ▾" else label,13,accent)
                val grid=!daily && s.chart && (sample || s.width>=200 || s.height>=160)
                val value=when{
                    daily->if(count==null)"Day view" else "$count events"
                    !grid && p.offset==0->todayText
                    !grid->SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(date.time)
                    !p.counts->todayText
                    count==null->"Count unavailable"
                    else->"$count "+(if(count==1)"event" else "events")
                }
                val roomy=s.height>=225 && s.width>=230
                show(R.id.tile_value,!grid || s.height>=198)
                val period=if(!month && !daily)Journal111.stamp(date.timeInMillis,"d MMM")+" – "+Journal111.stamp(stop.timeInMillis-1,"d MMM") else todayText
                text(R.id.tile_value,if(grid && roomy)"$period   ·   "+(if(count==null)"Weekends in amber" else value) else value,if(grid)12 else highlight)
                show(R.id.tile_detail,s.detail && (daily || roomy && !month))
                val times=agenda.orEmpty().take(if(daily)5 else 2).joinToString(if(daily)"\n" else "   ·   "){
                    (if(daily)"" else Journal111.stamp(it.at,"EEE "))+
                    (if(it.allDay)"All day" else Journal111.stamp(it.at,"HH:mm")+"–"+Journal111.stamp(it.end,"HH:mm"))+
                    if(it.alarm)"  • Reminder" else ""
                }
                v.setInt(R.id.tile_detail,"setMaxLines",if(daily && roomy)6 else 2)
                val status=when{
                    !p.counts->"Tap Edit for Google and device calendar events"
                    count==null->"Calendar unavailable · Check access in Edit"
                    count==0->"No scheduled events"
                    else->times
                }
                val dayHint="Day "+date.get(Calendar.DAY_OF_YEAR)+"  ·  Week "+date.get(Calendar.WEEK_OF_YEAR)+"  ·  "+if(Calendar112.weekend(date.get(Calendar.DAY_OF_WEEK)))"Weekend" else "Weekday"
                inside.feature("$label · $dayHint",op("view"))
                val granted=c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
                val access=Instrument108.open(c,id,1072,Intent(c,WidgetAccess107Activity::class.java).putExtra("number",36))
                val schedule=inside.add("agenda1071","Agenda · "+label,when{
                    !granted->"Allow calendar access to see your schedule"
                    !p.counts->"Event counts are hidden"
                    count==null->"Calendar unavailable"
                    count==0->"No events in this $scope"
                    else->"$count events · "+period
                },if(count!=null && count>0)"Times and reminders only · Scroll for appointments" else status,
                    when{!granted->"Review access";!p.counts->"Calendar settings";else->"Refresh"},
                    when{!granted->access;!p.counts->edit;else->Page108.key(c,id,"refresh")})
                inside.feature(status,schedule)
                visibleEvents.take(32).forEachIndexed{i,event->
                    val whenText=if(event.allDay)"All day" else Journal111.stamp(event.at,"HH:mm")+" – "+Journal111.stamp(event.end,"HH:mm")
                    inside.add("busy1071$i",Journal111.stamp(event.at,"EEE d MMM"),whenText,
                        if(event.alarm)"Reminder set" else "Busy","Agenda",schedule)
                }
                agenda.orEmpty().take(3).forEach{event->
                    val time=if(event.allDay)"All day" else Journal111.stamp(event.at,"HH:mm")+"–"+Journal111.stamp(event.end,"HH:mm")
                    inside.feature(Journal111.stamp(event.at,"EEE, d MMM")+" · "+time+if(event.alarm)" · Reminder" else "",op("view"))
                }
                text(R.id.tile_detail,if(daily && roomy)dayHint+"\n"+status else status,12)
                if(grid)figure(TileArt106.calendar(date,today,month,p.monday,accent,inc,agenda.orEmpty()),label)
                tap(R.id.tile_body,open)
                v.setContentDescription(R.id.tile_body,"$label. $value. Open calendar")
                actions(listOf("‹  Prev","Today","Next  ›"),op("prev"),op("today"),op("next"))
            }
        }
        val summary108=labels108[R.id.tile_value]?:labels108[R.id.tile_detail].orEmpty()
        val extra108=labels108[R.id.tile_detail].orEmpty()
        if(k==1 || k==0){
            val label=labels108[btn[1]].orEmpty()
            inside.add("power1072",titles[k],summary108,extra108,label,taps108[btn[1]])
        }
        if(k==2){
            for((j,name) in listOf("Day","Week","Month").withIndex())
                inside.add("view1072$j",name+" view",summary108,extra108,"Show "+name,op(listOf("day107","week107","month107")[j]))
        }
        val info=inside.add("overview",titles[k],summary108,extra108,
            if(k==0)"Profile ↗" else if(k==1)"Set date ↗" else "Calendar ↗",
            taps108[if(k==0)btn[0] else R.id.tile_body])
        if(k==1)for(minutes in listOf(5,15,30,60)){
            inside.add("time$minutes","Countdown","$minutes minutes","Replaces this timer when started",
                "Start",Page108.key(c,id,"minutes",minutes.toString()))
        }
        if(p.theme==0 && !p.photo111)inside.dashboard(listOf(28,35,36)[k]){
            tileFace(k,p,labels108,taps108,graphic126,sample,scope1071,visibleEvents){op(it)}
        }
        val config=inside.settings(edit)
        tap(R.id.tile_label,info);tap(R.id.tile_edit,config)
        if(k!=0)tap(R.id.tile_body,info)
        if(k==2){
            tap(R.id.tile_label,op("view"))
            v.setContentDescription(R.id.tile_label,labels108[R.id.tile_label]+". Switch day, week or month")
            tap(R.id.tile_edit,edit)
            val add=Reference1074Activity.calendar(c,eventDate,true)
            inside.add("add112","New appointment","Choose a calendar and confirm the event",
                "Use a synced Google calendar to share changes across devices.","Add event ↗",
                launch(add))
            inside.add("visible112","Calendar sources",if(p.counts && !sample)Calendar112.sources(c) else "Enable events in Edit",
                "Only calendars visible to Android are included.","Settings ↗",edit)
        }
        if(k==0){
            val r=Vpn107.reading
            if(!sample){
                val protected=Call76.locked(c) || Safe103.confidential
                val slots=Servers111.slots(c)
                val best=Servers111.best(c)
                val server=if(protected)"Unlock to view profiles" else Servers111.current(c)
                val choice=if(!protected && !r.active && slots.isNotEmpty() && !Monitor125.busy())
                    Page108.key(c,id,"cycle1076") else null
                val advice=if(protected)"Private" else if(best==null)"No recent verified suggestion" else "Suggested · "+Servers111.name(c,best)
                inside.add("servers1076","WireGuard servers",server,
                    (if(r.active)"Disconnect before switching" else if(slots.isEmpty())"DU access required · import profiles in Overview" else "Next selects a profile. Tap Connect on Home to start.")+
                    "\n"+advice+"\nReconnect · "+if(Servers111.auto(c))"On" else "Off",
                    if(choice==null)"Refresh" else "Next server",choice?:op("refresh"))
                val link=Link104.read(c)
                inside.add("route1076","Route diagnostics",link.route+" · "+link.status+" · "+link.billing,
                    link.signal+"\n"+link.policy+"\nDU VPN · "+r.title+"\n"+r.detail+
                    (if(r.active)"\n"+r.speed()+"\nRecovery attempts · "+r.retries else ""),
                    "Refresh",op("refresh"))
                if(r.active)inside.feature(r.speed(),Page108.key(c,id,"go","route1076"))
            }
            if(!sample && r.active && r.start>0)inside.add("stats","Connection · "+Servers111.current(c),
                "↓ "+Link104.volume(r.rx)+"     ↑ "+Link104.volume(r.tx)+"    "+Servers111.clock(android.os.SystemClock.elapsedRealtime()-r.start),
                r.speed()+"\nHandshake · "+if(r.handshake>0)Readings104.age(r.handshake,now) else "Pending","Refresh",op("refresh"))
            tap(btn[0],if(sample)info else Page108.key(c,id,"go","servers1076"))
            tap(btn[2],inside.network(taps108[btn[2]]))
        }
        if(k==1){
            tap(btn[0],Page108.key(c,id,"go","time5"))

        }
        if(!sample && (s.width<134 || s.height<101 || s.width<200 && s.height<160 || fmt.density<2)){
            return inside.finish(Instrument108.draw(c,id,Frame108(s.width,s.height),fmt,Orbit107.tiles[k],Skin104(signals=p.lights,blink=p.pulse),
                labels108[R.id.tile_label]?:titles[k],labels108[R.id.tile_value]?:labels108[R.id.tile_detail].orEmpty(),
                labels108[R.id.tile_detail].orEmpty(),taps108.getValue(R.id.tile_body),config,
                when(k){
                    0->"Profile" to taps108.getValue(btn[0])
                    1->"Timer" to Page108.key(c,id,"go","time5")
                    else->"Prev" to taps108.getValue(btn[0])
                },when(k){
                    0->"Status" to taps108.getValue(btn[2])
                    1->"Sync" to op("refresh")
                    else->"Next" to taps108.getValue(btn[2])
                },
                lamp,until=if(k==1)p.end else 0))
        }
        val activity=when(k){
            0->!sample && Vpn107.reading.active && !Vpn107.reading.verified
            1->p.remaining(now) in 1L..3600000L
            else->false
        }
        if(p.lights)Signal104.illuminate(c,v,lamp,p.pulse,style,id,activity,
            if(k==0)Link104.read(c).light().second else null,lamp,lamp==0xffff737e.toInt(),round=if(s.compact).45f else .15f)
        else{show(R.id.signal_lamp,false);show(R.id.alienTrack105,false)}
        tap(R.id.signal_lamp,op("refresh"));v.setContentDescription(R.id.signal_lamp,"Refresh "+titles[k])
        if(Studio112.saved(c,id)==null)v.putImage112(R.id.tile_bg,if(k==1 && p.photo111 && !sample)Personal111.surface(c,id,accent,7,false) else TileArt106.background(s,theme,style.border(lamp),style))
        return inside.finish(v)
    }
}
