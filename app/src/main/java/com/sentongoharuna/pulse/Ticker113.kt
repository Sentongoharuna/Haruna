package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.Context
import android.os.PowerManager
import android.view.View
import android.widget.RemoteViews

/** Launcher-owned animation. No worker, network request, clock tick or copied private feed. */
internal object Ticker113 {
    data class Entry(val line:String,val tap:PendingIntent?=null,val weather:Int?=null,val day:Boolean=true)

    fun moving(c:Context,id:Int)=id>0 && !Monitor125.busy() && SignalLights.motion(c) &&
        !c.getSystemService(PowerManager::class.java).isPowerSaveMode &&
        Alien105.motion(c,id).pattern!=4 && (Studio112.saved(c,id)?.lamp?:0)==0

    private fun minimum(layout:Int)=when(layout){
        R.layout.page108->272
        R.layout.ticker126->340
        R.layout.tile106->258
        R.layout.deck104,R.layout.instrument108->282
        R.layout.du_world103->305
        R.layout.du_phone103->472
        R.layout.du_desk86,R.layout.du_desk93->308
        R.layout.du_photo_widget,R.layout.du_field_widget->250
        R.layout.fm58_widget,R.layout.fm61_watch,R.layout.du_mode_widget->356
        else->Int.MAX_VALUE
    }

    fun fits(c:Context,v:RemoteViews,f:Frame108)=f.w>=202 &&
        f.h>=minimum(v.layoutId).toLong()+((c.resources.configuration.fontScale-1f).coerceAtLeast(0f)*160).toInt()

    fun pages(c:Context,id:Int,v:RemoteViews,pages:Map<String,Page108.Section>,featured:List<Entry>){
        if(id<=0 || minimum(v.layoutId)==Int.MAX_VALUE)return
        if(pages.isEmpty() || !fits(c,v,Frame108.read(c,id))){
            v.setViewVisibility(R.id.band113,View.GONE)
            return
        }
        // Use only public reports and already displayed summaries. Never rotate contact/profile
        // pages, message text, numbers, pending actions or private notes onto the home screen.
        val entries=featured.toMutableList()
        val sections=if(pages.keys.any{it.startsWith("article")})
            pages.entries.sortedBy{if(it.key.startsWith("article"))0 else 1} else pages.entries

        for((key,item) in sections){
            val eligible=when{
                key.startsWith("article") || key in listOf("report","summary","region","pass","stats","city","units","add112","network","networkTools","sim","group")->true
                key.startsWith("time") && key.drop(4).toIntOrNull()!=null->true
                key.startsWith("photo") || key.startsWith("field") || key.startsWith("mode") || key.startsWith("open")->true
                else->false
            }
            if(!eligible || item.body.isBlank())continue
            val text=if(key=="networkTools" || key=="network")item.body+"   ·   "+item.detail else item.title+"   ·   "+item.body
            entries+=Entry(text,Page108.key(c,id,"go",key))
            if(entries.size>=6)break
        }
        if(entries.size<2 && !Load104.busy()){
            val s=SignalLights.read(c)
            if(s.free!=null)entries+=Entry("Storage   ·   "+s.space+" available")
            if(s.percent!=null)entries+=Entry("Battery   ·   "+s.power+if(s.charging==true)"   ·   Charging" else "")
        }
        val pace=Deck104.prefs(c).getInt("pace.$id",0).coerceIn(0,3)
        // ViewFlipper.setFlipInterval is not a RemoteViews method. Use launcher-owned layouts.
        bind(c,v,entries,moving(c,id) && pace!=3,pace)
    }

    fun bind(c:Context,v:RemoteViews,entries:List<Entry>,animate:Boolean,pace:Int=0){
        val lines=entries.map{it.copy(line=it.line.replace(Regex("\\s+")," ").trim())}
            .filter{it.line.isNotEmpty()}.distinctBy{it.line}.take(if(animate)6 else 1)
        val roll=lines.size>1
        val reel=when(pace){1->R.id.slow1077;2->R.id.fast1077;else->R.id.reel113}
        val slot=if(roll)reel else R.id.fixed113
        for(k in listOf(R.id.slow1077,R.id.fast1077)){
            v.removeAllViews(k)
            v.setViewVisibility(k,if(roll && k==reel)View.VISIBLE else View.GONE)
        }
        v.removeAllViews(R.id.reel113)
        v.removeAllViews(R.id.fixed113)
        v.setViewVisibility(R.id.band113,if(lines.isEmpty())View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.reel113,if(roll && reel==R.id.reel113)View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.fixed113,if(roll)View.GONE else View.VISIBLE)
        lines.forEachIndexed{i,line->
            val row=RemoteViews(c.packageName,R.layout.item113)
            row.setTextViewText(R.id.index113,if(lines.size==1)"◆" else "${i+1}/${lines.size}")
            row.setTextViewText(R.id.news113,line.line.take(320))
            line.weather?.takeIf{it in 0..99}?.let{code->
                row.setViewVisibility(R.id.sky1076,View.VISIBLE)
                val glyph=android.graphics.Bitmap.createBitmap(64,64,android.graphics.Bitmap.Config.ARGB_8888)
                Sky111.icon(android.graphics.Canvas(glyph),32f,28f,code,line.day)
                row.setImageViewBitmap(R.id.sky1076,glyph)
                row.setContentDescription(R.id.sky1076,Sky111.condition(code))
            }
            line.tap?.let{row.setOnClickPendingIntent(R.id.item113,it)}
            v.addView(slot,row)
        }
    }
}
