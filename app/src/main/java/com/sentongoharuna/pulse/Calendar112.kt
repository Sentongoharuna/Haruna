package com.sentongoharuna.pulse

import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.widget.RemoteViews
import java.util.*

internal object Calendar112 {
    fun weekend(day:Int)=day==Calendar.SATURDAY || day==Calendar.SUNDAY
    fun cycle(p:TilePrefs106,monthly:Boolean):TilePrefs106{
        val current=p.view111.takeIf{it!=0}?:if(monthly)3 else 2
        return p.copy(view111=current%3+1,offset=0)
    }
    fun offset(from:Calendar,to:Calendar):Int{
        fun date(c:Calendar):Long{
            val utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            utc.clear()
            utc.set(c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DATE))
            return utc.timeInMillis/86400000L
        }
        return (date(to)-date(from)).coerceIn(-520,520).toInt()
    }
    fun sources(c:Context):String{
        if(c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)
            return "Enable events to include visible Google and device calendars."
        if(Load104.busy())return "Calendar checks pause during capture."
        return runCatching{
            val uri=CalendarContract.Calendars.CONTENT_URI
            c.contentResolver.query(uri,arrayOf(CalendarContract.Calendars.ACCOUNT_TYPE,CalendarContract.Calendars.SYNC_EVENTS),"visible=1",null,null)?.use{r->
                var google=0;var syncing=0
                while(r.moveToNext())if(r.getString(0)=="com.google"){
                    google++
                    if(r.getInt(1)==1)syncing++
                }
                "${r.count} visible calendars · $google Google · $syncing Google calendars enabled for sync"
            }
        }.getOrNull()?:"Calendar list unavailable"
    }
}
internal object Clock112 {
    val labels=listOf("Auto","12 h","24 h")
    fun pattern(mode:Int,system24:Boolean)=if(mode==2 || mode==0 && system24)"HH:mm:ss" else "h:mm:ss a"
    fun setup(c:Context,id:Int,r:RemoteViews,view:Int,small:Boolean=false){
        val mode=Deck104.prefs(c).getInt("clock112.$id",0)
        r.setCharSequence(view,"setFormat12Hour",pattern(mode,false))
        r.setCharSequence(view,"setFormat24Hour",pattern(mode,true))
        if(!small)r.setTextViewTextSize(view,android.util.TypedValue.COMPLEX_UNIT_SP,if(mode==2)22f else 18f)
    }
}
