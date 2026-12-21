package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface

/** Each page opens one of the six production stages. The order preserves the saved
 * indices of Readiness, Shot plan and Delivery in earlier panels. */
internal object Widget60 {
    val stages=intArrayOf(1,3,5,0,2,4,1,2,2,4)
    val pages=listOf("Master","Production","Delivery","Power","Storage","Counters","Alert","Live","Intelligence","Interview")
    val styles=listOf("Dual meter","Ring","Scale")
    val keys=listOf("Prepare · Direct · Review","Home · Shoot · Deliver","Follow page")
    fun shortcuts(c:Context,cam:Cam19,n:Int):List<Int> = when(Field58.index(c,cam,"row60",3)){
        1->listOf(0,2,5)
        2->listOf((stages[n]+5)%6,stages[n],(stages[n]+1)%6)
        else->listOf(1,3,4)
    }
    fun free(c:Context):Int?=runCatching{
        val stat=android.os.StatFs((c.getExternalFilesDir(null)?:c.filesDir).absolutePath)
        (100.0*stat.availableBytes/stat.totalBytes.coerceAtLeast(1L)).toInt().coerceIn(0,100)
    }.getOrNull()
    fun track(page:Int,tint:Int):Bitmap{
        val b=Bitmap.createBitmap(600,10,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(pages.size){i->
            pen.color=if(i==page)tint else 0xff395164.toInt()
            canvas.drawRoundRect(i*60f,1f,i*60+54f,9f,4f,4f,pen)
        }
        return b
    }
    /** Outer arc is the labelled reading. The thin inner arc uses only measured values. */
    fun gauge(value:Int?,kind:String,ink:Int,style:Int,second:Int?,other:String):Bitmap{
        if(style==1)return Field58.dial(value,kind,ink)
        val b=Bitmap.createBitmap(272,272,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER}
        fun arc(radius:Float,w:Float,count:Int?,tint:Int){
            p.style=Paint.Style.STROKE;p.strokeWidth=w;p.strokeCap=Paint.Cap.ROUND
            p.color=0xff2e4459.toInt()
            c.drawArc(136-radius,136-radius,136+radius,136+radius,132f,276f,false,p)
            if(count!=null && count>0){
                p.color=tint
                c.drawArc(136-radius,136-radius,136+radius,136+radius,132f,2.76f*count.coerceIn(0,100),false,p)
            }
        }
        fun label(s:String,y:Float,size:Float,tint:Int){
            p.style=Paint.Style.FILL;p.color=tint;p.typeface=Typeface.create("sans-serif-medium",0)
            p.textSize=size
            if(p.measureText(s)>208f)p.textSize*=208f/p.measureText(s)
            c.drawText(s,136f,y,p)
        }
        val number=value?.let{it.toString()+"%"}?:"—"
        if(style==2){
            label(kind,45f,28f,ink);label(number,122f,79f,Field58.white)
            for(i in 0..19){
                p.color=if(value!=null && i*5<value)ink else 0xff2e4459.toInt()
                c.drawRoundRect(7f+i*13,146f,16f+i*13,if(i%5==0)209f else 196f,3f,3f,p)
            }
        }else{
            arc(115f,15f,value,ink)
            if(second!=null)arc(94f,5f,second,0xffb0bccf.toInt())
            label(number,146f,62f,Field58.white);label(kind,184f,26f,ink)
        }
        if(second!=null)label(other+"  "+second+"%",252f,24f,0xffc4d9e9.toInt())
        return b
    }
}
