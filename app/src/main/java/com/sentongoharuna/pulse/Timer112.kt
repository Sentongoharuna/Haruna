package com.sentongoharuna.pulse

import android.graphics.*

internal object Timer112 {
    fun scale(minutes:Int,tint:Int):Bitmap{
        val image=Bitmap.createBitmap(510,76,Bitmap.Config.ARGB_8888)
        val c=Canvas(image)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{
            textSize=18f
            textAlign=Paint.Align.CENTER
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            strokeCap=Paint.Cap.ROUND
        }
        for(i in 0..30){
            val x=21f+i*15.6f
            p.color=if(i<=minutes)tint else 0x887c8190.toInt()
            p.strokeWidth=if(i%5==0)5f else 3f
            if(i%5==0)c.drawText(i.toString(),x,17f,p)
            c.drawLine(x,if(i%5==0)27f else 36f,x,57f,p)
            if(i==minutes)c.drawCircle(x,69f,5f,p)
        }
        return image
    }
}
