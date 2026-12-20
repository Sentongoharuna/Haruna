package com.sentongoharuna.pulse

import android.graphics.Bitmap
import kotlin.math.*

/** Lateral chromatic aberration: align red and blue radially to the green plane. */
internal object FringeCorrection {
    class Source(val w: Int, val h: Int, val pixels: IntArray) {
        private val cx = (w - 1) * .5
        private val cy = (h - 1) * .5
        private val radius = max(1.0, hypot(cx, cy))

        fun sample(x: Int, y: Int, shift: Double, bits: Int): Int {
            val sx = (x + (x - cx) * shift / radius).coerceIn(0.0, w - 1.0)
            val sy = (y + (y - cy) * shift / radius).coerceIn(0.0, h - 1.0)
            val ix = sx.toInt()
            val iy = sy.toInt()
            val jx = min(ix + 1, w - 1)
            val jy = min(iy + 1, h - 1)
            val fx = sx - ix
            val fy = sy - iy
            fun ch(at: Int) = (pixels[at] ushr bits) and 255
            val top = ch(iy*w+ix)*(1-fx) + ch(iy*w+jx)*fx
            val bottom = ch(jy*w+ix)*(1-fx) + ch(jy*w+jx)*fx
            return (top*(1-fy)+bottom*fy).roundToInt()
        }

        fun render(red: Double, blue: Double, suppress:Boolean=false): Bitmap {
            val dst = pixels.clone()
            if (red != 0.0 || blue != 0.0) for (y in 0 until h) for (x in 0 until w) {
                val i=y*w+x
                dst[i]=(pixels[i] and 0xff00ff00.toInt()) or (sample(x,y,red,16) shl 16) or sample(x,y,blue,0)
            }
            if(suppress){
                // Only narrow chroma spikes next to a contrast edge. Keep the original luma.
                fun green(i:Int)=(dst[i] ushr 8) and 255
                for(y in 2 until h-2)for(x in 2 until w-2){
                    val i=y*w+x
                    val step=if(abs(green(i+2)-green(i-2))>abs(green(i+2*w)-green(i-2*w)))2 else 2*w
                    if(abs(green(i-step)-green(i+step))<72)continue
                    val r=(dst[i] ushr 16) and 255;val g=green(i);val b=dst[i] and 255
                    val fringe=max(abs((r+b)/2-g),abs(r-g))
                    if(fringe<32)continue
                    fun near(j:Int)=abs(((dst[j] ushr 16) and 255)-green(j))+abs((dst[j] and 255)-green(j))
                    if(max(near(i-step),near(i+step))>fringe)continue
                    val grey=(54*r+183*g+19*b)/256
                    fun fix(v:Int)=(v+2*grey)/3
                    dst[i]=android.graphics.Color.rgb(fix(r),fix(g),fix(b))
                }
            }
            return Bitmap.createBitmap(dst,w,h,Bitmap.Config.ARGB_8888)
        }

        fun estimate(): Pair<Double,Double>? {
            val edges=ArrayList<Int>()
            val stride=max(1,max(w,h)/160)
            for(y in 1 until h-1 step stride) for(x in 1 until w-1 step stride) {
                val i=y*w+x
                fun green(j:Int)=(pixels[j] ushr 8) and 255
                val strength=abs(green(i+1)-green(i-1))+abs(green(i+w)-green(i-w))
                if(strength>=38 && hypot(x-cx,y-cy)>radius*.38) edges.add(i)
            }
            if(edges.size<24)return null
            fun best(bits:Int):Double {
                fun score(shift:Double)=edges.sumOf { i ->
                    val x=i%w;val y=i/w
                    val dx=sample(x+1,y,shift,bits)-sample(x-1,y,shift,bits)
                    val dy=sample(x,y+1,shift,bits)-sample(x,y-1,shift,bits)
                    fun green(j:Int)=(pixels[j] ushr 8) and 255
                    min(110,abs(dx-(green(i+1)-green(i-1)))+abs(dy-(green(i+w)-green(i-w))))
                }.toDouble()
                val initial=score(0.0)
                var lowest=initial;var shift=0.0
                for(k in -24..24){val d=k*.25;val cost=score(d);if(cost<lowest){lowest=cost;shift=d}}
                return if(lowest<initial*.95) shift else 0.0
            }
            return best(16) to best(0)
        }
        companion object {
            fun from(b:Bitmap):Source {
                val data=IntArray(b.width*b.height)
                b.getPixels(data,0,b.width,0,0,b.width,b.height)
                return Source(b.width,b.height,data)
            }
        }
    }
}
