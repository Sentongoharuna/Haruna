package com.sentongoharuna.pulse

import kotlin.math.*

/** Remove extra strokes only where the same printed test has clean paper.
 * Never copy answers, labels or other ink from the reference into the result. */
internal object AnswerSheet109 {
    private fun gray(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8

    fun clear(page:IntArray,blank:IntArray,w:Int,h:Int,guard:()->Unit):Int{
        require(w>=120 && h>=120 && page.size==w*h && blank.size==page.size)
        val anchors=ArrayList<Int>()
        val step=max(1,max(w,h)/650)
        val border=min(w,h)/24
        var bands=0
        for(y in border until h-border step step){
            guard()
            for(x in border until w-border step step){
                val i=y*w+x
                if(gray(blank[i])<144 && gray(blank[i-step*w])>182){
                    anchors+=i
                    bands=bands or (1 shl (y*12/h))
                }
            }
        }
        require(anchors.size>=70 && bands.countOneBits()>=3)
        val sample=anchors.filterIndexed{i,_->i%max(1,anchors.size/1200)==0}
        var best=0;var dx=0;var dy=0
        fun score(x:Int,y:Int){
            val offset=x+y*w
            var count=0
            for(i in sample){
                val j=i+offset
                if(gray(page[j])<175){
                    count++
                    if(gray(page[j-step*w])>165)count++
                }
            }
            if(count>best){best=count;dx=x;dy=y}
        }
        val radius=min(36,border/2)
        score(0,0)
        for(y in -radius..radius step step){
            guard()
            for(x in -radius..radius step step)score(x,y)
        }
        val x0=dx;val y0=dy
        for(y in y0-step..y0+step)for(x in x0-step..x0+step)score(x,y)
        require(best>=sample.size*1.13){"Blank sheet does not match"}
        val halo=(min(w,h)/350).coerceIn(1,6)
        val edge=max(abs(dx),abs(dy))+halo+1
        var changed=0
        for(y in edge until h-edge){
            if(y%12==0)guard()
            loop@for(x in edge until w-edge){
                val i=y*w+x;val j=i+dx+dy*w
                if(gray(page[j])>223)continue
                for(v in -halo..halo)for(u in -halo..halo)if(gray(blank[i+u+v*w])<224)continue@loop
                page[j]=-1
                changed++
            }
        }
        return changed
    }
}
