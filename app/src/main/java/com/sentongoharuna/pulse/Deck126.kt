package com.sentongoharuna.pulse

import android.app.ActivityManager
import android.graphics.*
import android.os.StatFs
import java.util.*
import kotlin.math.*

internal fun Face126.deckFace(k:Int,mode:Int,skin:Skin104,zone:String,link:Link104,photos:Map<Int,Bitmap>){
    val mark=if(k==7)Mark107.STACK else Orbit107.deck[mode]
    start(Ids126.names[number-1],mark,if(k==7)Deck104.titles[mode] else link.route,if(link.status=="Online")green else gray)
    fun change(cmd:String)=Deck104.button(c,id,k,cmd)
    val next=change("next")
    val now=System.currentTimeMillis()
    val stamp=Journal111.stamp(now,"EEE, d MMM")
    fun show(i:Int,band:Int){
        val e=part(i)
        if(e!=null)row(band,e.body,e.detail,go("row$i"))
        else row(band,"Widget settings","Choose content and privacy",go("layout"),gray)
    }
    when(mode){
        0->{
            val count=(0..3).count{part(it)!=null}.coerceAtLeast(1)
            val w=520/count
            val cards=Array(count){i->
                val l=i*w+if(i==0)18 else 5
                val width=w-if(i==0 || i==count-1)23 else 10
                rect(l,70,width,231)
                val b=photos[i]
                if(b!=null)art(b,l+(width-88)/2,89,88,88)
                else icon(Mark107.CONTACT,l+(width-78)/2,94,78)
                val item=part(i)
                text(item?.body?:"Contacts",l+5,205,width-10,20,white,true,true)
                text(item?.detail.orEmpty(),l+5,237,width-10,16,gray,false,true)
                text("Details  ›",l+5,273,width-10,17,accent,true,true)
                item?.body.orEmpty() to go("row$i")
            }
            for(i in 1..4)taps(i,*cards)
            row(5,"Contact actions","Call, message and video options",go(pages.keys.firstOrNull{it.startsWith("person") || it.startsWith("du0")}?: "row0"))
        }
        1->{
            val first=pages["thread0"]
            buttons(1,0,"Inbox" to go("row0"),"Privacy" to go("shield"),"Refresh" to refresh)
            for(i in 0..3){
                val thread=pages["thread$i"]
                val name=thread?.title?:part(i)?.body
                if(name==null){
                    if(i==1)row(i+2,"Messages hidden or unavailable","Check your privacy settings",go("shield"))
                    continue
                }
                val y=128+64*i
                photos[i]?.let{art(it,21,y+5,52,52)}?:icon(Mark107.CHAT,24,y+9,46)
                text(name,85,y+20,310,21,white,true)
                val sub=thread?.detail?:part(i)?.detail.orEmpty()
                text(sub,85,y+45,310,16,gray)
                text(if(thread!=null)"Reply" else "›",410,y+31,80,17,accent,true,true)
                val read=go(if(thread!=null)"thread$i" else "row$i")
                taps(i+2,name to read,sub to read,"Details" to read,(thread?.label?:"More") to (thread?.target?:read))
            }
            if(first!=null && k!=7){
                foot(1,"‹ Prev" to change("prev"),"Quick reply" to (first.target?:go("thread0")),"Next ›" to next)
                return
            }
        }
        2->{
            val here=TimeZone.getDefault().id
            val label=Clock112.labels[Deck104.prefs(c).getInt("clock112.$id",0).coerceIn(0,2)]
            row(1,stamp,"$label · Tap to change format",op("clock112"))
            for((i,z)in listOf(here,zone).withIndex()){
                val y=128+i*64
                text(z.substringAfterLast('/').replace('_',' '),283,y+30,201,24,if(i==0)white else accent,true)
                taps(2+i,"Time · $z" to op("clock112"),"Next zone" to if(k==7)change("more") else next)
                clock(i+2,z)
            }
            if(skin.city==0)row(4,Journal111.stamp(now,"EEEE, d MMMM yyyy"),"Calendar  ·  View date",go("row2")) else show(1,4)
            row(5,part(3)?.body?:Instruments104.daylight(zone),"Tap to mark milliseconds",op("stamp112"))
            if(k!=7){
                foot(1,"Zone  ›" to next,"Mark ms" to op("stamp112"),"Format" to op("clock112"))
                return
            }
        }
        3->{
            val d=SignalLights.read(c)
            metrics(1,"Battery" to d.power,"Free" to d.space,"Thermal" to d.thermal)
            for(i in 0..3)show(i,i+2)
        }
        4->{
            val desk=DevelopUgandaV269StoryDeskStore
            val n=desk.progress(c)
            metrics(1,"Shots" to "${desk.SHOTS.count{desk.isShotDone(c,it)}} / ${desk.SHOTS.size}","Clips" to desk.clipCount(c).toString(),"Selected" to desk.bestCount(c).toString())
            bar(24,145,473,n)
            text("$n% complete",24,177,465,18,accent,true)
            for(i in 0..2){
                if(part(i)!=null)show(i,i+3) else if(i==2)row(5,"Shoot controls","Plan and capture",more)
            }
            touch(1,"Production log",go("row0"));touch(2,"Production progress",go("row1"))
        }
        5->{
            val d=SignalLights.read(c)
            val disk=StatFs(c.filesDir.absolutePath)
            val used=100-(disk.availableBytes*100/disk.totalBytes.coerceAtLeast(1)).toInt()
            for((i,n) in listOf(d.percent?:-1,used).withIndex()){
                val x=139+i*241
                val color=if(i==0)green else gold
                rect(x-112,66,225,177)
                g.save()
                repeat(51){j->
                    p.strokeWidth=if(j%5==0)3f else 1.5f
                    p.color=if(j*2<=n)color else 0x44ffffff
                    g.save();g.rotate(-100f+4*j,x.toFloat(),172f)
                    g.drawLine(x.toFloat(),82f,x.toFloat(),if(j%5==0)98f else 90f,p);g.restore()
                }
                if(n>=0){
                    g.rotate(-100f+2*n,x.toFloat(),172f)
                    p.color=color;p.strokeWidth=3f;g.drawLine(x.toFloat(),172f,x.toFloat(),104f,p)
                }
                g.restore();rect(x-6,166,12,12,color,6)
                text((if(i==0)"Battery" else "Storage")+"   "+if(n<0)"—" else "$n%",x-100,213,200,21,color,true,true)
            }
            for(j in 1..3)taps(j,"Battery" to go("row1"),"Storage" to go("row2"))
            val mem=ActivityManager.MemoryInfo()
            c.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
            metrics(4,"Free RAM" to "%.1f GB".format(Locale.US,mem.availMem/1e9),"Free disk" to d.space,"Heat" to d.thermal)
            row(5,Dials111.battery(c),"Process · "+Dials111.load(),go("row0"))
        }
        6->{
            tag(stamp,24,86,471)
            text(part(0)?.body.orEmpty(),24,116,475,25,white,true)
            touch(1,"Weather information",go("row0"))
            val week=Calendar.getInstance()
            val today=week.get(Calendar.DAY_OF_WEEK)
            week.add(Calendar.DATE,-Math.floorMod(today-2,7))
            for(j in 0..6){
                val x=22+j*69
                val selected=week.get(Calendar.DAY_OF_WEEK)==today
                rect(x,140,60,92,if(selected)gold else 0x10ffffff,13)
                val col=if(selected)black else if(j>4)gold else white
                text(Journal111.stamp(week.timeInMillis,"EEE"),x,164,60,17,col,false,true)
                text(week.get(Calendar.DATE).toString(),x,203,60,24,col,true,true)
                week.add(Calendar.DATE,1)
            }
            for(i in 2..3)touch(i,stamp,go("row0"))
            show(1,4);show(2,5)
        }
        11->{
            val history=if(id>0)Dials111.history() else emptyList()
            val last=history.lastOrNull()
            metrics(1,"↓ Download" to (last?.let{Link104.volume(it[0])+"/s"}?:link.down),
                "↑ Upload" to (last?.let{Link104.volume(it[1])+"/s"}?:link.up))
            if(history.size>=2)art(Dials111.graph(history),20,135,480,113)
            else{
                rect(20,132,480,117)
                icon(Mark107.WIFI,34,152,72,accent)
                text(link.signal,120,165,360,22,white,true)
                text("Link estimates · tap for live traffic",120,206,360,18,gray)
            }
            for(i in 1..3)touch(i,"Network and live measurements",go("network"))
            row(4,link.status+"   ·   "+link.billing,link.policy,go("network"))
            show(0,5)
        }
    }
    if(k==7)foot(1,"‹ Prev" to change("prev"),"More" to change("more"),"Next ›" to next)
    else foot(1,"‹ Prev" to change("prev"),"Refresh" to refresh,"Next ›" to next)
}

internal fun Face126.productionFace(summary:String,info:String,detail:String){
    val status=SignalLights.read(c)
    val mark=when(number){
        21->Mark107.MONITOR;22->Mark107.SLATE;23->Mark107.PHOTO;24->Mark107.CAMERA
        25->Mark107.DISK;26->Mark107.READY;else->Mark107.TARGET
    }
    start(Ids126.names[number-1],mark,Journal111.stamp(System.currentTimeMillis(),"HH:mm"),accent)
    val items=pages.filterKeys{it.startsWith("open") || it.startsWith("quick") || it.startsWith("mode") || it.startsWith("field") || it.startsWith("photo") || it.startsWith("shot.")}.toList()
    val first=if("summary" in pages)"summary" else items.firstOrNull()?.first.orEmpty()
    val store=DevelopUgandaV269StoryDeskStore
    val active=if(number==27 && id>0 && store.shotListEnabled(c))"shot."+store.activeShot(c) else first
    val selected=pages[active]?:pages[first]
    if(number==24){
        for(i in 0..1){
            val group=items.drop(3*i).take(3)
            if(group.isEmpty())break
            val width=520/group.size
            val buttons=group.mapIndexed{j,(key,s)->
                val x=j*width+11;val y=71+i*128
                rect(x,y,width-22,115,if(i+j==0)accent else 0x14ffffff)
                val tint=if(i+j==0)black else white
                icon(listOf(Mark107.CAMERA,Mark107.VIDEO,Mark107.MEDIA,Mark107.PULSE,Mark107.CHAT,Mark107.PHOTO)[3*i+j],j*width+width/2-21,y+14,42,if(tint==black)black else accent)
                text(s.body,x+6,y+84,width-34,19,tint,true,true)
                s.body to go(key)
            }.toTypedArray()
            for(z in 0..1)taps(1+i*2+z,*buttons)
        }
        metrics(5,"Storage" to info,"Battery" to detail,"Thermal" to status.thermal)
    }else{
        val disk=c.filesDir
        val percent=when(number){
            27->store.progress(c)
            25->(100*disk.usableSpace/disk.totalSpace.coerceAtLeast(1)).toInt()
            else->status.percent?:-1
        }
        rect(18,67,484,179)
        if(percent>=0){
            ring(104,153,62,percent)
            text("$percent%",40,143,128,29,white,true,true)
            text(when(number){25->"FREE";27->"SHOT LIST";else->"BATTERY"},40,177,128,15,gray,true,true)
        }else icon(mark,58,108,88)
        lines(summary.ifBlank{selected?.body?:status.thermal},193,107,295,4,21)
        for(i in 1..3)touch(i,summary,go(active))
        metrics(4,"Free disk" to status.space,"Battery" to status.power,"Thermal" to status.thermal)
        val row=when(number){
            27->selected?.detail
            22->"$info  ·  $detail"
            21->"$info  ·  $detail"
            else->selected?.body
        }
        val tools=items.filter{it.first.startsWith("quick") || number in 21..23}
            .distinctBy{it.second.body}.take(3)
        if(tools.size>1 && number!=27){
            buttons(5,-1,*tools.map{(code,item)->item.body to go(code)}.toTypedArray())
        }else row(5,row.orEmpty().ifBlank{"Details"},selected?.label.orEmpty(),go(active))
    }
    val action=if(number==27 && active.startsWith("shot."))selected?.target else null
    foot(1,"Refresh" to refresh,(if(action!=null)selected?.label.orEmpty() else "Details") to (action?:go(active)),"Controls" to more)
}
