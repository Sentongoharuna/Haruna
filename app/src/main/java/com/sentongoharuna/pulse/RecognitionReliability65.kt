package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/** Frame quality hints, not a replacement for operator-labelled accuracy measurements. */
internal class RecognitionReliability65 {
    data class Reading(val blurred:Boolean,val small:Boolean,val majorChange:Boolean,val fps:Float)
    private var previous:IntArray?=null
    private var lastAt=0L
    private var rate=0f
    fun assess(image:Bitmap,atMs:Long,items:List<DevelopUgandaTypedDetector.Subject>):Reading{
        val pixels=IntArray(64)
        var gradient=0f
        for(y in 0..7)for(x in 0..7){
            val pixel=image.getPixel(((x+.5f)*image.width/8).toInt().coerceIn(0,image.width-1),
                ((y+.5f)*image.height/8).toInt().coerceIn(0,image.height-1))
            val light=(Color.red(pixel)*3+Color.green(pixel)*6+Color.blue(pixel))/10
            pixels[y*8+x]=light
            if(x>0)gradient+=abs(light-pixels[y*8+x-1])
            if(y>0)gradient+=abs(light-pixels[(y-1)*8+x])
        }
        val difference=previous?.let{before->pixels.indices.sumOf{abs(pixels[it]-before[it])}/(64f*255f)} ?: 0f
        val elapsed=atMs-lastAt
        if(elapsed in 1..5000L){val sample=1000f/elapsed;rate=if(rate==0f)sample else rate*.75f+sample*.25f}
        previous=pixels;lastAt=atMs
        val tooSmall=items.any{it.bounds.width()<image.width*.07f || it.bounds.height()<image.height*.07f}
        // A frame-wide change is only a warning. It may also be a cut or moving light.
        return Reading(gradient<380f && items.isNotEmpty(),tooSmall,difference>.32f,rate)
    }
}
