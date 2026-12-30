package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import java.util.Calendar
import java.util.TimeZone
import org.json.JSONObject

/** Only the selected row may allocate a chart. Unknown values never become samples. */
internal object Chart1077 {
    fun make(c:Context,id:Int,n:Int,key:String,page:Page108.Section,pages:Map<String,Page108.Section>):Bitmap? {
        if(Monitor125.busy())return null
        val ink=Catalog1077.accent(n)
        val now=System.currentTimeMillis()
        return when{
            key in Choice1077.options -> Choice1077.preview(c,id,n)
            n==29 && page.title in listOf("Live history","Connection","Traffic") -> Dials111.history().takeIf{it.size>=2}?.let{Dials111.graph(it)}
            n==28 && (key=="power1072" || key in listOf("focus.0","focus.2","focus.3")) ->
                Vpn107.reading.let{Dials111.vpnPower(it.active,it.verified)}
            n==35 && (key=="power1072" || key.startsWith("focus.")) -> {
                val p=Tiles106.read(c,id)
                if(p.end>0 && p.start>0)Dials111.rings(listOf("Elapsed" to p.progress(now),"Remaining" to 100-p.progress(now)),ink) else null
            }
            n==36 && (key.startsWith("view1072") || key in listOf("focus.0","focus.1","focus.2","agenda1071")) -> {
                val p=Tiles106.read(c,id)
                val today=Calendar.getInstance()
                val month=key=="view10722" || key=="focus.0" || key=="focus.1"
                val shift=when(key){"focus.0"->-1;"focus.1"->1;else->0}
                val offset=(if(month && p.view111==3 || !month && p.view111==2)p.offset else 0)+shift
                TileArt106.calendar(Calendar106Model.anchor(today,month,p.monday,offset),today,month,p.monday,ink,0)
            }
            n==38 && (key=="personal" || key.startsWith("focus.")) -> {
                val p=Journal111.prefs(c)
                val goal=p.getInt("goal$id",1).coerceIn(1,99)
                val days=Journal111.habitDays(p,id,now)
                Dials111.rings(listOf("Today" to (days.last()*100/goal).coerceIn(0,100),"Past week" to days.count{it>=goal}*100/7),ink)
            }
            n==34 && (key.startsWith("forecast1072") || key in listOf("focus.2","personal")) -> {
                val p=Journal111.prefs(c)
                val data=runCatching{JSONObject(p.getString("sky"+Sky111.region(p,id),"")!!)}.getOrNull()?:return null
                val hours=data.optJSONObject("hourly")?:return null
                val first=Sky111.hour(hours,now).takeIf{it>=0}?:return null
                val i=first+pages.keys.filter{it.startsWith("forecast1072")}.indexOf(key).coerceAtLeast(0)
                if(i+5>(hours.optJSONArray("time")?.length()?:0))null
                else Sky111.timeline(hours,i,TimeZone.getTimeZone(data.optString("timezone")),hours.optJSONArray("is_day")?.optInt(i)!=0)
            }
            n in 19..27 && key=="progress1072" && !Call76.locked(c) -> Dials111.rings(listOf("Shot list" to DevelopUgandaV269StoryDeskStore.progress(c)),ink)
            else->null
        }
    }
}
