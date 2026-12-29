package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.graphics.*
import kotlin.math.*

/** Report selection, cache age and visible rows come from the same filter as the reader. */
internal fun Face126.newsFace(name:String,state:String,story:String,fetch:String,area:String,
    data:List<Bulletin103>,filtered:List<Pair<News103,Bulletin103>>,ix:Int,source:Bulletin103?,news:News103?,
    watching:Boolean,radar:Boolean,command:(String)->PendingIntent){
    val now=System.currentTimeMillis()
    val report=go("report")
    val sources=go("sources")
    val points=filtered.map{it.first}
    val count=if(number==3 || number==11)data.size else points.size
    val page=if(count>0)"${ix+1} / $count" else "No data"
    val usable=data.count{!it.failed && it.at>0}
    start(name,Orbit107.world[number-2],state,when(state){
        "ALERT"->0xffab1030.toInt()
        "SAVED","SYNC"->gold
        "NO FEED"->gray
        else->if(usable>0)green else gray
    })
    taps(0,"Region · $area" to go("region"),"Controls" to more)
    fun details(){
        row(4,fetch,if(news==null)"$usable of ${data.size} sources responding" else Atlas110.category(news)+"   ·   "+Tracks115.clock(news,now),sources)
        row(5,pages["article0"]?.body?:pages["summary"]?.body?:"$area · Source status",
            if(pages.containsKey("article0"))"Another report" else "$usable of ${data.size} available",go(when{
                "article0" in pages->"article0";"summary" in pages->"summary";else->"sources"}))
    }
    when{
        number==3 || number==11->{
            metrics(1,"Feeds" to "$usable / ${data.size}","Saved reports" to data.sumOf{it.records.size}.toString(),"Failed" to data.count{it.failed}.toString())
            touch(1,"View sources",sources)
            if(number==3){
                for(i in 0 until min(4,data.size)){
                    val j=(ix+i)%data.size
                    val d=data[j]
                    val x=20+i%2*245;val y=130+i/2*124
                    val tint=listOf(cyan,green,violet,gold)[i]
                    rect(x,y,235,114)
                    tag(d.source,x+13,y+19,208)
                    text(if(d.at>0)d.records.size.toString() else "—",x+13,y+55,72,36,tint,true)
                    text(Atlas110.status(d,now),x+90,y+55,134,17)
                    val maxCount=data.maxOf{it.records.size}.coerceAtLeast(1)
                    bar(x+14,y+85,207,d.records.size*100/maxCount,tint)
                }
                if(data.isNotEmpty())for(i in 0..3){
                    fun entry(j:Int):Pair<String,PendingIntent>{
                        val k=(ix+j)%data.size
                        return if(j<data.size)data[k].source to go("feed$k") else "Sources" to sources
                    }
                    taps(2+i,entry(i/2*2),entry(i/2*2+1))
                }
            }else for(i in 0 until min(4,data.size)){
                val j=(ix+i)%data.size;val d=data[j]
                row(i+2,d.source,Atlas110.status(d,now)+"  ·  ${d.records.size} saved  ·  "+if(d.at==0L)"No check yet" else Readings104.age(d.at,now),
                    go("feed$j"),if(d.failed)red else if(d.at>0)green else gray)
            }
            if(data.isEmpty())row(3,"No sources selected","Review the widget settings",go("layout"))
        }
        number==6 && radar->{
            val sea=source?.source==WorldFeeds103.AIS
            val src=if(sea)WorldFeeds103.AIS else WorldFeeds103.AIR
            val fixes=filtered.filter{it.second.source==src}.map{it.first}
            val selected=news?.takeIf{it in fixes}
            val window=if(sea)Tracks115.sea else Tracks115.air
            buttons(1,if(watching)1 else 0,"Radar key" to go("map"),(if(watching)"Stop watch" else "Watch 10m") to command(if(watching)"endwatch" else "watch"),"Coverage" to go("coverage"))
            val x=143f;val y=253f
            p.color=0xff032433.toInt();g.drawCircle(x,y,117f,p)
            p.style=Paint.Style.STROKE;p.strokeWidth=1.5f
            for(i in 1..4){p.color=dim(cyan,if(i==4)210 else 105);g.drawCircle(x,y,i*28f,p)}
            g.save()
            repeat(120){i->
                p.color=dim(cyan,150)
                g.drawLine(x,y-113,x,y-if(i%5==0)124 else 118,p);g.rotate(3f,x,y)
            }
            g.restore();p.style=Paint.Style.FILL
            selected?.course?.let{p.color=dim(cyan,58);g.drawArc(x-110,y-110,x+110,y+110,it.toFloat()-145,55f,true,p)}
            val path=androidx.core.graphics.PathParser.createPathFromPathData(Mark107.PLANE.line)!!
            for(fix in fixes.sortedBy{it==selected}){
                val pt=window.xy(fix)?:continue
                if(hypot(pt.first,pt.second)>1)continue
                val px=x+110*pt.first.toFloat();val py=y+110*pt.second.toFloat()
                p.color=if(fix==selected)gold else white
                if(fix.course==null || sea)g.drawCircle(px,py,4.5f,p)
                else{
                    g.save();g.translate(px,py);g.rotate(fix.course.toFloat());g.translate(-12f,-12f)
                    g.drawPath(path,p);g.restore()
                }
            }
            tag(src,284,151,212,cyan)
            lines(news?.title?:story,284,191,215,4,21)
            text(Tracks115.clock(news,now),284,324,215,17,gray)
            tag("N ↑  ${window.radiusKm} KM",284,357,209,cyan)
            for(i in 2..5)taps(i,"Expand radar" to command("expand"),story to report)
        }
        number in listOf(9,10,14)->{
            val center=(news?.lon?:30.0).toInt()
            g.save();g.translate(125f,167f);g.scale(.48f,.48f);g.translate(-360f,-330f)
            Planet125.globe(c,center,filtered.take(100).map{Entry125(it.first,it.second.source,it.second.at,it.second.failed)},g)
            g.restore()
            tag(if(number==10)"ISS  /  $area" else area,248,86,246,accent)
            if(number==10){
                lines(pages["pass"]?.body?:story,248,126,250,3,20)
                text("Pass estimate  ›",248,229,245,18,accent)
            }else{
                text(points.size.toString(),248,142,240,46,white,true)
                text("Matching reports",248,185,240,19)
                text("$usable / ${data.size} sources",248,225,236,18,accent)
            }
            for(i in 1..3)taps(i,"Map" to go("map"),if(number==10)"Orbit" to go("pass") else "Sources" to sources)
            lines(story,23,286,470,2)
            touch(4,story,report)
            row(5,fetch,if(number==14)"Air, sea and satellite coverage" else "Source status  ·  $page",if(number==14)go("coverage") else sources)
        }
        number==13 || number==8 || number==12->{
            metrics(1,"Area" to area,"Sources" to "$usable / ${data.size}","Reports" to points.size.toString())
            touch(1,"Change region",go("region"))
            row(2,news?.title?:story,fetch,report)
            for(i in 1..3){
                val entry=pages["article${i-1}"]
                if(entry!=null)row(i+2,entry.body,entry.title+"   ·   "+entry.detail,go("article${i-1}"))
                else if(i<=data.size){
                    val f=data[i-1]
                    row(i+2,f.source,Atlas110.status(f,now)+"   ·   ${f.records.size} reports",go("feed${i-1}"),gray)
                }else when(i){
                    1->row(3,"Source status","$usable of ${data.size} feeds available",sources)
                    2->row(4,"Region",area,go("region"))
                    else->row(5,"Check for updates",fetch,command("refresh"))
                }
            }
        }
        else->{
            rect(19,65,482,183,dim(accent,22),18)
            tag((source?.source?:area)+"    /    "+page,36,94,438,accent)
            lines(story,36,135,444,3,24)
            text(if(news?.lat!=null)"Location  ·  ${news.lat}°, ${news.lon}°" else "View report  ›",36,227,440,16,gray)
            for(i in 1..3)touch(i,story,report)
            details()
        }
    }
    foot(1,"‹ Prev" to command("prev"),(if(number==11)"Sources" else "Details") to (if(number==11)sources else report),"Refresh" to command("refresh"),"Next ›" to command("next"))
}
