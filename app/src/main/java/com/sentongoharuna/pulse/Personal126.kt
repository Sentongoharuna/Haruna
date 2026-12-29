package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import java.util.*
import kotlin.math.*

internal fun Face126.tileFace(k:Int,pref:TilePrefs106,labels:Map<Int,String>,actions:Map<Int,PendingIntent>,chart:Bitmap?,sample:Boolean){
    val value=labels[R.id.tile_value].orEmpty()
    val detail=labels[R.id.tile_detail].orEmpty()
    val title=labels[R.id.tile_label].orEmpty()
    val info=go("overview")
    val now=System.currentTimeMillis()
    val keys=listOf(R.id.tile_btn0,R.id.tile_btn1,R.id.tile_btn2)
    val buttons=keys.map{labels[it].orEmpty() to (actions[it]?:info)}
    when(k){
        0->{
            val r=if(sample)VpnReading107() else Vpn107.reading
            val toggle=actions[R.id.tile_body]?:buttons[1].second
            val on=r.verified && r.active
            val tint=if(on)green else if(r.active)gold else red
            start("DU VPN",Mark107.SHIELD,if(on)"On" else if(r.active)"Waiting" else "Off",tint)
            art(Dials111.vpnPower(r.active,on),16,62,191,191)
            tag("WireGuard",220,89,277,tint)
            text(if(r.active)r.title else if(value=="Other VPN")value else "Disconnected",220,134,280,34,white,true)
            text(if(!sample)Servers111.current(c) else "DU gateway",220,179,270,21)
            text(if(r.handshake>0)"Peer · "+Readings104.age(r.handshake,now) else "No verified handshake",220,217,270,17,gray)
            for(i in 1..3)taps(i,buttons[1].first to toggle,"VPN details" to info)
            metrics(4,"Received" to Link104.volume(r.rx),"Sent" to Link104.volume(r.tx),"Duration" to if(r.start>0)Servers111.clock(SystemClock.elapsedRealtime()-r.start) else "—")
            touch(4,"Transfer details",if(r.active)go("stats") else info)
            row(5,detail.substringBefore('\n'),detail.substringAfter('\n',"Network and traffic  ›"),go("network"))
        }
        1->{
            val left=pref.remaining(now)
            val paused=pref.pause112>0 && pref.end==0L
            val progress=when{
                paused->(pref.pause112*100/pref.span112.coerceAtLeast(1)).toInt()
                pref.end==0L->100
                else->100-pref.progress(now)
            }
            start(title,Mark107.TIMER,if(paused)"Paused" else if(left>0)"Running" else "Timer",accent)
            ring(116,154,77,progress)
            text("$progress%",37,144,158,34,white,true,true)
            text("LEFT",38,181,156,15,gray,true,true)
            tag(if(left>0)"Remaining" else if(paused)"Paused" else "Countdown",258,100,236)
            if(left>0){
                v.setViewVisibility(R.id.timer126,View.VISIBLE)
                v.setChronometerCountDown(R.id.timer126,true)
                v.setChronometer(R.id.timer126,SystemClock.elapsedRealtime()+left,null,true)
                v.setTextViewTextSize(R.id.timer126,TypedValue.COMPLEX_UNIT_DIP,min(frame.w/11f,frame.h/rows*.73f).coerceIn(14f,42f))
            }else{
                v.setChronometer(R.id.timer126,SystemClock.elapsedRealtime(),null,false)
                text(value,252,160,245,47,white,true,true)
            }
            text(detail,229,219,270,17,gray,true,true)
            for(i in 1..3)touch(i,detail,info)
            repeat(61){i->rect(21+i*8,268,4,if(i%5==0)37 else 22,if(i*100<progress*60)accent else 0x40ffffff,2)}
            touch(4,"Timer settings",info)
            buttons(5,-1,*listOf(5,15,30,60).map{"$it min" to go("time$it")}.toTypedArray())
        }
        else->{
            val cycle=actions[R.id.tile_label]?:info
            start("Calendar",Mark107.CAL,title.substringBefore("  ·"),accent)
            buttons(1,1,"‹ Prev" to buttons[0].second,title.substringAfter("·").trim().trimEnd('▾') to cycle,"Next ›" to buttons[2].second)
            if(chart!=null)art(chart,22,128,476,184)
            else{
                lines(value,25,165,465,2,31)
                lines(detail,25,248,460,2,19,gray)
            }
            for(i in 2..4)touch(i,"$title. Switch day, week or month",cycle)
            row(5,if(chart!=null)value else "Calendar sources",if(chart!=null)detail else pages["visible112"]?.body.orEmpty(),info)
            foot(1,"Sources" to go("visible112"),"Today" to buttons[1].second,"+ Event" to go("add112"))
            return
        }
    }
    foot(1,*buttons.toTypedArray())
}

internal fun Face126.journalFace(k:Int,title:String,value:String,detail:String,image:Bitmap?,feed:List<Ticker113.Entry>,
    actions:List<Pair<String,PendingIntent>>,body:PendingIntent,sync:PendingIntent){
    val info=go("personal")
    val date=Journal111.stamp(System.currentTimeMillis(),"EEE d MMM")
    start(Ids126.names[number-1],listOf(Mark107.SUN,Mark107.CAL,Mark107.PULSE,Mark107.FILE,Mark107.STACK)[k],date,accent)
    taps(0,"Refresh" to sync,"More controls" to more)
    if(k==3){
        rect(19,65,482,178,accent,19)
        text(title,36,94,445,17,black,true)
        lines(value,36,137,443,2,24,black)
        text(detail,36,215,440,18,black)
        for(i in 1..3)touch(i,"$value. $detail",info)
    }else{
        tag(title,23,81,467,accent)
        text(value,23,112,469,26,white,true)
        touch(1,"$title. $value",info)
        if(image!=null)art(image,22,134,476,114)
        else{
            rect(19,135,482,111,dim(accent,21))
            icon(listOf(Mark107.SUN,Mark107.CAL,Mark107.PULSE,Mark107.FILE,Mark107.STACK)[k],31,153,71)
            lines(detail.ifBlank{date},115,164,362,3,19)
        }
        for(i in 2..3)touch(i,"$detail. Next reading",body)
    }
    val line=feed.getOrNull(0)
    row(4,if(image!=null)detail.substringBefore('\n') else line?.line?:date,
        if(image!=null)detail.substringAfter('\n',line?.line?:date) else title,line?.tap?:info)
    val next=feed.getOrNull(1)
    row(5,next?.line?:"$title · More details",feed.getOrNull(2)?.line?:"Tap for details and settings",next?.tap?:info)
    foot(1,*actions.map{(label,intent)->
        label to intent
    }.toTypedArray())
}

