package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.provider.CalendarContract
import android.view.View
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Calendar handoff for one instant. Never include the token, roster or a room address. */
internal fun calendar81(item:JSONObject,at:Long=item.getLong("at"))=
    Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE,item.getString("title"))
        .putExtra(CalendarContract.Events.EVENT_TIMEZONE,item.getString("zone"))
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,at)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,at+3600000L)
        .putExtra(CalendarContract.Events.DESCRIPTION,"DU Camera  •  Dynamic Island → Meetings\nScheduled in "+item.getString("zone"))

/** Compact illustration shared by the call desk and planner. All artwork is density independent. */
internal class Orbit81(c:Context,private val report:Boolean=false):View(c){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
    init{importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO}
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val ratio=minOf(width/108f,height/80f)
        c.save();c.translate((width-ratio*108f)/2,(height-ratio*80f)/2);c.scale(ratio,ratio)
        fun ink(color:Int,w:Float=0f){
            p.color=color;p.strokeWidth=w;p.style=if(w==0f)Paint.Style.FILL else Paint.Style.STROKE
        }
        fun box(x:Float,y:Float,w:Float,h:Float,r:Float){c.drawRoundRect(x,y,x+w,y+h,r,r,p)}
        ink(0xff23475a.toInt(),1.2f);c.drawCircle(53f,39f,35f,p)
        c.drawOval(3f,22f,105f,61f,p)
        ink(sky76);c.drawCircle(11f,31f,3f,p);c.drawCircle(95f,53f,2f,p)
        c.save();c.rotate(-10f,50f,38f)
        ink(0xff0b1c30.toInt());box(20f,16f,58f,48f,10f)
        ink(sky76,2f);box(20f,16f,58f,48f,10f)
        ink(0xff255477.toInt());box(24f,20f,50f,10f,4f)
        ink(ice76,3f);for(x in listOf(34f,63f))c.drawLine(x,12f,x,23f,p)
        if(report){
            for(i in 0..4){
                val h=listOf(6,13,8,18,12)[i].toFloat()
                ink(if(i%2==0)mint76 else sky76);box(29f+i*8,55f-h,5f,h,2f)
            }
        }else for(i in 0..7){
            ink(if(i==1)mint76 else 0xff5081a1.toInt())
            box(28f+(i%4)*11,36f+(i/4)*11,7f,6f,1.8f)
        }
        c.restore()
        ink(night76);c.drawCircle(78f,55f,16f,p)
        ink(mint76);c.drawCircle(78f,55f,14f,p)
        ink(night76,2.8f);c.drawLine(72f,55f,76f,59f,p);c.drawLine(76f,59f,84f,51f,p)
        c.restore()
    }
}

internal class LinkGuard81{
    private var weak=0
    fun sample(rtt:Double,loss:Double,available:Double):Boolean{
        weak=if(rtt>=.55 || loss>=.12 || (available>=0 && available<125000))weak+1 else 0
        return weak>=6
    }
}

internal object Reports81{
    private fun prefs(c:Context)=c.duSharedPreferences("du.performance81",Context.MODE_PRIVATE)
    fun enabled(c:Context)=prefs(c).getBoolean("keep",true)
    fun enable(c:Context,on:Boolean){prefs(c).edit().putBoolean("keep",on).apply()}
    fun clear(c:Context){prefs(c).edit().remove("rows").apply()}
    fun rows(c:Context):List<JSONObject>{
        val arr=JSONArray(prefs(c).getString("rows","[]") ?: "[]")
        return (0 until arr.length()).map{arr.getJSONObject(it)}
    }
    fun save(c:Context,elapsed:Long,interruptions:Int,bytes:Long,pauses:Int,restores:Int=0){
        if(!enabled(c))return
        val row=JSONObject().put("at",System.currentTimeMillis()).put("elapsed",elapsed)
            .put("interruptions",interruptions).put("bytes",bytes).put("pauses",pauses).put("restores",restores)
        val list=JSONArray().put(row)
        rows(c).take(11).forEach{list.put(it)}
        prefs(c).edit().putString("rows",list.toString()).apply()
    }
    fun duration(ms:Long)="%02d:%02d:%02d".format(Locale.ROOT,ms/3600000,ms/60000%60,ms/1000%60)
    fun size(b:Long)=when{
        b<0->"Unavailable"
        b<1000000L->"%.1f kB".format(Locale.ROOT,b/1000.0)
        else->"%.2f MB".format(Locale.ROOT,b/1000000.0)
    }
}
