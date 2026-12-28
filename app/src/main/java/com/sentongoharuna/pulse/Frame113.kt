package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** Paint the bevel on the cached surface. This never adds a launcher bitmap or covers a control. */
internal object Frame113 {
    fun draw(canvas:Canvas,t:Theme112,box:RectF,path:Path,radius:Float){
        val stroke=t.width/10f
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE}
        if(t.relief!=0 && t.depth>0 && t.opacity>0){
            val strength=t.depth*t.opacity/10000f
            val levels=2+t.depth/10
            val radians=Math.toRadians(t.light.toDouble())
            val rim=RectF(box)
            canvas.save()
            canvas.clipPath(path)
            p.strokeWidth=1.45f
            // The outer lip catches the light. The inner return falls into shadow.
            val tones=IntArray(33){i->
                val dot=cos(i*PI/16-radians)*(if(t.relief==2)-1 else 1)
                val shine=if(t.relief==3)abs(dot).pow(16)*.48 else 0.0
                val alpha=(255*strength*(abs(dot)*.50+shine)).roundToInt().coerceIn(0,255)
                (alpha shl 24) or (if(dot>=0)0xffffff else 0)
            }
            p.shader=SweepGradient(box.centerX(),box.centerY(),tones,null)
            for(i in 0 until levels){
                val x=i.toFloat()/levels
                val falloff=if(t.relief==3).42f+.58f*cos(2*PI*x).toFloat().pow(2) else 1f-x
                p.alpha=(255*falloff).roundToInt().coerceIn(0,255)
                val r=max(0f,radius-i)
                canvas.drawRoundRect(rim,r,r,p)
                rim.inset(1f,1f)
            }
            p.shader=null
            if(t.relief==3){
                p.color=Color.argb((170*strength).toInt(),0,0,0)
                val r=max(0f,radius-levels)
                canvas.drawRoundRect(rim,r,r,p)
            }
            canvas.restore()
        }
        if(stroke<=0)return
        p.color=Studio112.rgb(t.edge)
        p.strokeWidth=stroke
        val step=t.interval.toFloat()
        when(t.line){
            1->p.pathEffect=DashPathEffect(floatArrayOf(step*2,step),0f)
            2,4->{
                p.strokeCap=Paint.Cap.ROUND
                val gap=step+stroke
                p.pathEffect=DashPathEffect(if(t.line==2)floatArrayOf(.1f,gap)
                    else floatArrayOf(.1f,gap,step*2,gap),0f)
            }
            3->{
                val inset=min(step+stroke/2,min(box.width(),box.height())*.2f)
                val inner=RectF(box).apply{this.inset(inset,inset)}
                val r=max(0f,radius-inset)
                p.strokeWidth=max(.65f,stroke*.6f)
                canvas.drawRoundRect(inner,r,r,p)
                p.strokeWidth=stroke
            }
        }
        canvas.drawPath(path,p)
    }
}
