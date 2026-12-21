package com.sentongoharuna.pulse

import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.hypot

/** Conservative, bounded observations from detector boxes. No inferred intent or identity. */
internal class RecognitionSceneLog {
    data class Reading(val counts: String, val event: String, val unique: Int)
    private data class Track(var label:String,var box:Rect,var seen:Long,var movingSince:Long=0L,
                             var crossed:Boolean=false)
    private val tracks=linkedMapOf<Int,Track>()
    private var next=0
    private var lastEvent="Waiting for a visible subject"
    private var lastEventAt=0L
    private var total=0
    fun reset(){tracks.clear();next=0;total=0;lastEvent="Waiting for a visible subject";lastEventAt=0L}
    fun update(timeMs:Long,items:List<DevelopUgandaTypedDetector.Subject>,width:Int,height:Int):Reading {
        if(width<=0 || height<=0)return Reading("No frame",lastEvent,total)
        val used=mutableSetOf<Int>()
        val observations=items.filter{it.score>=.30f}.take(30)
        for(item in observations){
            val centerX=item.bounds.centerX().toFloat()/width
            val centerY=item.bounds.centerY().toFloat()/height
            val match=tracks.entries.filter{(id,t)->id !in used && t.label==item.label && timeMs-t.seen in 0L..1800L}
                .minByOrNull{(_,t)->hypot(centerX-t.box.centerX().toFloat()/width,centerY-t.box.centerY().toFloat()/height)}
                ?.takeIf{(_,t)->hypot(centerX-t.box.centerX().toFloat()/width,centerY-t.box.centerY().toFloat()/height)<.15f}
            if(match==null){
                val id=++next;total++;tracks[id]=Track(item.label,Rect(item.bounds),timeMs)
                used.add(id)
                if(timeMs-lastEventAt>600){lastEvent="${item.label} appeared in frame";lastEventAt=timeMs}
            }else{
                val (id,t)=match;used.add(id)
                val oldX=t.box.centerX().toFloat()/width
                val oldY=t.box.centerY().toFloat()/height
                val distance=hypot(centerX-oldX,centerY-oldY)
                if(distance>.025f && timeMs-t.seen>=100L){
                    if(t.movingSince==0L)t.movingSince=timeMs
                    if(timeMs-t.movingSince>=450L && timeMs-lastEventAt>=1200L){
                        val direction=if(abs(centerX-oldX)>=abs(centerY-oldY))
                            if(centerX>oldX)"right" else "left"
                        else if(centerY>oldY)"down" else "up"
                        lastEvent="${item.label} moving $direction";lastEventAt=timeMs
                    }
                }
                if(!t.crossed && (oldX<.5f && centerX>=.5f || oldX>.5f && centerX<=.5f)){
                    t.crossed=true;lastEvent="${item.label} crossed frame centre";lastEventAt=timeMs
                }
                t.box=Rect(item.bounds);t.seen=timeMs
            }
        }
        val expired=tracks.filterValues{timeMs-it.seen>1800}.keys.toList()
        for(id in expired){
            val departed=tracks.remove(id) ?: continue
            if(timeMs-lastEventAt>1200){lastEvent="${departed.label} left view";lastEventAt=timeMs}
        }
        val counts=observations.groupingBy{it.label}.eachCount().toSortedMap()
            .entries.joinToString("  ·  "){"${it.key} ${it.value}"}.ifEmpty{"No confirmed subjects"}
        return Reading(counts,lastEvent,total)
    }
}
