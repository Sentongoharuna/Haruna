package com.sentongoharuna.pulse

import kotlin.math.*
import java.util.Locale

/** Display-referred Rec.709 look transfer. A recipe holds only statistics,
 * never image bytes, paths or URIs. All render paths consume the same map. */
internal object Match982 {
    const val prefix="m98."
    private val controls=mapOf("strength" to 0..100,"skin" to 0..100,"lighting" to 0..1,
        "neutral" to 0..100,"expose" to 0..100,"shadow" to 0..100,"knee" to 0..100,
        "count" to 0..4,"log" to 0..1,"version" to 1..1)
    private val stats=(0..18).map{"d$it"}.toSet()
    fun valid(k:String,n:Int):Boolean{
        val id=k.removePrefix(prefix)
        return if(id in stats)n in -300000..300000 else controls[id]?.contains(n)==true
    }
    fun label(p:Map<String,Int>)=when{
        p["m98.log"]==1->"DU Log · software"
        p["m98.version"]==1->"Match · ${p["m98.strength"]}%"
        else->null
    }
    data class Settings(val strength:Int=75,val skin:Int=70,val lighting:Int=1,val neutral:Int=0,
        val expose:Int=0,val shadow:Int=0,val knee:Int=0)
    data class Sample(val d:DoubleArray,val dominant:Int,val clipped:Double,val black:Double){
        val light:String get()=when{
            d[0]<.25->"Low light"
            d[4]>.125&&d[5]<-.075->"Warm light"
            d[0]>.62->"Bright"
            d[3]<.15->"Soft light"
            else->"Balanced"
        }
        fun tone(i:Int):Int{
            val y=d[10+i];val r=d[11+i];val b=d[12+i]
            return rgb(y+r,y-(.2126*r+.0722*b)/.7152,y+b)
        }
    }
    fun rgb(r:Double,g:Double,b:Double):Int{
        fun c(x:Double)=(255*x.coerceIn(0.0,1.0)).roundToInt()
        return (255 shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
    private fun luma(r:Double,g:Double,b:Double)=.2126*r+.7152*g+.0722*b
    fun sample(pixels:IntArray):Sample{
        require(pixels.isNotEmpty())
        // d = average, 10th, 90th, deviation, R-Y, B-Y, chroma, neutral R/B,
        // median, then three triplets of mean luma, R-Y and B-Y.
        val d=DoubleArray(19)
        val hist=IntArray(256);val bins=Array(512){IntArray(4)}
        val counts=IntArray(3)
        var n=0;var neutrals=0;var clip=0;var black=0
        for(p in pixels){
            if(p ushr 24<128)continue
            val rr=p shr 16 and 255;val gg=p shr 8 and 255;val bb=p and 255
            val r=rr/255.0;val g=gg/255.0;val b=bb/255.0
            val y=luma(r,g,b);val c=maxOf(r,g,b)-minOf(r,g,b)
            val bin=bins[(rr/32)*64+gg/32*8+bb/32]
            bin[0]++;bin[1]+=rr;bin[2]+=gg;bin[3]+=bb
            n++;hist[(y*255).roundToInt()]++
            if(maxOf(rr,gg,bb)>=254)clip++
            if(y<.012)black++
            d[0]+=y;d[3]+=y*y;d[4]+=r-y;d[5]+=b-y;d[6]+=c
            if(c<.145&&y in .15.. .85){d[7]+=r-y;d[8]+=b-y;neutrals++}
            val band=when{y<.33->0;y<.67->1;else->2}
            counts[band]++
            val i=10+3*band;d[i]+=y;d[i+1]+=r-y;d[i+2]+=b-y
        }
        require(n>0){"No visible reference pixels"}
        fun quantile(q:Double):Double{
            var c=0
            for(i in hist.indices){c+=hist[i];if(c>=q*n)return i/255.0}
            return 1.0
        }
        d[0]=d[0]/n;d[1]=quantile(.1);d[2]=quantile(.9);d[9]=quantile(.5)
        d[3]=sqrt(max(0.0,d[3]/n-d[0]*d[0]))
        for(i in 4..6)d[i]=d[i]/n
        for(i in 7..8)d[i]=if(neutrals>=n*.03)d[i]/neutrals else 0.0
        for(j in 0..2)for(c in 0..2){
            val i=10+j*3+c
            d[i]=if(counts[j]>0)d[i]/counts[j] else if(c==0).17+.33*j else d[c+3]
        }
        val win=bins.maxBy{it[0]}
        return Sample(d,rgb(win[1]/255.0/win[0],win[2]/255.0/win[0],win[3]/255.0/win[0]),clip*100.0/n,black*100.0/n)
    }
    fun blend(refs:List<Pair<Sample,Int>>):DoubleArray{
        require(refs.size in 1..4 && refs.all{it.second in 0..100})
        val total=refs.sumOf{it.second}
        require(total>0){"Raise a reference weight"}
        return DoubleArray(19){i->refs.sumOf{it.first.d[i]*it.second}/total}
    }
    fun log()=Tone972.base().apply{put("m98.version",1);put("m98.log",1)}
    fun fit(src:Sample,refs:List<Pair<Sample,Int>>,s:Settings):Map<String,Int>{
        val a=src.d
        val b=if(refs.isEmpty())a else blend(refs)
        val m=Tone972.base()
        fun put(k:String,n:Int){require(valid(prefix+k,n));m[prefix+k]=n}
        put("version",1);put("count",refs.count{it.second>0});put("strength",s.strength)
        put("skin",s.skin);put("lighting",s.lighting);put("neutral",s.neutral)
        put("expose",s.expose);put("shadow",s.shadow);put("knee",s.knee)
        fun store(i:Int,x:Double)=put("d$i",(x*100000).roundToInt())
        val weight=if(s.lighting==1) (1-.72*abs(a[0]-b[0])).coerceIn(.45,1.0) else 1.0
        val spread=(b[2]-b[1]+.08)/(a[2]-a[1]+.08)
        store(0,a[0]);store(1,((b[0]-a[0])*.7+(b[9]-a[9])*.3).coerceIn(-.45,.45)*weight)
        store(2,(.55*spread+.45*(b[3]+.04)/(a[3]+.04)).coerceIn(.5,1.85))
        store(3,((b[6]+.025)/(a[6]+.025)).coerceIn(.25,2.0))
        store(4,-a[7]);store(5,-a[8]);store(6,(.46-a[9]).coerceIn(-.25,.25))
        for(i in 0..2)for(c in 0..1){
            val k=11+i*3+c
            store(7+i*2+c,(.65*(b[k]-a[k])+.35*(b[4+c]-a[4+c])).coerceIn(-.24,.24))
        }
        return m
    }
    class Engine(p:Map<String,Int>){
        private fun op(p:Map<String,Int>,k:String)=(p[prefix+k]?:0)*.01
        val log=p["m98.log"]==1
        private val d=DoubleArray(13){(p["m98.d$it"]?:0)/100000.0}
        private val strength=op(p,"strength")
        private val skin=op(p,"skin")
        private val neutral=op(p,"neutral")
        private val expose=op(p,"expose")
        private val shadow=op(p,"shadow")
        private val knee=op(p,"knee")
        fun map(v:DoubleArray){
            if(log){
                for(i in 0..2)v[i]=Profile982.encode(v[i])
                return
            }
            if(strength==0.0)return
            val r=v[0];val g=v[1];val b=v[2];val y=luma(r,g,b)
            val sat=maxOf(r,g,b)-minOf(r,g,b)
            val protect=skin*(1-Paint943.delta(Paint943.hue(r,g,b),26.0)/36).coerceIn(0.0,1.0)*min(1.0,sat*12)
            val gain=strength*(1-.9*protect)
            val band=((y-.165)*3).coerceIn(0.0,2.0)
            val i=band.toInt().coerceAtMost(1);val f=band-i
            val m=4*y*(1-y)
            val level=y+gain*((y-d[0])*(d[2]-1)+d[1]+expose*d[6])*min(1.0,1.55*m)
            val out=(level+gain*(shadow*.42*m*(1-y)*(1-y)-knee*.45*m*y*y)).coerceIn(0.0,1.0)
            val chroma=(1+gain*(d[3]-1))*(1-.48*shadow*gain*max(0.0,1-4*y))
            val j=7+i*2
            val dr=(r-y)*chroma+gain*m*(d[j]*(1-f)+d[j+2]*f+neutral*d[4])
            val db=(b-y)*chroma+gain*m*(d[j+1]*(1-f)+d[j+3]*f+neutral*d[5])
            val dg=-(.2126*dr+.0722*db)/.7152
            // A hard minimum of channel ratios can make one near-black
            // channel swing a saturated neighbour by many code values.
            // Bound that influence, then gently compress residual excursions.
            val top=maxOf(0.0,out+maxOf(dr,dg,db)-1)
            val bottom=maxOf(0.0,-out-minOf(dr,dg,db))
            val gamut=1/(1+1.2*(top+bottom))
            fun finish(c:Double)=(out+gamut*c).coerceIn(0.0,1.0)
            v[0]=finish(dr);v[1]=finish(dg);v[2]=finish(db)
        }
        fun pixel(p:Int):Int{
            val v=doubleArrayOf((p shr 16 and 255)/255.0,(p shr 8 and 255)/255.0,(p and 255)/255.0)
            map(v);return rgb(v[0],v[1],v[2])
        }
    }
    fun report(a:Sample,z:Sample,target:DoubleArray):String{
        fun diff(x:DoubleArray)=String.format(Locale.US,"%.1f   /   %.1f   /   %.1f",
            abs(x[0]-target[0])*100,hypot(x[4]-target[4],x[5]-target[5])*100,abs(x[6]-target[6])*100)
        return "Distance to target × 100   ·   lower is closer\nLight   /   balance   /   saturation\nBefore    ${diff(a.d)}\nAfter       ${diff(z.d)}"
    }
}
