package com.sentongoharuna.pulse

import kotlin.math.*

/** Estimate each subject's local chroma. A dark complexion should never trigger a
 * correction toward a common middle grey. Keep neutral, specular and deep black pixels. */
internal object Portrait33 {
    data class Anchor(val red:Int,val blue:Int,val luma:Int){
        fun weight(r:Int,b:Int,y:Int):Float{
            val distance=abs(r-y-red)+abs(b-y-blue)
            val range=min(y-6,250-y).coerceIn(0,30)/30f
            return (1-distance/56f).coerceIn(0f,1f)*range
        }
        fun change(value:Int,y:Int,offset:Int):Float{
            val lift=(1-y/255f)*(1-luma/255f)*min(7f,y*.06f)
            return lift+((y+offset-value)*.24f).coerceIn(-5f,5f)
        }
    }
    fun sample(p:IntArray,w:Int,x0:Int,y0:Int,x1:Int,y1:Int):Anchor?{
        val red=IntArray(511);val blue=IntArray(511);val lum=IntArray(256)
        var n=0
        val dx=(x1-x0)/5;val dy=(y1-y0)/5
        for(y in max(0,y0+dy) until min(p.size/w,y1-dy) step 2)
            for(x in max(0,x0+dx) until min(w,x1-dx) step 2){
                val c=p[y*w+x];val l=FieldLevels9732.luma(c)
                val r=c shr 16 and 255;val b=c and 255
                if(l !in 12..243 || r-b !in 3..145 || r-l !in -8..84 || b-l !in -90..9)continue
                red[255+r-l]++;blue[255+b-l]++;lum[l]++;n++
            }
        if(n<12)return null
        fun median(h:IntArray):Int{
            var count=0
            for(i in h.indices){count+=h[i];if(count*2>=n)return i}
            return 0
        }
        return Anchor(median(red)-255,median(blue)-255,median(lum))
    }

    /** Multi-scale colour guided matte. Protect thin, high-contrast strands and rims
     * connected to nearby foreground. No expansion across a contrasting background. */
    fun refine(mask:FloatArray,p:IntArray,w:Int){
        val h=p.size/w
        val src=mask.clone()
        val stride=(max(w,h)/250).coerceIn(2,6)
        for(y in stride until h-stride)for(x in stride until w-stride){
            val i=y*w+x;val a=src[i];val c=p[i]
            if(a<=.01f||a>=.99f)continue
            var sum=a;var norm=1f;var link=0f
            for(s in 1..2){
                val d=if(s==1)1 else stride
                for(j in -1..1)for(k in -1..1){
                    if(j==0&&k==0)continue
                    val z=i+(j*w+k)*d;val q=p[z]
                    val delta=abs((c and 255)-(q and 255))+abs((c shr 8 and 255)-(q shr 8 and 255))+abs((c shr 16 and 255)-(q shr 16 and 255))
                    val wt=1f/(1+delta*delta*.001f)
                    norm+=wt;sum+=wt*src[z]
                    link=max(link,wt*src[z])
                }
            }
            val edge=max(abs(FieldLevels9732.luma(p[i-1])-FieldLevels9732.luma(p[i+1])),
                abs(FieldLevels9732.luma(p[i-w])-FieldLevels9732.luma(p[i+w])))
            val protect=min(1f,edge/50f)*max(0f,link-a)*.62f
            mask[i]=(.55f*a+.45f*sum/norm+protect).coerceIn(0f,1f)
        }
    }
}
