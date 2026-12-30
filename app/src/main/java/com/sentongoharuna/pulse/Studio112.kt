package com.sentongoharuna.pulse

import android.appwidget.*
import android.content.*
import android.graphics.*
import android.util.*
import android.view.View
import android.widget.RemoteViews
import org.xmlpull.v1.XmlPullParser
import java.io.File
import kotlin.math.*

internal object Studio112 {
    fun prefs(c:Context)=c.duSharedPreferences("du.design112",0)
    fun intent(c:Context,id:Int)=Intent(c,Studio112Activity::class.java).putExtra("copy",id)
    fun saved(c:Context,id:Int):Theme112?{
        if(id<=0)return null
        val p=prefs(c)
        if(p.contains("copy$id"))return Theme112.read(p.getString("copy$id",null))
        if(!p.getBoolean("defaults",false))return null
        val key=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?.className?:return null
        return default(c,key)
    }
    fun default(c:Context,key:String)=Theme112.read(prefs(c).getString("type$key",null))
    fun store(c:Context,id:Int,theme:Theme112?,future:Boolean):Boolean{
        val m=AppWidgetManager.getInstance(c)
        val owner=m.getAppWidgetInfo(id)?.provider?.takeIf{it.packageName==c.packageName}?:return false
        val p=prefs(c)
        val edit=p.edit()
        if(future){
            val key="type"+owner.className
            // Snapshot inherited choices so changing the picker never restyles existing copies.
            for(other in m.getAppWidgetIds(owner))if(other!=id && !p.contains("copy$other"))
                edit.putString("copy$other",p.getString(key,""))
            edit.putString(key,theme?.encode()).putBoolean("defaults",true)
            edit.remove("picker"+owner.className)
        }
        edit.putString("copy$id",theme?.encode().orEmpty()).apply()
        c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(owner)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
        if(future)Picker112.schedule(c,owner)
        return true
    }
    fun forget(c:Context,ids:IntArray){
        Deck104.prefs(c).edit().also{e->ids.forEach{
            Trail1071.clear(e,it)
            e.remove("tools126.$it").remove("pace.$it")
            PhoneLinks1078.forget(c,it)
            Delivery1071.clear(it)
            Scroll125.legacy.remove(it)
        }}.apply()
        prefs(c).edit().also{e->ids.forEach{e.remove("copy$it")}}.apply()
        clean(c)
    }
    fun file(c:Context,key:String)=File(c.noBackupFilesDir,"surface112-$key.jpg")
    fun clean(c:Context){
        val app=c.applicationContext
        Deck104.executor.execute{
            val used=prefs(app).all.values.filterIsInstance<String>().mapNotNull{Theme112.read(it)?.photo}.toSet()
            app.noBackupFilesDir.listFiles()?.filter{it.name.matches(Regex("surface112-[0-9a-f]{32}.jpg"))}?.forEach{
                if(it.nameWithoutExtension.removePrefix("surface112-") !in used && System.currentTimeMillis()-it.lastModified()>86400000L)it.delete()
            }
        }
    }
    private val layers=object:LruCache<String,Bitmap>(5*1024*1024){
        override fun sizeOf(key:String,value:Bitmap)=value.byteCount
    }
    fun rgb(v:Int)=v or Color.BLACK
    private fun alpha(v:Int,a:Int)=Color.argb(a.coerceIn(0,255),Color.red(v),Color.green(v),Color.blue(v))
    fun art(c:Context,t:Theme112,w:Int,h:Int):Bitmap{
        val a=w.coerceIn(80,520)
        val b=h.coerceIn(60,550)
        val key=t.encode()+"/$a/$b"
        layers.get(key)?.let{return it}
        // Android charges every bitmap, including hidden views and size variants, to one budget.
        val density=minOf(1.45f,400f/max(a,b),sqrt(78000f/(a*b)))
        val img=Bitmap.createBitmap((a*density).roundToInt(),(b*density).roundToInt(),Bitmap.Config.ARGB_8888)
        val cv=Canvas(img)
        cv.scale(density,density)
        val stroke=t.width/10f
        val margin=stroke/2+.6f
        val box=RectF(margin,margin,a-margin,b-margin)
        val radius=min(t.radius.toFloat(),min(a,b)*.38f)
        val path=Path().apply{addRoundRect(box,radius,radius,Path.Direction.CW)}
        val angle=Math.toRadians(t.angle.toDouble())
        val cos=cos(angle).toFloat()
        val sin=sin(angle).toFloat()
        val extent=(abs(cos)*a+abs(sin)*b)*.5f
        val x=a*.5f
        val y=b*.5f
        val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val opacity=t.opacity*255/100
        p.shader=LinearGradient(x-extent*cos,y-extent*sin,x+extent*cos,y+extent*sin,
            alpha(t.from,opacity),alpha(t.to,opacity),Shader.TileMode.CLAMP)
        cv.drawPath(path,p)
        cv.save()
        cv.clipPath(path)
        p.shader=null
        val light=opacity*t.detail/100
        if(t.photo.isNotEmpty() && t.photoMix>0){
            BitmapFactory.decodeFile(file(c,t.photo).path)?.let{pic->
                val factor=max(a.toFloat()/pic.width,b.toFloat()/pic.height)
                val dx=pic.width*factor/2;val dy=pic.height*factor/2
                p.alpha=opacity*t.photoMix/100
                cv.drawBitmap(pic,null,RectF(x-dx,y-dy,x+dx,y+dy),p)
                pic.recycle()
            }
        }
        p.color=alpha(t.edge,light/3)
        when(t.pattern){
            1->{
                p.shader=RadialGradient(a*.9f,0f,max(a,b)*.72f,alpha(t.edge,light/2),alpha(t.edge,0),Shader.TileMode.CLAMP)
                cv.drawRect(box,p);p.shader=null
                p.color=alpha(0xffffff,light/5)
                cv.drawRect(0f,0f,a.toFloat(),1.6f,p)
            }
            2->for(i in 8..a step 12)for(j in 8..b step 12)cv.drawCircle(i.toFloat(),j.toFloat(),.72f,p)
            3->{
                p.style=Paint.Style.STROKE;p.strokeWidth=.65f
                for(i in 0..13)cv.drawPath(Path().apply{
                    moveTo(-5f,b*.62f+i*5);cubicTo(a*.4f,b*.15f+i*9,a*.53f,b*1.2f-i*2,a+8f,b*.2f+i*4)
                },p)
            }
            4->{
                p.style=Paint.Style.STROKE;p.strokeWidth=.65f
                for(i in 0..9)cv.drawCircle(a*.91f,b*.24f,24+i*9f,p)
            }
            5->{
                val palette=intArrayOf(0x22d1ae,0xffb64b,0xfc3560,0x736df7,0xe1e9ed)
                for(i in 0..a/9)for(j in 0..b/9){
                    val seed=(i*47+j*71+i*j*11)%97
                    if(seed>94-i*54/max(1,a/9) && (j<3 || j>=b/9-2 || i>a/9-5)){
                        p.color=alpha(palette[seed%5],if(i>a/9-3)light else light/3)
                        cv.drawCircle(a-6f-(a/9-i)*9f,6+j*9f,if(seed%4==0)2.25f else 1.45f,p)
                    }
                }
            }
            6->{
                p.strokeWidth=1.3f
                for(i in 0..40){
                    val pos=radius+i*(a-2*radius)/40f
                    val len=if(i%5==0)6f else 3f
                    p.color=alpha(t.edge,if(i%5==0)light else light/2)
                    cv.drawLine(pos,4f,pos,4+len,p)
                    cv.drawLine(pos,b-4f,pos,b-4-len,p)
                }
                p.color=alpha(t.edge,light)
                for(u in listOf(12f,a-12f))for(v in listOf(12f,b-12f))cv.drawCircle(u,v,2.3f,p)
            }
            8,9->{
                val step=t.interval*2f
                p.strokeWidth=(stroke*.55f).coerceIn(.5f,1.5f)
                var pos=-b.toFloat()
                while(pos<a+b){
                    if(t.pattern==8)cv.drawLine(0f,pos,a.toFloat(),pos,p)
                    else{
                        cv.drawLine(pos,0f,pos+b*.58f,b.toFloat(),p)
                        cv.drawLine(pos,0f,pos-b*.58f,b.toFloat(),p)
                    }
                    pos+=step
                }
            }
            7->{
                p.strokeWidth=1.25f
                for(i in 1..min(29,a/6)){
                    val end=i*4f
                    cv.drawLine(a-end,b.toFloat(),a.toFloat(),b-end,p)
                }
            }
        }
        cv.restore()
        Frame113.draw(cv,t,box,path,radius)
        layers.put(key,img)
        return img
    }

    // Read resource metadata once, without inflating a widget or inspecting its private values.
    private const val ns="http://schemas.android.com/apk/res/android"
    private data class Label(val id:Int,val sp:Int,val heading:Boolean)
    private val cache=java.util.concurrent.ConcurrentHashMap<Int,List<Label>>()
    private fun labels(c:Context,layout:Int):List<Label>{
        cache[layout]?.let{return it}
        val list=mutableListOf<Label>()
        c.resources.getLayout(layout).use{xml->
            while(xml.next()!=XmlPullParser.END_DOCUMENT){
                if(xml.eventType!=XmlPullParser.START_TAG)continue
                if(xml.name=="include"){
                    val child=xml.getAttributeResourceValue(null,"layout",0)
                    if(child!=0)list.addAll(labels(c,child))
                }
                if(!xml.name.endsWith("TextView"))continue
                val id=xml.getAttributeResourceValue(ns,"id",0)
                if(id==0)continue
                val name=c.resources.getResourceEntryName(id)
                if(name=="vpn114" || name.startsWith("signal") || name.startsWith("lamp") || name.startsWith("d103key"))continue
                val sp=xml.getAttributeValue(ns,"textSize")?.substringBefore("sp")?.toFloatOrNull()?.roundToInt()?:0
                list.add(Label(id,sp,name.contains("title") || name.endsWith("_label") || name=="name108"))
            }
        }
        cache[layout]=list
        return list
    }
    fun finish(c:Context,id:Int,remote:RemoteViews):RemoteViews{
        val t=saved(c,id)?:return remote
        val f=Frame108.read(c,id)
        return decorate(c,remote,t,if(f.known)f.w else 366,if(f.known)f.h else 218)
    }
    fun decorate(c:Context,r:RemoteViews,t:Theme112,w:Int,h:Int):RemoteViews{
        // A separate outer layout forces the launcher to restore native styling on Reset.
        val outer=RemoteViews(c.packageName,R.layout.studio112_surface)
        outer.putImage112(R.id.art112,art(c,t,w,h))
        val pad=c.dp76(if(w<140 || h<100)min(t.inset,2) else t.inset)
        outer.setViewPadding(R.id.slot112,pad,pad,pad,pad)
        val root=when(r.layoutId){
            in Grids107.layouts->R.id.plate126
            R.layout.page108,R.layout.page_strip109->R.id.panel108
            R.layout.du_photo_widget->R.id.still_widget_card
            R.layout.du_field_widget->R.id.field_widget_card
            R.layout.fm58_widget,R.layout.fm61_watch->R.id.fm58_root
            R.layout.du_desk93,R.layout.du_compact93,R.layout.du_desk86,R.layout.du_compact90->R.id.glass93_root
            else->R.id.mw_root
        }
        val bg=when(r.layoutId){
            R.layout.tile106->R.id.tile_bg
            R.layout.deck104,R.layout.du_world103,R.layout.du_phone103->R.id.deck_bg
            R.layout.strip109,R.layout.instrument108->R.id.face108
            else->R.id.signal_edge
        }
        if(r.layoutId !in Grids107.layouts)r.setViewVisibility(bg,View.GONE)
        r.setInt(root,"setBackgroundResource",0)
        for(l in labels(c,r.layoutId)){
            r.setTextColor(l.id,rgb(if(l.heading)t.edge else t.ink))
            if(t.scale!=100 && l.sp in 9..25){
                val scale=if(w<200 || h<120)min(100,t.scale) else t.scale
                r.setTextViewTextSize(l.id,TypedValue.COMPLEX_UNIT_SP,(l.sp*scale/100f).coerceIn(10f,27f))
            }
        }
        if(t.lamp>0 && r.layoutId !in Grids107.layouts){
            r.setViewVisibility(R.id.alienTrack105,View.GONE)
            r.setViewVisibility(R.id.alienLamp105,View.GONE)
            r.setViewVisibility(R.id.lamp_pulse,View.GONE)
            r.setViewVisibility(R.id.lamp_static,if(t.lamp==2)View.GONE else View.VISIBLE)
            if(t.lamp==2)r.setViewVisibility(R.id.signal_lamp,View.GONE)
        }
        outer.removeAllViews(R.id.slot112)
        outer.addView(R.id.slot112,r)
        return outer
    }
}

// Android's bitmap allowance varies by launcher. Rebuild with smaller artwork
// on rejection, preserving live text, timers, layout and PendingIntents.
private val lean112=ThreadLocal<Boolean>()
internal fun RemoteViews.putImage112(view:Int,bitmap:Bitmap?){
    if(lean112.get()!=true || bitmap==null || bitmap.byteCount<4096){
        setImageViewBitmap(view,bitmap)
    }else{
        setImageViewBitmap(view,Bitmap.createScaledBitmap(bitmap,max(1,bitmap.width/3),max(1,bitmap.height/3),true))
    }
}
internal fun AppWidgetManager.post112(id:Int,make:()->RemoteViews)=post112(id,{updateAppWidget(id,it)},make)
internal fun AppWidgetManager.post112(id:Int,publish:(RemoteViews)->Unit,make:()->RemoteViews){
    Delivery1071.send(id){
    val full=make()
    try{publish(full)}
    catch(e:IllegalArgumentException){
        if(e.message?.contains("bitmap",true)!=true)throw e
        lean112.set(true)
        try{publish(make())}finally{lean112.remove()}
    }
    }
}
