package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Only a page key goes in the trail. Rebuild both the reading and the optional
 * launch token from the current provider, never from another copy or a saved Intent. */
internal object Actions1074 {
    const val PREFIX="actions1074."
    fun choices(key:String,keys:List<String>):List<String>{
        val preferred=when{
            key in listOf("advanced","studio112")->listOf("layout","colour","point","weight","digits","spacing","heading")
            key=="permissions107"->listOf(Pages1072.STATUS,"shield","network","sources")
            key=="networkTools"->listOf("network","stats","sources")
            key.startsWith("entry") || key.startsWith("du") || key.startsWith("read")->
                listOf("desk1073","activity","missed","files","network","shield")
            key in listOf("visible112","add112","overview")->listOf("agenda1071","view10720","view10721","view10722","time5","time15","time30","time60","stats")
            key.startsWith("article") || key in listOf("licence","report")->listOf("sources","region","map","network")
            else->keys.filter{it.startsWith("plan1072.")} + listOf("activity","missed","files","shield","network","layout")
        }
        return (preferred + listOf("network","layout",Pages1072.STATUS)).distinct().filter{it!=key && it in keys}
    }
    fun panel(c:Context,id:Int,key:String,pages:Map<String,Page108.Section>,short:Boolean,number:Int):RemoteViews {
        val source=pages[key]
        val name=source?.label.orEmpty().replace("↗","").trim().ifEmpty{"Open tool"}
        val available=source?.target!=null && !Monitor125.busy()
        val rows=mutableListOf<Scroll125.Entry>()
        if(source!=null)rows.add(Scroll125.Entry(key,source.title,
            listOf(source.body,source.detail).filter{it.isNotBlank()}.distinct().joinToString("\n")))
        val cards=Catalog1077.cards(c,number)
        val nearby=cards.filter{it.key in pages && key in it.matches(pages.keys)}.map{it.key}
        for(k in (nearby + choices(key,pages.keys.toList())).distinct()){
            val s=pages.getValue(k)
            rows.add(Scroll125.Entry(k,s.title+"   ›",s.body.ifBlank{s.detail}))
        }
        rows.add(Scroll125.Entry(Pages1072.INDEX,"All pages   ›","Browse this widget"))
        return RemoteViews(c.packageName,R.layout.actions1074).apply{
            setViewVisibility(R.id.actionsHeader1074,if(short)View.GONE else View.VISIBLE)
            Choice1077.accent(this,R.id.launch1074,Catalog1077.accent(number))
            setTextColor(R.id.title108,android.graphics.Color.WHITE)
            val demo=cards.indexOfFirst{it.key==PREFIX+key}.coerceAtLeast(0)
            setOnClickPendingIntent(R.id.study1077,Page108.key(c,id,"go",Catalog1077.PREVIEW+demo))
            setTextViewText(R.id.title108,source?.title?:"Page no longer available")
            setOnClickPendingIntent(R.id.title108,Page108.key(c,id,"go",Pages1072.INDEX))
            setOnClickPendingIntent(R.id.back108,Page108.key(c,id,"back"))
            setOnClickPendingIntent(R.id.home1071,Page108.key(c,id,"home126"))
            setOnClickPendingIntent(R.id.refresh108,Page108.key(c,id,"refresh"))
            setTextViewText(R.id.launch1074,if(available)"$name  ↗" else if(source==null)"All pages" else "Busy · Refresh")
            setContentDescription(R.id.launch1074,if(available)"Open separately · $name" else if(source==null)"All pages" else "Refresh")
            setOnClickPendingIntent(R.id.launch1074,when{
                available->source?.target
                source==null->Page108.key(c,id,"go",Pages1072.INDEX)
                else->Page108.key(c,id,"refresh")
            })
            val template=Intent(c,PageReceiver108::class.java).setAction("du.actions1074.$id")
                .putExtra("op","scroll").putExtra("id",id)
            Scroll125.bind(c,this,template,rows.mapIndexed{i,row->
                if(i==0 && source!=null)row.copy(number=number,lead=true,text="Opens separately on confirmation\n"+row.text)
                else row.copy(number=number)
            },id)
        }
    }
}
