package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

internal class FieldPlot9732(c:Context):View(c){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val box=RectF()
    private val d=resources.displayMetrics.density
    val mint=0xff86efd2.toInt()
    private val red=0xfffb7165.toInt()
    private val gold=0xffffc06b.toInt()
    var levels:FieldLevels9732?=null
    var sound:SoundLog9732?=null
    var rgb=false
    var low=12;var high=242
    private val hues=intArrayOf(red,mint,0xff7abbff.toInt())
    override fun onDraw(c:Canvas){
        val w=width.toFloat();val h=height.toFloat()
        p.style=Paint.Style.FILL;p.color=0xff070e16.toInt()
        c.drawRoundRect(0f,0f,w,h,d*11,d*11,p)
        val baseline=h-d*19;val span=baseline-10*d
        p.strokeWidth=d
        for(i in 1..4){
            p.color=0x334487ac
            c.drawLine(0f,baseline-span*i/4,w,baseline-span*i/4,p)
            c.drawLine(w*i/5f,0f,w*i/5f,baseline,p)
        }
        fun caption(x:Float,t:String,col:Int,align:Paint.Align){
            p.textSize=d*11;p.color=col;p.textAlign=align;p.style=Paint.Style.FILL
            c.drawText(t,x,h-d*5,p)
        }
        levels?.let{data->
            val channels=if(rgb)data.rgb else arrayOf(data.luma)
            val peak=max(1,channels.maxOf{it.maxOrNull()?:1})
            for((i,bins) in channels.withIndex()){
                p.color=if(rgb)hues[i] else mint
                p.alpha=if(rgb)160 else 232
                p.strokeWidth=max(1f,w/256)
                for(x in bins.indices){
                    val top=baseline-span*sqrt(bins[x].toFloat()/peak)
                    c.drawLine((x+.5f)*w/256,baseline,(x+.5f)*w/256,top,p)
                }
            }
            for(v in intArrayOf(low,high)){
                p.color=gold;p.strokeWidth=d;c.drawLine(v*w/255f,0f,v*w/255f,baseline,p)
            }
            caption(6*d,"0",Color.WHITE,Paint.Align.LEFT)
            caption(w*.5f,if(rgb)"RGB   /   √ count" else "LUMA   /   √ count",mint,Paint.Align.CENTER)
            caption(w-6*d,"255",Color.WHITE,Paint.Align.RIGHT)
        }
        sound?.let{s->
            fun y(db:Int)=baseline-span*(db.coerceIn(-60,0)+60)/60
            val bars=s.series()
            val step=w/72
            for((i,db) in bars.withIndex()){
                val x=w-(bars.size-i)*step
                p.color=when{db>=s.risk->red;db<=s.floor->gold;else->mint}
                box.set(x,y(db),x+step*.74f,baseline)
                c.drawRoundRect(box,d,d,p)
            }
            for(v in intArrayOf(s.floor,s.risk)){
                p.color=if(v==s.risk)red else gold
                c.drawLine(0f,y(v),w,y(v),p)
            }
            caption(d*6,"${s.floor}  quiet",gold,Paint.Align.LEFT)
            caption(w*.5f,"dBFS",Color.WHITE,Paint.Align.CENTER)
            caption(w-6*d,"${s.risk}  high",red,Paint.Align.RIGHT)
        }
    }
}

internal class FieldImage9732(c:Context,val bmp:Bitmap):View(c) {
    val levels=FieldLevels9732()
    private val px=IntArray(bmp.width*bmp.height)
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var mapped:Bitmap?=null
    private var ix=bmp.width/2;private var iy=bmp.height/2
    private val fit=RectF()
    var report:(String)->Unit={}
    init{
        bmp.getPixels(px,0,bmp.width,0,0,bmp.width,bmp.height)
        px.forEach(levels::add)
        contentDescription="Preview sample. Touch the frame to read a colour."
    }
    fun mask(mode:Int,low:Int,high:Int){
        mapped=if(mode==0)null else Bitmap.createBitmap(IntArray(px.size){
            FieldLevels9732.mask(FieldLevels9732.luma(px[it]),mode,low,high)
        },bmp.width,bmp.height,Bitmap.Config.ARGB_8888)
        invalidate()
    }
    fun spot(){
        val colour=px[iy*bmp.width+ix]
        report(String.format(java.util.Locale.ROOT,"#%06X    ·    Y %d    ·    R %d   G %d   B %d",colour and 0xffffff,FieldLevels9732.luma(colour),
            Color.red(colour),Color.green(colour),Color.blue(colour)))
    }
    override fun onDraw(c:Canvas){
        c.drawColor(0xff070e16.toInt())
        fit.set(CameraFraming.frame(RectF(0f,0f,width.toFloat(),height.toFloat()),bmp.width.toFloat()/bmp.height))
        c.drawBitmap(bmp,null,fit,p)
        mapped?.let{c.drawBitmap(it,null,fit,p)}
        val x=fit.left+(ix+.5f)*fit.width()/bmp.width
        val y=fit.top+(iy+.5f)*fit.height()/bmp.height
        val d=resources.displayMetrics.density
        p.style=Paint.Style.STROKE;p.color=Color.BLACK;p.strokeWidth=3*d;c.drawCircle(x,y,7*d,p)
        p.color=Color.WHITE;p.strokeWidth=d;c.drawCircle(x,y,7*d,p)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.action==MotionEvent.ACTION_DOWN && !fit.contains(e.x,e.y))return false
        if(e.action==MotionEvent.ACTION_CANCEL || e.action==MotionEvent.ACTION_UP)parent.requestDisallowInterceptTouchEvent(false)
        else if(fit.contains(e.x,e.y)){
            parent.requestDisallowInterceptTouchEvent(true)
            ix=((e.x-fit.left)*bmp.width/fit.width()).toInt().coerceIn(0,bmp.width-1)
            iy=((e.y-fit.top)*bmp.height/fit.height()).toInt().coerceIn(0,bmp.height-1)
            spot();invalidate()
        }
        return true
    }
}
