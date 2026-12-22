package com.sentongoharuna.pulse

import java.util.UUID

internal fun newDuId() = UUID.randomUUID().toString()

/** Map digits back to the original formatted number so the correct substring is marked. */
internal fun duHits(value:String, query:String, phone:Boolean=false):List<IntRange> {
    if(query.isBlank()) return emptyList()
    val numeric=phone && query.all{it.isDigit() || it in "+ ().-"}
    val offsets=value.indices.filter{!numeric || value[it].isDigit()}
    val needle=if(numeric) query.filter(Char::isDigit) else query
    if(needle.isEmpty())return emptyList()
    val haystack=if(numeric)value.filter(Char::isDigit) else value
    val ranges=mutableListOf<IntRange>()
    var start=0
    while(start<haystack.length){
        val index=haystack.indexOf(needle,start,true)
        if(index<0)break
        ranges.add(offsets[index]..offsets[index+needle.length-1])
        start=index+needle.length
    }
    return ranges
}

internal enum class DuDelivery { Queued, Sent, Delivered, Failed, Received }
internal data class DuLine(val id:String,val body:String,var state:DuDelivery,var tries:Int=0)
internal class DuJournal(val call:String) {
    private val rows=linkedMapOf<String,DuLine>()
    val lines get()=rows.values.toList()
    var note=""
    var draft=""
    fun write(body:String):DuLine {
        require(body.isNotBlank() && body.length<=1000)
        return DuLine(newDuId(),body,DuDelivery.Queued).also{rows[it.id]=it}
    }
    fun received(id:String,body:String):Boolean {
        if(id.isBlank() || id in rows || body.isBlank() || body.length>1000)return false
        rows[id]=DuLine(id,body,DuDelivery.Received)
        return true
    }
    fun restoreSent(id:String,body:String){rows[id]=DuLine(id,body,DuDelivery.Delivered)}
    fun delivered(id:String) {
        val row=rows[id] ?: return
        if(row.state!=DuDelivery.Received)row.state=DuDelivery.Delivered
    }
    fun eraseText(){rows.clear();draft=""}
    fun unsent()=lines.filter{it.state!=DuDelivery.Delivered && it.state!=DuDelivery.Received}
    fun snapshot()=lines.filter{it.state==DuDelivery.Delivered || it.state==DuDelivery.Received}
        .joinToString("\n"){(if(it.state==DuDelivery.Received)"Peer" else "Me")+": "+it.body}
}

internal class DuExportGrant(private val call:String,private val peer:String,val request:String,
    private val deadline:Long,val snapshot:String) {
    private var accepted=false
    private var used=false
    fun approve(id:String,remote:String,token:String,now:Long):Boolean {
        if(accepted || used || call!=id || peer!=remote || request!=token || now>deadline)return false
        accepted=true
        return true
    }
    fun take(id:String,remote:String,now:Long):String? {
        if(!accepted || used || now>deadline || call!=id || peer!=remote)return null
        used=true
        return snapshot
    }
}

/** A spare leg must prove two-way audio traffic and a working data channel before switching. */
internal class DuMoveGate(val id:String,private val deadline:Long) {
    var local=false
    var other=false
    var copied=false
    var cancelled=false
    fun ready(token:String,now:Long)=!cancelled && token==id && now<deadline && local && other && copied
}
