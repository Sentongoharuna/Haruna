package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** All measurements come from the ungraded viewfinder. Only the monitor's right half is simulated. */
internal object Scope31 {
    data class Frame(val image:Bitmap,val graph:Bitmap,val caption:String)
    fun render(b:Bitmap,x:Picture31,zebra:Boolean,peak:Boolean,split:Boolean,warm:Boolean):Frame{
        val w=b.width;val h=b.height
        val raw=IntArray(w*h);b.getPixels(raw,0,w,0,0,w,h)
        val out=raw.clone()
        val hist=Array(3){IntArray(256)}
        val trace=IntArray(256*128)
        val luma=IntArray(w*h)
        var white=0;var black=0
        val scene=Scene31.scan(b)
        val q=scene.resolve(x.plan(Detail28(),warm))
        for(i in raw.indices){
            val v=raw[i];val r=v shr 16 and 255;val g=v shr 8 and 255;val a=v and 255
            hist[0][r]++;hist[1][g]++;hist[2][a]++
            val y=(r*54+g*183+a*19) shr 8
            luma[i]=y
            trace[(127-y/2)*256+(i%w)*256/w]++
            if(y>=242)white++
            if(y<12)black++
        }
        for(i in raw.indices){
            val j=i%w;val k=i/w;val y=luma[i]
            val edge=if(j in 1 until w-1 && k in 1 until h-1)
                y-(luma[i-1]+luma[i+1]+luma[i-w]+luma[i+w])*.25f else 0f
            if(split && j>=w/2 && x.on){
                val v=raw[i];val r=v shr 16 and 255;val g=v shr 8 and 255;val a=v and 255
                val protect=if(q.protect29 && r>g && g>a).5f else 1f
                val cut=if(g>a && r>a)(r-a).coerceAtMost(68)*q.tint31*.004f*protect else 0f
                val shadow=min(y/28f,((148-y)/112f)).coerceIn(0f,1f)
                val sky=((y-158)/97f).coerceIn(0f,1f)
                val lift=shadow*q.toe31*.34f-sky*q.roll31*.14f
                val sharp=(edge*q.fine*.009f).coerceIn(-6f,6f)*protect
                val strength=if(abs(edge)<6) -edge*q.smooth31*.008f else sharp
                val tone=y+lift+strength+(y-120)*(.00033f*q.structure+.0006f*q.haze31)
                fun channel(c:Int,t:Float)=(tone+(c-y)*(1+q.colour*.0032f*protect)+t).roundToInt().coerceIn(0,255)
                out[i]=Color.rgb(channel(r,-cut*.64f),channel(g,cut*.08f),channel(a,cut))
            }
            if(peak && abs(edge)>15)out[i]=0xff41ffce.toInt()
            if(zebra && y>=242 && (j+k)%10<4)out[i]=0xffffab47.toInt()
            if(split && j==w/2)out[i]=Color.WHITE
        }
        val graph=Bitmap.createBitmap(560,160,Bitmap.Config.ARGB_8888)
        val c=Canvas(graph)
        c.drawColor(0xff08121e.toInt())
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        pen.color=0xff25384a.toInt()
        for(k in 0..4)c.drawLine(10f,15f+32*k,550f,15f+32*k,pen)
        val colours=intArrayOf(0xffff7766.toInt(),0xff6de7a8.toInt(),0xff60acff.toInt())
        val scale=hist.maxOf{it.maxOrNull() ?: 1}.coerceAtLeast(1)
        pen.strokeWidth=1.8f
        for(t in hist.indices){
            pen.color=colours[t]
            var last=142f
            for(i in 0..255){
                val next=142-126*sqrt(hist[t][i].toFloat()/scale)
                c.drawLine(9f+i,last,10f+i,next,pen);last=next
            }
        }
        for(i in trace.indices)if(trace[i]>0){
            pen.color=Color.argb(min(255,65+trace[i]*26),123,227,246)
            c.drawPoint(292f+i%256,15f+i/256,pen)
        }
        return Frame(Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888),graph,
            scene.label+"    ·    Shadows <5%   "+100*black/raw.size+"%    ·    Luma ≥95%   "+100*white/raw.size+"%")
    }
}
