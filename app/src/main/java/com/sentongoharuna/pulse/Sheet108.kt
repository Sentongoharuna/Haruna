package com.sentongoharuna.pulse

import kotlin.math.*

/** Unit-square coordinates, clockwise from the upper left. All decisions use the
 * small luminance plane. Never keep the camera buffer after the analysis callback. */
internal object Sheet108 {
    data class Pt(val x:Float,val y:Float){
        fun distance(b:Pt)=hypot(x-b.x,y-b.y)
        operator fun plus(p:Pt)=Pt(x+p.x,y+p.y)
        operator fun minus(p:Pt)=Pt(x-p.x,y-p.y)
        operator fun times(n:Float)=Pt(x*n,y*n)
        fun bounded()=Pt(x.coerceIn(0f,1f),y.coerceIn(0f,1f))
    }
    val full=listOf(Pt(0f,0f),Pt(1f,0f),Pt(1f,1f),Pt(0f,1f))
    fun cross(a:Pt,b:Pt,c:Pt)=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x)
    fun valid(q:List<Pt>)=q.size==4 && q.indices.all{cross(q[it],q[(it+1)%4],q[(it+2)%4])>.002f}
    data class Paper(val q:List<Pt>,val area:Float,val tone:Int,val curvature:Float=0f){
        val clipped get()=q.any{min(it.x,it.y)<.013f || max(it.x,it.y)>.987f}
        fun ratio(w:Int,h:Int):Float{
            fun span(i:Int,j:Int)=hypot((q[i].x-q[j].x)*w,(q[i].y-q[j].y)*h)
            return ((span(0,1)+span(2,3))/(span(1,2)+span(3,0)).coerceAtLeast(1f)).coerceIn(.15f,6f)
        }
    }
    data class Frame(val papers:List<Paper>,val mean:Int,val sharp:Double,val signature:IntArray){
        val main get()=papers.firstOrNull()
        val tip get()=when{
            main==null -> if(mean<55)"More light needed" else "Place paper on a darker surface"
            main!!.clipped -> "Edge cut off · move back"
            main!!.area<.16f && papers.size==1 -> "Move closer"
            main!!.area>.89f -> "Move back"
            main!!.tone>251 && sharp<3 -> "Reduce glare"
            sharp<1.5 -> "Focus on the text"
            else -> "Aligned"
        }
        fun change(old:Frame):Double{
            if(old.signature.size!=signature.size)return 255.0
            return signature.indices.sumOf{abs(signature[it]-old.signature[it])}.toDouble()/signature.size
        }
    }
    class Steady{
        private var previous:Frame?=null
        private var since=0L
        private var lastShot:Frame?=null
        private var absent=0
        fun hold(f:Frame?){lastShot=f;previous=null;since=0}
        val waiting get()=lastShot!=null
        fun accept(f:Frame,time:Long,book:Boolean=false):Boolean{
            val last=previous
            previous=f
            if(f.main==null)absent++ else absent=0
            if(book){
                val shot=lastShot
                if(shot!=null && f.main!=null && f.change(shot)>7 && last!=null && f.change(last)<4)lastShot=null
            }else if(absent>=3 || lastShot?.let{f.main!=null && f.change(it)>18}==true)lastShot=null
            if(waiting || f.tip!="Aligned" || last?.main==null || f.change(last)>5.5 ||
                last.main!!.q.indices.any{last.main!!.q[it].distance(f.main!!.q[it])>.016f}){
                since=time;return false
            }
            return time-since>=850
        }
    }
    fun format(ratio:Float):String{
        val r=max(ratio,1f/ratio)
        return when{
            r>2.0 -> "Long"
            abs(r-1.586f)<.05 -> "ID ratio"
            abs(r-1.414f)<.057 -> "A-series"
            abs(r-1.294f)<.054 -> "Letter"
            else -> "Custom"
        }
    }
    fun kind(text:String,ratio:Float,columns:Int=0):String{
        val t=text.lowercase()
        return when{
            Regex("\\b(passport|national id|identity card|licence|license|date of birth)\\b").containsMatchIn(t)->"ID"
            Regex("\\b(receipt|subtotal|change due|cashier|vat)\\b").containsMatchIn(t) || ratio<.47f -> "Receipt"
            Regex("\\b(application|signature|please tick|first name|form)\\b").containsMatchIn(t)->"Form"
            Regex("\\b(dear|sincerely|yours faithfully)\\b").containsMatchIn(t)->"Letter"
            Regex("\\b(chapter|contents|preface)\\b").containsMatchIn(t) || columns>=2 -> "Book"
            format(ratio)=="ID ratio" && ratio>1f -> "Card"
            else -> "Document"
        }
    }
    // Otsu threshold, connected bright regions and a simplified convex envelope.
    fun inspect(y:IntArray,w:Int,h:Int):Frame{
        require(w>=12 && h>=12 && y.size==w*h)
        val histogram=IntArray(256)
        var sum=0L
        for(v in y){histogram[v]++;sum+=v}
        var cut=0;var n=0;var low=0L;var best=0.0
        for(i in 0..254){
            n+=histogram[i];low+=histogram[i]*i
            if(n==0 || n==y.size)continue
            val diff=low.toDouble()/n-(sum-low).toDouble()/(y.size-n)
            val score=diff*diff*n*(y.size-n)
            if(score>best){cut=i;best=score}
        }
        val mean=(sum/y.size).toInt()
        val mask=BooleanArray(y.size){y[it]>max(45,cut)}
        val queue=IntArray(y.size)
        val papers=mutableListOf<Paper>()
        for(seed in y.indices){
            if(!mask[seed])continue
            var head=0;var tail=0;var tone=0
            fun push(i:Int){if(mask[i]){mask[i]=false;queue[tail++]=i}}
            push(seed)
            while(head<tail){
                val i=queue[head++];tone+=y[i]
                if(i%w>0)push(i-1)
                if(i%w<w-1)push(i+1)
                if(i>=w)push(i-w)
                if(i<y.size-w)push(i+w)
            }
            if(tail<y.size*.035)continue
            val top=IntArray(w){h};val bottom=IntArray(w){-1}
            for(j in 0 until tail){
                val xx=queue[j]%w;val yy=queue[j]/w
                top[xx]=min(top[xx],yy);bottom[xx]=max(bottom[xx],yy)
            }
            val points=ArrayList<Pt>()
            for(x in 0 until w)if(bottom[x]>=0){
                points.add(Pt(x/(w-1f),top[x]/(h-1f)))
                points.add(Pt(x/(w-1f),bottom[x]/(h-1f)))
            }
            fun chain(list:List<Pt>):MutableList<Pt>{
                val hull=mutableListOf<Pt>()
                for(p in list){
                    while(hull.size>=2 && cross(hull[hull.size-2],hull.last(),p)<=0)hull.removeAt(hull.lastIndex)
                    hull+=p
                }
                hull.removeAt(hull.lastIndex)
                return hull
            }
            val hull=chain(points)
            hull.addAll(chain(points.asReversed()))
            while(hull.size>4){
                hull.removeAt(hull.indices.minBy{i->abs(cross(hull[(i+hull.size-1)%hull.size],hull[i],hull[(i+1)%hull.size]))})
            }
            if(!valid(hull))continue
            val start=hull.indices.minBy{hull[it].x+hull[it].y}
            val q=List(4){hull[(start+it)%4]}
            val area=(cross(q[0],q[1],q[2])+cross(q[0],q[2],q[3]))*.5f
            if(area<.055 || area>.965 || tail<area*y.size*.38f)continue
            fun dip(a:Pt,b:Pt,edge:IntArray):Float{
                val mid=(a+b)*.5f
                return edge[(mid.x*(w-1)).roundToInt()]/(h-1f)-mid.y
            }
            val bend=(dip(q[0],q[1],top)+dip(q[3],q[2],bottom))*.5f
            papers+=Paper(q,area,tone/tail,bend.takeIf{abs(it) in .006f.. .068f}?:0f)
        }
        papers.sortByDescending{it.area}
        val q=papers.firstOrNull()?.q?:full
        val x0=(w*q.minOf{it.x}).toInt().coerceAtLeast(1);val x1=(w*q.maxOf{it.x}).toInt().coerceAtMost(w-1)
        val y0=(h*q.minOf{it.y}).toInt().coerceAtLeast(1);val y1=(h*q.maxOf{it.y}).toInt().coerceAtMost(h-1)
        var focus=0L
        for(row in y0 until y1)for(x in x0 until x1){
            val i=row*w+x
            focus+=abs(4*y[i]-y[i-1]-y[i+1]-y[i-w]-y[i+w])
        }
        val signature=IntArray(432){y[((it/18)*h/24)*w+(it%18)*w/18]}
        return Frame(papers.take(8),mean,focus.toDouble()/max(1,(x1-x0)*(y1-y0)),signature)
    }
}
