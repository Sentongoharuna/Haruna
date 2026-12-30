package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

/** Direct, reversible edits on the selected widget. The usual cycle action remains
 * available in narrow layouts and to hosts that do not display the option strip. */
internal object Choice1077 {
    private val slots=intArrayOf(R.id.opt1077a,R.id.opt1077b,R.id.opt1077c,R.id.opt1077d,
        R.id.opt1077e,R.id.opt1077f,R.id.opt1077g)
    val options=mapOf(
        "layout" to listOf("Minimal","Compact","Balanced","Detailed","Maximum"),
        "colour" to listOf("Auto","Mint","Sky","Gold","Violet","Rose","Ice"),
        "point" to listOf("Small","Regular","Large","Larger"),
        "weight" to listOf("Regular","Bold","Light"),
        "spacing" to listOf("Condensed","Natural","Expanded"),
        "digits" to listOf("Standard","Monospaced"),
        "heading" to listOf("Original","Uppercase","Strong"))
    fun change(f:Format108,key:String,i:Int):Format108?{
        if(i !in (options[key]?:return null).indices)return null
        return when(key){
            "layout"->f.copy(density=i)
            "colour"->f.copy(tint=i)
            "point"->f.copy(size=i)
            "weight"->f.copy(weight=i)
            "spacing"->f.copy(spacing=i)
            "digits"->f.copy(mono=i)
            "heading"->f.copy(heading=i)
            else->null
        }
    }
    private fun fill(ink:Int)=when(ink and 0xffffff){
        0xff6146 -> R.drawable.coral1077
        0xc6f34b -> R.drawable.lime1077
        0xffbd00 -> R.drawable.gold1077
        0xff8226 -> R.drawable.amber1077
        0xff407c -> R.drawable.rose1077
        0x18dfa0 -> R.drawable.jade1077
        0xbba0ff -> R.drawable.violet1077
        else -> R.drawable.cyan1077
    }
    fun accent(r:RemoteViews,button:Int,ink:Int){
        r.setInt(button,"setBackgroundResource",fill(ink))
        r.setTextColor(button,0xff090c0f.toInt())
    }
    fun shortcuts(c:Context,r:RemoteViews,id:Int,n:Int,pages:Map<String,Page108.Section>,keys:List<String>){
        val choices=keys.filter{it in pages}.distinctBy{pages[it]?.title}.take(3)
        r.setViewVisibility(R.id.choices1077,if(choices.size>1)View.VISIBLE else View.GONE)
        if(choices.size<2)return
        slots.forEachIndexed{i,k->
            val target=choices.getOrNull(i)
            r.setViewVisibility(k,if(target==null)View.GONE else View.VISIBLE)
            if(target==null)return@forEachIndexed
            val full=pages.getValue(target).title
            val name=when{
                target.startsWith("forecast1072")->full.substringBefore(" · ").substringAfter(' ')
                target.startsWith("plan1072.")->full.substringBefore("  /")
                else->full
            }
            r.setInt(k,"setBackgroundResource",R.drawable.route1072)
            r.setTextViewTextSize(k,android.util.TypedValue.COMPLEX_UNIT_SP,13f)
            r.setTextViewText(k,name)
            r.setTextColor(k,Catalog1077.accent(n))
            r.setContentDescription(k,full)
            r.setOnClickPendingIntent(k,Page108.key(c,id,"go",target))
        }
    }
    fun strip(c:Context,r:RemoteViews,id:Int,n:Int,active:String?,frame:Frame108,busy:Boolean){
        val opts=options[active]
        val show=opts!=null && !busy && frame.w>=300 && frame.h>=224
        r.setViewVisibility(R.id.choices1077,if(show)View.VISIBLE else View.GONE)
        if(!show || opts==null || active==null)return
        val fmt=Format108.read(c,id)
        val ink=Catalog1077.accent(n)
        slots.forEachIndexed{i,k->
            val name=opts.getOrNull(i)
            r.setViewVisibility(k,if(name==null)View.GONE else View.VISIBLE)
            if(name==null)return@forEachIndexed
            val current=change(fmt,active,i)==fmt
            r.setTextViewText(k,name)
            r.setContentDescription(k,name+if(current)", selected" else "")
            r.setTextViewTextSize(k,android.util.TypedValue.COMPLEX_UNIT_SP,
                if(opts.size>=5 && frame.w<365)11f else 13f)
            r.setOnClickPendingIntent(k,Page108.key(c,id,"option1077","$active.$i"))
            if(current)accent(r,k,ink) else{
                r.setInt(k,"setBackgroundResource",R.drawable.route1072)
                r.setTextColor(k,if(active=="colour" && i>0)Deck104.colors[i-1] else Color.WHITE)
            }
        }
    }

    // A real local clock reading at refresh time previews the typography. The
    // ring measures the portion of today's 24-hour dial that has elapsed.
    fun preview(c:Context,id:Int,n:Int):Bitmap{
        val fmt=Format108.read(c,id)
        val theme=Deck104.colors.getOrNull(fmt.tint-1)?:Catalog1077.accent(n)
        val now=Calendar.getInstance()
        val min=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE)
        val out=Bitmap.createBitmap(600,162,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(out)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=0xff101317.toInt()
        canvas.drawRoundRect(0f,0f,600f,162f,22f,22f,p)
        val label=Journal111.stamp(now.timeInMillis,"EEE, d MMM")
        p.color=Color.WHITE
        p.textSize=29f
        p.typeface=if(fmt.heading==2)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        canvas.drawText(if(fmt.heading==1)label.uppercase() else label,26f,48f,p)
        p.color=theme
        p.typeface=Typeface.create(if(fmt.mono==1)"monospace" else if(fmt.weight==2)"sans-serif-light" else "sans-serif",if(fmt.weight==1)Typeface.BOLD else Typeface.NORMAL)
        p.textSize=60f+fmt.size*7
        p.textScaleX=if(fmt.spacing==0).93f else if(fmt.spacing==2)1.065f else 1f
        canvas.drawText(Journal111.stamp(now.timeInMillis,"HH:mm:ss"),24f,129f,p)
        p.style=Paint.Style.STROKE
        p.strokeWidth=12f
        p.color=0xff363c44.toInt()
        canvas.drawCircle(513f,81f,58f,p)
        p.color=theme
        p.strokeCap=Paint.Cap.ROUND
        canvas.drawArc(455f,23f,571f,139f,-90f,min/4f,false,p)
        p.style=Paint.Style.FILL
        p.textSize=28f
        p.textAlign=Paint.Align.CENTER
        p.color=Color.WHITE
        canvas.drawText((min*100/1440).toString()+"%",513f,91f,p)
        return out
    }
}
