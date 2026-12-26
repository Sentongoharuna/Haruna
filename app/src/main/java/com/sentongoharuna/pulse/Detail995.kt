package com.sentongoharuna.pulse

import kotlin.math.*

internal object Detail995 {
    const val DEFAULT=1920
    val widths=listOf(640,1280,1920,2560)
    fun width(preferred:Int,profile:Int,thermal:Int,risk:Boolean):Int {
        val width=preferred.takeIf{it in widths}?:DEFAULT
        return when{
            thermal>=3||profile==2->640
            thermal>=2||profile==1->min(width,1280)
            risk->min(width,DEFAULT)
            else->width
        }
    }
    fun next(width:Int)=widths.lastOrNull{it<width}
    fun display(width:Int,height:Int,requested:Int):String{
        if(min(width,height)<=0)return "Waiting for camera"
        val long=max(width,height)
        val short=min(width,height)
        val low=long<requested||short<requested*9/16
        return "$long × $short"+if(low)" · below request" else ""
    }
    // Focal length and sensor width give a horizontal field of view, independent of pixel count.
    fun lensScore(back:Boolean,equivalent:Double?,logical:Boolean,edge:Int):Double {
        val mm=equivalent?.takeIf{it.isFinite()&&it>0}
        return (if(back)1000.0 else 0.0)+(if(logical)8 else 0)+min(2160,edge)/540.0-
            (mm?.let{min(60.0,abs(ln(it/26.0))*40)}?:14.0)
    }
    // Mean local luma gradient in an equally sampled crop. Not a focus probability or MTF.
    fun contrast(pixels:IntArray,w:Int):Double{
        if(w<2||pixels.size<2*w)return 0.0
        fun y(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
        var sum=0L;var n=0
        for(i in w until pixels.size)if(i%w!=0){
            val v=y(pixels[i])
            sum+=abs(v-y(pixels[i-1]))+abs(v-y(pixels[i-w]))
            n+=2
        }
        return sum.toDouble()/n
    }
}
