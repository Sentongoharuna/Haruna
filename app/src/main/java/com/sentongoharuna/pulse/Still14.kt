package com.sentongoharuna.pulse

import kotlin.math.*

/** Full-frame JPEG derivatives only. Source arrays are never written. */
internal object Still14 {
    val looks=listOf("Natural","Portrait","Professional","High detail","Night","Sports","Landscape","Product","Document","Food","Monochrome","Cinematic")
    val programs=listOf("Single","Detail merge","HDR","Night stack","Freeze","Best face","Focus stack")
    val lights=listOf("Natural","Softbox","Window","Studio","Contour")
    data class Recipe(val style:Int,val program:Int,val light:Int,val power:Int,val depth:Int,val quality:Quality102.Recipe?=null)
    data class Offset(val dx:Int,val dy:Int,val gain:Float,val residual:Float)
    data class Fusion(val pixels:IntArray,val used:Int,val protected:Int)
    fun l(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
    fun rgb(r:Float,g:Float,b:Float)=-0x1000000 or (r.roundToInt().coerceIn(0,255) shl 16) or
        (g.roundToInt().coerceIn(0,255) shl 8) or b.roundToInt().coerceIn(0,255)
    fun rank(clarity:Int,mean:Int,clipping:Int,eyes:Float?,smile:Float?,faceEdge:Int)=
        clarity.coerceIn(0,50)-abs(mean-122)*.08f-clipping*.45f+(eyes?:.35f)*42+(smile?:0f)*4+min(30,faceEdge)*.9f
    fun freeze(ns:Long,iso:Int,light:Int,motion:Int,maxIso:Int):Pair<Long,Int>?{
        val goal=if(motion>=55)1000000L else 2000000L
        if(motion<16||light<72||iso<=0||ns<=goal)return null
        val need=(iso.toDouble()*ns/goal).roundToInt()
        return if(need<=minOf(maxIso,1600))goal to need else null
    }
    private fun edge(p:IntArray,i:Int,w:Int)=abs(4*l(p[i])-l(p[i-1])-l(p[i+1])-l(p[i-w])-l(p[i+w]))
    private fun mean(p:IntArray):Float{
        var sum=0L;var n=0
        for(i in p.indices step max(1,p.size/8000)){sum+=l(p[i]);n++}
        return sum.toFloat()/n.coerceAtLeast(1)
    }
    fun align(a:IntArray,b:IntArray,w:Int):Offset{
        val h=a.size/w
        val border=(min(w,h)/18).coerceIn(5,64)
        val gain=((mean(a)+1)/(mean(b)+1)).coerceIn(.25f,4f)
        var dx=0;var dy=0;var best=Float.POSITIVE_INFINITY
        var step=Integer.highestOneBit(border/2)
        // Reuse one stratified sample for every candidate. Fixed strides alias tiled patterns.
        val stride=if(min(w,h)<=256)1 else min(w,h)/44
        val rng=kotlin.random.Random(14)
        val samples=IntArray((1+w/stride)*(1+h/stride))
        var count=0
        for(j in border until h-border step stride)for(k in border until w-border step stride){
            val sy=j+rng.nextInt(min(stride,h-border-j))
            val sx=k+rng.nextInt(min(stride,w-border-k))
            samples[count++]=sy*w+sx
        }
        while(step>0){
            val cx=dx;val cy=dy
            val limit=if(step==Integer.highestOneBit(border/2))3 else 2
            for(y in -limit..limit)for(x in -limit..limit){
                val u=cx+x*step;val v=cy+y*step
                if(max(abs(u),abs(v))>=border)continue
                var sum=0f
                for(i in 0 until count){
                    val index=samples[i]
                    sum+=min(42f,abs(l(a[index])-l(b[index+v*w+u])*gain))
                }
                val cost=sum/count.coerceAtLeast(1)+.015f*(abs(u)+abs(v))
                if(cost<best){best=cost;dx=u;dy=v}
            }
            step/=2
        }
        return Offset(dx,dy,gain,best)
    }
    fun fuse(frames:List<IntArray>,w:Int,program:Int,registered:List<Offset>?=null,active:()->Boolean={true}):Fusion{
        val a=frames.first();val h=a.size/w
        require(w>=32&&h>=5&&frames.size<=5&&frames.all{it.size==a.size})
        val shifts=registered?:frames.drop(1).map{align(a,it,w)}
        require(shifts.size==frames.size-1)
        val output=a.copyOf()
        var protect=0
        for(y in 2 until h-2){
            if(y%32==0)check(active())
            for(x in 2 until w-2){
                val i=y*w+x;val c=a[i];val lum=l(c)
                var r=(c shr 16 and 255).toFloat();var g=(c shr 8 and 255).toFloat();var b=(c and 255).toFloat()
                var total=1f
                var best=edge(a,i,w)+edge(a,i-w,w)+edge(a,i+w,w)
                for(k in shifts.indices){
                    val s=shifts[k]
                    if(s.residual>25||x+s.dx !in 2 until w-2||y+s.dy !in 2 until h-2)continue
                    val p=frames[k+1];val j=i+s.dy*w+s.dx;val value=p[j];val v=l(value)
                    val hdr=program==2
                    val err=abs((v*s.gain).coerceAtMost(255f)-lum)
                    val clipped=hdr&&(lum>235&&v in 130..234||lum<25&&v in 26..110)
                    val diff=abs((l(p[j-1])+l(p[j+1])+l(p[j-w])+l(p[j+w]))*s.gain*.25f-
                            (l(a[i-1])+l(a[i+1])+l(a[i-w])+l(a[i+w]))*.25f)
                    if((!hdr||abs(s.gain-1f)<.15f)&&Image16.chromaMismatch(c,value)){protect++;continue}
                    if(!clipped&&(err>(if(program==3)26 else 36)||diff>24)){protect++;continue}
                    if(program==6){
                        val local=edge(p,j,w)+edge(p,j-w,w)+edge(p,j+w,w)
                        if(local>best+10){output[i]=value;best=local}
                        continue
                    }
                    val weight=when(program){
                        2->if(clipped)2.6f else (1f-abs(v-128)/128f).coerceIn(.05f,1f)
                        3->(1f-err/30f).coerceIn(.08f,1f)*(1.4f-lum/300f)
                        else->(.5f+edge(p,j,w)/(edge(a,i,w)+15f)).coerceAtMost(1.8f)
                    }
                    val scale=if(hdr)1f else s.gain.coerceIn(.92f,1.08f)
                    r+=(value shr 16 and 255)*weight*scale;g+=(value shr 8 and 255)*weight*scale
                    b+=(value and 255)*weight*scale;total+=weight
                }
                if(program!=6)output[i]=rgb(r/total,g/total,b/total)
            }
        }
        return Fusion(output,1+shifts.count{it.residual<=25},protect)
    }
    fun develop(p:IntArray,w:Int,recipe:Recipe,mask:FloatArray?,blur:IntArray?,top:Int=0,fullHeight:Int=p.size/w,active:()->Boolean={true}):IntArray{
        val h=p.size/w
        val out=IntArray(p.size)
        val style=recipe.style
        val saturation=floatArrayOf(1f,.96f,.99f,1f,.89f,1.06f,1.16f,1.04f,0f,1.18f,0f,.88f)[style]
        val contrast=floatArrayOf(1f,.96f,1.07f,1.03f,1f,1.06f,1.08f,1.06f,1.7f,1.04f,1.16f,1.09f)[style]
        for(y in 0 until h){
            if(y%32==0)check(active())
            for(x in 0 until w){
                val i=y*w+x;val c=p[i];val lum=l(c)
                val subject=mask?.get(i)?.coerceIn(0f,1f)?:0f
                val depth=if(blur==null)0f else recipe.depth*.01f*(1-subject).pow(2)
                val bg=blur?.get(i)?:c
                val fx=x.toFloat()/w
                val light=when(recipe.light){
                    1->.22f*(1-lum/255f)
                    2->.36f*(1-fx)-.06f
                    3->.34f*(1-abs(fx-.5f))-.14f*(top+y)/fullHeight
                    4->.36f*abs(fx-.5f)-.1f
                    else->0f
                }*subject*recipe.power/100f
                val detail=if(recipe.quality!=null&&x in 1 until w-1&&y in 1 until h-1)
                    Quality102.adjust(recipe.quality,c,lum,l(p[i-1]),l(p[i+1]),l(p[i-w]),l(p[i+w]))
                else if(style in 2..3||style==7||style==8||style==5){
                    if(x in 1 until w-1&&y in 1 until h-1)
                        Image16.sharpen(lum,l(p[i-1]),l(p[i+1]),l(p[i-w]),l(p[i+w]),style==3)
                    else 0f
                }else 0f
                val base=(lum-112)*contrast+112+detail+(if(style==4)min(lum*.33f,(255-lum)*.12f) else 0f)
                val tone=when(style){1->2f;9->5f;11->(lum-126)*.068f;else->0f}
                fun ch(sh:Int,t:Float):Float{
                    val v=base+((c shr sh and 255)-lum)*saturation+t
                    return v*(1+light)*(1-depth)+(bg shr sh and 255)*depth
                }
                out[i]=rgb(ch(16,tone),ch(8,0f),ch(0,-tone))
            }
        }
        return out
    }
}
