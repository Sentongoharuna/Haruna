package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.*
import android.graphics.*
import android.net.Uri
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

/** Orthographic projection from the offline Natural Earth land geometry used in DU's maps. */
internal object Planet125 {
    @Volatile private var texture:Bitmap?=null
    private fun earth(c:Context)=texture?:Bitmap.createBitmap(1080,540,Bitmap.Config.ARGB_8888).apply{
        val canvas=Canvas(this)
        canvas.translate(540f,270f);canvas.scale(3f,-3f)
        canvas.drawPath(Atlas110.land(c),Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE})
        texture=this
    }
    fun globe(c:Context,center:Int,rows:List<Entry125>,canvas:Canvas){
        val earth=earth(c)
        val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        val x=360f;val y=330f;val radius=194f
        ink.shader=RadialGradient(x-86,y-84,330f,0xff166089.toInt(),0xff020e1b.toInt(),Shader.TileMode.CLAMP)
        canvas.drawCircle(x,y,radius,ink)
        ink.shader=null
        for(lat in -88..88 step 2){
            val a=Math.toRadians(lat.toDouble())
            val width=cos(a)
            val py=y-radius*sin(a).toFloat()
            for(lon in -89..89 step 2){
                val b=Math.toRadians(lon.toDouble())
                val px=x+radius*(width*sin(b)).toFloat()
                val land=Color.alpha(earth.getPixel(Math.floorMod(lon+center+180,360)*3,(90-lat)*3))>100
                val light=(.55+.45*max(0.0,width*cos(b+.4))).toFloat()
                ink.color=if(land)Color.rgb((36*light).toInt(),(211*light).toInt(),(237*light).toInt()) else 0x444dadd9
                canvas.drawCircle(px,py,if(land)2.65f else 1.05f,ink)
            }
        }
        ink.style=Paint.Style.STROKE
        for(n in 1..3){
            ink.color=0x6039bbcd;ink.strokeWidth=1.2f
            canvas.drawOval(x-radius*n/4,y-radius,x+radius*n/4,y+radius,ink)
        }
        for(i in -3..3){
            val dy=radius*i/4;val dx=sqrt(radius*radius-dy*dy)
            canvas.drawLine(x-dx,y+dy,x+dx,y+dy,ink)
        }
        ink.color=0xff42cce5.toInt();ink.strokeWidth=2f
        canvas.drawCircle(x,y,radius,ink)
        canvas.save()
        repeat(120){i->
            ink.color=if(i%10==0)Color.WHITE else 0x9945c7d9.toInt()
            canvas.drawLine(x,y-201,x,y-if(i%10==0)214 else 207,ink)
            canvas.rotate(3f,x,y)
        }
        canvas.restore()
        ink.style=Paint.Style.FILL
        for(r in rows){
            val lat=r.n.lat?:continue
            val lon=r.n.lon?:continue
            val a=Math.toRadians(lat);val b=Math.toRadians(lon-center)
            if(cos(b)<=0 || lat !in -90.0..90.0 || lon !in -180.0..180.0)continue
            val px=x+(radius*cos(a)*sin(b)).toFloat();val py=y-(radius*sin(a)).toFloat()
            ink.color=0xff051c29.toInt();canvas.drawCircle(px,py,8f,ink)
            ink.color=when(r.source){
                WorldFeeds103.ISS->0xffba88ff.toInt()
                WorldFeeds103.QUAKE,WorldFeeds103.WEATHER->0xffffae1a.toInt()
                WorldFeeds103.AIS->0xff26df97.toInt()
                else->Color.WHITE
            }
            canvas.drawCircle(px,py,5.5f,ink)
        }
    }
}

internal class WorldFace125(private val d:Monitor125){
    private val image=Bitmap.createBitmap(720,992,Bitmap.Config.ARGB_8888)
    private val canvas=Canvas(image)
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val view=RemoteViews(d.c.packageName,R.layout.world125)
    private val cyan=0xff16d8ff.toInt()
    private val mint=0xff00d68b.toInt()
    private val gold=0xffffba00.toInt()
    private val dim=0xffafc6d9.toInt()
    private val white=0xfff6fbff.toInt()
    private val panel=0xff191e23.toInt()
    private val now=System.currentTimeMillis()
    private val section=d.section
    private val current=d.selected
    private val data=d.feeds
    private val items=d.entries(data)
    private val targets=Array(20){"Map mode"}
    private val date=SimpleDateFormat("dd MMM  HH:mm",Locale.US)
    private fun time(at:Long)=if(at>0)date.format(Date(at)) else "No reading"
    private fun box(x:Int,y:Int,w:Int,h:Int,color:Int,r:Float=18f){
        ink.color=color
        canvas.drawRoundRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),r,r,ink)
    }
    private fun text(t:String,x:Int,y:Int,size:Int,color:Int,width:Int,mid:Boolean=false,bold:Boolean=true){
        ink.apply{this.color=color;textSize=size.toFloat();typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign=if(mid)Paint.Align.CENTER else Paint.Align.LEFT}
        val line=t.replace('\n',' ').trim()
        if(ink.measureText(line)>width)ink.textSize=max(size*.84f,size*width/ink.measureText(line))
        val fit=ink.breakText(line,true,width.toFloat(),null)
        canvas.drawText(if(fit<line.length)line.take((fit-1).coerceAtLeast(0))+"…" else line,x.toFloat(),y.toFloat(),ink)
    }
    private fun lines(t:String,x:Int,y:Int,size:Int,color:Int,w:Int,max:Int){
        var rest=t.trim()
        repeat(max){i->
            if(rest.isEmpty())return
            ink.textSize=size.toFloat();ink.typeface=Typeface.DEFAULT_BOLD
            val n=ink.breakText(rest,true,w.toFloat(),null)
            val at=if(n==rest.length || i==max-1)rest.length else rest.take(n).lastIndexOf(' ').takeIf{it>0}?:n
            text(rest.take(at),x,y+i*(size+7),size,color,w)
            rest=rest.drop(at).trimStart()
        }
    }
    private fun header(title:String,hint:String){
        text(title,24,46,35,white,515)
        text(if(d.preview)"PREVIEW" else if(WorldAudio125.owner==d.id)WorldAudio125.status else SimpleDateFormat("HH:mm",Locale.US).format(Date(now)),620,44,26,cyan,150,true)
        val pending=now-d.p.getLong("pending",0) in 0..180000L
        text(d.p.getString("error",null)?:if(pending)"Refreshing   /   "+hint else hint,25,81,22,if(pending)gold else dim,668)
    }
    private fun footer(vararg values:String){
        for((i,t) in (values.toList()+listOf("Globe","Sections","Saved","Settings")).withIndex()){
            targets[12+i]=t
            val x=i%4*180;val y=808+92*(i/4)
            val active=i==when(section){-1->4;-2->5;-4->6;-3->7;else->-1}
            box(x+7,y+7,166,76,if(active)cyan else if(i<4)0xff183849.toInt() else panel)
            text(t,x+90,y+54,25,if(active)Color.BLACK else if(i<4)white else cyan,150,true)
        }
    }
    private fun home(){
        val count=data.count{it.at>0 && !it.failed}
        val at=data.maxOfOrNull{it.at}?:0
        header("DU   /   WORLD MONITOR",if(at>0)"$count of ${data.size} feeds   ·   Latest fetch "+time(at) else "Offline globe   /   Refresh for observations")
        if(d.map==0){
            canvas.save()
            canvas.translate(182f,316f)
            canvas.scale(.78f,.78f)
            canvas.translate(-360f,-330f)
            Planet125.globe(d.c,d.longitude,items,canvas)
            canvas.restore()
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=2f
            ink.color=cyan
            for(i in 0 until 120){
                canvas.drawLine(182f,145f,182f,if(i%5==0)157f else 150f,ink)
                canvas.rotate(3f,182f,316f)
            }
            ink.style=Paint.Style.FILL
            text("FOCUS REGION",382,171,20,dim,300)
            text(WorldFeeds103.regions[d.region],382,218,36,white,310)
            val series=listOf(WorldFeeds103.AIR,WorldFeeds103.AIS,WorldFeeds103.ISS,WorldFeeds103.QUAKE)
            for((i,key) in series.withIndex()){
                val feed=data.firstOrNull{it.source==key && it.at>0}
                val tint=listOf(cyan,mint,0xffb58bff.toInt(),gold)[i]
                val y=285+i*54
                text(listOf("Aircraft","Vessels","ISS fixes","Quakes")[i],382,y,27,tint,203)
                text(feed?.records?.size?.toString()?:"—",641,y,27,white,104,true)
            }
            text("${abs(d.longitude)}°"+(if(d.longitude>=0)" E" else " W")+"   ·   Tap for maps",182,520,21,cyan,344,true)
        }else{
            val chart=Atlas110.chart(d.c,items.map{it.n},null,d.region,null,now,d.map==2)
            canvas.drawBitmap(chart,null,Rect(14,144,706,492),null)
            text(if(d.map==1)"WORLD   /   ALL OBSERVATIONS" else "REGION   /   "+WorldFeeds103.regions[d.region],360,532,24,cyan,660,true)
        }
        val info=items.firstOrNull{it.source==WorldFeeds103.BBC}?.n?.title?:"Tap the globe for maps  ·  Sections for all sources"
        text(info,360,561,23,white,680,true)
        val labels=listOf("Aircraft","Vessels","ISS","Hazards")
        val keys=listOf(WorldFeeds103.AIR,WorldFeeds103.AIS,WorldFeeds103.ISS,WorldFeeds103.QUAKE)
        for(i in 0..3){
            val x=(i%2)*360;val y=572+(i/2)*118
            val b=data.firstOrNull{it.source==keys[i]}
            val status=if(b==null || b.at==0L)"—" else b.records.size.toString()
            val colour=listOf(white,mint,0xffbc94ff.toInt(),gold)[i]
            box(x+9,y+5,342,106,panel)
            text(labels[i],x+28,y+49,29,colour,222)
            text(status,x+297,y+49,32,white,91,true)
            val tag=listOf("E. Africa","Helsinki","Position","Quakes")[i]
            text(tag+" · "+(b?.let{Atlas110.status(it,now)}?:"Waiting"),x+28,y+85,21,dim,300)
            targets[8+i]=labels[i]+" "+status
        }
        footer("‹  West","Refresh",listOf("Map","Region","Globe")[d.map],"East  ›")
    }
    private fun menu(settings:Boolean){
        header(if(settings)"Settings" else "Monitor sections",if(settings)"Choose local coverage   ·   Tap any setting to change" else "Select a page   /   All controls stay in this widget")
        val titles=if(settings)WorldFeeds103.regions+listOf("Auto refresh","Sort order","Audio") else MonitorData125.names
        val sub=if(settings)WorldFeeds103.cities+listOf(if(d.auto)"Hourly" else "Manual",d.sortNames[d.sort],if(WorldAudio125.owner>=0)"Tap to stop" else "Stopped")
            else listOf("OpenSky · air register","AIS + maritime news","ISS + orbital data","London · TfL stills","Headlines + alerts","Global stations","Uganda · TV audio","RIPEstat · resources","NASA EPIC","USGS + NASA","Weather + news","Feed health")
        for(i in titles.indices){
            val x=i%2*360;val y=100+i/2*118
            targets[i]=titles[i]
            box(x+8,y+6,344,106,if(settings && d.region==i)0xff14505a.toInt() else panel)
            text(titles[i],x+26,y+50,28,if(settings && d.region==i)gold else white,308)
            text(sub[i],x+26,y+87,22,cyan,310)
        }
        footer("Alerts","Local","Earth","Sources")
    }
    private fun list(){
        val pages=maxOf(1,(items.size+5)/6)
        val index=Math.floorMod(d.offset,pages)
        val title=MonitorData125.names.getOrNull(section)?:"Saved snapshots"
        header(title,"${items.size} items   ·   Page ${index+1} / $pages   ·   Tap for details")
        if(android.os.Build.VERSION.SDK_INT>=31 && items.size>6){
            val rows=items.drop(index*6).take(60).map{row->
                val b=Bulletin103(row.source,emptyList(),row.at,row.failed)
                Scroll125.Entry("$section|"+row.key,row.source+" · "+Atlas110.status(b,now)+" · "+
                    time(row.n.published.takeIf{it>0}?:row.at),row.n.title)
            }
            val intent=Intent(d.c,WorldDesk125::class.java).setAction(Monitor125.ACTION)
                .setData(Uri.parse("duworld://desk/${d.id}/20"))
            view.setViewVisibility(R.id.window125,android.view.View.VISIBLE)
            Scroll125.bind(d.c,view,intent,rows)
        }else for(i in 0..5){
            val y=100+i*118
            val row=items.getOrNull(index*6+i)
            if(row==null){
                if(i==items.size-index*6){
                    if(items.isEmpty()){
                        lines(if(section==Monitor125.SAVED)"Tap Save on any report to keep a local snapshot." else "No reports available. Tap Refresh to check these feeds.",30,y+62,30,white,655,3)
                        if(section!=Monitor125.SAVED)data.take(5).forEachIndexed{j,b->
                            text(b.source+"   ·   "+Atlas110.status(b,now),30,y+190+j*66,26,cyan,650)
                        }
                    }else text("End of page   /   "+title,28,y+53,23,dim,650)
                }
                targets[i*2]="End of list";targets[i*2+1]="End of list"
                continue
            }
            val b=Bulletin103(row.source,emptyList(),row.at,row.failed)
            box(10,y+5,700,108,panel)
            text(row.source+"   /   "+Atlas110.status(b,now)+"   ·   "+time(row.n.published.takeIf{it>0}?:row.at),
                27,y+34,21,if(row.failed || row.n.level>0)gold else cyan,660)
            lines(row.n.title,27,y+68,26,white,650,2)
            targets[i*2]=row.n.title;targets[i*2+1]=row.n.title
        }
        footer("‹ Prev",if(section==-4)"Sections" else "Refresh",d.sortNames[d.sort],"Next ›")
    }
    private fun details(r:Entry125){
        val n=r.n
        val saved=d.saved.any{it.key==r.key}
        header(r.source,Atlas110.status(Bulletin103(r.source,emptyList(),r.at,r.failed),now)+"    /    Fetched "+time(r.at))
        val playing=WorldAudio125.owner==d.id && WorldAudio125.playing==r.key
        lines(n.title,25,151,32,white,666,5)
        val image=if(r.photo && d.p.getString("picture","")==n.url)
            BitmapFactory.decodeFile(MonitorData125.picture(d.c,d.id).path) else null
        val location=n.lat!=null && n.lon!=null
        if(image!=null){
            val scale=minOf(680f/image.width,360f/image.height)
            val w=(image.width*scale/2).toInt();val h=(image.height*scale/2).toInt()
            canvas.drawBitmap(image,null,Rect(360-w,515-h,360+w,515+h),null)
            text("Image downloaded   "+time(d.p.getLong("photoAt",0)),28,731,24,dim,660)
        }else if(location){
            val chart=Atlas110.chart(d.c,listOf(n),n,d.region,null,now,d.p.getBoolean("local",false))
            canvas.drawBitmap(chart,null,Rect(18,343,702,634),null)
            text(String.format(Locale.US,"%.4f°   /   %.4f°",n.lat,n.lon),26,680,29,mint,662)
            text("Observed "+time(n.published)+"   ·   Tap map for region",26,728,23,dim,662)
        }else{
            box(14,332,692,399,panel)
            text(if(r.media)"AUDIO" else "SOURCE NOTES",38,390,24,cyan,632)
            lines(when{
                r.media->if(playing)WorldAudio125.status+" · Tap Stop to end audio." else "Play this public stream on request. Data charges and broadcast restrictions may apply. TV plays sound only."
                r.photo->"Refresh to load the latest available image."
                section==11->"The count covers cached records from this source. Refresh to check again."
                n.excerpt.isNotBlank()->n.excerpt
                else->Atlas110.summary(n,Bulletin103(r.source,listOf(n),r.at,r.failed),data)
            },38,448,28,white,625,5)
            text(if(n.published>0)"Published   "+time(n.published) else "Publication time unavailable",38,684,24,dim,634)
        }
        text(if(saved)"★  Saved snapshot" else "Save a snapshot to revisit this page",26,782,24,gold,650)
        footer("‹ Back",if(saved)"Unsave" else "Save",when{
            r.media->if(playing)"Stop" else "Play"
            section==Monitor125.SAVED->"Source"
            else->"Refresh"
        },"Next ›")
    }
    fun render():RemoteViews{
        box(0,0,720,992,0xff061420.toInt(),38f)
        view.setViewVisibility(R.id.window125,android.view.View.GONE)
        when{
            current!=null->details(current)
            section==Monitor125.HOME->home()
            section==Monitor125.MENU || section==Monitor125.OPTIONS->menu(section==Monitor125.OPTIONS)
            else->list()
        }
        view.putImage112(R.id.planet125,image)
        view.setContentDescription(R.id.head125,current?.n?.title?:MonitorData125.names.getOrNull(section)?:"DU World Monitor")
        for(i in targets.indices){
            val key=d.c.resources.getIdentifier("desk125_$i","id",d.c.packageName)
            view.setContentDescription(key,targets[i])
            if(d.preview)continue
            val intent=Intent(d.c,WorldDesk125::class.java).setAction(Monitor125.ACTION)
                .setData(Uri.parse("duworld://desk/${d.id}/$i"))
            view.setOnClickPendingIntent(key,PendingIntent.getBroadcast(d.c,0,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
        return view
    }
}
