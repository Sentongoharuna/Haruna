package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlin.math.abs
import kotlin.math.hypot

/** Sparse offline pose observations. None of these landmarks establishes intent or a transfer. */
internal class Tool06Pose64(context:Context):AutoCloseable {
    data class Observation(val category:String,val text:String,val kind:String,val score:Float)
    private val model=lazy{PoseLandmarker.createFromOptions(context.applicationContext,
        PoseLandmarker.PoseLandmarkerOptions.builder().setBaseOptions(BaseOptions.builder()
            .setModelAssetPath("interview-pose.task").build()).setNumPoses(4)
            .setMinPoseDetectionConfidence(.5f).build())}
    private data class Last(val at:Long,val hipX:Float,val hipY:Float,val ankleGap:Float,
                            val stableSince:Long=0L,val walkingSince:Long=0L)
    private val past=mutableMapOf<Int,Last>()
    private val emitted=mutableMapOf<String,Long>()
    private var lastScan=-1000L
    override fun close(){if(model.isInitialized())model.value.close()}
    fun read(bitmap:Bitmap,at:Long,subjects:List<DevelopUgandaTypedDetector.Subject>):List<Observation>{
        if(at-lastScan<500L || subjects.none{it.category=="PERSON"})return emptyList()
        lastScan=at
        val input=bitmap.copy(Bitmap.Config.ARGB_8888,false)
        val image=BitmapImageBuilder(input).build()
        val poses=try{model.value.detect(image).landmarks()}finally{image.close();input.recycle()}
        val results=mutableListOf<Observation>()
        fun report(key:String,observation:Observation){
            if(at-(emitted[key] ?: -10_000L)>2500L){results.add(observation);emitted[key]=at}
        }
        poses.forEachIndexed{index,points->
            if(points.size<29)return@forEachIndexed
            val hipX=(points[23].x()+points[24].x())/2f
            val hipY=(points[23].y()+points[24].y())/2f
            val person=subjects.filter{it.category=="PERSON"}.minByOrNull{
                hypot(hipX-it.bounds.centerX().toFloat()/bitmap.width,
                    hipY-it.bounds.centerY().toFloat()/bitmap.height)
            } ?: return@forEachIndexed
            if(!person.bounds.contains((hipX*bitmap.width).toInt(),(hipY*bitmap.height).toInt()))return@forEachIndexed
            val ankleGap=hypot(points[27].x()-points[28].x(),points[27].y()-points[28].y())
            val before=past[index]
            var stableSince=0L;var walkingSince=0L
            if(before!=null && at-before.at in 500L..2400L){
                val travel=hypot(hipX-before.hipX,hipY-before.hipY)
                if(travel>.035f && ankleGap>.08f && abs(ankleGap-before.ankleGap)>.018f)
                    walkingSince=before.walkingSince.takeIf{it>0L} ?: before.at
                if(walkingSince>0L && at-walkingSince>=900L)
                    report("walk$index",Observation("PERSON","${person.label} appears to be walking · pose movement","POSE_WALK",.55f))
                if(travel<.018f && abs(ankleGap-before.ankleGap)<.025f)
                    stableSince=before.stableSince.takeIf{it>0L} ?: before.at
                if(stableSince>0L && at-stableSince>=1000L)
                    report("stand$index",Observation("PERSON","${person.label} appears stationary · pose landmarks","POSE_STAND",.55f))
            }
            past[index]=Last(at,hipX,hipY,ankleGap,stableSince,walkingSince)
            val objects=subjects.filter{it.category!="PERSON"}
            for(wrist in listOf(points[15],points[16])){
                val item=objects.firstOrNull{target->
                    val x=wrist.x()*bitmap.width;val y=wrist.y()*bitmap.height
                    val pad=bitmap.width*.02f
                    x>=target.bounds.left-pad && x<=target.bounds.right+pad &&
                        y>=target.bounds.top-pad && y<=target.bounds.bottom+pad
                } ?: continue
                report("wrist$index:${item.label}",Observation("PERSON",
                    "Possible wrist near ${item.label} · review footage for interaction","POSSIBLE_INTERACTION",.45f))
                break
            }
        }
        return results
    }
}
