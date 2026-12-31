package com.sentongoharuna.pulse

import com.sentongoharuna.pulse.Sheet108.Pt
import com.sentongoharuna.pulse.Sheet108.Paper
import kotlin.math.*

/** Still images only. The live camera keeps its cheap outline detector. */
internal object PaperGeometry109 {
    private data class Edge(val start:Pt,val end:Pt,val supported:Boolean)
    private fun cross(a:Pt,b:Pt)=a.x*b.y-a.y*b.x
    private fun median(values:List<Float>)=values.sorted()[values.size/2]

    // Fit to the transitions along the length of each side, rather than four extreme
    // pixels on the convex hull (a bent corner or a finger can displace an extreme).
    private fun edge(a:Pt,b:Pt,y:IntArray,w:Int,h:Int):Edge {
        val d=b-a
        val len=hypot(d.x,d.y)
        if(len<38f)return Edge(a,b,false)
        val normal=Pt(-d.y/len,d.x/len)
        val radius=min(len*.09f,min(w,h)*.052f).toInt().coerceIn(4,36)
        val samples=mutableListOf<Pt>()
        for(j in 2..38){
            val t=j/40f
            val centre=a+d*t
            fun sample(k:Int):Int {
                val x=(centre.x+k*normal.x).roundToInt()
                val row=(centre.y+k*normal.y).roundToInt()
                return if(x in 0 until w && row in 0 until h)y[row*w+x] else -1
            }
            var best=15f
            var at=0
            for(k in -radius..radius){
                val outside=sample(k-2)
                val inside=sample(k+2)
                if(outside<0 || inside<0)continue
                val score=(inside-outside+sample(k+1)-sample(k-1))*(1f-.45f*abs(k)/radius)
                if(score>best){best=score;at=k}
            }
            if(best>15)samples+=Pt(t,at.toFloat())
        }
        if(samples.size<16)return Edge(a,b,false)
        val slopes=mutableListOf<Float>()
        for(p in samples)for(q in samples)if(q.x-p.x>.22f)slopes+=(q.y-p.y)/(q.x-p.x)
        if(slopes.isEmpty())return Edge(a,b,false)
        val slope=median(slopes)
        val intercept=median(samples.map{it.y-slope*it.x})
        val good=samples.filter{abs(it.y-intercept-slope*it.x)<max(2.3f,radius*.12f)}
        if(good.size<16 || good.last().x-good.first().x<.52f)return Edge(a,b,false)
        val centre=good.reduce{p,q->p+q}*(1f/good.size)
        var xy=0f;var xx=0f
        for(p in good){xy+=(p.x-centre.x)*(p.y-centre.y);xx+=(p.x-centre.x).pow(2)}
        val m=xy/xx
        // Land one analysis pixel inside the transition, avoiding a frame of tabletop.
        val z=centre.y-m*centre.x+1.05f
        return Edge(a+normal*z,b+normal*(z+m),true)
    }

    fun inspect(y:IntArray,w:Int,h:Int,guard:()->Unit):Sheet108.Frame{
        guard()
        val frame=Sheet108.inspect(y,w,h)
        if(min(w,h)<100)return frame
        fun refine(p:Paper):Pair<Paper,Int>{
            val points=p.q.map{Pt(it.x*(w-1),it.y*(h-1))}
            val sides=List(4){i->guard();edge(points[i],points[(i+1)%4],y,w,h)}
            val q=List(4){i->
                val a=sides[(i+3)%4];val b=sides[i]
                val u=a.end-a.start;val v=b.end-b.start
                val denom=cross(u,v)
                if(abs(denom)<1f)return p to 0
                val intersection=a.start+u*(cross(b.start-a.start,v)/denom)
                Pt(intersection.x/(w-1),intersection.y/(h-1)).bounded()
            }
            if(!Sheet108.valid(q) || q.indices.any{q[it].distance(p.q[it])>.094f})return p to 0
            val area=(Sheet108.cross(q[0],q[1],q[2])+Sheet108.cross(q[0],q[2],q[3]))/2
            val count=sides.count{it.supported}
            return p.copy(q=q,area=area,curvature=if(count==4)0f else p.curvature) to count
        }
        val refined=frame.papers.map(::refine)
        val initial=frame.copy(papers=refined.map{it.first})
        if(refined.size>1 || refined.firstOrNull()?.let{it.second==4 && it.first.area>.28f}==true)return initial

        // On pale desks Otsu can separate the text from the whole scene. Retry
        // using paper and perimeter brightness. Require support on all four edges.
        val rim=mutableListOf<Int>();val middle=mutableListOf<Int>()
        for(j in 0 until h step 4)for(i in 0 until w step 4){
            if(i<w/24 || j<h/24 || i>=w-w/24 || j>=h-h/24)rim+=y[j*w+i]
            else if(i in w/4..3*w/4 && j in h/4..3*h/4)middle+=y[j*w+i]
        }
        val floor=rim.sorted()[rim.size/2]
        val peak=middle.sorted()[middle.size*3/4]
        if(peak-floor<12)return initial
        val mask=IntArray(y.size)
        for(k in listOf(5,2,7)){
            guard()
            val cut=floor+(peak-floor)*k/10
            for(i in y.indices)mask[i]=if(y[i]>cut)255 else 0
            val retry=Sheet108.inspect(mask,w,h)
            if(retry.papers.size!=1)continue
            val (paper,count)=refine(retry.papers.first())
            if(count==4 && !paper.clipped && paper.area>=max(.17f,(initial.main?.area?:0f)*.85f))
                return frame.copy(papers=listOf(paper.copy(tone=peak)))
        }
        return initial
    }

    private fun gray(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8

    // Differential square sum of successive projected rows adapted from Leptonica
    // skew.c (see assets/Leptonica-Notice.txt). Use local ink transitions instead
    // of binarizing an unevenly lit sheet, and refine in true angular coordinates.
    fun tilt(p:IntArray,w:Int,h:Int,guard:()->Unit):Float{
        if(min(w,h)<120)return 0f
        val step=max(1,max(w,h)/1100)
        val r=max(2,min(w,h)/280)
        val xs=IntArray(24000);val ys=IntArray(xs.size)
        var n=0
        var seed=173
        var zones=0
        for(y in h/30 until h-h/30 step step){
            if(y%32==0)guard()
            for(x in w/30 until w-w/30 step step){
                val i=y*w+x;val v=gray(p[i])
                if(v>202 || max(gray(p[i-r*w]),gray(p[i+r*w]))-v<32)continue
                zones=zones or (1 shl (x*10/w))
                // Deterministic reservoir, so the last lines have the same weight as the first.
                seed=1664525*seed+1013904223
                val j=if(n<xs.size)n else (seed ushr 1)%(n+1)
                n++
                if(j<xs.size){xs[j]=x-w/2;ys[j]=y-h/2}
            }
        }
        if(n<140 || zones.countOneBits()<3 || n.toLong()*step*step>w*h/5)return 0f
        n=min(n,xs.size)
        val mid=(w+h)/step+4
        val rows=IntArray(2*mid)
        fun score(degrees:Float):Double{
            val a=degrees*PI/180
            val dx=(sin(a)/step).toFloat()
            val dy=(cos(a)/step).toFloat()
            rows.fill(0)
            for(i in 0 until n)rows[(mid+ys[i]*dy-xs[i]*dx).toInt()]++
            var total=0.0
            var last=0
            for(v in rows){
                val delta=v-last
                total+=v.toDouble()*v+.65*delta*delta
                last=v
            }
            return total
        }
        val level=score(0f)
        var peak=level;var angle=0f
        val scores=DoubleArray(161)
        for(j in -80..80){
            if(j%8==0)guard()
            val s=score(j*.5f)
            scores[j+80]=s
            if(s>peak){angle=j*.5f;peak=s}
        }
        val coarse=angle
        for(j in -10..10){
            val candidate=coarse+j*.05f
            val s=score(candidate)
            if(s>peak){angle=candidate;peak=s}
        }
        if(abs(angle)<.14f || peak<level*1.055 || peak<scores.sorted()[80]*1.34)return 0f
        score(angle)
        val threshold=max(5,n*2*step/h)
        var bands=0;var previous=-10000
        for(i in rows.indices)if(rows[i]>=threshold){
            if(i-previous>max(3,h/(step*150)))bands++
            previous=i
        }
        return if(bands>=3)angle else 0f
    }

    // Keep the same printable rectangle. A rigid rotation around the middle also
    // straightens vertical strokes. Fit the entire ink envelope, including stamps.
    fun level(p:IntArray,w:Int,h:Int,mode:Int,angle:Float,marks:MutableList<Paper108.Mark>?,guard:()->Unit):Float{
        if(angle==0f)return 0f
        val radians=angle*PI/180
        val c=cos(radians).toFloat();val s=sin(radians).toFloat()
        val cx=(w-1)*.5f;val cy=(h-1)*.5f
        var sx=1f;var sy=1f
        for(y in 0 until h){
            if(y%32==0)guard()
            for(x in 0 until w){
                val v=p[y*w+x]
                if(minOf(v shr 16 and 255,v shr 8 and 255,v and 255)>=242)continue
                sx=max(sx,abs((x-cx)*c+(y-cy)*s)/(cx*.98f))
                sy=max(sy,abs((y-cy)*c-(x-cx)*s)/(cy*.98f))
            }
        }
        val scale=max(sx,sy)
        if(marks!=null)for(i in marks.indices){
            val m=marks[i]
            val corners=listOf(m.x,m.right).flatMap{x->listOf(m.y,m.bottom).map{y->
                Pt(cx+((x-cx)*c+(y-cy)*s)/scale,cy+((y-cy)*c-(x-cx)*s)/scale)
            }}
            marks[i]=Paper108.Mark(corners.minOf{it.x}.toInt().coerceAtLeast(0),
                corners.minOf{it.y}.toInt().coerceAtLeast(0),ceil(corners.maxOf{it.x}).toInt().coerceAtMost(w),
                ceil(corners.maxOf{it.y}).toInt().coerceAtMost(h),m.fault)
        }
        val src=p.copyOf()
        val blank=if(mode==PaperFinish108.PAPER)0xfffefcf7.toInt() else -1
        for(y in 0 until h){
            if(y%16==0)guard()
            val u=cx-(cx*c+(y-cy)*s)*scale
            val v=cy+((y-cy)*c-cx*s)*scale
            for(x in 0 until w){
                val xx=u+x*c*scale;val yy=v+x*s*scale
                val i=y*w+x
                if(xx<0 || yy<0 || xx>w-1 || yy>h-1){p[i]=blank;continue}
                val left=xx.toInt();val top=yy.toInt()
                val a=top*w+left;val b=if(left<w-1)a+1 else a
                val stride=if(top<h-1)w else 0
                val t=((xx-left)*256).roundToInt()
                p[i]=ClearPage108.mix(ClearPage108.mix(src[a],src[b],t),
                    ClearPage108.mix(src[a+stride],src[b+stride],t),((yy-top)*256).roundToInt())
            }
        }
        return angle
    }
    // The older curl matcher can confuse a printed question with the horizontal
    // answer rule next to it. Preserve already-level rules across rows and tables.
    private fun ruled(p:IntArray,w:Int,h:Int,guard:()->Unit):Boolean{
        var previous=-h;var lines=0
        val threshold=max(50,w/4)
        for(y in 1 until h-1){
            if(y%24==0)guard()
            var run=0
            for(i in y*w until (y+1)*w){
                if(gray(p[i])<175 && gray(p[i-w])>188)run++ else run=0
                if(run>=threshold){
                    if(y-previous>max(8,h/40))lines++
                    if(lines>=2)return true
                    previous=y
                    break
                }
            }
        }
        return false
    }

    /** Normalise the photographed surface before introducing white margins.
     * Otherwise the old paper outline becomes a false stroke during enhancement. */
    fun finish(p:IntArray,w:Int,h:Int,r:PageTone108,auto:Boolean,marks:MutableList<Paper108.Mark>?,guard:()->Unit):Pair<Float,Float>{
        val angle=if(auto)tilt(p,w,h,guard) else 0f
        if(r.mode==PaperFinish108.MAGIC)FoldRepair1091.repair(p,w,h,false,guard)
        if(r.mode<=PaperFinish108.MAGIC)ClearPage108.flatten(p,w,h,guard)
        val paper=r.mode>=PaperFinish108.MAGIC
        if(paper)Paper108.apply(p,w,h,r,guard)
        level(p,w,h,r.mode,angle,marks,guard)
        val shift=if(auto && !ruled(p,w,h,guard))ClearPage108.align(p,w,h,guard) else 0f
        if(!paper)Paper108.apply(p,w,h,r,guard)
        return angle to shift
    }
}
