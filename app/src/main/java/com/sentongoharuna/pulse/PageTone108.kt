package com.sentongoharuna.pulse

import kotlin.math.*

/** Recipe values are independent of screen and capture dimensions. All cleanup is opt-in. */
internal data class PageTone108(
    val mode:Int=0, val contrast:Int=0, val white:Int=0, val noise:Int=0, val sharp:Int=0,
    val blur:Int=0, val enlarge:Boolean=false, val shadow:Int=0, val margin:Boolean=false,
    val binding:Int=0, val light:Int=0, val stain:Int=0, val bleed:Int=0, val crease:Int=0
){
    fun values()=listOf(mode,contrast,white,noise,sharp,blur,if(enlarge)1 else 0,
        shadow,if(margin)1 else 0,binding,light,stain,bleed,crease)
    fun encode()=values().joinToString(",")
    fun set(i:Int,value:Int)=from(values().toMutableList().apply{set(i,value)})
    companion object{
        val modes=listOf("Natural","Colour","B & W","Grey","Magic Pro","Paper Pro","Colour Pro","Ink save","Screen")
        val names=listOf("Finish","Contrast","Paper white","Denoise","Sharpen","Deblur","Upscale",
            "Shadows","Fingers","Book spine","Lighting","Stains","Show-through","Creases")
        val clean=PageTone108(1,30,45,18,22,shadow=50,light=35,stain=20)
        fun decode(s:String)=runCatching{from(s.split(",").map{it.toInt()})}.getOrDefault(PageTone108())
        private fun from(v:List<Int>):PageTone108{
            require(v.size==14 && v[0] in modes.indices && v.all{it in 0..100})
            return PageTone108(v[0],v[1],v[2],v[3],v[4],v[5],v[6]>0,v[7],v[8]>0,v[9],v[10],v[11],v[12],v[13])
        }
    }
}

internal object Paper108 {
    enum class Fault(val label:String){GLARE("Glare"),EDGE("Margin obstruction"),SHADE("Dark area")}
    data class Mark(val x:Int,val y:Int,val right:Int,val bottom:Int,val fault:Fault)
    private fun gray(p:Int)=((p shr 16 and 255)*77+(p shr 8 and 255)*150+(p and 255)*29) shr 8
    private fun skin(p:Int):Boolean{
        val r=p shr 16 and 255;val g=p shr 8 and 255;val b=p and 255
        return r in 68..254 && r-g in 19..106 && r-b>25 && g-b in -9..54 && b>24
    }
    private fun clipped(p:Int)=(p and 255)>=250 && (p shr 8 and 255)>=250 && (p shr 16 and 255)>=250
    private fun level(x:Int)=x.coerceIn(0,255)
    private fun rgb(r:Int,g:Int,b:Int)=-0x1000000 or (level(r) shl 16) or (level(g) shl 8) or level(b)

    // A bright tile on an already white page is not evidence of specular reflection.
    fun inspect(p:IntArray,w:Int,h:Int):List<Mark>{
        val step=max(8,min(w,h)/16)
        val cols=(w+step-1)/step;val rows=(h+step-1)/step
        val counts=IntArray(256)
        val tiles=ArrayList<Mark>()
        for(y in 0 until h step step)for(x in 0 until w step step){
            val end=min(w,x+step);val bottom=min(h,y+step)
            var hot=0;var dark=0;var finger=0;var n=0
            val stride=max(1,step/18)
            for(j in y until bottom step stride)for(i in x until end step stride){
                val pixel=p[j*w+i];val v=gray(pixel);counts[v]++;n++
                if(clipped(pixel))hot++
                if(v<73)dark++
                if(skin(pixel))finger++
            }
            val edge=x==0 || y==0 || end==w || bottom==h
            val f=when{
                edge && finger*4>n->Fault.EDGE
                dark*5>n*4->Fault.SHADE
                hot*3>n->Fault.GLARE
                else->continue
            }
            tiles+=Mark(x,y,end,bottom,f)
        }
        val saturated=counts.slice(250..255).sum()
        val whitePage=saturated*4>counts.sum() || tiles.count{it.fault==Fault.GLARE}>cols*rows/4
        return tiles.filterNot{whitePage && it.fault==Fault.GLARE}
    }

    /** Register rectified views using dark ink. Refuse low-detail pages and mismatches.
     * Only transfer pixels inside suspected glare, never invent missing text. */
    fun merge(p:IntArray,b:IntArray,w:Int,h:Int,check:()->Unit):Int{
        require(p.size==w*h && b.size==p.size)
        if(min(w,h)<96)return 0
        val glare=inspect(p,w,h).filter{it.fault==Fault.GLARE}
        if(glare.isEmpty())return 0
        val step=max(1,max(w,h)/300)
        val range=min(w,h)/32
        if(range<step)return 0
        val ink=ArrayList<Int>()
        for(y in range until h-range step step)for(x in range until w-range-step step step){
            val i=y*w+x
            if(gray(p[i])<115 && gray(p[i+step])>155)ink.add(i)
        }
        if(ink.size<20)return 0
        var best=0;var offset=0
        fun tryShift(dx:Int,dy:Int){
            val d=dy*w+dx
            var score=0
            for(i in ink)if(gray(b[i+d])<145 && gray(b[i+d+step])>123)score++
            if(score>best){best=score;offset=d}
        }
        val stride=max(1,step/2)
        for(dy in -range..range step stride){
            check()
            for(dx in -range..range step stride)tryShift(dx,dy)
        }
        val oy=(offset.toDouble()/w).roundToInt();val ox=offset-oy*w
        for(y in max(-range,oy-stride)..min(range,oy+stride))
            for(x in max(-range,ox-stride)..min(range,ox+stride))tryShift(x,y)
        if(best*100<ink.size*52)return 0
        val dy=(offset.toDouble()/w).roundToInt();val dx=offset-dy*w
        // The tile threshold identifies the core of a reflection. Its curved boundary
        // can cross into a neighbouring tile and cover only one digit there. Trace
        // connected clipped runs so the boundary is never cut off at a tile seam.
        val reached=java.util.BitSet(p.size)
        val queue=java.util.ArrayDeque<Int>()
        fun add(i:Int){
            if(!reached[i] && clipped(p[i])){
                reached.set(i)
                queue.addLast(i)
            }
        }
        for(m in glare){
            check()
            for(y in m.y until m.bottom)for(x in m.x until m.right)add(y*w+x)
        }
        var changed=0;var visited=0
        while(queue.isNotEmpty()){
            if(visited++%2048==0)check()
            val i=queue.removeFirst()
            val x=i%w;val y=i/w
            if(x>0)add(i-1)
            if(x+1<w)add(i+1)
            if(y>0)add(i-w)
            if(y+1<h)add(i+w)
            if(x+dx in 0 until w && y+dy in 0 until h && !clipped(b[i+offset])){
                p[i]=b[i+offset];changed++
            }
        }
        return changed
    }

    // 85th percentile of each tile estimates local paper brightness even with ink present.
    private class PaperField(p:IntArray,w:Int,h:Int,val side:Int,check:()->Unit){
        private val cols=(w+side-1)/side
        private val rows=(h+side-1)/side
        private val samples=IntArray(cols*rows)
        val white:Int
        val castR:Int
        val castG:Int
        val castB:Int
        init{
            val counts=IntArray(256)
            for(ty in 0 until rows){
                check()
                for(tx in 0 until cols){
                    counts.fill(0)
                    val top=ty*side;val left=tx*side
                    val end=min(w,left+side);val bottom=min(h,top+side)
                    for(y in top until bottom)for(x in left until end)counts[gray(p[y*w+x])]++
                    var i=255;var n=(end-left)*(bottom-top)*15/100
                    while(i>0 && counts[i]<=n){n-=counts[i];i--}
                    samples[ty*cols+tx]=i
                }
            }
            white=samples.sorted()[samples.size*9/10].coerceAtLeast(150)
            // Estimate the illuminant only from bright, nearly neutral paper, never vivid ink.
            var red=0;var blue=0;var green=0;var n=0
            for(i in p.indices step 13){
                val color=p[i];val y=gray(color)
                if(y<white-8)continue
                val r=color shr 16 and 255;val g=color shr 8 and 255;val b=color and 255
                if(maxOf(r,g,b)-minOf(r,g,b)>36)continue
                red+=r-y;blue+=b-y;green+=g-y;n++
            }
            val divisor=max(n,p.size/300+1)
            castR=red/divisor;castG=green/divisor;castB=blue/divisor
        }
        fun at(x:Int,y:Int):Int{
            val u=max(0,x-side/2);val v=max(0,y-side/2)
            val i=u/side;val j=v/side;val a=j*cols;val b=min(j+1,rows-1)*cols
            val k=min(i+1,cols-1);val s=u%side;val t=v%side
            val top=samples[a+i]*(side-s)+samples[a+k]*s
            val bottom=samples[b+i]*(side-s)+samples[b+k]*s
            return ((side-t)*top+t*bottom)/(side*side)
        }
    }

    /** Work on a private copy. Edge masks stop at the first non-skin pixel, preserving inner text. */
    fun apply(p:IntArray,w:Int,h:Int,r:PageTone108,check:()->Unit={}){
        require(w>0 && h>0 && p.size==w*h)
        if(r==PageTone108())return
        if(r.mode>=PaperFinish108.MAGIC){
            PaperFinish108.apply(p,w,h,r.mode,check)
            // User sliders operate on the chosen finish and remain editable.
            apply(p,w,h,r.copy(mode=0),check)
            return
        }
        val paper=PaperField(p,w,h,max(8,min(w,h)/26),check)
        if(r.margin){
            fun edge(start:Int,delta:Int,depth:Int){
                var length=0
                while(length<depth && skin(p[start+delta*length]))length++
                if(length>=3 && length<depth)for(j in 0 until length)p[start+delta*j]=rgb(paper.white,paper.white,paper.white)
            }
            for(y in 0 until h){edge(y*w,1,w/8);edge(y*w+w-1,-1,w/8)}
            for(x in 0 until w){edge(x,w,h/8);edge((h-1)*w+x,-w,h/8)}
        }
        val luma=ByteArray(p.size){gray(p[it]).toByte()}
        fun at(i:Int)=luma[i].toInt() and 255
        for(y in 0 until h){
            if(y%16==0)check()
            for(x in 0 until w){
                val i=y*w+x;val c=p[i];val z=at(i)
                val bg=paper.at(x,y).coerceAtLeast(54)
                val left=if(x==0)i else i-1;val right=if(x==w-1)i else i+1
                val top=if(y==0)i else i-w;val bottom=if(y==h-1)i else i+w
                val small=(at(left)+at(right)+at(top)+at(bottom)+4*z)/8
                val wide=(at(max(x-3,0)+y*w)+at(min(x+3,w-1)+y*w)+at(x+max(0,y-3)*w)+at(x+min(h-1,y+3)*w))/4
                val edge=minOf(x,w-1-x,abs(x-w/2))
                val spine=max(0,100-edge*850/w)*r.binding/100
                val light=r.light*(paper.white-bg)/100
                val lift=max(0,paper.white-bg)*(r.shadow+spine)/100
                val gain=(bg+light+lift).coerceIn(40,255)
                var v=z
                if(abs(z-small)<18)v+=(small-z)*r.noise/60
                v+=(z-small)*r.sharp/42+(z-wide)*r.blur/120
                val gap=bg-z
                if(gap in 2..56){
                    v+=gap*r.bleed*(57-gap)/4200
                    if(wide>z && wide-z<55)v+=(wide-z)*r.crease/85
                }
                v+=(v-bg)*r.contrast/90
                v=v*gain/bg
                val red=c shr 16 and 255;val green=c shr 8 and 255;val blue=c and 255
                val chroma=maxOf(red,green,blue)-minOf(red,green,blue)
                val stain=if(chroma in 8..85 && z>120)r.stain else 0
                val clean=min(100,r.white+stain)*(65-gap).coerceIn(0,65)/65
                if(clean>0)v+=(255-v)*clean/100
                if(r.mode==1)v+=((248-paper.white)*z/255+(v-135)/10)
                val ink=if(r.mode==2){if(v<gain-26+r.contrast/8)0 else 255}else v
                val sat=when(r.mode){1->116;2,3->0;else->100}*(100-clean)/100
                val balance=if(r.mode==1)z else 0
                p[i]=rgb(ink+(red-z-paper.castR*balance/255)*sat/100,
                    ink+(green-z-paper.castG*balance/255)*sat/100,
                    ink+(blue-z-paper.castB*balance/255)*sat/100)
            }
        }
    }
}
