package com.sentongoharuna.pulse

import android.graphics.*
import android.text.*
import android.text.style.*
import org.json.JSONObject
import java.util.*

internal object Instruments104{
    val sources=listOf(WorldFeeds103.BBC,WorldFeeds103.UG,WorldFeeds103.LOCAL,WorldFeeds103.AJ,"East Africa","Africa")
    val places= listOf("UTC","Africa/Kampala","Europe/London","America/New_York","Asia/Dubai","Asia/Tokyo",
        "Africa/Nairobi","Africa/Lagos","Africa/Johannesburg","Europe/Paris","Asia/Kolkata","Asia/Shanghai","America/Los_Angeles","Australia/Sydney")
    fun subtitle(title:String,detail:String):CharSequence{
        if(detail.isBlank())return title
        return SpannableString(title+"\n"+detail).apply{
            val start=title.length+1
            setSpan(RelativeSizeSpan(.79f),start,length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(0xffafc5d9.toInt()),start,length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    fun daylight(zone:String,now:Long=System.currentTimeMillis()):String{
        val shift=TimeZone.getTimeZone(zone).getOffset(now)-TimeZone.getDefault().getOffset(now)
        val mins=kotlin.math.abs(shift)/60000
        if(mins==0)return "Same local time"
        return String.format(Locale.US,"%d h %02d min %s",mins/60,mins%60,if(shift>0)"ahead" else "behind")
    }
    fun conditions(current:JSONObject):String{
        val code=current.optInt("weather_code",-1)
        val sky=when(code){
            0->"Clear";1,2->"Partly cloudy";3->"Cloudy";45,48->"Fog"
            in 51..57->"Drizzle";in 61..67->"Rain";in 71..77,85,86->"Snow"
            in 80..82->"Showers";in 95..99->"Storms";else->""
        }
        val wind=current.optDouble("wind_speed_10m")
        return listOf(sky,if(wind in 0.0..500.0)"Wind ${wind.toInt()} km/h" else "").filter{it.isNotBlank()}.joinToString(" · ")
    }
    fun allowed(title:String,include:String,exclude:String):Boolean{
        fun any(words:String)=words.split(',').map{it.trim()}.filter{it.isNotEmpty()}.any{title.contains(it,true)}
        return (include.trim(' ',',').isEmpty() || any(include)) && !any(exclude)
    }
    fun badge(mode:Int,slot:Int,accent:Int):Bitmap{
        val b=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        val color=if(mode==3)intArrayOf(0xff80bcff.toInt(),0xff66e1b6.toInt(),0xffff90b0.toInt(),0xffffbc6f.toInt(),
            0xffbb9cff.toInt(),0xff6ddce4.toInt(),0xffffd388.toInt(),0xffccdbed.toInt())[slot%8] else accent
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color;alpha=34}
        canvas.drawRoundRect(6f,6f,74f,74f,21f,21f,p)
        p.alpha=255;p.strokeWidth=4f;p.style=Paint.Style.STROKE;p.strokeCap=Paint.Cap.ROUND;p.strokeJoin=Paint.Join.ROUND
        fun line(x:Int,y:Int,x2:Int,y2:Int)=canvas.drawLine(x.toFloat(),y.toFloat(),x2.toFloat(),y2.toFloat(),p)
        fun rect(x:Int,y:Int,w:Int,h:Int)=canvas.drawRoundRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),5f,5f,p)
        fun dot(x:Int,y:Int,r:Int)=canvas.drawCircle(x.toFloat(),y.toFloat(),r.toFloat(),p)
        when(if(mode==3)slot else if(mode==5)slot+10 else if(mode==4)14+slot else if(mode==1)18 else 19){
            0,7->{rect(20,27,40,29);dot(40,41,8);line(34,22,46,22)}
            1->{dot(40,40,5);for(r in listOf(13f,21f))for(a in listOf(140f,320f))canvas.drawArc(40-r,40-r,40+r,40+r,a,80f,false,p)}
            2->{dot(32,50,8);line(40,50,40,21);line(40,21,55,28)}
            3->{canvas.drawArc(22f,22f,58f,58f,275f,310f,false,p);dot(40,40,10)}
            4->{rect(33,18,14,29);canvas.drawArc(25f,27f,55f,55f,0f,180f,false,p);line(40,55,40,62)}
            5->{for(x in listOf(22,43))for(y in listOf(22,43))rect(x,y,14,14)}
            6->{rect(21,30,38,28);line(19,26,56,19);line(30,24,35,31);line(43,22,49,30)}
            10->{rect(20,29,37,22);line(62,37,62,43);line(27,35,27,45);line(34,35,34,45)}
            11->{for(i in 0..3)line(24+10*i,54,24+10*i,48-i*9)}
            12->{rect(21,22,38,36);line(21,46,59,46);line(49,52,52,52)}
            13,17->{dot(40,40,18);line(40,40,40,29);line(40,40,49,45)}
            14,15,16->{for(y in listOf(27,40,53)){line(24,y,27,y);line(36,y,56,y)}}
            18->{rect(20,24,40,30);line(22,27,40,41);line(40,41,58,27)}
            else->{dot(40,31,9);canvas.drawArc(22f,45f,58f,70f,185f,170f,false,p)}
        }
        return b
    }
}
