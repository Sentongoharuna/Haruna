package com.sentongoharuna.pulse

import kotlin.math.*

/** Directional paper brightness sampled along a fold, preserving ink-to-paper contrast. */
internal object FoldRepair1091{
    private fun light(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
    fun repair(p:IntArray,w:Int,h:Int,deep:Boolean,guard:()->Unit):Int{
        if(min(w,h)<160)return 0
        var corrected=0
        // Learn a smooth illumination ratio in narrow strips. A ridge can drift between
        // strips. Only process valleys with brighter paper on both sides.
        for(transpose in listOf(false,true)){
            val across=if(transpose)h else w
            val along=if(transpose)w else h
            val delta=if(transpose)w else 1
            val step=if(transpose)1 else w
            val block=(along/24).coerceIn(16,100)
            val n=(along+block-1)/block
            val fields=Array(n){IntArray(across)}
            val supported=IntArray(n)
            val span=(across/10).coerceIn(14,220)
            val hist=IntArray(128)
            for(j in 0 until n){
                guard()
                val start=j*block;val end=min(along,start+block)
                val rough=IntArray(across)
                for(i in 0 until across){
                    hist.fill(0)
                    for(k in start until end)hist[light(p[i*delta+k*step])/2]++
                    var rank=(end-start)/5;var value=127
                    while(value>0 && rank>=hist[value])rank-=hist[value--]
                    rough[i]=2*value+1
                }
                val a=IntArray(across){i->
                    val r=(across/480).coerceIn(1,5)
                    var v=rough[i]
                    for(t in max(0,i-r)..min(across-1,i+r))v=max(v,rough[t])
                    v
                }
                val f=fields[j]
                val side=span/5
                for(i in side until across-side){
                    val v=a[i]
                    if(v !in 45..224)continue
                    var left=0;var right=0
                    for(k in side..span step max(1,span/16)){
                        left=max(left,a[max(0,i-k)]);right=max(right,a[min(across-1,i+k)])
                    }
                    val base=min(left,right)
                    if(base<155 || base-v<12)continue
                    f[i]=min(570,(base-v)*256/v)
                }
                // Reject isolated rules and flat coloured blocks. Require a sloping
                // shoulder alongside the deepest part of the shadow.
                var i=0
                while(i<across){
                    if(f[i]==0){i++;continue}
                    val l=i
                    var high=0;var soft=0
                    while(i<across && f[i]>0){
                        high=max(high,f[i])
                        if(abs(a[i]-a[i-1]) in 1..24)soft++
                        i++
                    }
                    if(i-l<max(5,across/125) || soft<3 || high<(if(deep)48 else 100)){
                        f.fill(0,l,i)
                    }else supported[j]++
                }
            }
            if(supported.count{it>0}<if(deep)2 else n/3)continue
            for(k in 0 until along){
                if(k%16==0)guard()
                val t=(k-block*.5f)/block
                val j=floor(t).toInt().coerceIn(0,n-1)
                val frac=(t-j).coerceIn(0f,1f)
                val next=min(j+1,n-1)
                val a=fields[j];val b=fields[next]
                for(i in 0 until across){
                    if(a[i]==0 && b[i]==0)continue
                    val gain=(a[i]*(1-frac)+b[i]*frac).roundToInt()
                    val pos=k*step+i*delta
                    val color=p[pos];val v=light(color)
                    if(v<12)continue
                    val r=color shr 16 and 255;val g=color shr 8 and 255;val blue=color and 255
                    val scale=256+gain*(if(deep)99 else 90)/100
                    fun lift(x:Int)=min(255,x*scale/256)
                    p[pos]=-0x1000000 or (lift(r) shl 16) or (lift(g) shl 8) or lift(blue)
                    if(gain>36)corrected++
                }
            }
        }
        return corrected
    }

    // A faint table rule can cross a fold even where there is no dark print.
    // Require three independent long lines to agree before moving any column.
    private fun rules(p:IntArray,w:Int,h:Int,guard:()->Unit):FloatArray?{
        val radius=(h/64).coerceIn(7,52)
        val thick=max(4,h/155)
        val anchors=mutableListOf<Int>()
        var start=-1
        for(y in radius until h-radius){
            if(y%24==0)guard()
            var n=0
            for(i in y*w until (y+1)*w)if(light(p[i])<223)n++
            if(n>w*.46f){
                if(start<0)start=y
            }else if(start>=0){
                if(y-start<=thick && (anchors.isEmpty() || start-anchors.last()>radius*2)){
                    anchors+=(start+y-1)/2
                }
                start=-1
            }
            if(anchors.size>=48)break
        }
        if(anchors.size<3)return null
        val votes=FloatArray(anchors.size)
        val delta=FloatArray(w){Float.NaN}
        for(x in 0 until w){
            if(x%32==0)guard()
            var n=0
            for(y in anchors){
                var a=y+radius
                var b=y-radius
                for(k in y-radius..y+radius)if(light(p[k*w+x])<223){
                    a=min(a,k);b=max(b,k)
                }
                if(b-a in 0 until thick)votes[n++]=(a+b)*.5f-y
            }
            if(n<3)continue
            votes.sort(0,n)
            val mid=votes[n/2]
            var support=0
            for(i in 0 until n)if(abs(votes[i]-mid)<2f)support++
            if(support>=max(3,(n+1)/2))delta[x]=mid
        }
        // A numeral or a vertical rule can temporarily obscure the ridge.
        // Bridge short gaps between reliable measurements, keeping margins fixed.
        val valid=delta.filter{it.isFinite()}.sorted()
        if(valid.size<w/3)return null
        val baseline=valid[valid.size/2]
        var last=-1
        for(x in 0 until w)if(delta[x].isFinite()){
            delta[x]-=baseline
            if(last>=0 && x-last in 2..w/24){
                for(i in last+1 until x)delta[i]=delta[last]+(delta[x]-delta[last])*(i-last)/(x-last)
            }
            last=x
        }
        for(i in delta.indices)if(!delta[i].isFinite())delta[i]=0f
        val span=(w/300).coerceIn(2,12)
        val window=FloatArray(2*span+1)
        val curve=FloatArray(w)
        for(x in span until w-span){
            delta.copyInto(window,0,x-span,x+span+1)
            window.sort()
            curve[x]=window[span]
        }
        // Reject isolated jumps, such as a page number crossing a table.
        if(curve.count{abs(it)>=2f}<w/40)return null
        if((1 until w).any{abs(curve[it]-curve[it-1])>max(3f,h/360f)})return null
        return curve
    }

    // Estimate vertical displacement from repeated ink bands on either side
    // of a raised fold. Compare each strip to the other strips, never to itself.
    fun unbend(p:IntArray,w:Int,h:Int,guard:()->Unit):Float{
        if(min(w,h)<240)return 0f
        val ruling=rules(p,w,h,guard)
        val bins=32
        val strips=Array(bins){IntArray(h)}
        val all=IntArray(h)
        for(y in 0 until h){
            if(y%32==0)guard()
            for(x in w/25 until w-w/25)if(light(p[y*w+x])<140)strips[x*bins/w][y]++
            for(a in strips){
                a[y]=min(a[y],max(3,w/bins/2))
                all[y]+=a[y]
            }
        }
        val radius=(h/29).coerceIn(12,80)
        val offsets=FloatArray(bins)
        for(k in 2 until bins-2){
            guard()
            val a=strips[k]
            if(a.count{it>0}<18 || a.count{it>0}>h/2)continue
            var zero=0.0;var best=0.0;var at=0
            var agree=0
            for(j in 0..2*radius){
                val shift=if(j%2==0)j/2 else -(1+j)/2
                var score=0.0;var regions=0
                for(y in radius until h-radius){
                    val count=a[y+shift]
                    if(count==0)continue
                    val others=all[y]-a[y]
                    score+=count.toDouble()*others
                    if(others>w/24)regions=regions or (1 shl (y*12/h))
                }
                score*=1-.25*abs(shift)/radius
                if(j==0)zero=score
                if(score>best){best=score;at=shift;agree=regions.countOneBits()}
            }
            if(agree>=3 && best>zero*1.32 && best>6*w)offsets[k]=at.toFloat()
        }
        val smooth=offsets.copyOf()
        for(i in 1 until bins-1){
            val a=offsets[i-1];val b=offsets[i];val c=offsets[i+1]
            smooth[i]=if(b*a<=0 && b*c<=0 && b!=0f)0f else (a+b*2+c)/4
        }
        val amplitude=(ruling?:smooth).maxOf{abs(it)}
        if(amplitude<2)return 0f
        val column=IntArray(h)
        for(x in 0 until w){
            if(x%24==0)guard()
            val f=((x+.5f)*bins/w-.5f).coerceIn(0f,bins-1f)
            val i=f.toInt()
            val delta=ruling?.get(x) ?: (smooth[i]+(smooth[min(bins-1,i+1)]-smooth[i])*(f-i))
            if(abs(delta)<.25f)continue
            for(y in 0 until h)column[y]=p[y*w+x]
            for(y in 0 until h){
                val pos=(y+delta*min(1f,min(y,h-1-y)/(2*amplitude))).coerceIn(0f,h-1f)
                val j=pos.toInt()
                p[y*w+x]=ClearPage108.mix(column[j],column[min(h-1,j+1)],((pos-j)*256).roundToInt())
            }
        }
        return amplitude
    }
}
