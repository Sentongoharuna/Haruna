package com.sentongoharuna.pulse

import android.app.ActivityManager
import android.graphics.*
import android.os.StatFs
import java.util.*
import kotlin.math.*

internal fun Face126.deckFace(k:Int,mode:Int,skin:Skin104,zone:String,link:Link104,photos:Map<Int,Bitmap>){
    fun change(cmd:String)=Deck104.button(c,id,k,cmd)
    val next="Next" to change("next")
    val prev="Previous" to change("prev")
    fun item(i:Int)=link("row$i",part(i)?.body?:"More controls")
    fun caption(i:Int)=part(i)?.body.orEmpty()
    val date=Journal111.stamp(time,"EEE, d MMM")
    val d=SignalLights.read(c)
    when(number){
        17->{
            top()
            for(i in 0..2){
                val x=13+i*159
                val photo=photos[i]
                rect(x+3,80,149,201,0xff252a2e.toInt(),22)
                if(photo==null)icon(Mark107.CONTACT,x+37,109,81,gold)
                else art(photo,x+10,85,135,129)
                text(caption(i).ifBlank{"Add person"},x+12,232,131,20,white,true)
                text(part(i)?.detail?:"Favourites",x+12,259,131,15,gray)
            }
            taps(1,item(0),item(1),item(2))
            tag(caption(0).ifBlank{"Contacts"},22,315,286,black)
            text("More people  ›",337,315,149,17,black,true)
            taps(2,next)
            taps(3,*Array(3){j->
                val key=listOf("person0-$j","du0-"+listOf(1,0,2)[j],"row0").firstOrNull{it in pages}
                link(key.orEmpty(),listOf("Call","Message","Video")[j])
            })
        }
        18->{
            val thread=pages["thread0"]
            val first=link(if(thread!=null)"thread0" else "row0")
            photos[0]?.let{art(it,17,15,64,64)}?:icon(Mark107.CHAT,22,26,47,black)
            text(thread?.title?:"DU Messages",91,33,270,23,black,true)
            text(thread?.detail?:link.route,92,63,263,16,black)
            taps(0,tools,if(thread!=null)link("read0") else link("act0"),if(thread!=null)first else item(3))
            text(thread?.body?:caption(0),22,121,451,20,black,true)
            text(caption(1),107,178,301,19,white,true)
            taps(1,first);taps(2,if("thread1" in pages)link("thread1") else if(part(1)!=null)item(1) else first)
            icon(Mark107.FILE,30,253,53,gold)
            lines(pages["thread2"]?.detail?:if(thread!=null)thread.detail else part(1)?.detail?:caption(2),101,260,356,2,20)
            text(caption(2),34,332,421,17,gray)
            taps(3,if("thread2" in pages)link("thread2") else if(thread!=null)first else item(2))
            mid("‹",42,401,66,37,black);mid("›",444,401,68,37,black)
            mid(if(thread==null)"Inbox" else "Reply",265,401,225,19,black)
            if(thread==null)taps(4,item(3),first,item(1)) else taps(4,prev,first,next)
        }
        19->{
            tag("DU CAM  /  COVER",27,39,276)
            tag(d.power,360,42,116,gold)
            text(d.space,348,98,140,20,white,true)
            text(d.thermal,348,146,139,17,gold)
            text(link.route,348,199,132,17)
            rect(19,210,301,40,0x99000000.toInt(),8)
            text(caption(0),28,230,282,20,white,true)
            top();taps(1,item(0),link("network"))
            repeat(3){i->mid(caption(i).ifBlank{"More"},68+105*i,291,97,17,if(i==0)gold else white)}
            taps(2,item(0),item(1),item(2),item(3),tools)
        }
        20->{
            val desk=DevelopUgandaV269StoryDeskStore
            top()
            tag("Production  /  $date",20,102,402,black)
            text(caption(0).ifBlank{"Shot list"},18,139,462,33,black,true)
            taps(1,item(0))
            val stats=listOf("Shot list" to "${desk.progress(c)}%","Clips" to desk.clipCount(c).toString(),
                "Selected" to desk.bestCount(c).toString(),"Shots" to ("${desk.SHOTS.count{desk.isShotDone(c,it)}}/${desk.SHOTS.size}"))
            stats.forEachIndexed{i,s->tag(s.first,20+118*i,190,108,black);text(s.second,20+118*i,223,109,32,black,true)}
            taps(2,item(0),item(1),item(2),item(3))
            rect(20,271,460,8,0x24000000);rect(20,271,(460*desk.progress(c)/100).coerceIn(0,460),8,black)
            text(caption(1),20,309,455,21,black,true)
            taps(3,item(1))
            mid("Details",102,358,99,18);mid("Production",316,358,166,18,black)
            taps(4,item(0),item(2),tools)
        }
        29->{
            top()
            text(link.route,413,30,71,17,cyan,true)
            val samples=if(id>0)Dials111.history() else emptyList()
            val last=samples.lastOrNull()
            val down=last?.let{Link104.volume(it[0])+"/s"}?:link.down
            val up=last?.let{Link104.volume(it[1])+"/s"}?:link.up
            for(i in 0..80){
                p.color=if(i<ln(1+link.downK.coerceAtLeast(0).toDouble())*80/ln(1000001.0))cyan else 0xff46515a.toInt()
                p.strokeWidth=if(i%8==0)5f else 3f
                g.save();g.rotate(-115f+i*230/80f,250f,211f)
                g.drawLine(250f,64f,250f,if(i%8==0)92f else 79f,p);g.restore()
            }
            mid(down,250,213,236,39)
            mid(if(last==null)"Link estimate" else "Last sample",250,263,226,17,cyan)
            mid(up,87,344,147,19)
            rect(170,299,129,32,black,6)
            mid("Network",240,317,130,16,gray);mid(link.status,240,344,140)
            mid(link.signal,409,344,147,16)
            taps(1,link("network"));taps(2,item(0),link("network"),item(1))
            mid("History",110,401,97,18);mid("Traffic",370,401,166,19,black)
            taps(3,tools,link("network"))
        }
        30->{
            top()
            text(d.power,380,30,104,15,black,true)
            val disk=StatFs(c.filesDir.absolutePath)
            val used=100-(disk.availableBytes*100/disk.totalBytes.coerceAtLeast(1)).toInt()
            val mem=ActivityManager.MemoryInfo()
            c.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
            val battery=d.percent
            text(battery?.let{"$it%"}?:"—",26,112,217,72,black,true)
            text(Dials111.battery(c),31,173,230,17,black)
            text(d.thermal,31,201,222,18,black)
            repeat(10){i->rect(265+i*18,86,14,78,if(i*10<(battery?:0))0xff00794a.toInt() else 0x26000000,3)}
            mid(d.space,356,199,182,18,black)
            taps(1,item(1))
            val cpu=Dials111.load()
            listOf("$used%","%.1f GB".format(Locale.US,mem.availMem/1e9),cpu).forEachIndexed{i,value->
                text(value,21+157*i,282,142,if(value.length>10)16 else 24,black,true)
                val fraction=listOf(used,(mem.availMem*100/mem.totalMem.coerceAtLeast(1)).toInt(),Regex("""\d+""").find(cpu)?.value?.toIntOrNull()?:0)[i]
                rect(21+157*i,306,134,10,0x30000000);rect(21+157*i,306,fraction.coerceIn(0,100)*134/100,10,black)
            }
            taps(2,item(2),item(0),item(0))
            mid("Power",110,363,86,17,black);mid("Storage",258,363,99,17,black)
            taps(3,item(1),item(2),sync)
        }
        31->{
            top()
            mid(Deck104.titles[mode],389,30,176,18)
            for(i in 0..2){
                text(caption(i).ifBlank{if(i==2)d.space else date},41,82+i*55,389,20,black,true)
                taps(i+1,item(i))
            }
            tag(date,29,247,331,black)
            liveClock(185,292,303,50,color=black)
            text(d.power,374,247,111,16,black,true)
            text(caption(3).ifBlank{Deck104.titles[mode]},85,369,379,21,white,true)
            text(part(3)?.detail?:link.route,85,394,368,16,gray)
            taps(4,"More" to change("more"),prev,next);taps(5,item(3))
        }
        32->{
            top()
            val here=TimeZone.getDefault().id
            text(here.substringAfterLast('/').replace('_',' '),23,92,194,24,white,true)
            liveClock(110,149,207,37)
            val last=Deck104.prefs(c).getLong("stamp112.$id",0)
            text(if(last==0L)"Tap to mark ms" else Journal111.stamp(last,"HH:mm:ss.SSS"),24,207,186,18,gold)
            text(date,24,237,189,18)
            val fmt=Deck104.prefs(c).getInt("clock112.$id",0)
            rect(18,256,144,42,black)
            val is24=Clock112.pattern(fmt,android.text.format.DateFormat.is24HourFormat(c)).startsWith("HH")
            for(i in 0..1){
                val lit=(i==1)==is24
                rect(23+i*73,262,68,34,if(lit)gold else 0xff353538.toInt())
                mid(listOf("12h","24h")[i],57+i*73,279,62,17,if(lit)black else white)
            }
            val dt=Calendar.getInstance()
            val minutes=dt.get(Calendar.MINUTE)
            val hour=dt.get(Calendar.HOUR)
            val x=353f;val y=164f
            ring(353,164,121,100*(hour*60+minutes)/720,gold)
            for(i in 0..59){
                p.color=if(i%5==0)white else gray;p.strokeWidth=if(i%5==0)3f else 1f
                g.save();g.rotate(i*6f,x,y);g.drawLine(x,y-105,x,y-99,p);g.restore()
                if(i%5==0)mid((if(i==0)12 else i/5).toString(),(x+83*sin(i*PI/30)).toInt(),(y-83*cos(i*PI/30)).toInt(),34,16)
            }
            for(i in 0..1){
                p.color=if(i==0)white else gold;p.strokeWidth=if(i==0)7f else 4f
                g.save();g.rotate(if(i==0)hour*30f+minutes*.5f else minutes*6f,x,y)
                g.drawLine(x,y,x,y-if(i==0)48 else 75,p);g.restore()
            }
            val toggle="Format" to op("clock112")
            taps(1,toggle,sync);taps(2,toggle,sync);taps(3,"Mark ms" to op("stamp112"),sync);taps(4,"12 hours" to op("clock12"),"24 hours" to op("clock24"),sync)
            val zones=(listOf(zone,"Europe/London","Asia/Dubai","Asia/Tokyo","America/New_York").distinct()).take(3)
            zones.forEachIndexed{i,z->
                val col=if(i==0)black else white
                text(z.substringAfterLast('/').replace('_',' '),31+i*158,344,116,17,col,true)
                val pattern=if(is24)"HH:mm" else "h:mm a"
                if(id<0)mid(java.text.SimpleDateFormat(pattern,Locale.US).apply{timeZone=TimeZone.getTimeZone(z)}.format(Date(time)),90+i*158,382,135,28,col)
                else{
                    val key=listOf(R.id.city107_0,R.id.city107_1,R.id.city107_2)[i]
                    v.setString(key,"setTimeZone",z)
                    v.setCharSequence(key,"setFormat12Hour",pattern)
                    v.setCharSequence(key,"setFormat24Hour",pattern)
                    v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_DIP,min(frame.w/17f,frame.h/12f).coerceIn(10f,28f))
                    v.setViewVisibility(key,android.view.View.VISIBLE)
                }
            }
            val cityActions=zones.mapIndexed{i,z->link("zone1071$i",z.substringAfterLast('/').replace('_',' '))}
            taps(5,*cityActions.toTypedArray());taps(6,*cityActions.toTypedArray())
        }
        else->{
            top()
            tag("Today   /   "+Journal111.stamp(time,"MMM yyyy"),24,29,322,black)
            text(caption(0),332,29,150,19,black,true)
            mid(Journal111.stamp(time,"dd"),103,126,181,116,black)
            text(Journal111.stamp(time,"EEEE"),210,118,272,44,black,true)
            text("$hm  /  "+TimeZone.getDefault().id,214,168,268,17,black)
            taps(1,item(0))
            tag(caption(1),40,250,415,gold)
            val extra=part(1)?.detail.orEmpty()
            text(extra.takeIf{it.isNotBlank() && it!=caption(2)}?:link.route+"   /   "+link.status,39,280,413,23,white,true)
            taps(2,item(1));text(caption(2).ifBlank{d.power},24,341,389,19,black,true)
            taps(3,item(2),tools)
        }
    }
}

internal fun Face126.productionFace(summary:String,info:String,detail:String){
    val status=SignalLights.read(c)
    val items=pages.filterKeys{key->listOf("open","quick","mode","field","photo").any{key.startsWith(it)}}.toList()
    val first=if("summary" in pages)"summary" else items.firstOrNull()?.first.orEmpty()
    val store=DevelopUgandaV269StoryDeskStore
    val active=if(number==27 && id>0 && store.shotListEnabled(c))"shot."+store.activeShot(c) else first
    val selected=pages[active]?:pages[first]
    val main=link(active,summary)
    val disk=c.filesDir
    val free=(disk.usableSpace*100/disk.totalSpace.coerceAtLeast(1)).toInt()
    fun item(j:Int)=items.getOrNull(j)?.let{link(it.first,it.second.body)}?:if(j%2==0)sync else tools

    when(number){
        21->{
            tag("Field / $hm",20,26,197)
            mid("Cover",288,26,119,18,gold)
            mid(status.space,421,26,119,16)
            taps(0,sync,main,tools)
            rect(19,273,462,42,0xb0000000.toInt(),7)
            text(summary,30,294,439,21,white,true)
            taps(1,main)
            text("Battery    "+status.power,19,348,205,17,green,true)
            text(detail.takeUnless{it.isBlank() || it=="—"}?:status.thermal,248,348,226,17)
            taps(2,main)
            choices(3,400,listOf(white,white,black,white),item(0),item(1),item(2),
                link("field"+R.id.fm58_launch,"Camera"))
        }
        22->{
            top();mid(hm,414,36,120,18)
            tag("Mode   /   $hm",33,91,266,green)
            lines(summary,34,129,317,2,27)
            text(info,34,181,324,17,gray)
            taps(1,main)
            mid(status.power,109,283,93,21)
            listOf(status.space,status.thermal,detail).forEachIndexed{i,s->text(s,211,230+29*i,267,18,black,true)}
            taps(2,item(0),item(1))
            mid("Controls",365,332,162,18)
            taps(3,item(0),tools)
        }
        23->{
            top()
            tag("Cover   /   $hm",297,29,177)
            rect(21,236,316,47,0xad000000.toInt(),10)
            text(summary,28,259,304,18,white,true)
            for((i,s) in listOf("Battery",status.power,"Free",status.space,status.thermal).withIndex())
                mid(s,425,86+42*i,107,if(i%2==0)16 else 20,if(i%2==0)gray else gold)
            taps(1,main,tools)
            rect(11,301,476,76,black,16)
            text("Storage   /   "+info.ifBlank{status.space+" free"},29,321,430,18)
            bar(29,342,439,free)
            taps(2,main)
            choices(3,417,listOf(white,white,black),item(0),item(1),item(2))
        }
        24->{
            top()
            text(hm,415,26,72,16,black)
            for(i in 0..1){
                val row=if(i==0)arrayOf(link("open"+R.id.mode_main),link("open"+R.id.mode_live),
                    link("open"+R.id.mode_tiktok),link("open"+R.id.mode_status))
                else arrayOf(link("open"+R.id.mode_interview),main.copy(first="Status"),sync,tools)
                row.forEachIndexed{j,a->
                    mid(a.first,72+118*j,131+i*112,104,16,if((i==0 && j<2)||(i==1 && j==3))black else white)
                }
                taps(i+1,*row)
            }
            tag("$info free   /   Battery $detail",50,301,423,black)
            taps(3,main)
        }
        25->{
            top()
            val chunks=summary.split(" · ","\n")
            tag(chunks.first(),295,31,181,gold)
            val estimate=chunks.getOrElse(1){summary}.takeUnless{it=="Estimated recording time"}?:chunks.getOrNull(2).orEmpty()
            text(estimate,20,108,458,if(estimate.length>15)29 else 58,white,true)
            repeat(66){i->rect(21+7*i,168,5,41,if(i*100<66*free)gold else 0xff394044.toInt(),2)}
            tag("$info free",24,232,218)
            tag("$free% available",290,232,186)
            taps(1,main);taps(2,main)
            text(summary.substringAfter("\n",status.thermal),22,278,436,17,black,true)
            choices(3,313,List(3){black},"Run sheet" to item(0).second,main.copy(first="Details"),sync)
        }
        26->{
            top();mid(hm,413,32,122,18)
            val fields=summary.split(" · ","\n")
            val readiness=Regex("""Ready (\d+)%""").find(summary)?.groupValues?.get(1)?.toIntOrNull()
            ring(132,163,100,readiness?:0,green)
            mid(readiness?.let{"$it%"}?:"—",132,154,158,44)
            val shown=(fields+listOf("Power · "+status.power,"Storage · "+status.space,status.thermal)).distinct().take(6)
            shown.forEachIndexed{i,s->
                rect(267,79+34*i,8,8,if(i==0)gold else gray,4)
                text(s,289,84+34*i,194,18)
            }
            taps(1,main,item(0))
            text("Camera health",29,335,379,23,black,true)
            text(status.thermal+"   /   "+status.space,29,364,369,17,black)
            mid("›",449,345,55,38,black)
            taps(2,item(0))
        }
        27->{
            top()
            tag("Next shot   /   "+store.progress(c)+"%",22,41,298,black)
            mid(hm,426,41,108,17,black)
            tag("Eye line",267,108,141,black)
            mid("Framing",410,235,107,15)
            taps(1,main)
            tag(selected?.title?:"Shot list",20,297,467,black)
            lines(summary,20,328,459,2,21,black)
            taps(2,main)
            val shots=pages.keys.filter{it.startsWith("shot.")}
            fun step(by:Int)=if(shots.size>1)link(shots[Math.floorMod(shots.indexOf(active)+by,shots.size)]) else main
            val action=if(active.startsWith("shot."))selected?.target else null
            val label=if(action==null)"Shot planner" else selected?.label.orEmpty()
            mid(label,208,409,167,18,black);mid("Edit",388,409,64,16)
            taps(3,step(-1),label to (action?:item(0).second),item(0),step(1))
        }
    }
}
