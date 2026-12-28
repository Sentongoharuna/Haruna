package com.sentongoharuna.pulse

import android.graphics.*
import androidx.core.graphics.ColorUtils
import java.util.Calendar
import java.util.Locale

internal object TileArt106 {
    private fun draw(w:Int,h:Int,render:Canvas.(Paint)->Unit):Bitmap{
        val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        Canvas(b).render(Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;typeface=Typeface.DEFAULT_BOLD})
        return b
    }
    fun background(s:TileSize106,theme:Int,edge:Int,style:Rings104):Bitmap{
        val h=(360*s.height/s.width.coerceAtLeast(1)).coerceIn(84,350)
        return draw(360,h){p->
            val base=if(!style.circuit && style.theme==0)0xff131920.toInt() else Tiles106.bases[theme]
            val accent=Tiles106.colours[theme]
            val box=RectF(4f,4f,356f,h-4f)
            val r=if(s.compact)(h/2f-4).coerceAtMost(74f) else if(theme==6)18f else 23f
            p.color=base
            if(theme!=6)p.shader=LinearGradient(0f,0f,320f,h.toFloat(),intArrayOf(
                ColorUtils.blendARGB(base,accent,.07f),base,ColorUtils.blendARGB(base,accent,.075f)),floatArrayOf(0f,.55f,1f),Shader.TileMode.CLAMP)
            drawRoundRect(box,r,r,p)
            if(theme!=6)Alien105.glass(this,box,r,accent,style)
            if(style.circuit && !s.compact)Orbit107.bezel(this,360f,h.toFloat(),accent)
            p.shader=null;p.style=Paint.Style.STROKE;p.color=edge
            if(style.width>0)for(i in 4 downTo 1){
                p.strokeWidth=style.stroke*.75f*i
                p.alpha=if(i==1)style.alpha else style.alpha*style.glow/100/i/i
                drawRoundRect(box,r,r,p)
            }
        }
    }
    fun progress(percent:Int,accent:Int)=draw(520,62){p->
        for(i in 0 until 40){
            p.color=if(i*100<percent*40)accent else 0x3affffff
            drawCircle(13f+26*(i%20),16f+30*(i/20),8.7f,p)
        }
    }
    fun route(link:Link104,on:Boolean,accent:Int)=draw(506,64){p->
        p.color=0x55ffffff;p.strokeWidth=2f
        drawLine(64f,32f,442f,32f,p)
        listOf("DU",if(on)"VPN" else link.route,link.status).forEachIndexed{i,name->
            val x=73f+180*i
            val rect=RectF(x-72,6f,x+72,58f)
            p.color=if(i==1)accent else 0xff192537.toInt()
            drawRoundRect(rect,26f,26f,p)
            p.textSize=21f;p.color=if(i==1)0xff12151b.toInt() else ice76
            while(p.textSize>13f && p.measureText(name)>127)p.textSize-=1f
            drawText(name,x,39f,p)
        }
    }
    fun calendar(date:Calendar,today:Calendar,month:Boolean,monday:Boolean,accent:Int,inc:Int,events:List<Journal111.Entry> = emptyList()):Bitmap{
        val start=if(month)Calendar106Model.index(date,monday) else 0
        val steps=if(month)date.getActualMaximum(Calendar.DAY_OF_MONTH) else 7
        val rows=(start+steps+6)/7
        val h=if(month)44 else 68
        return draw(504,42+rows*h){p->
            val cursor=date.clone() as Calendar
            cursor.add(Calendar.DATE,-start)
            p.textSize=19f+inc;p.color=0xffbfccdd.toInt()
            for(i in 0..6){
                val weekend=Calendar112.weekend(cursor.get(Calendar.DAY_OF_WEEK))
                if(weekend){
                    p.color=0x23ffb56e
                    drawRoundRect(RectF(i*72f+2,1f,(i+1)*72f-2,height-1f),12f,12f,p)
                }
                p.color=if(weekend)0xffffb700.toInt() else 0xffcedee9.toInt()
                val day=cursor.getDisplayName(Calendar.DAY_OF_WEEK,Calendar.SHORT,Locale.getDefault()).orEmpty()
                drawText(day.take(2),36f+i*72,28f,p)
                cursor.add(Calendar.DATE,1)
            }
            cursor.timeInMillis=date.timeInMillis
            for(i in start until start+steps){
                val x=36f+(i%7)*72
                val y=42f+h*(i/7+.5f)
                p.textSize=(if(month)22f else 26f)+inc
                val active=Calendar106Model.same(cursor,today)
                if(active){
                    p.color=accent;drawCircle(x,y,if(month)21f else 28f,p)
                }
                p.color=if(active)0xff0b1a21.toInt() else if(Calendar112.weekend(cursor.get(Calendar.DAY_OF_WEEK)))0xffffb700.toInt() else ice76
                drawText(cursor.get(Calendar.DAY_OF_MONTH).toString(),x,y-(p.ascent()+p.descent())/2,p)
                val from=cursor.timeInMillis
                cursor.add(Calendar.DATE,1)
                if(events.any{it.at<cursor.timeInMillis && it.end>from}){
                    p.color=if(active)night76 else accent;drawCircle(x,y+16f,3f,p)
                }
            }
        }
    }
}
