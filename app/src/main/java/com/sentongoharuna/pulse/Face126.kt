package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.Context
import android.graphics.*
import android.widget.RemoteViews
import android.view.View
import android.text.TextUtils
import java.util.Locale
import kotlin.math.*

/** Shared 520-unit artboard. Transparent, weighted native controls use exactly the
 * same row/column fractions as the artwork, including after launcher resizing. */
internal class Face126(val c:Context,val id:Int,val number:Int,val rows:Int,val frame:Frame108,
    val pages:Map<String,Page108.Section>){
    val v=RemoteViews(c.packageName,R.layout.face126)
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
    val height=rows*64
    private val bitmap=Bitmap.createBitmap(780,height*3/2,Bitmap.Config.ARGB_8888)
    val g=Canvas(bitmap).apply{scale(1.5f,1.5f)}
    val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val more=Page108.key(c,id,"tools126")
    val refresh=Page108.key(c,id,"refresh")
    fun op(action:String,arg:String="")=Page108.key(c,id,action,arg)
    fun go(dest:String):PendingIntent=if(dest in pages)op("go",dest) else more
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
        require(cells.size in 1..4 && row in 0 until rows)
        Ids126.hits[row].forEachIndexed{j,key->
            val cell=cells.getOrNull(j)
            v.setViewVisibility(key,if(cell!=null)View.VISIBLE else View.GONE)
            v.setOnClickPendingIntent(key,cell?.second)
            v.setContentDescription(key,cell?.first.orEmpty())
        }
    }
    fun touch(row:Int,label:String,action:PendingIntent)=taps(row,label to action)
    fun buttons(row:Int,active:Int,vararg cells:Pair<String,PendingIntent>){
        taps(row,*cells)
        val w=520/cells.size
        cells.forEachIndexed{i,(s,_)->
            val l=if(i==0)19 else 5
            val width=w-l-(if(i==cells.lastIndex)19 else 5)
            rect(i*w+l,64*row+6,width,49,if(i==active)accent else 0x19ffffff,14)
            text(s,i*w+l+5,64*row+30,width-10,18,if(i==active)black else white,true,true)
        }
    }
    fun foot(active:Int,vararg cells:Pair<String,PendingIntent>)=buttons(rows-1,active,*cells)
    fun row(i:Int,s:String,sub:String="",target:PendingIntent=more,color:Int=accent){
        val y=64*i
        rect(22,y+9,4,45,color,2)
        text(s,40,y+if(sub.isBlank())31 else 20,429,20,white,true)
        text(sub,40,y+46,432,17,gray)
        text("›",476,y+31,28,29,color,true,true)
        touch(i,"$s. $sub",target)
    }
    fun metrics(i:Int,vararg data:Pair<String,String>){
        val w=480/data.size
        data.forEachIndexed{j,(s,t)->
            val x=22+w*j
            tag(s,x,64*i+14,w-8)
            text(t,x,64*i+43,w-8,23,if(j==0)accent else white,true)
        }
    }
    fun clock(i:Int,zone:String){
        val key=if(i==2)R.id.time126_2 else R.id.time126_3
        Clock112.setup(c,id,v,key,true)
        v.setString(key,"setTimeZone",zone)
        // A launcher may draw the picker before TextClock attaches and starts its ticker.
        val mode=Deck104.prefs(c).getInt("clock112.$id",0)
        val pattern=Clock112.pattern(mode,android.text.format.DateFormat.is24HourFormat(c))
        val seed=java.text.SimpleDateFormat(pattern,Locale.getDefault()).apply{
            timeZone=java.util.TimeZone.getTimeZone(zone)
        }.format(java.util.Date())
        // Picker snapshots can be drawn off-window without TextView's pre-draw
        // scroll pass. Place the snapshot directly on the preview artboard.
        if(id==-500){
            text(seed,20,i*64+31,235,34,white,true,true)
            v.setContentDescription(Ids126.hits[i][0],"$zone · $seed")
            return
        }
        v.setTextViewText(key,seed)
        v.setViewVisibility(key,View.VISIBLE)
        v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_DIP,min(frame.w/15f,frame.h/rows*.72f).coerceIn(12f,36f))
    }
    fun start(label:String,mark:Mark107,status:String="",lamp:Int=gray){
        val area=RectF(1f,1f,519f,height-1f)
        p.shader=LinearGradient(0f,0f,100f,height.toFloat(),0xff191c21.toInt(),black,Shader.TileMode.CLAMP)
        g.drawRoundRect(area,30f,30f,p)
        p.shader=RadialGradient(446f,-40f,345f,dim(accent,36),dim(accent,0),Shader.TileMode.CLAMP)
        g.drawRoundRect(area,30f,30f,p)
        p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=1.5f;p.color=0x35ffffff
        g.drawRoundRect(area,30f,30f,p)
        p.style=Paint.Style.FILL
        p.shader=LinearGradient(40f,0f,305f,0f,intArrayOf(0,accent,0),null,Shader.TileMode.CLAMP)
        g.drawRect(40f,0f,305f,3f,p);p.shader=null
        for(i in Ids126.bands.indices){
            v.setViewVisibility(Ids126.bands[i],if(i<rows)View.VISIBLE else View.GONE)
            if(i<rows)touch(i,"$label · Controls",more)
        }
        for(key in listOf(R.id.time126_2,R.id.time126_3,R.id.timer126))v.setViewVisibility(key,View.GONE)
        if(number!=35)v.setChronometer(R.id.timer126,0,null,false)
        icon(mark,18,15,35)
        text(label,61,32,257,24,white,true)
        if(status.isNotBlank()){
            rect(332,28,8,8,lamp,4)
            tag(status,350,32,114,white)
        }
        text("•••",464,31,44,17,gray,true,true)
        taps(0,"$label · Refresh" to refresh,"$status · All controls" to more)
    }
    fun result():RemoteViews{v.putImage112(R.id.plate126,bitmap);return v}
}
