package com.sentongoharuna.pulse

import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.hypot

/** Conservative, bounded observations from detector boxes. No inferred intent or identity. */
internal class RecognitionSceneLog {
    data class Event(val atMs:Long,val category:String,val description:String,val kind:String,
                     val confidence:Float)
    data class Reading(val counts: String, val event: String, val unique: Int, val crossings:String,
                       val eventAtMs:Long)
    private data class Track(var label:String,var category:String,var box:Rect,var seen:Long,var movingSince:Long=0L,
                             var crossed:Boolean=false,var inside:Boolean=false,var nearObject:Int?=null,var nearSince:Long=0L)
    private val tracks=linkedMapOf<Int,Track>()
    private var next=0
    private var lastEvent="Waiting for a visible subject"
    private var lastEventAt=0L
    private var total=0
    private val passed=linkedMapOf<String,Int>()
    private val history=mutableListOf<Event>()
    private var axisBefore=""
    private var lastIds=emptyList<Int?>()
    fun ids():List<Int?> = lastIds
    fun events():List<Event> = history.toList()
    fun observe(at:Long,observation:Tool06Pose64.Observation):Reading {
        lastEvent=observation.text;lastEventAt=at
        if(history.size<5000)history.add(Event(at,observation.category,observation.text,
            observation.kind,observation.score))
        return Reading("",lastEvent,total,"",lastEventAt)
    }
    fun reset(){tracks.clear();next=0;total=0;passed.clear();lastIds=emptyList();history.clear();axisBefore="";lastEvent="Waiting for a visible subject";lastEventAt=0L}
    private fun note(at:Long,item:DevelopUgandaTypedDetector.Subject,kind:String,description:String){
        lastEvent=description;lastEventAt=at
        if(history.size<5000)history.add(Event(at,item.category,description,kind,item.score))
    }
    fun update(timeMs:Long,items:List<DevelopUgandaTypedDetector.Subject>,width:Int,height:Int,
               countingLine:String="VERTICAL",pauseCount:Boolean=false,lineFraction:Float=.5f):Reading {
        if(width<=0 || height<=0)return Reading("No frame",lastEvent,total,"No crossings",lastEventAt)
        val axis=countingLine.takeIf{it in setOf("OFF","VERTICAL","HORIZONTAL","ZONE") }?:"VERTICAL"
        if(axisBefore.isNotEmpty() && axisBefore!=axis)reset()
        axisBefore=axis
        val used=mutableSetOf<Int>()
        val observations=items.filter{it.score>=.30f}.take(30)
        val assigned=mutableListOf<Int?>()
        for(item in observations){
            val centerX=item.bounds.centerX().toFloat()/width
            val centerY=item.bounds.centerY().toFloat()/height
            val match=tracks.entries.filter{(id,t)->id !in used && t.label==item.label && timeMs-t.seen in 0L..1800L}
                .minByOrNull{(_,t)->hypot(centerX-t.box.centerX().toFloat()/width,centerY-t.box.centerY().toFloat()/height)}
                ?.takeIf{(_,t)->hypot(centerX-t.box.centerX().toFloat()/width,centerY-t.box.centerY().toFloat()/height)<.15f}
            if(match==null){
                val id=++next;total++;tracks[id]=Track(item.label,item.category,Rect(item.bounds),timeMs)
                used.add(id);assigned.add(id)
                tracks.getValue(id).inside=centerX in 0.25f..0.75f && centerY in 0.25f..0.75f
                note(timeMs,item,"APPEAR","${item.label} #$id appeared in frame")
            }else{
                val (id,t)=match;used.add(id);assigned.add(id)
                val oldX=t.box.centerX().toFloat()/width
                val oldY=t.box.centerY().toFloat()/height
                val distance=hypot(centerX-oldX,centerY-oldY)
                if(distance>.025f && timeMs-t.seen>=100L){
                    if(t.movingSince==0L)t.movingSince=timeMs
                    if(timeMs-t.movingSince>=450L && timeMs-lastEventAt>=1200L){
                        val direction=if(abs(centerX-oldX)>=abs(centerY-oldY))
                            if(centerX>oldX)"right" else "left"
                        else if(centerY>oldY)"down" else "up"
                        note(timeMs,item,"MOVE","${item.label} moving $direction")
                    }
                }
                val before=if(axis=="HORIZONTAL")oldY else oldX
                val after=if(axis=="HORIZONTAL")centerY else centerX
                val nowInside=centerX in 0.25f..0.75f && centerY in 0.25f..0.75f
                if(axis=="ZONE" && !pauseCount && t.inside!=nowInside){
                    val direction=if(nowInside)"entry" else "exit"
                    val key="${item.category} $direction"
                    passed[key]=(passed[key]?:0)+1
                    note(timeMs,item,direction.uppercase(),"${item.label} #$id $direction in selected area")
                }
                t.inside=nowInside
                val crossing=lineFraction.coerceIn(.15f,.85f)
                if(axis in setOf("VERTICAL","HORIZONTAL") && !pauseCount && !t.crossed &&
                    (before<crossing && after>=crossing || before>crossing && after<=crossing)){
                    t.crossed=true
                    val direction=if(axis=="HORIZONTAL")if(after>before)"top → bottom" else "bottom → top"
                        else if(after>before)"left → right" else "right → left"
                    val key="${item.label} $direction"
                    passed[key]=(passed[key]?:0)+1
                    note(timeMs,item,"CROSS","${item.label} #$id crossed $direction")
                }
                t.box=Rect(item.bounds);t.seen=timeMs
            }
        }
        lastIds=assigned
        // Only same-frame spatial proximity is observed. No hand contact or transfer is inferred.
        val visible=tracks.filterKeys{it in used}
        val objects=visible.filterValues{it.category!="PERSON"}
        visible.filterValues{it.category=="PERSON"}.forEach { (personId,person) ->
            val nearest=objects.minByOrNull{(_,objectTrack)->
                hypot((person.box.centerX()-objectTrack.box.centerX()).toFloat()/width,
                    (person.box.centerY()-objectTrack.box.centerY()).toFloat()/height)
            }
            val distance=nearest?.let{(_,objectTrack)->
                hypot((person.box.centerX()-objectTrack.box.centerX()).toFloat()/width,
                    (person.box.centerY()-objectTrack.box.centerY()).toFloat()/height)
            } ?: 1f
            val previous=person.nearObject
            if(distance<.16f && nearest!=null){
                if(previous!=nearest.key){person.nearObject=nearest.key;person.nearSince=timeMs}
                if(timeMs-person.nearSince in 550L..900L && timeMs-lastEventAt>900L){
                    val subject=DevelopUgandaTypedDetector.Subject(person.label,person.box,.55f,"PERSON")
                    note(timeMs,subject,"NEAR","${person.label} near ${nearest.value.label} · tracks $personId/${nearest.key}")
                }
            }else if(previous!=null && distance>.23f){
                val old=tracks[previous]
                person.nearObject=null
                if(old!=null && timeMs-lastEventAt>900L){
                    val subject=DevelopUgandaTypedDetector.Subject(person.label,person.box,.55f,"PERSON")
                    note(timeMs,subject,"APART","${person.label} moved away from ${old.label} · tracks $personId/$previous")
                }
            }
        }
        val expired=tracks.filterValues{timeMs-it.seen>1800}.keys.toList()
        for(id in expired){
            val departed=tracks.remove(id) ?: continue
            if(timeMs-lastEventAt>1200){lastEvent="${departed.label} left view";lastEventAt=timeMs
                if(history.size<5000)history.add(Event(timeMs,departed.label,lastEvent,"EXIT",1f))}
        }
        val counts=observations.groupingBy{when(it.category.uppercase()){
            "PERSON"->"PERSON";"CAR","TRUCK","BUS","MOTORCYCLE","VEHICLE"->"VEHICLE"
            "BOX","PACKAGE","PARCEL"->"BOX";else->it.category.uppercase()}}
            .eachCount().toSortedMap()
            .entries.joinToString("  ·  "){"${it.key} ${it.value}"}.ifEmpty{"No confirmed subjects"}
        val crossingText=passed.entries.joinToString("  ·  "){"${it.key}: ${it.value}"}
            .ifEmpty{"No line crossings"}
        return Reading(counts,lastEvent,total,if(pauseCount)"COUNT PAUSED · major frame change" else crossingText,lastEventAt)
    }
}
