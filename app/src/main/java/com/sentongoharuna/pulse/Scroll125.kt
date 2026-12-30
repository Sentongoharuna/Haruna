package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Never put private row contents in a PendingIntent, service URI or persistent collection. */
internal object Scroll125 {
    data class Entry(val key:String,val title:String,val text:String,val number:Int=0,val lead:Boolean=false,val graph:android.graphics.Bitmap?=null)
    data class Snapshot(val version:Long,val rows:List<Entry>,val browser:Boolean)
    val legacy=ConcurrentHashMap<Int,Snapshot>()
    private val sequence=AtomicLong()
    fun row(c:Context,item:Entry,browser:Boolean)=RemoteViews(c.packageName,
        if(browser)R.layout.row1072 else R.layout.entry125).apply{
        setTextViewText(R.id.tag125,item.title)
        setTextViewText(R.id.content125,item.text)
        if(browser && item.number>0){
            val color=Catalog1077.accent(item.number)
            val prefix=item.title.substringBefore("    ","")
            val ordinal=prefix.isNotEmpty() && prefix.all{it.isDigit()} && !item.lead
            setViewVisibility(R.id.ordinal1077,if(ordinal)View.VISIBLE else View.GONE)
            setTextViewText(R.id.ordinal1077,if(ordinal)prefix else "")
            setTextColor(R.id.ordinal1077,color)
            if(ordinal)setTextViewText(R.id.tag125,item.title.substringAfter("    "))
            setTextColor(R.id.tag125,if(item.lead)color else 0xfff9faf6.toInt())
            setTextViewTextSize(R.id.tag125,android.util.TypedValue.COMPLEX_UNIT_SP,if(item.lead)19f else 16f)
            setTextViewTextSize(R.id.content125,android.util.TypedValue.COMPLEX_UNIT_SP,if(item.lead)16f else 14f)
            setViewVisibility(R.id.badge1077,if(item.lead && item.graph==null)View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.badge1077,if(item.lead && item.graph==null)Catalog1077.badge(c,item.number) else null)
            setViewVisibility(R.id.chart1077,if(item.graph==null)View.GONE else View.VISIBLE)
            setImageViewBitmap(R.id.chart1077,item.graph)
            setViewVisibility(R.id.content125,if(item.text.isBlank())View.GONE else View.VISIBLE)
        }
        setOnClickFillInIntent(R.id.entry125,Intent().putExtra("destination125",item.key))
    }

    @Suppress("DEPRECATION")
    fun bind(c:Context,view:RemoteViews,template:Intent,rows:List<Entry>,id:Int){
        val browser=template.component?.className==PageReceiver108::class.java.name
        view.setViewVisibility(R.id.scroll125,View.VISIBLE)
        val flags=PendingIntent.FLAG_UPDATE_CURRENT or if(Build.VERSION.SDK_INT>=31)PendingIntent.FLAG_MUTABLE else 0
        view.setPendingIntentTemplate(R.id.scroll125,PendingIntent.getBroadcast(c,id,template,flags))
        if(Build.VERSION.SDK_INT>=31){
            val items=RemoteViews.RemoteCollectionItems.Builder()
            rows.forEachIndexed{i,r->items.addItem(i.toLong(),row(c,r,browser))}
            view.setRemoteAdapter(R.id.scroll125,items.build())
        }else{
            // Before Android 12 the launcher binds a separate factory for each intent URI.
            val snap=Snapshot(sequence.incrementAndGet(),rows,browser)
            legacy[id]=snap
            val service=Intent(c,Rows1072Service::class.java)
                .setData(Uri.parse("durows://widget/$id/${snap.version}"))
            view.setRemoteAdapter(R.id.scroll125,service)
        }
        view.setScrollPosition(R.id.scroll125,0)
    }
}

class Rows1072Service:RemoteViewsService(){
    override fun onGetViewFactory(intent:Intent):RemoteViewsFactory{
        val id=intent.data?.pathSegments?.getOrNull(0)?.toIntOrNull()?:-1
        val version=intent.data?.lastPathSegment?.toLongOrNull()
        val app=applicationContext
        return object:RemoteViewsFactory{
            fun current()=Scroll125.legacy[id]?.takeIf{it.version==version}
            override fun onCreate(){
                // A recreated service has no process-local data. Rebuild under today's grants.
                if(id<=0 || Scroll125.legacy.containsKey(id))return
                val owner=AppWidgetManager.getInstance(app).getAppWidgetInfo(id)?.provider?:return
                if(owner.packageName==app.packageName)app.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .setComponent(owner).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
            }
            override fun onDestroy()=Unit
            override fun onDataSetChanged()=Unit
            override fun getCount()=current()?.rows?.size?:0
            override fun getViewAt(position:Int):RemoteViews?{
                val snap=current()?:return null
                val item=snap.rows.getOrNull(position)?:return null
                return Scroll125.row(app,item,snap.browser)
            }
            override fun getLoadingView():RemoteViews?=null
            override fun getViewTypeCount()=1
            override fun getItemId(position:Int)=position.toLong()
            override fun hasStableIds()=false
        }
    }
}
