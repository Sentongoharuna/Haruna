package com.sentongoharuna.pulse

import android.graphics.*
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import kotlin.math.*

/** All strokes join indexed coordinates returned by the tracker for this sample. */
internal object Mesh47{
    private val mesh by lazy{FaceLandmarker.FACE_LANDMARKS_TESSELATION
        .map{min(it.start(),it.end())*512+max(it.start(),it.end())}.distinct().toIntArray()}
    private val contours by lazy{(FaceLandmarker.FACE_LANDMARKS_FACE_OVAL+FaceLandmarker.FACE_LANDMARKS_LIPS+
        FaceLandmarker.FACE_LANDMARKS_LEFT_EYE+FaceLandmarker.FACE_LANDMARKS_RIGHT_EYE+
        FaceLandmarker.FACE_LANDMARKS_LEFT_EYE_BROW+FaceLandmarker.FACE_LANDMARKS_RIGHT_EYE_BROW+
        FaceLandmarker.FACE_LANDMARKS_LEFT_IRIS+FaceLandmarker.FACE_LANDMARKS_RIGHT_IRIS).map{it.start()*512+it.end()}.toIntArray()}
    fun draw(c:Canvas,w:Float,h:Float,f:Frame27,plan:Plan27){
        if(plan.density==0)return
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND}
        val thick=plan.thickness47*.01f
        for((index,r) in f.regions47.withIndex()){
            if(index!=0 && !plan.on("Multi-person"))continue
            val p=r.dots
            if(p.size<478)continue
            fun lines(edges:IntArray,opacity:Int,width:Float){
                val pts=FloatArray(4*edges.size)
                var n=0
                for(pair in edges){
                    val a=p[pair/512];val b=p[pair%512]
                    pts[n++]=a.x*w;pts[n++]=a.y*h;pts[n++]=b.x*w;pts[n++]=b.y*h
                }
                paint.color=plan.tint;paint.alpha=opacity;paint.strokeWidth=width*thick
                c.drawLines(pts,paint)
            }
            if(index==0 && plan.on("Landmarks") && plan.on("Depth contours") && plan.on("Full surface mesh") && plan.density==3){
                // Shade continuous depth bands from the model's relative Z output.
                val depth=f.depth50
                if(depth!=null && depth.size>=478){
                    val near=depth.minOrNull() ?:0f
                    val span=((depth.maxOrNull() ?:0f)-near).coerceAtLeast(.001f)
                    val lines=Array(4){FloatArray(mesh.size*4)}
                    val count=IntArray(4)
                    for(pair in mesh){
                        val i=pair/512;val j=pair%512
                        val k=(((depth[i]+depth[j]-2*near)*2/span).toInt()).coerceIn(0,3)
                        val v=lines[k];var n=count[k]
                        v[n++]=p[i].x*w;v[n++]=p[i].y*h;v[n++]=p[j].x*w;v[n++]=p[j].y*h;count[k]=n
                    }
                    val tones=intArrayOf(0xb5d6fff4.toInt(),0x9158e2c4.toInt(),0x7253bcff,0x504a87cf)
                    for(k in 0..3){
                        paint.color=tones[k];paint.strokeWidth=thick*(1.72f-k*.24f)
                        c.drawLines(lines[k],0,count[k],paint)
                    }
                }
            }
            if(plan.on("Landmarks")){
                if(plan.density>=2 && plan.on("Full surface mesh") && !(index==0 && plan.density==3 && f.depth50!=null && plan.on("Depth contours")))
                    lines(mesh,if(plan.density==3)102 else 64,if(plan.density==3)1.32f else 1.04f)
                if(plan.on("Precision contours"))lines(contours,186,1.95f)
                if(plan.density==3 && plan.on("Point cloud")){
                    val coords=FloatArray(956)
                    for(i in 0..477){coords[2*i]=p[i].x*w;coords[2*i+1]=p[i].y*h}
                    paint.strokeWidth=2.9f*thick;paint.color=Color.WHITE;paint.alpha=185
                    c.drawPoints(coords,paint)
                }
            }
            if(plan.on("Eye indicators"))for(pt in r.pupils.filterNotNull()){
                paint.strokeWidth=1.75f*thick;paint.color=Color.WHITE
                c.drawCircle(pt.x*w,pt.y*h,5f,paint)
            }
            if(plan.on("Region targets")){
                val keys=r.values.keys.sortedByDescending{r.ratios[it] ?:0f}.distinctBy{it.point}
                val keep=mutableListOf<PointF>()
                for(s in keys){
                    if(keep.size>=listOf(0,4,10,17)[plan.density.coerceIn(0,3)])break
                    val pt=p.getOrNull(s.point) ?:continue
                    val x=pt.x*w;val y=pt.y*h
                    if(keep.any{hypot(it.x-x,it.y-y)<23})continue
                    keep+=PointF(x,y)
                    val level=r.ratios[s] ?:0f
                    val col=r.colour(s)
                    if(level>.45f && plan.on("Movement heat")){
                        paint.style=Paint.Style.FILL
                        val rad=(13+level*11).coerceAtMost(48f)
                        paint.color=col;paint.alpha=19
                        for(step in 8 downTo 1)c.drawCircle(x,y,rad*step/8f,paint)
                    }
                    paint.style=Paint.Style.STROKE;paint.strokeWidth=2.2f*thick;paint.color=col
                    c.drawCircle(x,y,if(level>=1)9f else 4.6f,paint)
                    if(level>=1 && plan.on("Region magnitude")){
                        val v=r.values[s] ?:continue
                        val ref=r.reference[s] ?:continue
                        val str=(if(v>ref)"+" else "")+display27(v-ref)
                        val ox=if(pt.x<.5f)x-14 else x+14
                        if(keep.size>3)continue
                        paint.typeface=Typeface.MONOSPACE;paint.textSize=19f*plan.size/100f
                        paint.textAlign=if(pt.x<.5f)Paint.Align.RIGHT else Paint.Align.LEFT
                        paint.strokeWidth=4f;paint.color=0xdd091321.toInt();c.drawText(str,ox,y-5,paint)
                        paint.style=Paint.Style.FILL;paint.color=col;c.drawText(str,ox,y-5,paint)
                    }
                }
            }
            paint.style=Paint.Style.STROKE
            if(index>0 && plan.on("Guest readings")){
                val peak=r.peak() ?:r.values.keys.firstOrNull() ?:continue
                val b=f.boxes.getOrNull(f.guests.indexOf(r.id)) ?:continue
                val tx=(b.centerX()*w).coerceIn(119f,w-119f)
                val ty=(b.bottom*h+39).coerceIn(150f,h-340f)
                paint.style=Paint.Style.FILL;paint.color=0xd5081624.toInt()
                c.drawRoundRect(tx-113,ty-25,tx+113,ty+8,8f,8f,paint)
                paint.textAlign=Paint.Align.CENTER;paint.color=r.colour(peak);paint.textSize=18f
                val str="G"+r.id+" "+peak.title+" "+display27(r.values[peak],peak.unit)
                paint.textSize*=min(1f,210f/paint.measureText(str))
                c.drawText(str,tx,ty,paint);paint.style=Paint.Style.STROKE
            }
        }
    }
}

