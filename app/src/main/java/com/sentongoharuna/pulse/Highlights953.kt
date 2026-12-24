package com.sentongoharuna.pulse

import kotlin.math.*

/** Code-value inspection, never a replacement for a source transform. */
internal object Highlights953{
    fun zones(frame:Frame942):String{
        val names=listOf("upper left","upper centre","upper right","middle left","centre","middle right","lower left","lower centre","lower right")
        val hot=IntArray(9);val near=IntArray(9);val edges=IntArray(9)
        for(i in frame.pixels.indices){
            val y=frame.y(i)
            val j=i/frame.w*3/frame.h*3+(i%frame.w)*3/frame.w
            if(y>=1)hot[j]++ else if(y>=.90f){
                near[j]++
                if(i%frame.w>0 && abs(y-frame.y(i-1))>.01f)edges[j]++
            }
        }
        fun area(count:IntArray)=count.indices.filter{count[it]>0}.sortedByDescending{count[it]}.take(3).joinToString{names[it]}
        return listOfNotNull(
            if(hot.any{it>0})"At or above nominal white • "+area(hot)+". Verify source texture. Flat clipped areas may be lost." else null,
            if(edges.any{it>0})"Bright edges below white • "+area(edges)+". Compare highlight roll-off here."
            else if(near.any{it>0})"Near white • "+area(near)+". Check the original for texture." else null
        ).joinToString("\n").ifBlank{"No bright luma warning in this sample. Check individual channels."}
    }
    fun compare(f:Frame942,map:Boolean):Frame942{
        val a=IntArray(f.pixels.size){i->
            val y=f.y(i)
            val p=f.pixels[i]
            if(map)when{
                y>=1->0xffff4145.toInt()
                y>=.9->0xffffcc18.toInt()
                else->p
            }else{
                val k=if(y>.7f)(.7f+(y-.7f)*.55f)/y else 1f
                fun scaled(bit:Int)=(((p shr bit) and 255)*k).roundToInt().coerceIn(0,255)
                android.graphics.Color.rgb(scaled(16),scaled(8),scaled(0))
            }
        }
        return Frame942(a,f.w,f.h,if(map)"Risk map" else "Highlight preview")
    }
}
