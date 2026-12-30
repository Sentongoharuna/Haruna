package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.Context
import android.graphics.*
import android.widget.RemoteViews
import android.view.View
import android.text.TextUtils
import java.util.Locale
import kotlin.math.*

/** Shared 500-unit artboard. Transparent, weighted native controls use exactly the
 * same row/column fractions as the artwork, including after launcher resizing. */
internal class Face126(val c:Context,val id:Int,val number:Int,val rows:Int,val frame:Frame108,
    val pages:Map<String,Page108.Section>){
    val v=RemoteViews(c.packageName,Grids107.layouts[number])
    val white=Color.WHITE
    val gray=0xffb0b8c3.toInt()
    val green=0xff04d187.toInt()
    val cyan=0xff20d7ff.toInt()
    val gold=0xffffba00.toInt()
    val violet=0xffb58bff.toInt()
    val red=0xfffe5346.toInt()
    val pink=0xffff3983.toInt()
    val black=0xff080b0e.toInt()
    val accent=when(number){
        1,6,14,29->cyan
        2,5->red
        3,11,15,26,28,30,38->green
        8,16,18->pink
        9,10,31->violet
        13,24,35->0xffff8734.toInt()
        else->gold
    }
    val height=Grids107.height[number]
    private val bitmap=c.assets.open("panels107/$number.webp").use {
        requireNotNull(BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inMutable=true}))
    }
    val g=Canvas(bitmap).apply{scale(1.5f,1.5f)}
    val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val more=Page108.key(c,id,"tools126")
    val refresh=Page108.key(c,id,"refresh")
    fun op(action:String,arg:String="")=Page108.key(c,id,action,arg)
    fun go(dest:String):PendingIntent=if(dest in pages)op("go",dest) else op("go",Pages1072.INDEX)
    fun part(i:Int)=pages["row$i"]
    fun dim(color:Int,alpha:Int)=(color and 0xffffff) or (alpha shl 24)
    fun rect(x:Int,y:Int,w:Int,h:Int,color:Int=0x10ffffff,r:Int=16){
        p.style=Paint.Style.FILL;p.color=color
        g.drawRoundRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),r.toFloat(),r.toFloat(),p)
    }
    fun text(s:String,x:Int,y:Int,w:Int,size:Int=19,color:Int=white,bold:Boolean=false,center:Boolean=false,mono:Boolean=false){
        if(s.isBlank())return
        p.apply{
            style=Paint.Style.FILL;this.color=color
            typeface=if(mono)Typeface.MONOSPACE else if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textSize=size.toFloat()
            textAlign=if(center)Paint.Align.CENTER else Paint.Align.LEFT
        }
        val clean=s.replace('\n',' ').trim()
        val needed=p.measureText(clean)
        if(needed>w)p.textSize=max(size*.87f,size*w/needed)
        val cut=p.breakText(clean,true,w.toFloat(),null)
        g.drawText(if(cut>=clean.length)clean else clean.take((cut-2).coerceAtLeast(0))+"…",x+(if(center)w*.5f else 0f),y-(p.ascent()+p.descent())/2,p)
    }
    fun tag(s:String,x:Int,y:Int,w:Int,color:Int=gray)=text(s.uppercase(Locale.ROOT),x,y,w,16,color,mono=true)
    fun lines(s:String,x:Int,y:Int,w:Int,n:Int,size:Int=22,color:Int=white){
        var rest=s.replace('\n',' ').trim()
        repeat(n){j->
            if(rest.isEmpty())return
            p.typeface=Typeface.DEFAULT_BOLD;p.textSize=size.toFloat()
            val count=p.breakText(rest,true,w.toFloat(),null)
            val end=if(j==n-1 || count==rest.length)rest.length else rest.lastIndexOf(' ',count).takeIf{it>0}?:count
            text(rest.take(end),x,y+j*(size+5),w,size,color,true)
            rest=rest.drop(end).trim()
        }
    }
    fun art(b:Bitmap?,x:Int,y:Int,w:Int,h:Int){
        if(b==null)return
        val scale=min(w.toFloat()/b.width,h.toFloat()/b.height)
        val dx=(w-scale*b.width)/2;val dy=(h-scale*b.height)/2
        p.alpha=255
        g.drawBitmap(b,null,RectF(x+dx,y+dy,x+w-dx,y+h-dy),p)
    }
    fun icon(mark:Mark107,x:Int,y:Int,size:Int=30,color:Int=accent)=art(Orbit107.emblem(mark,color,false),x,y,size,size)
    fun bar(x:Int,y:Int,w:Int,value:Int,color:Int=accent){
        val total=w/7
        repeat(total){i->rect(x+7*i,y,4,13,if(i*100<total*value)color else 0x28ffffff,2)}
    }
    fun ring(x:Int,y:Int,r:Int,value:Int,color:Int=accent){
        p.style=Paint.Style.STROKE;p.strokeWidth=10f;p.color=0x22ffffff;p.strokeCap=Paint.Cap.ROUND
        g.drawCircle(x.toFloat(),y.toFloat(),r.toFloat(),p)
        p.color=color;g.drawArc((x-r).toFloat(),(y-r).toFloat(),(x+r).toFloat(),(y+r).toFloat(),-90f,value.coerceIn(0,100)*3.6f,false,p)
        p.style=Paint.Style.FILL
    }
    fun taps(row:Int,vararg cells:Pair<String,PendingIntent>){
        require(cells.size==Grids107.cells[number][row]){"Incorrect control count at $number/$row"}
        require(bound.add(row))
        cells.forEachIndexed{j,cell->
            val key=Ids126.hits[row][j]
            // Route editor shortcuts through their matching detail, preserving direct VPN consent.
            val action=if(number!=28 && android.os.Build.VERSION.SDK_INT>=31 && cell.second.isActivity){
                val match=pages.entries.firstOrNull{it.value.target==cell.second}
                match?.let{op("go",it.key)}?:cell.second
            }else cell.second
            v.setOnClickPendingIntent(key,action)
            v.setContentDescription(key,cell.first.ifBlank{Ids126.names[number-1]})
        }
    }
    private val bound=mutableSetOf<Int>()
    val time=System.currentTimeMillis()
    val hm=Journal111.stamp(time,"HH:mm")
    val tools="All controls" to more
    val sync="Refresh" to refresh
    fun top()=taps(0,sync,tools)
    fun touch(row:Int,label:String,action:PendingIntent)=taps(row,label to action)
    fun link(key:String,label:String=pages[key]?.body?:key)=label to go(key)
    fun mid(s:String,x:Int,y:Int,w:Int,size:Int=19,color:Int=white)=text(s,x-w/2,y,w,size,color,true,true)
    fun choices(i:Int,y:Int,colors:List<Int>,vararg labels:Pair<String,PendingIntent>){
        val width=468/labels.size
        labels.forEachIndexed{j,entry->mid(entry.first,16+width*j+width/2,y,width-16,18,colors[j])}
        taps(i,*labels)
    }
    fun liveClock(x:Int,y:Int,w:Int,size:Int,zone:String=java.util.TimeZone.getDefault().id,color:Int=white){
        val key=R.id.time126_2
        val mode=Deck104.prefs(c).getInt("clock112.$id",0)
        val pattern=Clock112.pattern(mode,android.text.format.DateFormat.is24HourFormat(c))
        val seed=java.text.SimpleDateFormat(pattern,Locale.getDefault()).apply{
            timeZone=java.util.TimeZone.getTimeZone(zone)
        }.format(java.util.Date(time))
        if(id<0){mid(seed,x,y,w,size,color);return}
        Clock112.setup(c,id,v,key,true)
        v.setString(key,"setTimeZone",zone)
        v.setTextViewText(key,seed)
        v.setViewVisibility(key,View.VISIBLE)
        v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_DIP,
            min(frame.w*w/500f/(if(seed.length>8)6.3f else 5f),frame.h*size/height.toFloat()).coerceIn(10f,48f))
    }
    fun result():RemoteViews{
        check(bound.size==Grids107.cells[number].size){"Missing control row on $number"}
        // Only replace plain Refresh / Tools title strips. Leave camera state, city,
        // SIM selectors, timers and calendar navigation at their existing hit targets.
        if(number in setOf(2,3,5,7,8,9,10,11,12,13,14,16,17,22,23,24,26,28,29,30)){
            val h=when(number){5,17->64;3,22,26,28->54;else->46}
            val ink=Catalog1077.accent(number)
            val strip=Path().apply{addRoundRect(RectF(0f,0f,500f,height.toFloat()),33f,33f,Path.Direction.CW)}
            g.save()
            g.clipPath(strip)
            rect(0,0,500,h,0xff101318.toInt(),0)
            art(Catalog1077.badge(c,number),16,(h-30)/2,30,30)
            text(Ids126.names[number-1],58,h/2,274,21,white,true)
            text(hm,369,h/2,75,18,ink,true,mono=true)
            mid("•••",465,h/2,49,17,ink)
            g.restore()
        }
        v.putImage112(R.id.plate126,bitmap)
        return v
    }
}
