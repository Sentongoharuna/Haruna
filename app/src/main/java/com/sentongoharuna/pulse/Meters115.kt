package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

internal object Meters115 {
    private val gold=0xffffbc00.toInt()
    private val steel=0xff687483.toInt()
    private val face=0xff0a0c10.toInt()
    private val mint=0xffa7edc5.toInt()
    private fun text(g:Canvas,p:Paint,s:String,x:Float,y:Float,sz:Float,color:Int){
        p.color=color;p.style=Paint.Style.FILL;p.textSize=sz;p.textAlign=Paint.Align.CENTER
        p.typeface=Typeface.create("monospace",Typeface.BOLD)
        g.drawText(s,x,y,p)
    }
    // A 12-hour interval, not a second time source. The adjacent Chronometer ticks in the launcher.
    fun timer(start:Long,end:Long,running:Boolean):Bitmap{
        val b=Bitmap.createBitmap(288,288,Bitmap.Config.ARGB_8888)
        val g=Canvas(b);val p=Paint(1)
        g.translate(144f,144f)
        p.color=face;g.drawCircle(0f,0f,141f,p)
        p.style=Paint.Style.STROKE;p.strokeCap=Paint.Cap.ROUND;p.strokeWidth=29f
        p.color=0xff292c34.toInt();g.drawCircle(0f,0f,124f,p)
        val clock=java.util.Calendar.getInstance().apply{timeInMillis=end}
        val stop=if(!running) -90f+((end-start)/10000f).coerceIn(1f,360f) else clock.get(java.util.Calendar.HOUR)*30+clock.get(java.util.Calendar.MINUTE)*.5f-90
        val arc=((end-start)/(if(running)120000f else 10000f)).coerceIn(.5f,360f)
        val step=max(1,arc.toInt())
        for(i in 0 until step){
            p.color=Color.rgb(255,143+69*i/step,0)
            g.drawArc(-124f,-124f,124f,124f,stop-arc+arc*i/step,arc/step,false,p)
        }
        for(i in 0 until 60){
            g.save();g.rotate(i*6f);p.color=if(i%5==0)Color.WHITE else steel
            p.strokeWidth=if(i%5==0)3.2f else 1.8f
            g.drawLine(0f,-101f,0f,if(i%5==0)-92f else -96f,p)
            g.restore()
        }
        for(i in 1..12){
            val a=i*PI/6
            text(g,p,if(running)"$i" else "${i*5}",76*sin(a).toFloat(),7-76*cos(a).toFloat(),20f,0xffd5d9df.toInt())
        }
        val a=Math.toRadians(stop.toDouble())
        g.save();g.translate(124*cos(a).toFloat(),124*sin(a).toFloat())
        p.color=gold;g.drawCircle(0f,0f,19f,p)
        p.color=face;g.drawCircle(0f,0f,16.5f,p)
        p.color=gold;g.drawCircle(0f,-1f,6f,p);g.drawRect(-6f,-1f,6f,5f,p)
        g.drawRect(-8f,4f,8f,6f,p);g.drawCircle(0f,8f,1.8f,p);g.restore()
        text(g,p,if(running)"END" else "MIN",0f,-10f,19f,steel)
        text(g,p,if(!running)((end-start+59999L)/60000L).toString() else java.text.SimpleDateFormat("HH:mm",java.util.Locale.US).format(java.util.Date(end)),0f,20f,28f,gold)
        return b
    }

    fun health(measures:List<Pair<String,Int>>):Bitmap{
        val b=Bitmap.createBitmap(750,190,Bitmap.Config.ARGB_8888)
        val g=Canvas(b);val p=Paint(1)
        for((i,item) in measures.withIndex()){
            val (title,value)=item
            g.save();g.translate(125f+250*i,114f)
            p.style=Paint.Style.FILL;p.color=steel;g.drawRoundRect(-120f,-113f,120f,74f,16f,16f,p)
            p.color=face;g.drawRoundRect(-118f,-111f,118f,72f,15f,15f,p)
            p.color=0xff222830.toInt();g.drawArc(-103f,-103f,103f,103f,180f,180f,true,p)
            p.color=face;g.drawArc(-86f,-86f,86f,86f,180f,180f,true,p)
            for(tick in 0..40){
                g.save();g.rotate(-90f+4.5f*tick)
                p.color=if((i==0 && tick<6)||(i>0 && tick>=36))0xfff43848.toInt() else 0xffe6e9ee.toInt()
                p.strokeWidth=if(tick%5==0)3.5f else 1.5f
                g.drawLine(0f,-98f,0f,if(tick%5==0)-82f else -91f,p)
                g.restore()
            }
            text(g,p,"0",-66f,-6f,18f,Color.LTGRAY);text(g,p,"50",0f,-58f,18f,Color.LTGRAY)
            text(g,p,"100",58f,-6f,18f,Color.LTGRAY)
            if(value in 0..100){
                g.save();g.rotate(-90f+value*1.8f)
                p.color=0xffff3039.toInt()
                g.drawPath(Path().apply{moveTo(-5f,3f);lineTo(0f,-95f);lineTo(5f,3f);close()},p)
                g.restore()
            }
            p.color=steel;g.drawCircle(0f,0f,11f,p);p.color=Color.WHITE;g.drawCircle(0f,-1f,6f,p)
            p.color=mint;g.drawRoundRect(-104f,17f,104f,60f,6f,6f,p)
            text(g,p,title+" "+(if(value in 0..100)"$value%" else "—"),0f,47f,26f,face)
            g.restore()
        }
        return b
    }
}
