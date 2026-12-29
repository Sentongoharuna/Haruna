package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Launcher-owned scrolling. Supply only the same privacy-filtered rows as the paged view. */
internal object Scroll125 {
    data class Entry(val key:String,val title:String,val text:String)
    @android.annotation.TargetApi(31)
    fun bind(c:Context,view:RemoteViews,template:Intent,rows:List<Entry>){
        val items=RemoteViews.RemoteCollectionItems.Builder()
        rows.forEachIndexed{i,row->
            val entry=RemoteViews(c.packageName,R.layout.entry125)
            entry.setTextViewText(R.id.tag125,row.title)
            entry.setTextViewText(R.id.content125,row.text)
            entry.setOnClickFillInIntent(R.id.entry125,Intent().putExtra("destination125",row.key))
            items.addItem(i.toLong(),entry)
        }
        view.setViewVisibility(R.id.scroll125,View.VISIBLE)
        view.setPendingIntentTemplate(R.id.scroll125,PendingIntent.getBroadcast(c,0,template,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE))
        view.setRemoteAdapter(R.id.scroll125,items.build())
        view.setScrollPosition(R.id.scroll125,0)
    }
}
