package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import java.util.*
import kotlin.math.*

internal fun Face126.tileFace(k:Int,pref:TilePrefs106,labels:Map<Int,String>,actions:Map<Int,PendingIntent>,chart:Bitmap?,sample:Boolean,scope:String,events:List<Journal111.Entry>,tile:(String)->PendingIntent){
    val value=labels[R.id.tile_value].orEmpty()
    val detail=labels[R.id.tile_detail].orEmpty()
    val title=labels[R.id.tile_label].orEmpty()
    val info=go("overview")
    val now=System.currentTimeMillis()
    val keys=listOf(R.id.tile_btn0,R.id.tile_btn1,R.id.tile_btn2)
    val buttons=keys.map{labels[it].orEmpty() to (actions[it]?:info)}
    when(k){
        0->{
            top()
            val r=if(sample)VpnReading107() else Vpn107.reading
            val toggle=buttons[1].first to (actions[R.id.tile_body]?:buttons[1].second)
            val on=r.verified && r.active
            val color=if(on)green else if(r.active)gold else red
            art(Dials111.vpnPower(r.active,on),142,75,216,216)
            listOf(r.rx,r.tx).forEachIndexed{i,n->
                val volume=Link104.volume(n)
                val x=75+350*i
                mid(volume.substringBefore(" "),x,168,116,30)
                mid(volume.substringAfter(" ",""),x,201,105,17,cyan)
            }
            if(r.active && r.down!=null && r.up!=null){
                mid(Link104.volume(r.down)+"/s",75,236,120,16,gold)
                mid(Link104.volume(r.up)+"/s",425,236,120,16,gold)
            }
            mid(if(r.active)r.title else value.ifBlank{"Off"},250,316,340,25,color)
            text(if(sample)"DU Gateway" else Servers111.current(c),24,378,294,21,white,true)
            mid(if(r.start>0)Servers111.clock(SystemClock.elapsedRealtime()-r.start) else "Off",404,381,150,18)
            text(if(r.handshake>0)"Handshake  ·  "+Readings104.age(r.handshake,now) else detail.substringBefore('\n').ifBlank{"No verified handshake"},24,405,446,16,gray)
            mid(buttons[1].first,272,445,112,17)
            val stats=if("stats" in pages)link("stats") else link("network")
            taps(1,stats,toggle,stats);taps(2,link("overview"))
            taps(3,link("servers1076","Servers"),toggle,"Details" to if(r.active)stats.second else go("route1076"))
        }
        1->{
            val left=pref.remaining(now)
            val progress=when{
                left>0->100-pref.progress(now)
                pref.pause112>0->(pref.pause112*100/pref.span112.coerceAtLeast(1)).toInt()
                pref.end==0L->100
                else->0
            }
            val amber=0xffff9c19.toInt()
            val path=android.graphics.Path().apply{
                addRoundRect(android.graphics.RectF(11f,11f,489f,302f),50f,50f,android.graphics.Path.Direction.CW)
            }
            p.style=android.graphics.Paint.Style.STROKE;p.strokeWidth=6f;p.color=amber
            val measure=android.graphics.PathMeasure(path,true)
            val part=android.graphics.Path()
            measure.getSegment(0f,measure.length*progress.coerceIn(0,100)/100f,part,true)
            g.drawPath(part,p)
            mid(title,250,45,285,18,amber)
            top()
            if(left>0){
                v.setViewVisibility(R.id.timer126,View.VISIBLE)
                v.setChronometerCountDown(R.id.timer126,true)
                v.setChronometer(R.id.timer126,SystemClock.elapsedRealtime()+left,null,true)
                v.setTextViewTextSize(R.id.timer126,TypedValue.COMPLEX_UNIT_DIP,min(frame.w/13f,frame.h*.18f).coerceIn(13f,49f))
            }else mid(value,250,116,254,70)
            for(i in 0..1){
                val x=70+i*360
                rect(x-39,78,78,78,if(i==0)0xff27282a.toInt() else 0xff570d10.toInt(),39)
                val label=buttons[i+1].first
                mid(when{label.contains("Pause")->"Ⅱ";label.contains("Cancel")->"×";label.startsWith("Start") || label.contains("Resume")->"▶";else->label},
                    x,116,66,if(label.startsWith("Set") || label.startsWith("Re"))16 else 31,if(i==0)white else red)
            }
            taps(1,buttons[1],link("overview"),if(buttons[2].first=="Set date")link("overview") else buttons[2])
            mid(detail,250,175,403,17,gray);taps(2,link("overview"))
            repeat(61){j->rect(40+7*j,205,4,if(j%5==0)36 else 22,if(j*100<progress*60)amber else 0x50ffffff,2)}
            val times=listOf(5,15,30,60)
            times.forEachIndexed{i,t->mid("$t min",87+109*i,264,101,17,amber)}
            taps(3,*times.map{link("time$it")}.toTypedArray())
        }
        else->{
            val month=scope=="Month"
            val day=scope=="Day"
            val today=Calendar.getInstance()
            val date=Calendar106Model.anchor(today,month,pref.monday,pref.offset)
            rect(0,0,500,height,black,34)
            mid("‹",48,48,66,34,gold)
            mid("›",452,48,66,34,gold)
            mid("+",451,410,68,30,gold)
            mid(title.substringAfter("·").trim().trimEnd('▾'),250,48,304,30)
            taps(0,buttons[0],tools,buttons[2])
            val rust=0xffff8226.toInt()
            val paper=0xff14181e.toInt()
            rect(12,100,476,274,paper,9)
            if(!day){
                val offset=if(month)Calendar106Model.index(date,pref.monday) else 0
                val start=date.clone() as Calendar
                start.add(Calendar.DATE,-offset)
                val weeks=if(month)(date.getActualMaximum(Calendar.DAY_OF_MONTH)+offset+6)/7 else 1
                for(i in 0 until weeks*7){
                    val x=52+i%7*66;val y=143+(i/7*2+1)*110/weeks
                    val weekend=Calendar112.weekend(start.get(Calendar.DAY_OF_WEEK))
                    val selected=Calendar106Model.same(start,today)
                    val col=if(weekend)rust else white
                    if(i<7){
                        if(weekend)rect(x-31,103,62,264,0x19ab2311,13)
                        mid(Journal111.stamp(start.timeInMillis,"EEE"),x,123,61,17,col)
                    }
                    if(selected)rect(x-17,y-17,34,34,rust,18)
                    mid(start.get(Calendar.DATE).toString(),x,y,56,20,when{
                        selected->black
                        month && start.get(Calendar.MONTH)!=date.get(Calendar.MONTH)->0xff89939e.toInt()
                        else->col
                    })
                    val from=start.timeInMillis;start.add(Calendar.DATE,1)
                    if(events.any{it.at<start.timeInMillis && it.end>from})rect(x-3,y+12,6,6,if(selected)white else rust)
                }
                if(!month)mid(value,250,317,425,21,white)
            }else{
                mid(value,250,147,439,29,white)
                detail.lines().take(5).forEachIndexed{i,line->mid(line,250,193+i*35,444,19,white)}
            }
            taps(1,"Today" to buttons[1].second)
            text(detail.substringBefore('\n'),24,410,388,18,white,true)
            taps(2,link("visible112"),link("add112"))
            val labels=listOf("Day","Week","Month","Agenda")
            labels.forEachIndexed{i,s->
                val x=72+i*118
                rect(x-55,445,110,47,if(scope==s)rust else 0xff262b31.toInt(),12)
                mid(s,x,469,104,17,if(scope==s)black else white)
            }
            taps(3,"Day" to tile("day107"),"Week" to tile("week107"),"Month" to tile("month107"),link("agenda1071","Agenda"))
        }
    }
}

internal fun Face126.journalFace(k:Int,title:String,value:String,detail:String,image:Bitmap?,feed:List<Ticker113.Entry>,
    actions:List<Pair<String,PendingIntent>>,body:PendingIntent,sync:PendingIntent,data:org.json.JSONObject?,pos:Int,weather:String){
    val info=link("personal")
    val date=Journal111.stamp(time,"EEE d MMM")
    taps(0,"Refresh" to sync,tools)
    when(k){
        0->{
            text(title.substringBefore("·"),23,36,257,25,white,true)
            tag(title.substringAfter("·","Open-Meteo"),24,63,224)
            val temp=value.substringBefore(" ·")
            text(temp,20,129,240,if(temp.length<7)78 else 24,white,true)
            lines(value.substringAfter("·",detail),24,193,295,2,20)
            val hours=data?.optJSONObject("hourly")
            val ix=hours?.let{Sky111.hour(it,time)}?:-1
            val tz=TimeZone.getTimeZone(data?.optString("timezone")?:"Africa/Kampala")
            fun metric(name:String,unit:String,index:Int=ix)=if(index<0)"—" else Sky111.value(hours?.optJSONArray(name)?.optDouble(index)?:Double.NaN,unit)
            if(image!=null)art(image,25,249,450,153)
            else{
                lines(detail,29,283,434,3,20)
                text("Open-Meteo    ·    Next reading  ›",29,375,421,17,cyan)
            }
            val sunset=data?.optJSONObject("daily")?.optJSONArray("sunset")?.optLong(0)?:0L
            text(metric("relative_humidity_2m","%"),64,433,89,17)
            text(metric("wind_speed_10m"," km/h"),191,433,99,17)
            text(if(sunset>0)Journal111.stamp(sunset*1000,"HH:mm",tz) else "—",318,433,94,17)
            taps(1,info);touch(2,"Next reading",body);taps(3,actions.first(),info,actions[1],actions.last())
        }
        1->{
            tag(date,333,40,147)
            repeat(7){i->mid(Journal111.stamp(Journal111.shift(time,i-1),"EE dd"),46+67*i,95,58,14,if(i==1)black else white)}
            taps(1,actions[1])
            val entries=pages.filterKeys{it.startsWith("event")}.toList()
            val at=Math.floorMod(pos,entries.size.coerceAtLeast(1))
            for(i in 0..2){
                val e=if(i<entries.size)entries[(at+i)%entries.size] else null
                val y=listOf(159,236,364)[i]
                val row=e?.second
                val main=row?.body?:listOf(value,"Calendar sources","Upcoming")[i]
                val sub=row?.detail?:listOf(detail,"Google and device calendars",feed.firstOrNull()?.line?:"Next 14 days")[i]
                text(row?.title?.substringAfterLast(" ")?:listOf("Now","Sync","+14d")[i],20,y+8,86,21,white,true)
                text(main,120,y,330,20,black,true);text(sub,120,y+26,331,16,black)
                mid("›",449,y+10,37,24,black)
                taps(if(i==2)5 else i+2,if(e!=null)link(e.first) else if(i==1)tools else info)
            }
            text("Next   ›",20,307,99,18)
            text(detail,125,307,323,16,gray);taps(4,actions.last())
        }
        2->{
            tag(value,23,31,294)
            mid(detail.substringAfter("·","Goal").substringBefore("·"),404,34,139,16,gold)
            text(detail.substringBefore("today"),20,88,154,43,white,true)
            if(image!=null)art(image,21,139,456,189)
            else lines(detail,26,184,444,3,21)
            taps(1,info)
            for(i in 2..5)taps(i,link("log"))
            text("Undo last entry",58,370,235,19,white,true)
            mid("Log today",405,371,133,17,black)
            taps(6,actions.first(),actions[1])
        }
        3->{
            tag(title,23,29,336,black)
            text(value,20,74,453,34,black,true)
            taps(1,info)
            val tasks=pages.filterKeys{it.startsWith("task")}.toList()
            val at=Math.floorMod(pos,tasks.size.coerceAtLeast(1))
            for(i in 0..3){
                val e=if(i<tasks.size)tasks[(at+i)%tasks.size] else null
                val done=e?.second?.detail=="Completed"
                val label=e?.second?.body?:listOf(detail.substringBefore('\n'),detail.substringAfter('\n',""),
                    feed.firstOrNull()?.line?:"Voice note",feed.lastOrNull()?.line?:"Notes").get(i)
                text(if(done)"✓" else if(e!=null)"○" else "·",22,134+44*i,34,23,black,true)
                text(label,62,134+44*i,397,19,black)
                taps(2+i,if(e==null)info else link(e.first))
            }
            choices(6,354,List(3){black},*actions.toTypedArray())
        }
        else->{
            tag(date,29,42,296,white)
            mid(weather.substringBefore(" ·"),429,45,85,19,black)
            liveClock(250,107,387,68)
            taps(1,actions.last())
            text(title,30,162,433,21,white,true)
            taps(2,info)
            tag("Today",26,230,239,black)
            lines(value,24,269,239,2,25,black)
            text(detail.substringBefore('\n'),24,330,240,16,black)
            val extra=detail.substringAfter('\n',"More")
            mid("Next",391,267,168,28,black)
            mid(extra,390,308,168,16,black)
            taps(3,info,"Next" to body)
            mid("‹ Previous",145,404,163,20,black);mid("Next ›",380,404,167,20,black)
            taps(4,actions.first(),actions.last())
        }
    }
}
