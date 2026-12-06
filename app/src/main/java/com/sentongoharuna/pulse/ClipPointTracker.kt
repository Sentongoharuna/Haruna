package com.sentongoharuna.pulse

import android.graphics.Bitmap
import kotlin.math.*

/** Follows the selected patch by normalized correlation. Holding the last accepted template
 * during an obstruction avoids learning the obstruction as the subject. */
internal class ClipPointTracker(seed:Bitmap, initialX:Float, initialY:Float) {
    private val w=seed.width
    private val h=seed.height
    private val radius=minOf(9,(minOf(w,h)-1)/4)
    private var x=(initialX*(w-1)).roundToInt().coerceIn(radius,w-radius-1)
    private var y=(initialY*(h-1)).roundToInt().coerceIn(radius,h-radius-1)
    private val patch=FloatArray((radius*2+1)*(radius*2+1))
    private val initial=FloatArray(patch.size)
    private var misses=0
    private fun luma(b:Bitmap):IntArray {
        val v=IntArray(w*h)
        b.getPixels(v,0,w,0,0,w,h)
        for(i in v.indices){val c=v[i];v[i]=(((c ushr 16) and 255)*77+((c ushr 8) and 255)*150+(c and 255)*29) shr 8}
        return v
    }
    private fun sample(frame:IntArray,cx:Int,cy:Int,out:FloatArray) {
        var n=0;var sum=0f
        for(j in cy-radius..cy+radius) for(i in cx-radius..cx+radius){val v=frame[j*w+i].toFloat();out[n++]=v;sum+=v}
        val mean=sum/n;var energy=0f
        for(i in out.indices){out[i]-=mean;energy+=out[i]*out[i]}
        val norm=sqrt(energy)
        if(norm>0) for(i in out.indices)out[i]/=norm
    }
    init { require(w>=12 && h>=12);sample(luma(seed),x,y,patch);patch.copyInto(initial) }
    fun next(frame:Bitmap):Pair<Float,Float>? {
        require(frame.width==w && frame.height==h)
        val pixels=luma(frame);val tmp=FloatArray(patch.size)
        var best=Float.NEGATIVE_INFINITY;var bx=x;var by=y
        fun visit(cx:Int,cy:Int){
            sample(pixels,cx,cy,tmp)
            var a=0f;var b=0f
            for(i in tmp.indices){a+=patch[i]*tmp[i];b+=initial[i]*tmp[i]}
            val score=.70f*a+.30f*b-.00018f*(abs(cx-x)+abs(cy-y))
            if(score>best){best=score;bx=cx;by=cy}
        }
        val search=minOf(42,18+misses*4)
        for(cy in maxOf(radius,y-search)..minOf(h-radius-1,y+search) step 3)
            for(cx in maxOf(radius,x-search)..minOf(w-radius-1,x+search) step 3)visit(cx,cy)
        val coarseX=bx;val coarseY=by
        for(cy in maxOf(radius,coarseY-2)..minOf(h-radius-1,coarseY+2))
            for(cx in maxOf(radius,coarseX-2)..minOf(w-radius-1,coarseX+2))visit(cx,cy)
        if(best<.64f){misses=minOf(misses+1,8);return null}
        misses=0;x=bx;y=by
        if(best>.85f){sample(pixels,x,y,tmp);for(i in tmp.indices)patch[i]=.9f*patch[i]+.1f*tmp[i]}
        return x.toFloat()/(w-1) to y.toFloat()/(h-1)
    }
}
