package com.sentongoharuna.pulse

import kotlin.math.*

/** Operates on a rectified copy. Never replace a word from an OCR hypothesis. */
internal object ClearPage108 {
    val finish=PageTone108(mode=1,contrast=20,white=38,noise=10,sharp=32,shadow=35,light=25,crease=24)
    private fun gray(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8

    // Estimate residual skew by the concentration of horizontal ink projections.
    // Use several vertical strips to follow moderate page curl after perspective correction.
    fun offsets(p:IntArray,w:Int,h:Int,check:()->Unit):FloatArray {
        val flat=FloatArray(w)
        if(min(w,h)<120)return flat
        val step=max(1,(max(w,h)+999)/1000)
        val height=h/step
        val n=if(w/step>=400)32 else 16
        val strips=Array(n){IntArray(height)}
        for(y in 0 until height){
            if(y%32==0)check()
            for(x in w/24 until w-w/24 step step){
                val i=y*step*w+x
                val v=gray(p[i])
                if(v<155)strips[x*n/w][y]++
            }
        }
        val band=w/(step*n)
        for(a in strips)for(i in a.indices)a[i]=min(a[i],max(2,band/3))
        val active=strips.count{a->a.count{it>0}>=10}
        if(active<n*7/16 || strips.sumOf{it.sum()}>w/step*height/6)return flat
        val profile=IntArray(height)
        fun score(tilt:Int):Long{
            profile.fill(0)
            for(k in strips.indices){
                val delta=((k+.5f-n/2)*tilt/n).roundToInt()
                for(i in max(0,-delta) until min(height,height-delta))profile[i]+=strips[k][i+delta]
            }
            return profile.sumOf{it.toLong()*it}
        }
        val start=score(0)
        var peak=start;var tilt=0
        val limit=min(height/3,w/step/4)
        // Coarse search to fourteen degrees, followed by single-row refinement.
        for(t in -limit..limit step 4){
            if(t%16==0)check()
            val s=score(t)
            if(s>peak){peak=s;tilt=t}
        }
        val coarse=tilt
        for(t in max(-limit,coarse-4)..min(limit,coarse+4)){
            val s=score(t)
            if(s>peak){peak=s;tilt=t}
        }
        if(peak<start*1.05)tilt=0
        score(tilt)
        val threshold=max(4,w/step/30)
        if((1 until height).count{profile[it]>=threshold && profile[it-1]<threshold}<3)return flat
        val radius=min(12,max(2,height/80))
        val local=FloatArray(n)
        for(k in strips.indices){
            check()
            val base=((k+.5f-n/2)*tilt/n).roundToInt()
            val a=strips[k]
            // Leave this strip out of its own reference and penalise large jumps.
            fun match(dx:Int):Double{
                var total=0.0
                val cut=abs(base)+radius
                for(y in cut until height-cut)total+=a[y+base+dx]*(profile[y]-a[y+base]).toDouble()
                return total*(1-.18*abs(dx)/radius)
            }
            val zero=match(0)
            var best=zero;var at=0
            for(dx in -radius..radius){
                val s=match(dx)
                if(s>best){best=s;at=dx}
            }
            if(best>zero*1.12 && best>band*5)local[k]=at.toFloat()
        }
        val smooth=FloatArray(n){i->
            (local[max(0,i-1)]+2*local[i]+local[min(n-1,i+1)])/4
        }
        return FloatArray(w){x->
            val u=(x+.5f)/w
            val f=(u*n-.5f).coerceIn(0f,n-1f)
            val left=f.toInt()
            step*((u-.5f)*tilt+smooth[left]+(smooth[min(n-1,left+1)]-smooth[left])*(f-left))
        }
    }
    internal fun mix(a:Int,b:Int,t:Int):Int{
        fun channel(s:Int)=(((a shr s and 255)*(256-t)+(b shr s and 255)*t+128) shr 8) shl s
        return -0x1000000 or channel(16) or channel(8) or channel(0)
    }
    fun align(p:IntArray,w:Int,h:Int,check:()->Unit):Float{
        val shift=offsets(p,w,h,check)
        val amplitude=shift.maxOf{abs(it)}
        if(amplitude<.5f)return 0f
        val column=IntArray(h)
        for(x in 0 until w){
            if(x%24==0)check()
            for(y in 0 until h)column[y]=p[y*w+x]
            for(y in 0 until h){
                // Taper to the original boundaries. Keep text in the margins in frame.
                val taper=min(1f,min(y,h-1-y)/(amplitude*2+1))
                val v=(y+shift[x]*taper).coerceIn(0f,h-1f)
                val i=v.toInt()
                p[y*w+x]=mix(column[i],column[min(i+1,h-1)],((v-i)*256).roundToInt())
            }
        }
        return amplitude
    }
    // Two-dimensional rolling paper estimate. Folds cast broad shadows that
    // are bright on one side. Sample along both axes without smoothing dark strokes.
    fun flatten(p:IntArray,w:Int,h:Int,check:()->Unit){
        val radius=(min(w,h)/95).coerceIn(3,28)
        val field=ByteArray(p.size)
        val queue=IntArray(max(w,h))
        val column=ByteArray(h)
        fun peak(start:Int,stride:Int,len:Int,first:Boolean){
            var head=0;var tail=0;var next=0
            fun read(k:Int)=if(first)gray(p[start+stride*k]) else field[start+stride*k].toInt() and 255
            for(k in 0 until len){
                while(next<len && next<=k+radius){
                    val v=read(next)
                    while(tail>head && read(queue[tail-1])<=v)tail--
                    queue[tail++]=next++
                }
                while(queue[head]<k-radius)head++
                if(first)field[start+stride*k]=read(queue[head]).toByte()
                else column[k]=read(queue[head]).toByte()
            }
        }
        for(y in 0 until h){if(y%24==0)check();peak(y*w,1,w,true)}
        for(x in 0 until w){
            if(x%24==0)check()
            peak(x,w,h,false)
            for(y in 0 until h)field[y*w+x]=column[y]
        }
        fun paper(x:Int,y:Int)=field[y*w+x].toInt() and 255
        val original=ByteArray(p.size){gray(p[it]).toByte()}
        fun sample(x:Int,y:Int)=original[y.coerceIn(0,h-1)*w+x.coerceIn(0,w-1)].toInt() and 255
        val near=max(1,radius/4)
        for(y in 0 until h){
            if(y%24==0)check()
            for(x in 0 until w){
                val i=y*w+x
                val c=p[i];val v=gray(c)
                val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
                if(v<100 || maxOf(r,g,b)-minOf(r,g,b)>48)continue
                val bg=(paper(x,y)*4+paper(max(0,x-radius),y)+paper(min(w-1,x+radius),y)+
                    paper(x,max(0,y-radius))+paper(x,min(h-1,y+radius)))/8
                if(bg<130)continue
                val gap=max(0,bg-v)
                val lift=(252-bg).coerceAtLeast(0)*(95-gap).coerceIn(0,95)/95
                // Only smooth low-contrast ridges in otherwise light paper.
                val ridge=gap*(48-gap).coerceIn(0,48)/62
                // A wide, smooth shadow has weaker local edges than pen strokes.
                // Only brighten the centre of such a shadow on otherwise light paper.
                val delta=maxOf(sample(x-near,y),sample(x+near,y),sample(x,y-near),sample(x,y+near))-v
                val smooth=(30-max(0,delta)*2).coerceIn(0,20)
                val relief=if(bg>155 && gap in 4..78)
                    (248-v).coerceAtLeast(0)*smooth*(v-98).coerceIn(0,35)/700 else 0
                // Light folds often have one gradual side and one bright lip.
                // Retain thin rules and letters with strong transitions on both sides.
                val adjacent=maxOf(sample(x-1,y),sample(x+1,y),sample(x,y-1),sample(x,y+1))-v
                val ridgeLight=if(gap in 12..85 && v>=125 && bg>=167)
                    (250-v).coerceAtLeast(0)*(19-adjacent).coerceIn(0,10)/10 else 0
                val add=maxOf(lift+ridge,relief,ridgeLight)
                p[i]=-0x1000000 or (min(255,r+add) shl 16) or (min(255,g+add) shl 8) or min(255,b+add)
            }
        }
    }
}
