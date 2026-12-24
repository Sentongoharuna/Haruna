package com.sentongoharuna.pulse

import android.content.Context
import java.util.Date
import java.text.DateFormat

// The existing authenticated mailbox authorises progress only for the recipient
// of a pending invitation. Preserve each distinct step even when packets reorder.
internal class Trail952{
    val events=linkedMapOf<String,Long>()
    fun add(step:String,time:Long){
        if(step in labels && step !in events)events[step]=time
    }
    fun describe(clock:(Long)->String)=events.entries.sortedBy{it.value}.joinToString("\n"){clock(it.value)+"   "+labels[it.key]}
    companion object{
        val labels=mapOf("sent" to "Server accepted invitation","wake91" to "Call push received","received" to "Invitation received",
            "alert" to "Incoming notification posted","ringing" to "Ringtone playback started","screen" to "Call screen focused",
            "answering" to "Answer requested","connected" to "Call channel connected")
    }
}
internal object Receipts952{
    private data class Entry(val owner:String,val id:String,val trail:Trail952=Trail952())
    private var sent:Entry?=null
    private var received:Entry?=null
    @Synchronized fun start(id:String){sent=Entry(Cloud84.me,id)}
    @Synchronized fun event(id:String,step:String,outgoing:Boolean){
        if(id.isBlank()||step !in Trail952.labels)return
        val user=Cloud84.me
        val entry=if(outgoing)sent else received
        if(entry?.id==id && entry.owner==user)entry.trail.add(step,System.currentTimeMillis())
        else if(!outgoing && step!="connected"){
            received=Entry(user,id).also{it.trail.add(step,System.currentTimeMillis())}
        }
    }
    fun connected(id:String){
        event(id,"connected",true)
        event(id,"connected",false)
    }
    @Synchronized fun text(c:Context):String{
        val user=c.applicationContext.duSharedPreferences("network84",Context.MODE_PRIVATE).getString("me","")
        val fmt=DateFormat.getTimeInstance(DateFormat.MEDIUM)
        fun block(title:String,e:Entry?):String{
            if(e==null||e.owner!=user)return ""
            return "\n"+title+"\n"+e.trail.describe{fmt.format(Date(it))}.ifBlank{"Waiting for evidence"}
        }
        val rows=block("Outgoing • local receipt times",sent)+block("Incoming • local events",received)
        return if(rows.isEmpty())"No call steps in this app session."
        else rows.trim()+"\nMissing events are unconfirmed. Check actual sound and visibility on both phones."
    }
    @Synchronized fun clear(){sent=null;received=null}
}
