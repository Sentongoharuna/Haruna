package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import java.util.Locale
import kotlin.math.*

internal object Tracks115 {
    data class Window(val lat:Double,val lon:Double,val radiusKm:Int){
        // Local east/north distances in km about the centre of the provider's coverage.
        val east=111.195*cos(Math.toRadians(lat))
        fun xy(n:News103):Pair<Double,Double>?{
            val a=n.lat?:return null
            val o=n.lon?:return null
            if(a !in -90.0..90.0 || o !in -180.0..180.0)return null
            return (o-lon)*east/radiusKm to (lat-a)*111.195/radiusKm
        }
    }
    val air=Window(0.0,35.0,1000)
    val sea=Window(60.1,24.95,35)
    fun bearing(value:Double)=value.takeIf{it>=0 && it<360}
    fun isWatching(until:Long,now:Long)=until-now in 1L..600000L
    fun clock(n:News103?,now:Long):String{
        val at=n?.published?:0
        return when{
            at<=0->"Time unknown"
            at>now+60000->"Check clock"
            now-at<60000->"<1 min"
            now-at<3600000->"${(now-at)/60000} min"
            now-at<86400000->"${(now-at)/3600000} h"
            else->"${(now-at)/86400000} d"
        }
    }
    fun sample(now:Long)=listOf(Bulletin103(WorldFeeds103.AIR,
        listOf(Triple(.32,32.58,42),Triple(-1.28,36.82,307),Triple(2.6,37.1,150),
            Triple(-3.7,33.6,249),Triple(3.4,30.8,11),Triple(-3.5,39.7,80),
            Triple(-1.5,30.1,202),Triple(4.3,34.8,92)).mapIndexed{i,(lat,lon,course)->
            News103("DU ${301+i} · Airborne · 9650 m · 824 km/h · East Africa",lat=lat,lon=lon,
                published=now-40000,course=course.toDouble())
        },now,false))
}

/** Render only measured fixes. The illuminated sector is a course indicator, not a scan or prediction. */
internal object Scope115 {
    private val cyan=0xff52eaff.toInt()
    private val ice=0xffe7fbff.toInt()
    private val gold=0xffffbd12.toInt()
    private val dots by lazy {
        Bitmap.createBitmap(7,7,Bitmap.Config.ARGB_8888).also{
            Canvas(it).drawCircle(3.5f,3.5f,2.3f,Paint(1).apply{color=0xff1179a0.toInt()})
        }
    }
    private val plane=Path().apply{
        moveTo(0f,-15f);quadTo(2.6f,-14f,2.4f,-5f);lineTo(14f,2f);lineTo(14f,5f)
        lineTo(2f,2f);lineTo(1.5f,9f);lineTo(5f,12f);lineTo(5f,14f);lineTo(0f,12f)
        lineTo(-5f,14f);lineTo(-5f,12f);lineTo(-1.5f,9f);lineTo(-2f,2f)
        lineTo(-14f,5f);lineTo(-14f,2f);lineTo(-2.4f,-5f);quadTo(-2.6f,-14f,0f,-15f)
    }
    private val ship=Path().apply{
        moveTo(0f,-14f);lineTo(7f,-3f);lineTo(6f,11f);lineTo(-6f,11f);lineTo(-7f,-3f);close()
    }
    fun plot(c:Context,sea:Boolean,rows:List<News103>,feed:Bulletin103?,selected:News103?,now:Long,demo:Boolean,expanded:Boolean):Bitmap{
        val area=if(sea)Tracks115.sea else Tracks115.air
        val targets=rows.mapNotNull{n->area.xy(n)?.takeIf{hypot(it.first,it.second)<=1}?.let{n to it}}
        val pick=selected?.takeIf{it in rows}?:targets.firstOrNull()?.first
        val bitmap=Bitmap.createBitmap(720,if(expanded)720 else 352,Bitmap.Config.ARGB_8888)
        val g=Canvas(bitmap)
        val p=Paint(1)
        g.drawColor(0xff030d17.toInt())
        fun pen(ink:Int,width:Float=0f){
            p.shader=null;p.color=ink;p.strokeWidth=width
            p.style=if(width>0)Paint.Style.STROKE else Paint.Style.FILL
        }
        fun label(value:String,x:Float,y:Float,sz:Float,color:Int,mid:Boolean=false){
            pen(color);p.textSize=sz;p.typeface=Typeface.create("monospace",Typeface.BOLD)
            p.textAlign=if(mid)Paint.Align.CENTER else Paint.Align.LEFT
            if(!mid && p.measureText(value)>700-x)p.textSize*=((700-x)/p.measureText(value))
            g.drawText(value,x,y,p)
        }
        // Major divisions mark ten grid steps. Fine ticks stay inside the bitmap.
        if(expanded){
            repeat(4){
                for(j in 0 until 111){
                    pen(if(j%5==0)ice else cyan,if(j%5==0)3f else 1.5f)
                    g.drawLine(30+j*6f,8f,30+j*6f,if(j%5==0)24f else 16f,p)
                }
                g.rotate(90f,360f,360f)
            }
        }
        g.save()
        if(expanded){
            g.translate(360f,360f);g.scale(1.78f,1.78f)
        }else g.translate(184f,176f)
        val radius=136f
        g.save()
        g.clipPath(Path().apply{addCircle(0f,0f,radius,Path.Direction.CW)})
        g.drawColor(0xff052132.toInt())
        val coast=Path()
        val sx=(radius*area.east/area.radiusKm).toFloat()
        val sy=(-radius*111.195/area.radiusKm).toFloat()
        Atlas110.land(c).transform(Matrix().apply{
            setScale(sx,sy);postTranslate(-sx*area.lon.toFloat(),-sy*area.lat.toFloat())
        },coast)
        pen(cyan);p.shader=BitmapShader(dots,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT)
        g.drawPath(coast,p)
        pen(0x3847d5ff,1f)
        for(i in -7..7){val v=i*17f;g.drawLine(v,-radius,v,radius,p);g.drawLine(-radius,v,radius,v,p)}
        pick?.course?.let{angle->
            g.save();g.rotate(angle.toFloat())
            pen(cyan);p.shader=SweepGradient(0f,0f,intArrayOf(0,0x0052eaff,0x8a52eaff.toInt(),0,0),
                floatArrayOf(0f,.57f,.7499f,.75f,1f))
            g.drawCircle(0f,0f,radius,p)
            pen(cyan,1.7f);g.drawLine(0f,0f,0f,-radius,p);g.restore()
        }
        pen(0x9172e2f9.toInt(),1.2f)
        for(i in 1..3)g.drawCircle(0f,0f,i*radius/3,p)
        g.restore()
        for(i in 0 until 120){
            g.save();g.rotate(i*3f);pen(if(i%5==0)ice else cyan,if(i%5==0)2.4f else 1.3f)
            g.drawLine(0f,-138f,0f,if(i%5==0)-149f else -144f,p);g.restore()
            if(i%10==0){
                val a=Math.toRadians(i*3.0)
                label(if(i==0)"N" else (i*3).toString(),161*sin(a).toFloat(),5-161*cos(a).toFloat(),16f,ice,true)
            }
        }
        for((n,xy) in targets.sortedBy{it.first===pick}){
            val active=n===pick
            g.save();g.translate(xy.first.toFloat()*radius,xy.second.toFloat()*radius)
            val ink=when{active->gold;n.published<=0 || now-n.published>600000->0xff9cbdc8.toInt();else->ice}
            if(active){pen(0xee071b29.toInt());g.drawCircle(0f,0f,20f,p);pen(gold,2f);g.drawCircle(0f,0f,20f,p)}
            else g.scale(.74f,.74f)
            if(n.course!=null){
                g.rotate(n.course.toFloat())
                val path=if(sea)ship else plane
                pen(0xff021727.toInt(),3f);g.drawPath(path,p);pen(ink);g.drawPath(path,p)
            }else{pen(ink,3f);g.drawCircle(0f,0f,6f,p)}
            g.restore()
        }
        g.restore()
        val source=if(sea)"AIS" else "OPENSKY"
        val condition=when{demo->"DEMO";feed==null->"NO DATA";else->Atlas110.status(feed,now).uppercase(Locale.US)}
        val id=pick?.title?.substringAfter("MMSI ")?.substringBefore(" · ")?.trim()?.take(16)
        val bearing=pick?.course?.let{String.format(Locale.US,"%03d°",it.roundToInt()%360)}?:"—"
        val fields=pick?.title.orEmpty().split(" · ")
        val motion=fields.filter{it.endsWith(" m") || it.endsWith(" km/h") || it.endsWith(" kn")}.joinToString("  ")
        if(expanded){
            fun box(x:Float,y:Float,first:String,second:String){
                pen(0xf4030d17.toInt());g.drawRoundRect(x,y,x+170,y+68,6f,6f,p)
                pen(0xff27708c.toInt(),1.7f);g.drawRoundRect(x,y,x+170,y+68,6f,6f,p)
                label(first.take(12),x+85,y+26,19f,cyan,true)
                label(second.take(11),x+85,y+54,23f,ice,true)
            }
            box(37f,36f,source,condition)
            box(513f,36f,id?:"NO FIX","TRK $bearing")
            box(37f,597f,"FIX AGE",Tracks115.clock(pick,now))
            box(513f,597f,"TAP TO EXIT","${area.radiusKm} km")
            return bitmap
        }
        label("$source  /  $condition",376f,38f,24f,if(condition=="FETCHED")cyan else gold)
        label(if(sea)"HELSINKI" else "EAST AFRICA",376f,72f,26f,ice)
        pen(0x9956ccff.toInt(),1.5f);g.drawLine(376f,87f,696f,87f,p)
        label(id?:"No fixes",376f,137f,44f,ice)
        label(motion.ifBlank{if(pick==null)"Tap Refresh" else "Speed unavailable"},376f,176f,27f,ice)
        label("COURSE  $bearing",376f,215f,29f,gold)
        label("FIX AGE  "+Tracks115.clock(pick,now),376f,253f,25f,cyan)
        label("${area.radiusKm} km   ${targets.size}/${rows.size} fixes",376f,292f,23f,cyan)
        label("TAP TO ENLARGE",376f,331f,23f,ice)
        return bitmap
    }
}
