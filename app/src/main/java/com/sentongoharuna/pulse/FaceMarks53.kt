package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** The only drawing allowed within the source picture of the analysis master. */
internal object FaceMarks53 {
    private val sites=intArrayOf(10,70,105,107,336,334,300,33,133,362,263,50,280,1,98,327,61,291,13,14,152)
    fun draw(c:Canvas,rect:RectF,f:Frame27,plan:Plan27){
        val face=f.boxes.getOrNull(f.active) ?: return
        if(f.dots.size<478 || f.values.isEmpty())return
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        val w=rect.width();val h=rect.height()
        val u=min(w,h)/790f
        val x0=rect.left+w*face.left;val x1=rect.left+w*face.right
        val y0=rect.top+h*face.top;val y1=rect.top+h*face.bottom
        val span=min(x1-x0,y1-y0)
        if(span<2)return
        c.save();c.clipRect(rect)
        if(plan.on("Face brackets")){
            pen.color=0xff5fe9c8.toInt();pen.strokeWidth=max(1.5f,2.2f*u)
            val d=min(38*u,span*.15f)
            for(i in listOf(-1,1)) for(j in listOf(-1,1)){
                val x=if(i<0)max(rect.left+2*u,x0-6*u)else min(rect.right-2*u,x1+6*u)
                val y=if(j<0)max(rect.top+2*u,y0-6*u)else min(rect.bottom-2*u,y1+6*u)
                c.drawLine(x,y,x-i*d,y,pen);c.drawLine(x,y,x,y-j*d,pen)
            }
        }
        pen.color=0xffff1523.toInt()
        if(plan.on("Landmarks"))for((index,i) in sites.withIndex()){
            if(!plan.on("Sparse points") && index%3!=0)continue
            val site=f.dots[i]
            if(site.x in 0f..1f && site.y in 0f..1f)
                c.drawCircle(rect.left+w*site.x,rect.top+h*site.y,min(4.4f*u,span*.016f)*(if(!plan.on("Fine points")) .64f else if(!plan.on("Bold points"))1.4f else 1f).coerceAtLeast(1.3f),pen)
        }
        c.restore()
    }
}
