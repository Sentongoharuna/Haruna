package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.widget.RemoteViews

/** The round lamp is the status. The adjacent matrix is a decorative pulse, never a synthetic measurement. */
internal object Signal63{
    val styles=listOf("Spectrum","Ice","Status colour","Amber")
    private val spectrum=intArrayOf(0xff2affbf.toInt(),0xff3adfff.toInt(),0xff739fff.toInt(),0xffc092ff.toInt())
    private val ice=intArrayOf(0xff61fbf0.toInt(),0xff43d7ff.toInt(),0xff76a6ff.toInt(),0xff74e8ff.toInt())
    private val amber=intArrayOf(0xffffed78.toInt(),0xffffcd49.toInt(),0xffff9d29.toInt(),0xffff8154.toInt())
    // Small, immutable bitmaps are cached by palette, indicator state and phase.
    private val cache=android.util.LruCache<String,Bitmap>(48)
    private fun render(ink:Int,palette:Int,matrix:Boolean,phase:Int):Bitmap{
        val key="$ink/$palette/$matrix/$phase"
        cache.get(key)?.let{return it}
        val b=Bitmap.createBitmap(128,80,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val x=if(matrix)21f else 58f
        val r=if(matrix)6f else 8f
        p.color=ink;p.alpha=if(phase==0)65 else 25
        c.drawCircle(x,40f,r+2,p)
        p.color=ink;p.style=Paint.Style.STROKE;p.strokeWidth=2f
        c.drawCircle(x,40f,r,p)
        p.style=Paint.Style.FILL;p.alpha=if(phase==0)255 else 110
        c.drawCircle(x,40f,r-1,p)
        p.color=Color.WHITE;p.alpha=if(phase==0)175 else 65
        c.drawCircle(x-1,39f,1f,p)
        val colours=when(palette){1->ice;3->amber;else->spectrum}
        if(matrix){
            for(i in 0..3)for(j in 0..2){
                val px=44f+i*18f;val py=15f+j*18f
                p.color=if(palette==2)ink else colours[i]
                p.alpha=if((i+j+phase)%3==0)72 else 255
                c.drawRoundRect(px,py,px+13,py+13,3f,3f,p)
            }
        }
        cache.put(key,b)
        return b
    }
    fun attach(v:RemoteViews,c:Context,cam:Cam19,n:Int,lamp:SignalPanel61.Light){
        val prefix="w62_"+n+"_"
        val dots=Field58.on(c,cam,prefix+"dots")
        val blink=lamp.label in listOf("ALERT","EXPORT") && !Load104.busy() && SignalLights.motion(c) && Field58.on(c,cam,"pulse61") && Field58.on(c,cam,prefix+"pulse")
        val palette=Field58.index(c,cam,prefix+"spectrum",styles.size)
        v.removeAllViews(R.id.fm61_lamp)
        for(i in 0 until (if(blink)2 else 1)){
            val frame=RemoteViews(c.packageName,R.layout.fm61_bulb)
            frame.setImageViewBitmap(R.id.fm61_bulb,render(if(blink)Alien105.pulseRed else lamp.ink,palette,dots,i))
            frame.setContentDescription(R.id.fm61_bulb,lamp.label)
            v.addView(R.id.fm61_lamp,frame)
        }
    }
}
