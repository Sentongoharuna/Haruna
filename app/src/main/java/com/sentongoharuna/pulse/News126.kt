package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.graphics.*
import kotlin.math.*

/** Report selection, cache age and visible rows come from the same filter as the reader. */
internal fun Face126.newsFace(name:String,state:String,story:String,fetch:String,area:String,
    data:List<Bulletin103>,filtered:List<Pair<News103,Bulletin103>>,ix:Int,source:Bulletin103?,news:News103?,
    watching:Boolean,radar:Boolean,orbit:Atlas110.Orbit?,command:(String)->PendingIntent){
    val report=go("report")
    val sources=go("sources")
    val previous="Previous" to command("prev")
    val next="Next" to command("next")
    val update="Refresh" to command("refresh")
    val points=filtered.map{it.first}
    val count=if(number==3 || number==11)data.size else points.size
    val page=if(count>0)"${ix+1} / $count" else "No data"
    val good=data.count{!it.failed && it.at>0}
    val src=source?.source?:"Sources"
    val headline=news?.title?:story.ifBlank{"Refresh to load reports"}
    val sub=if(id<0)"Preview   /   $area" else fetch
    val title=story to report
    val feeds="Sources" to sources
    val region=link("region",area)
    val map=if("explore1076" in pages)"Explore map" to op("go",Map1076.PAGE) else link("map","Map")
    val another=pages["article0"]?.body?:sub
    fun chart(x:Int,y:Int,w:Int,h:Int)=art(Atlas110.chart(c,points,news,WorldFeeds103.regions.indexOf(area).coerceAtLeast(0),orbit,time,if(number==10)false else WorldFeeds103.prefs(c).getBoolean("map110$id",number==4)),x,y,w,h)
    fun dot(x:Int,y:Int,col:Int){rect(x-4,y-4,8,8,col,4)}
    fun meter(d:Bulletin103?,x:Int,y:Int,width:Int,tint:Int){
        val bins=IntArray(24)
        d?.records?.forEach{if(it.published in (time-86399999)..time)bins[23-((time-it.published)/3600000).toInt()]++}
        val max=bins.maxOrNull()?.coerceAtLeast(1)?:1
        bins.forEachIndexed{i,n->
            val h=if(n==0)4 else 6+15*n/max
            rect(x+width*i/24,y-h,width/24-2,h,if(n>0)tint else dim(tint,69),2)
        }
    }
    taps(0,update,tools)
    when(number){
        2->{
            mid(hm,415,31,115,19)
            val mag=Regex("""\bM\s*(\d+(?:\.\d+)?)""",RegexOption.IGNORE_CASE).find(headline)?.groupValues?.get(1)
            text(mag?:state,21,115,182,if(mag!=null)96 else 39,black,true)
            if(mag==null)rect(202,116,53,31,0xffff562e.toInt(),3)
            meter(source,265,146,200,black)
            text(headline,24,205,453,26,black,true)
            tag(sub,25,238,450,black)
            text("$src  ·  $page",46,291,415,19)
            mid("Next report",389,340,155,17)
            touch(1,headline,report);touch(2,headline,report);touch(3,sub,sources);taps(4,map,next)
        }
        3->{
            text("$area  /  $hm",301,32,180,17)
            val shades=listOf(gold,cyan,violet,red)
            val hits=(0..3).map{i->
                val j=(ix+i)%data.size.coerceAtLeast(1)
                val d=data.getOrNull(j)
                val x=133+i%2*234;val y=156+i/2*178
                val color=shades[i]
                ring(x,y,78,if((d?.at?:0L)>0)100*d!!.records.size/(data.maxOf{it.records.size}.coerceAtLeast(1)) else 0,color)
                mid(if(d==null || d.at==0L)"—" else d.records.size.toString(),x,y,117,43)
                mid(d?.source?:"No feed",x,y+36,133,16)
                mid(d?.let{Atlas110.status(it,time)}?:"Configure",x,y+56,105,13,color)
                link("feed$j",d?.source?:"Controls")
            }
            taps(1,hits[0],hits[1]);taps(2,hits[2],hits[3])
            choices(3,463,listOf(black,white,white,white),update,previous,next,feeds)
        }
        4->{
            rect(16,14,211,44,black);mid(area,121,36,191,18)
            rect(322,14,160,44,black);mid("Illustration",402,36,144,16)
            icon(Mark107.TARGET,28,304,49,white)
            lines(headline,89,310,384,2,23)
            text(sub,55,410,265,17)
            mid("Next",422,411,91,18,black)
            touch(1,"Map · $area",map.second);touch(2,headline,report);taps(3,feeds,next)
        }
        5->{
            mid(hm,418,40,115,22)
            mid("ART",57,110,52,15)
            tag(src,230,103,250,black)
            lines(headline,229,137,252,3,26,black)
            text(sub,231,252,243,16,black)
            text(another,55,304,385,19,black)
            text(page,22,358,82,18,black,true)
            repeat(9){j->rect(109+j*41,354,34,6,if(count>0 && j==ix%9)red else 0x30000000,2)}
            mid("Next",353,397,104,18,black)
            rect(437,376,44,44,black,23);mid("›",459,396,40,30)
            touch(1,headline,report);touch(2,another,go("article0"));taps(3,feeds)
            taps(4,previous,title,next,next)
        }
        6->{
            val sea=source?.source==WorldFeeds103.AIS
            val window=if(sea)Tracks115.sea else Tracks115.air
            val feed=if(sea)WorldFeeds103.AIS else WorldFeeds103.AIR
            val fixes=filtered.filter{it.second.source==feed}.map{it.first}
            val selected=news?.takeIf{it in fixes}
            val path=androidx.core.graphics.PathParser.createPathFromPathData(Mark107.PLANE.line)!!
            for(fix in fixes.sortedBy{it==selected}){
                val pt=window.xy(fix)?:continue
                if(hypot(pt.first,pt.second)>1)continue
                val x=156+133*pt.first.toFloat();val y=209+133*pt.second.toFloat()
                p.color=if(fix==selected)gold else white
                if(fix.course==null || sea)g.drawCircle(x,y,4.5f,p)
                else{g.save();g.translate(x,y);g.rotate(fix.course.toFloat());g.translate(-12f,-12f);g.drawPath(path,p);g.restore()}
            }
            tag(if(id<0)"Demo / ${fixes.size} fixes" else "$feed / ${fixes.size} fixes",239,31,240,cyan)
            val a=headline.split(" · ")
            listOf(src,a.getOrNull(1)?:"Position",a.getOrNull(2)?:"Radius",a.getOrNull(3)?:"Bearing").forEachIndexed{i,label->
                text(listOf("Source","Status","Altitude / fix","Speed / track")[i],320,94+i*63,163,15,cyan)
                text(if(i==0)a.first() else label,320,121+i*63,164,23,white,true)
            }
            text(Tracks115.clock(news,time),321,341,164,16,cyan)
            text(headline,28,393,448,21,black,true)
            text(if(selected!=null)"${selected.lat}°, ${selected.lon}°   ·   ${selected.course?.toInt()?.toString()?:"—"}°" else sub,28,439,446,18,black)
            val watch=if(watching)"Stop watch" else "Watch 10m"
            mid(if(radar)watch else "Coverage",111,498,183,20,black)
            mid("Radar",311,498,78,17)
            taps(1,"Enlarge radar" to command("expand"),title);touch(2,sub,go("coverage"))
            taps(3,if(radar)watch to command(if(watching)"endwatch" else "watch") else link("coverage"),map,previous,next)
        }
        7->{
            tag("$area / $hm",295,31,177)
            chart(23,65,454,199)
            tag(sub,34,275,430,cyan)
            text(headline,21,319,452,27,white,true)
            text(another,22,356,449,18,gray)
            text("$src   /   $page",24,417,278,19,black,true)
            mid("Next",411,416,95,18)
            taps(1,map);taps(2,title);taps(3,feeds,next)
        }
        8->{
            tag(state,364,29,107,black)
            text(src,37,96,186,28,white,true)
            lines(headline,240,81,226,2,19)
            tag(sub,24,212,295,black)
            text(page,25,242,260,21,black,true)
            mid("Next",395,260,70,16)
            taps(1,title);taps(2,feeds,next)
            listOf("‹","Open","›").forEachIndexed{i,label->rect(23+101*i,273,92,44,black,11);mid(label,69+101*i,295,85,21)}
            taps(3,previous,title,next,next)
        }
        9->{
            text("$count",22,96,228,65,white,true)
            text("Reports in view",23,147,249,22)
            rect(21,175,162,37,gold,14);mid("$good / ${data.size} feeds",102,193,152,17,black)
            text(sub,22,273,448,17)
            data.take(4).forEachIndexed{j,d->
                text(d.source,22+j*117,325,107,16)
                text(d.records.size.toString(),22+j*117,361,109,28,white,true)
            }
            touch(1,headline,report);taps(2,feeds);taps(3,*Array(4){link("feed$it")});taps(4,title,region,feeds)
        }
        10->{
            tag(src,327,30,155)
            text(if(news!=null)Tracks115.clock(news,time) else state,21,88,418,42,white,true)
            chart(30,150,440,186)
            tag(sub,21,352,461,white)
            lines(headline,21,406,270,2,22)
            mid("Passes",398,432,136,18,black)
            taps(1,title);taps(2,map);taps(3,title,link("pass"))
        }
        11->{
            mid("$good of ${data.size}",420,40,103,18,gold)
            mid("Reports / 24 h",257,80,191,14,black)
            taps(1,feeds)
            repeat(7){i->
                val j=(ix+i)%data.size.coerceAtLeast(1)
                val d=if(i<data.size)data[j] else null
                val y=105+i*33
                if(d!=null){
                    text(d.source,23,y,131,17,black,true);meter(d,162,y+10,189,if(d.failed)red else 0xff008967.toInt())
                    mid(if(d.at>0)Readings104.age(d.at,time) else "—",417,y,114,16,black)
                }else rect(24,y,448,1,0x14000000)
                taps(i+2,if(d!=null)link("feed$j") else feeds)
            }
            text(sub,22,365,305,18);taps(9,next,update)
        }
        12->{
            tag("$area  /  $hm",286,32,194)
            mid("Cover art",95,94,105,15)
            rect(24,188,448,131,0x99000000.toInt(),17)
            lines(headline,37,216,416,3,31)
            text(src,20,374,371,25,black,true)
            text(sub,20,406,370,17,black)
            mid("›",447,399,54,33)
            mid(page,250,464,210,17,black)
            taps(1,title,feeds);taps(2,feeds,title);taps(3,previous,title,next)
        }
        13->{
            tag("$area  /  $hm",20,27,274,black)
            text(src,17,78,406,42,black,true)
            text("Illustration   /   $page",20,310,257,16,black)
            lines(headline,19,340,258,3,22,black)
            taps(1,region)
            repeat(3){j->
                val row=pages["article$j"]
                tag(row?.title?:"Sources",305,144+94*j,171,black)
                lines(row?.body?:if(j==0)sub else "View feed status",305,168+94*j,173,2,16,black)
                taps(j+2,title,if(row!=null)link("article$j") else feeds)
            }
            mid("Feeds",354,456,116,17);taps(5,previous,title,feeds,next)
        }
        else->{
            tag(area,291,30,163,gold);chart(25,70,247,198)
            repeat(4){i->
                val d=data.getOrNull(i)
                text(d?.source?:"—",299,88+49*i,123,17)
                mid(d?.records?.size?.toString()?:"—",447,88+49*i,54,23,cyan)
            }
            text(headline,28,321,277,18,black,true);mid("Region",405,360,84,17)
            taps(1,map,feeds);taps(2,title,region);taps(3,map,feeds,update,region)
        }
    }
}

internal fun Monitor125.cover107():android.widget.RemoteViews{

    val feeds=this.feeds
    val rows=entries(feeds)
    val area=WorldFeeds103.regions[region]
    fun action(i:Int,name:String):Pair<String,PendingIntent>{
        val intent=android.content.Intent(c,WorldDesk125::class.java).setAction(Monitor125.ACTION)
            .setData(android.net.Uri.parse("duworld://desk/$id/$i"))
        return name to PendingIntent.getBroadcast(c,0,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    return Face126(c,id,1,4,Frame108(366,331),emptyMap()).apply{
        text("Sync    Saved    Menu",285,35,194,18,white,true)
        lines(area,22,95,267,2,51)
        mid("Region",287,213,87,16,black)
        val categories=listOf(WorldFeeds103.AIR,WorldFeeds103.AIS,WorldFeeds103.QUAKE)
        categories.forEachIndexed{i,source->
            val f=feeds.find{it.source==source}
            text(if(f==null || f.at==0L)"—" else f.records.count{i!=2 || it.level>0}.toString(),25+127*i,294,109,43,white,true)
        }
        val latest=rows.firstOrNull()
        text(latest?.n?.title?:"Refresh World Monitor",81,388,349,23,black,true)
        text(latest?.let{it.source+"   /   "+Readings104.age(it.at,time)}?:"Aircraft · marine · global feeds",81,416,360,17,black)
        taps(0,action(13,"Refresh"),action(18,"Saved"),action(17,"Menu"))
        taps(1,action(19,"Region · $area"),action(14,"Maps"))
        taps(2,action(8,"Aircraft"),action(9,"Vessels"),action(11,"Alerts"),action(14,"Globe"))
        taps(3,action(21,"Open latest report"))
    }.result()
}
