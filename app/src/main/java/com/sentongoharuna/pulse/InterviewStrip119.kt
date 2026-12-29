package com.sentongoharuna.pulse

import android.content.SharedPreferences
import android.graphics.*
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import kotlin.math.*

internal class InterviewStrip119(val prefs:SharedPreferences,val turns:Turns47){
    private val paint=TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val mono=Typeface.create("monospace",Typeface.NORMAL)
    private val title=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    var meter=Monitor119()
    var audio=false
    var guide=false
    var keep=false
    var budget=60
    var floor=-42
    var warn=-3
    var lastDraw=-1L
    fun begin(enabled:Boolean){
        meter=Monitor119();lastDraw=-1
        audio=enabled && prefs.getBoolean("i119audio",false)
        guide=enabled && prefs.getBoolean("i119guide",false)
        keep=enabled && prefs.getBoolean("i119keep",false)
        budget=prefs.getInt("i119budget",60)
        floor=prefs.getInt("i119floor",-42)
        warn=prefs.getInt("i119warn",-3)
    }
    fun feed(ms:Long,v:Double?,host:View,reduced:Boolean){
        if(!audio && !guide)return
        if(audio)meter.sample(ms,v,floor)
        if(lastDraw<0 || ms-lastDraw>=if(reduced)480 else 125){
            lastDraw=ms;host.postInvalidateOnAnimation()
        }
    }
    fun draw(c:Canvas,ms:Long,density:Float){
        if(!audio && !guide || c.width<120 || c.height<120)return
        val s=minOf(density,c.width/354f,c.height/650f)
        val width=c.width/s
        val span=min(width*.93f,720f)
        val h=if(audio && guide)52f else 31f
        val mint=0xff00e69f.toInt();val gold=0xffffb500.toInt();val red=0xffff475c.toInt()
        c.save();c.scale(s,s);c.translate((width-span)/2,c.height/s*.149f-h-2)
        paint.color=0xf009111b.toInt()
        c.drawRoundRect(0f,0f,span,h,9f,9f,paint)
        fun label(text:String,x:Float,y:Float,limit:Float,color:Int,size:Float){
            paint.color=color;paint.textSize=size;paint.typeface=if(size>12)title else mono
            c.drawText(TextUtils.ellipsize(text,paint,limit,TextUtils.TruncateAt.END).toString(),x,y,paint)
        }
        if(guide){
            val answering=turns.stage119==3
            val left=budget*1000L-turns.elapsed119(ms)
            val tick=if(answering)(if(left<0)"+" else "")+abs(left)/1000+"s" else listOf("READY","ASK","WAIT","")[turns.stage119]
            val color=if(answering && left<10000)gold else mint
            label((if(turns.starred119)"★" else "")+"Q"+(turns.index119+1)+" "+tick,10f,19f,78f,color,11f)
            label(turns.current119.ifBlank{"Unscripted question"},89f,19f,span-98,Color.WHITE,13f)
        }
        if(audio){
            val y=h-10
            val level=meter.current
            val tint=when{level<0->gold;db119(level)>=warn->red;meter.quiet>=1500->gold;else->mint}
            label(if(level<0)"MIC  —" else level119(level)+" dBFS",10f,y,83f,tint,11f)
            val scale=(span-252f)/meter.trail.size
            for(i in 0 until min(meter.count,meter.trail.size)){
                val v=meter.trail[(meter.count-i-1)%meter.trail.size]
                if(v<0)continue
                val db=db119(v)
                val x=span-161-scale*(i+1)
                paint.color=if(db>=warn)red else if(db<floor)0xff53647c.toInt() else mint
                c.drawRect(x,y+1-15*((db+60)/60).toFloat().coerceIn(.1f,1f),x+scale*.75f,y+1,paint)
            }
            label(meter.message(warn),span-153,y,146f,tint,10f)
        }
        c.restore()
    }
}

/** Each column shows the maximum sample peak and the energy level at that time. */
internal class Wave119(context:android.content.Context,section:Section119,warn:Int,floor:Int):View(context){
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    private val data=section.data
    private val columns=min(110,data.size)
    private val peaks=FloatArray(columns)
    private val rms=FloatArray(columns)
    private val colors=IntArray(columns)
    init{
        contentDescription="Decoded waveform. Peak "+level119(section.peak)+" dBFS. "+section.gaps.size+" quiet intervals"
        for(i in 0 until columns){
            val part=data.subList(i*data.size/columns,(i+1)*data.size/columns)
            val p=db119(part.maxOf{it.peak})
            val r=db119(sqrt(part.sumOf{it.energy}/part.sumOf{it.frames}))
            peaks[i]=((p+72)/72).toFloat().coerceIn(.018f,1f)
            rms[i]=((r+72)/72).toFloat().coerceIn(.015f,1f)
            colors[i]=if(p>=warn)0xffff4056.toInt() else if(r<floor)0xffffb500.toInt() else 0xff00e4bd.toInt()
        }
    }
    override fun onDraw(c:Canvas){
        val h=height*.5f;val dx=width.toFloat()/max(columns,1)
        ink.color=0xff08101a.toInt();c.drawRoundRect(0f,0f,width.toFloat(),height.toFloat(),16f,16f,ink)
        for(i in 0 until columns){
            val x=dx*(i+.5f)
            ink.strokeWidth=min(dx*.7f,10f)
            ink.color=colors[i];ink.alpha=110
            c.drawLine(x,h-peaks[i]*h,x,h+peaks[i]*h,ink)
            ink.alpha=255
            c.drawLine(x,h-rms[i]*h,x,h+rms[i]*h,ink)
        }
    }
}

/** The platform list item can inherit dark text even when the camera dialog is dark. */
internal class InterviewOptions119(c:android.content.Context,options:List<String>):
    android.widget.ArrayAdapter<String>(c,android.R.layout.simple_list_item_1,options){
    private val skin=InterfaceSkin.active(c).forCamera()
    override fun getView(position:Int,convertView:View?,parent:android.view.ViewGroup):View{
        val row=convertView as? android.widget.TextView ?:android.widget.TextView(context).apply{
            setTextColor(skin.ink)
            setBackgroundResource(android.R.drawable.list_selector_background)
            typeface=skin.font(false)
            gravity=android.view.Gravity.CENTER_VERTICAL
            textSize=16f
            minHeight=context.px15(50)
            val pad=context.px15(18)
            setPadding(pad,context.px15(10),pad,context.px15(10))
        }
        row.text=getItem(position)
        return row
    }
}
