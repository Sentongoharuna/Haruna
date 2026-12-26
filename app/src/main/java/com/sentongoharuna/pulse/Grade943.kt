package com.sentongoharuna.pulse

import java.io.File
import kotlin.math.*

internal data class Mark943(val time:Int,val x:Int,val y:Int)
internal data class Layer943(var label:String="Balance",var on:Boolean=true,
    val p:MutableMap<String,Int> = linkedMapOf(), val path:MutableList<Mark943> = mutableListOf(),var stencil:String?=null){
    operator fun get(k:String)=p[k]?:when(k){
        "Mix","End","Hue width","Softness","Range"->100
        "X","Y","Pivot","Sat centre","Knot","Luma"->50
        "Skin target"->26
        "Skin width"->28
        "Skin strength"->80
        "Grey"->41
        "Tone mix"->100
        "Shade hue"->195
        "Light hue"->35
        "Balance point"->50
        "Streak gate"->75
        "Threshold"->70
        "Grain size"->1
        "Grain tone"->65
        "Shadow grain","Highlight grain"->100
        "Guard","Motion guard"->50
        "Width","Height","Feather","Band"->25
        else->Optics963.defaults[k]?:0
    }
    operator fun set(k:String,v:Int){p[k]=v}
    /** Copy the window only. A second exposure must not inherit the first grade. */
    fun outside971():Layer943{
        require(get("Shape") in 1..5)
        val other=Layer943("Outside",path=path.toMutableList(),stencil=stencil)
        for(k in listOf("X","Y","Width","Height","Shape","Feather","vertices","Origin X","Origin Y"))other[k]=get(k)
        for(i in 0 until get("vertices")){
            other["vx$i"]=get("vx$i");other["vy$i"]=get("vy$i")
        }
        other["Invert"]=if(get("Invert")==0)1 else 0
        other["Exposure"]=-30
        return other
    }
    fun cloneLayer()=copy(p=p.toMutableMap(),path=path.toMutableList())
    fun pin(t:Int,x:Int,y:Int){
        path.removeAll{it.time==t}
        if(path.size<Mask984.LIMIT)path.add(Mark943(t,x,y))
        path.sortBy{it.time}
    }
    fun point(t:Int):Pair<Int,Int>{
        if(path.isEmpty())return get("X") to get("Y")
        val a=path.lastOrNull{it.time<=t}?:path.first()
        val b=path.firstOrNull{it.time>=t}?:path.last()
        val f=(t-a.time).toDouble()/max(1,b.time-a.time)
        return (a.x+f*(b.x-a.x)).roundToInt() to (a.y+f*(b.y-a.y)).roundToInt()
    }
    fun expression(length:Double,still:Int?):String{
        val t=still?.let{it/1000.0}?.toString()?:"clip(T/${max(.001,length)},0,1)"
        fun axis(x:Boolean):String{
            if(path.isEmpty())return (get(if(x)"X" else "Y")/100.0).toString()
            fun value(m:Mark943)=(if(x)m.x else m.y)/100.0
            return value(path.first()).toString()+path.zipWithNext().joinToString(""){(a,b)->
                "+(${value(b)-value(a)})*clip(($t-${a.time/1000.0})/${(b.time-a.time)/1000.0},0,1)"
            }
        }
        val amount=Refine943.mix(this,t).let{if(get("Animate")!=0)"($it)" else it}
        if(get("Shape")==0)return amount
        val x="((X+0.5)/W-(${axis(true)}))"
        val y="((Y+0.5)/H-(${axis(false)}))"
        if(get("Shape")==5){
            val u="X+W*("+get("Origin X")*.01+"-("+axis(true)+"))"
            val v="Y+H*("+get("Origin Y")*.01+"-("+axis(false)+"))"
            val sample="(st(2,$u);st(3,$v);if(between(ld(2),0,W-1)*between(ld(3),0,H-1),lum(ld(2),ld(3))/65535,0))"
            return "$amount*"+if(get("Invert")==0)sample else "(1-$sample)"
        }
        if(get("Shape")==4){
            val inside=Refine943.inside(this,x,y)
            return "$amount*"+if(get("Invert")==0)inside else "(1-$inside)"
        }
        val xx="($x/${get("Width")/100.0})"
        val yy="($y/${get("Height")/100.0})"
        val dist=when(get("Shape")){
            1->"sqrt($xx*$xx+$yy*$yy)"
            2->"max(abs($xx),abs($yy))"
            else->"(1+$yy)"
        }
        val weight="clip((1-$dist)/${max(.01,get("Feather")/100.0)},0,1)"
        return if(get("Invert")!=0)"$amount*(1-$weight)" else "$amount*$weight"
    }
}

internal object Paint943 {
    val zones=listOf("Lift","Gamma","Gain","Offset","Black","Shadow","Mid","Light","White")
    fun hue(r:Double,g:Double,b:Double):Double{
        val m=maxOf(r,g,b);val d=m-minOf(r,g,b)
        if(d<1e-9)return 0.0
        return ((when(m){r->(g-b)/d;g->(b-r)/d+2;else->(r-g)/d+4}*60)+360)%360
    }
    fun delta(a:Double,b:Double)=abs((a-b+540)%360-180)
    fun sat(r:Double,g:Double,b:Double):Double{
        val hi=maxOf(r,g,b);val lo=minOf(r,g,b)
        return (hi-lo)/max(1e-8,1-abs(hi+lo-1))
    }
    fun soft(d:Double,width:Double)=((width-d)/max(.001,width*.35)).coerceIn(0.0,1.0)
    fun curve(x:Double,knot:Double,change:Double):Double{
        val t=if(x<=knot)x/knot else (1-x)/(1-knot)
        return x+change*t*t*(3-2*t)
    }
    fun chart(a:List<DoubleArray>,b:List<DoubleArray>):List<Int>?{
        if(a.size!=24||b.size!=24)return null
        return (0..2).map{i->
            val ratios=a.indices.filter{a[it][i] in .12..0.90&&b[it][i] in .12..0.90}
                .map{Prism942.linear(b[it][i])/Prism942.linear(a[it][i])}.sorted()
            if(ratios.size<8)return null
            val mid=ratios[ratios.size/2]
            if(mid !in .55..1.8||ratios.count{abs(it-mid)<.25*mid}<ratios.size*.65)return null
            (mid*1000).roundToInt()
        }
    }
    class Table(l:Layer943,private val matte:Boolean=false){
        private val lab=Print962.create(l)
        private val isolate984=l["Skin key"]!=0
        private val hue984=l["Skin target"];private val width984=l["Skin width"]
        private val creative=Tone972.from(l).takeIf{it.isNotEmpty()}?.let{Tone972.Engine(it)}
        private val gain=DoubleArray(3){(l.p["gain$it"]?:1000)*.001}
        private val shape=Array(8){Refine943.Curve(l,it)}
        private val mat=if(l["Matrix"]==1)DoubleArray(9){l["M$it"]*.0001} else null
        private val ceiling=l["Highlights only"]*.01
        private val stops=2.0.pow(l["Exposure"]/100.0)
        private val wb=doubleArrayOf(l["Warmth"]*.004-l["Tint"]*.001,l["Tint"]*.003,-l["Warmth"]*.004-l["Tint"]*.001)
        private val wheels=zones.map{z->
            val u=l["$z red"]*.002;val v=l["$z blue"]*.002;val y=l["$z level"]*.002
            doubleArrayOf(u+y,y-.297*u-.101*v,v+y)
        }
        private val contrast=1+l["Contrast"]*.01;private val pivot=l["Pivot"]*.01
        private val knot=l["Knot"]*.01
        private val curves=listOf("Red","Green","Blue").map{l[it]*.005+l["Master"]*.005}
        private val centre=l["Hue"].toDouble();private val band=l["Band"]+1.0
        private val rotate=l["Rotate"]*PI/180;private val density=l["Density"]*.005
        private val chroma=l["Chroma"]*.01;private val bright=l["Brightness"]*.003
        private val lumaSat=l["Luma sat"]*.01;private val deep=l["Deep sat"]*.01
        private val look=l["Look"];private val roll=l["Roll"]
        private val selected=l["Select"]!=0;private val protect=l["Protect"]*.01
        private val second=l["Second stock"].takeIf{Film961.valid(it)}?:0
        private val mix964=l["Stock blend"]*.01
        private val hWidth=l["Hue width"]*1.8;private val lum=l["Luma"]*.01;private val range=l["Range"]*.01
        private val saturation=l["Sat centre"]*.01;private val sw=l["Softness"]*.01
        fun map(v:DoubleArray){
            val r=v[0];val g=v[1];val b=v[2]
            val angle=hue(r,g,b)
            val h=delta(angle,centre)
            val s=sat(r,g,b)
            val y=.2126*r+.7152*g+.0722*b
            val light=(maxOf(r,g,b)+minOf(r,g,b))*.5
            val gate=if(ceiling<=0)1.0 else ((y-ceiling+.12)/.24).coerceIn(0.0,1.0)
            val q=soft(h,hWidth)*soft(abs(lum-light),range)*soft(abs(saturation-s),sw)
            val weight=gate*(if(selected)q else 1.0)*(1-protect*q)*
                (if(isolate984)Mask984.skin(v,hue984,width984) else 1.0)
            if(matte){v.fill(weight);return}
            val a=soft(h,band)*min(1.0,s*8)
            val lr=Prism942.linear(r);val lg=Prism942.linear(g);val lb=Prism942.linear(b)
            for(i in 0..2){
                val lin=if(mat!=null)mat[3*i]*lr+mat[3*i+1]*lg+mat[3*i+2]*lb else when(i){0->lr;1->lg;else->lb}
                var x=Prism942.signal(max(0.0,lin)*stops*gain[i]*(1+wb[i]))
                x=x*(1+wheels[2][i])+wheels[0][i]*(1-x)+wheels[3][i]
                x=max(0.0,x).pow(1.0/(1+wheels[1][i]*2))
                for(j in 0..4)x+=wheels[j+4][i]*max(0.0,1-abs(y*4-j))
                val code=((x-pivot)*contrast+pivot).coerceIn(0.0,1.0)
                v[i]=(curve(code,knot,curves[i])+(shape[0].at(code*100)+shape[i+1].at(code*100))*.005).coerceIn(0.0,1.0)
            }
            val m=.2126*v[0]+.7152*v[1]+.0722*v[2]
            val u=v[0]-m;val w=v[2]-m;val chromatic=min(1.0,s*8)
            val theta=a*rotate+chromatic*shape[4].at(angle)*PI/180
            val rr=cos(theta)*u-sin(theta)*w;val bb=sin(theta)*u+cos(theta)*w
            val offset=shape[6].at(angle)*.003*chromatic
            val scale=1+(shape[5].at(angle)+shape[7].at(y*100))*.01+chroma*a+lumaSat*(1-abs(2*y-1))+deep*max(0.0,1-3*y)
            for(i in 0..2){
                val d=when(i){0->rr;1->-(.2126*rr+.0722*bb)/.7152;else->bb}
                v[i]=(m+offset+(bright-density*s)*a+d*scale).coerceIn(0.0,1.0)
            }
            lab?.before(v)
            if(second!=0&&mix964>0){
                val other=v.clone()
                Prism942.map(other,second,100,roll)
                Prism942.map(v,look,100,roll)
                for(i in 0..2)v[i]+=(other[i]-v[i])*mix964
            }else Prism942.map(v,look,100,roll)
            lab?.after(v,r,g,b)
            creative?.map(v)
            v[0]=r+weight*(v[0]-r);v[1]=g+weight*(v[1]-g);v[2]=b+weight*(v[2]-b)
        }
    }
    fun write(file:File,size:Int,process:(DoubleArray)->Unit){
        require(size==17||size==33||size==65)
        val v=DoubleArray(3)
        val den=size-1.0
        file.bufferedWriter().use{out->
            out.write("LUT_3D_SIZE $size\n")
            for(b in 0 until size)for(g in 0 until size)for(r in 0 until size){
                v[0]=r/den;v[1]=g/den;v[2]=b/den;process(v)
                for(i in 0..2){
                    val n=(v[i].coerceIn(0.0,1.0)*1000000).roundToInt()
                    out.write(if(n==1000000)"1.0" else "0."+n.toString().padStart(6,'0'))
                    out.write(if(i==2)"\n" else " ")
                }
            }
        }
    }
    fun follow(prev:IntArray,next:IntArray,w:Int,h:Int,x:Int,y:Int):Pair<Int,Int>?{
        if(x !in 4 until w-4||y !in 4 until h-4)return null
        var best=Int.MAX_VALUE;var second=Int.MAX_VALUE;var result=x to y
        var lo=255;var hi=0
        for(j in -4..4)for(i in -4..4){val v=prev[(y+j)*w+x+i];lo=min(lo,v);hi=max(hi,v)}
        if(hi-lo<24)return null
        for(cy in max(4,y-10)..min(y+10,h-5))for(cx in max(4,x-10)..min(x+10,w-5)){
            var err=0
            for(j in -4..4)for(i in -4..4)err+=abs(prev[(y+j)*w+x+i]-next[(cy+j)*w+cx+i])
            if(err<best){second=best;best=err;result=cx to cy}else second=min(second,err)
        }
        return result.takeIf{best<81*24&&second>best*1.04+4}
    }
}
