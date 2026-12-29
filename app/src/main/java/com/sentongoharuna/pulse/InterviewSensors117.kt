package com.sentongoharuna.pulse

import android.content.Context
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import kotlin.math.*

internal class InterviewSensors117(private val app:Context):AutoCloseable {
    private val hands=lazy{
        HandLandmarker.createFromOptions(app,HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("interview-hand.task").build())
            .setNumHands(4).setMinHandDetectionConfidence(.55f).setMinHandPresenceConfidence(.55f).build())
    }
    private var tracks=mutableMapOf<Int,Track117>()
    private var poses=emptyMap<Int,Map<Int,V117>>()
    private var poseAt=-1L
    private var scanned=-1L
    private var held=emptyList<Finger117>()
    private val trail=mutableMapOf<Int,ArrayDeque<Pair<Long,V117>>>()
    private var serial=0
    private var unavailable=false
    private fun NormalizedLandmark.vector()=V117(x(),y(),z())
    fun clear(){
        tracks.clear();poses=emptyMap();held=emptyList();trail.clear();poseAt=-1;scanned=-1
    }
    override fun close(){if(hands.isInitialized())hands.value.close();clear()}
    fun pose(t:Long,all:List<List<NormalizedLandmark>>,ids:List<Int>,boxes:List<android.graphics.RectF>){
        poseAt=t
        val matches=all.mapNotNull{landmarks->
            val nose=landmarks.firstOrNull()?:return@mapNotNull null
            val index=boxes.indices.singleOrNull{boxes[it].contains(nose.x(),nose.y())}?:return@mapNotNull null
            val points=mutableMapOf<Int,V117>()
            for(i in listOf(0,11,12,13,14,15,16,23,24)){
                val p=landmarks.getOrNull(i)?:continue
                if(p.visibility().orElse(0f)>.55f && p.vector().valid)points[i]=p.vector()
            }
            ids[index] to points
        }
        poses=matches.groupBy{it.first}.mapNotNull{(key,value)->value.singleOrNull()?.let{key to it.second}}.toMap()
    }
    private fun findHands(image:MPImage,t:Long,aspect:Float,bodies:Map<Int,Map<Int,V117>>):List<Finger117> {
        val candidates=hands.value.detect(image).landmarks().filter{it.size==21}.map{it.map{p->p.vector()}}
        val wrists=mutableMapOf<Int,V117>()
        for((id,pose) in bodies)for(i in 15..16)pose[i]?.let{wrists[id*2+i-15]=it}
        val links=candidates.map{Geometry117.closest(it[0],wrists,aspect,.105f)}
        val old=held.associate{it.key to it.dots[0]}
        val history=candidates.map{Geometry117.closest(it[0],old,aspect,.16f)}
        val next=candidates.mapIndexed{i,dots->
            val owner=links[i]?.takeIf{a->links.count{it==a}==1}?.div(2)
            val key=history[i]?.takeIf{a->history.count{it==a}==1 && held.any{it.key==a && it.owner==owner}}?: ++serial
            val path=trail.getOrPut(key){ArrayDeque()}
            while(path.isNotEmpty() && t-path.first().first>1800)path.removeFirst()
            path.addLast(t to dots[0])
            Finger117(key,owner,dots,Geometry117.fingers(dots,aspect),path.map{it.second})
        }
        trail.keys.retainAll(next.map{it.key}.toSet())
        return next
    }
    fun sample(image:MPImage,t:Long,opts:Options117,active:Int,base:Long,faces:List<Face117>,aspect:Float):Reading117{
        val visible=faces.filter{(opts.multi || it.id==active) && it.dots.size>=478 && it.widthPixels>=46f}
        val byId=visible.associateBy{it.id}
        val ids=byId.keys
        tracks.keys.retainAll(ids)
        val bodies=if(!opts.reduced && (opts.body || opts.hands) && t-poseAt in 0..350){
            poses.filter{(id,points)->byId[id]?.let{Geometry117.plausiblePose(it,points,aspect)}==true}
        } else emptyMap()
        val scan=opts.hands && !opts.reduced && !unavailable &&
            (scanned<0 || t-scanned>=if(opts.recording)320L else 190L)
        if(t-scanned>550 || opts.reduced || !opts.hands){held=emptyList();trail.clear()}
        if(scan){
            scanned=t
            held=runCatching{findHands(image,t,aspect,bodies)}.getOrElse{unavailable=true;emptyList()}
        }
        val status=when{
            opts.reduced->"Recording priority"
            !opts.hands->"Hands off"
            unavailable->"Hand model unavailable"
            held.isEmpty()->"Hands outside view"
            held.size==1->"1 hand"
            else->held.size.toString()+" hands"
        }
        return Reading117(visible.map{f->
            tracks.getOrPut(f.id){Track117()}.measure(t,f,if(opts.body)bodies[f.id].orEmpty() else emptyMap(),
                if(scan)held else emptyList(),aspect,base)
        },held,active,opts.reduced,status)
    }
}
