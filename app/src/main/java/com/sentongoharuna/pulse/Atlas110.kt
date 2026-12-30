package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

/** Geometry only. No device coordinates or background location permission. */
internal object Atlas110 {
    private val utc=TimeZone.getTimeZone("UTC")
    fun utc(value:String):Long=runCatching{
        val date=value.substringBefore('.').removeSuffix("Z")
        val pattern=if(date.length==16)"yyyy-MM-dd'T'HH:mm" else "yyyy-MM-dd'T'HH:mm:ss"
        SimpleDateFormat(pattern,Locale.US).apply{timeZone=utc;isLenient=false}.parse(date)!!.time
    }.getOrDefault(0)
    fun category(n:News103):String{
        val t=n.title.lowercase(Locale.ROOT)
        return when{
            "earthquake" in t || t.startsWith("m ") ->"Quake"
            "flood" in t->"Flood"
            "wildfire" in t || "fire" in t->"Fire"
            "volcan" in t || "eruption" in t->"Volcano"
            listOf("storm","typhoon","cyclone","hurricane").any{it in t}->"Storm"
            "port " in t || "vessel" in t->"Maritime"
            "election" in t->"Politics"
            "market" in t || "trade" in t->"Business"
            else->"News"
        }
    }
    fun status(b:Bulletin103,now:Long):String=when{
        b.at<=0->if(b.failed)"Failed" else "Waiting"
        b.failed->"Failed · cached"
        now<b.at->"Check clock"
        now-b.at>if(b.source in listOf(WorldFeeds103.ISS,WorldFeeds103.AIR,WorldFeeds103.AIS)) 600000L else 5400000L->"Delayed"
        else->"Fetched"
    }
    private val ignore=setOf("about","after","before","during","with","from","this","that","their","more","over","says","into","against","news","world","live","report","reports","update")
    private fun terms(t:String)=Regex("[\\p{L}]{4,}").findAll(t.lowercase(Locale.ROOT)).map{it.value}.filter{it !in ignore}.toSet()
    private val figures=Regex("""\b(\d+)\s+(dead|killed|injured|missing|displaced)\b""",RegexOption.IGNORE_CASE)
    fun summary(n:News103,b:Bulletin103,feeds:List<Bulletin103>):String{
        val keys=terms(n.title)
        val similar=feeds.filter{it.source!=b.source}.mapNotNull{f->
            f.records.firstOrNull{v->
                (v.published==0L || n.published==0L || abs(n.published-v.published)<=172800000L) &&
                terms(v.title).let{val overlap=it.intersect(keys).size;overlap>=3 && overlap*2>=minOf(keys.size,it.size)}
            }?.let{f.source to it.title}
        }
        val counts=figures.findAll(n.title).associate{it.groupValues[2].lowercase() to it.groupValues[1]}
        for((source,title) in similar)for(m in figures.findAll(title)){
            val metric=m.groupValues[2].lowercase()
            val first=counts[metric]?:continue
            val other=m.groupValues[1]
            if(first!=other)return "Figures differ · $metric · ${b.source} $first, $source $other. Check times and sources."
        }
        return when{
            similar.isEmpty()->"Single feed · no close match"
            else->"Related on "+similar.joinToString{it.first}+" · "+(similar.size+1)+" feeds, possible syndication"
        }
    }
    data class Fix(val lat:Double,val lon:Double)
    /** Short-horizon near-circular ISS approximation including secular nodal regression. */
    class Orbit(j:JSONObject){
        val epoch=utc(j.getString("EPOCH"))
        val n=j.getDouble("MEAN_MOTION")*2*PI/86400
        val radius=(398600.44/(n*n)).pow(1.0/3)
        val tilt=Math.toRadians(j.getDouble("INCLINATION"))
        val phase=Math.toRadians(j.getDouble("MEAN_ANOMALY")+j.getDouble("ARG_OF_PERICENTER"))
        val node=Math.toRadians(j.getDouble("RA_OF_ASC_NODE"))
        val j2=1.5*.00108263*n*(6378.137/radius).pow(2)
        init{require(epoch>0L && radius in 6500.0..7100.0 && j.optInt("NORAD_CAT_ID")==25544)}
        fun position(t:Long):Fix{
            val dt=(t-epoch)/1000.0
            val u=phase+(n+j2*(4*cos(tilt).pow(2)-1))*dt
            val earth=Math.toRadians((280.46061837+360.98564736629*(t/86400000.0-10957.5))%360)
            val angle=node-j2*cos(tilt)*dt+atan2(sin(u)*cos(tilt),cos(u))-earth
            return Fix(Math.toDegrees(asin(sin(tilt)*sin(u))),Math.toDegrees(atan2(sin(angle),cos(angle))))
        }
        fun pass(now:Long,origin:Pair<Double,Double>):Long?{
            val lat=Math.toRadians(origin.first)
            for(i in 0..1440){
                val time=now+i*30000L
                val fix=position(time)
                val a=Math.toRadians(fix.lat)
                val cosD=sin(a)*sin(lat)+cos(a)*cos(lat)*cos(Math.toRadians(fix.lon-origin.second))
                if(atan2(cosD-6371/radius,sqrt(max(0.0,1-cosD*cosD)))>Math.toRadians(15.0))return time
            }
            return null
        }
    }
    @Volatile private var continents:Path?=null
    // Public domain Natural Earth 1:110m land, coordinates rounded to 0.001 degree.
    internal fun land(c:Context)=continents?:Path().apply{
        fillType=Path.FillType.EVEN_ODD
        c.resources.openRawResource(R.raw.world110).bufferedReader().useLines{lines->
            lines.forEach{line->line.split(" ").forEachIndexed{i,v->
                val x=v.substringBefore(',').toFloat();val y=v.substringAfter(',').toFloat()
                if(i==0)moveTo(x,y) else lineTo(x,y)
            };close()}
        }
        continents=this
    }
    fun chart(c:Context,points:List<News103>,selected:News103?,region:Int,track:Orbit?,now:Long,local:Boolean,view:Map1076.Viewport?=null):Bitmap{
        val focus=WorldFeeds103.centres.getOrElse(region){WorldFeeds103.centres[0]}
        val zoom=view?.zoom?:if(!local || region==3)1.0 else when(region){0->17.0;1->6.0;2->2.0;8->2.7;7->4.3;else->8.0}
        val cx=view?.lon?:if(zoom==1.0)0.0 else focus.second
        val cy=view?.lat?:if(zoom==1.0)0.0 else if(region==2)4.0 else focus.first
        val img=Bitmap.createBitmap(512,224,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(img)
        val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        fun x(d:Double)=(256+Map1076.wrap(d-cx)*512/360*zoom).toFloat()
        fun y(d:Double)=(112-(d-cy)*224/180*zoom).toFloat()
        canvas.drawColor(0xff0c1a26.toInt())
        ink.color=0xff284653.toInt()
        for(copy in -1..1){
            val offset=256+(360*copy-cx)*512/360*zoom
            if(offset+256*zoom<0 || offset-256*zoom>512)continue
            canvas.save();canvas.translate(offset.toFloat(),y(0.0));canvas.scale((512*zoom/360).toFloat(),(-224*zoom/180).toFloat())
            canvas.drawPath(land(c),ink);canvas.restore()
        }
        ink.color=0x244899b4
        for(i in 1..11)canvas.drawLine(i*512f/12,0f,i*512f/12,224f,ink)
        for(i in 1..5)canvas.drawLine(0f,i*224f/6,512f,i*224f/6,ink)
        if(track!=null){
            ink.color=0xffb09aff.toInt();ink.strokeWidth=2f
            var prev=track.position(now)
            for(i in 1..185){
                val next=track.position(now+30000L*i)
                if(abs(x(next.lon)-x(prev.lon))<256*zoom)canvas.drawLine(x(prev.lon),y(prev.lat),x(next.lon),y(next.lat),ink)
                prev=next
            }
        }
        if(local && view==null){
            ink.color=0xff86b6ff.toInt();ink.style=Paint.Style.STROKE;ink.strokeWidth=2f
            canvas.drawCircle(x(focus.second),y(focus.first),7f,ink);ink.style=Paint.Style.FILL
        }
        for(n in points+listOfNotNull(selected)){
            val lat=n.lat?:continue;val lon=n.lon?:continue
            if(lat !in -90.0..90.0||lon !in -180.0..180.0)continue
            val col=when{n.level>=2->0xffff7259.toInt();n.level==1->0xffffba65.toInt();else->0xff57e8ce.toInt()}
            ink.color=col;ink.alpha=49;canvas.drawCircle(x(lon),y(lat),8f,ink)
            ink.color=col;canvas.drawCircle(x(lon),y(lat),3.7f,ink)
            if(n==selected){ink.color=Color.WHITE;ink.style=Paint.Style.STROKE;ink.strokeWidth=2f;canvas.drawCircle(x(lon),y(lat),8f,ink);ink.style=Paint.Style.FILL}
        }
        return img
    }
}
