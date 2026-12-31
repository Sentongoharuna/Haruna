package com.sentongoharuna.pulse

import kotlin.math.*

/** Reconstruct a paper surface from local contrast. No replacement text or glyph synthesis. */
internal object PaperFinish108 {
    const val MAGIC=4
    const val PAPER=5
    const val COLOUR=6
    const val INK=7
    const val SCREEN=8
    val order=listOf(MAGIC,PAPER,COLOUR,INK,SCREEN,1,2,3,0)
    fun preset(mode:Int)=when(mode){
        MAGIC,PAPER,COLOUR,INK,SCREEN->PageTone108(mode)
        1->ClearPage108.finish
        2->PageTone108(2,contrast=14,noise=15,sharp=12)
        3->PageTone108(3,contrast=10)
        else->PageTone108()
    }
    private fun gray(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
    private fun rgb(r:Int,g:Int,b:Int)=-0x1000000 or (r.coerceIn(0,255) shl 16) or (g.coerceIn(0,255) shl 8) or b.coerceIn(0,255)

    // Use the brighter part of each neighbourhood to learn the colour of the
    // paper under the current light. Exclude dark printing and coloured logos.
    private class Field(p:IntArray,w:Int,h:Int,val step:Int,guard:()->Unit){
        val cols=(w+step-1)/step
        val rows=(h+step-1)/step
        val samples=IntArray(cols*rows)
        init{
            val hist=IntArray(256)
            for(j in 0 until rows){
                guard()
                for(i in 0 until cols){
                    val x0=i*step;val y0=j*step
                    val end=min(w,x0+step);val bottom=min(h,y0+step)
                    hist.fill(0)
                    for(y in y0 until bottom)for(x in x0 until end)hist[gray(p[y*w+x])]++
                    var count=(end-x0)*(bottom-y0)/5
                    var level=255
                    while(level>0 && count>=hist[level]){count-=hist[level];level--}
                    var nr=0;var ng=0;var nb=0;var n=0
                    for(y in y0 until bottom)for(x in x0 until end){
                        val c=p[y*w+x]
                        if(gray(c)<level-3)continue
                        val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
                        if(maxOf(r,g,b)-minOf(r,g,b)>51)continue
                        nr+=r;ng+=g;nb+=b;n++
                    }
                    samples[j*cols+i]=if(n==0 || level<114)0xffffff else rgb(nr/n,ng/n,nb/n)
                }
            }
        }
        fun at(x:Int,y:Int):Int{
            val u=max(0,x-step/2);val v=max(0,y-step/2)
            val i=u/step;val j=v/step
            val k=min(i+1,cols-1);val a=j*cols;val b=min(j+1,rows-1)*cols
            val s=u%step;val t=v%step
            fun part(shift:Int):Int{
                val top=(samples[a+i] shr shift and 255)*(step-s)+(samples[a+k] shr shift and 255)*s
                val bottom=(samples[b+i] shr shift and 255)*(step-s)+(samples[b+k] shr shift and 255)*s
                return ((step-t)*top+t*bottom)/(step*step)
            }
            return rgb(part(16),part(8),part(0))
        }
    }

    fun apply(p:IntArray,w:Int,h:Int,mode:Int,guard:()->Unit){
        require(w>0 && h>0 && p.size==w*h && mode in MAGIC..SCREEN)
        val field=Field(p,w,h,(min(w,h)/39).coerceIn(10,64),guard)
        val lum=ByteArray(p.size)
        for(y in 0 until h){
            if(y%32==0)guard()
            for(i in y*w until (y+1)*w)lum[i]=gray(p[i]).toByte()
        }
        fun v(i:Int)=lum[i].toInt() and 255
        val radius=(min(w,h)/390).coerceIn(2,7)
        for(y in 0 until h){
            if(y%12==0)guard()
            val up=max(0,y-radius)*w;val down=min(h-1,y+radius)*w
            for(x in 0 until w){
                val i=y*w+x
                val c=p[i]
                val bg=field.at(x,y)
                val white=gray(bg).coerceAtLeast(105)
                val z=v(i)
                val left=y*w+max(0,x-radius);val right=y*w+min(w-1,x+radius)
                val peak=maxOf(max(v(left),v(right)),max(v(up+x),v(down+x)))
                val small=(v(if(x==0)i else i-1)+v(if(x==w-1)i else i+1)+
                    v(if(y==0)i else i-w)+v(if(y==h-1)i else i+w)+4*z)/8
                // Broad smooth shadows have a large paper deficit but weak nearby edges.
                // A narrow stroke has both, including strokes in a shaded fold.
                val edge=max(0,peak-z)
                val gap=max(0,white-z)*255/white
                val dark=when(mode){
                    SCREEN->max(0,white-small)*255/white
                    PAPER->max(0,gap-5)*111/100
                    COLOUR->max(0,gap-2)*104/100
                    else->{
                        val base=max(0,gap-11)
                        val evidence=max((edge-4)*5,(gap-48)*3).coerceIn(0,100)
                        (base*evidence/100+max(0,z-small)/3)*133/100
                    }
                }.coerceIn(0,255)
                fun balanced(shift:Int)=((c shr shift and 255)*255/max(96,bg shr shift and 255)).coerceAtMost(255)
                val r=balanced(16);val g=balanced(8);val b=balanced(0)
                val chroma=maxOf(r,g,b)-minOf(r,g,b)
                val amount=when(mode){
                    INK->0
                    COLOUR->min(124,chroma*9)
                    PAPER->((chroma-8)*4).coerceIn(0,85)
                    SCREEN->min(90,chroma*6)
                    else->((chroma-16)*5).coerceIn(0,108)
                }
                val value=when(mode){
                    PAPER->252-dark*238/255
                    INK->255-dark*73/100
                    else->255-dark
                }
                val red=if(mode==PAPER)value+2 else value
                val blue=if(mode==PAPER)value-5 else value
                fun mix(base:Int,channel:Int)=base+(channel-base)*amount/100
                p[i]=rgb(mix(red,r),mix(value,g),mix(blue,b))
            }
        }
    }
}
