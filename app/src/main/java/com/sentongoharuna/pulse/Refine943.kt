package com.sentongoharuna.pulse

import kotlin.math.*

/** Versioned parameter keys keep older recipes readable without a migration. */
internal object Refine943 {
    val channels=listOf("Master","Red","Green","Blue","Hue shift","Hue sat","Hue light","Luma sat")
    fun key(c:Int,x:Int)="curve.$c.$x"
    fun points(l:Layer943,c:Int)=l.p.keys.filter{it.startsWith("curve.$c.")}.map{it.substringAfterLast('.').toInt()}.sorted()
    // Piecewise monotone Hermite interpolation. No overshoot at a local maximum.
    class Curve(l:Layer943,c:Int){
        private val circular=c in 4..6
        private val knots=points(l,c)
        private val x=(if(circular&&knots.isNotEmpty())listOf(knots.last()-360)+knots+listOf(knots.first()+360)
            else listOf(0)+knots+listOf(100)).map{it.toDouble()}.toDoubleArray()
        private val y=DoubleArray(x.size){i->l[key(c,if(circular)(x[i].toInt()+360)%360 else x[i].toInt())].toDouble()}
        private fun slope(i:Int)=(y[i+1]-y[i])/(x[i+1]-x[i])
        private val d=DoubleArray(x.size){i->
            if(i==0||i==x.lastIndex)0.0 else{
                val a=slope(i-1);val b=slope(i)
                if(a*b<=0)0.0 else 2*a*b/(a+b)
            }
        }
        init{if(circular&&knots.isNotEmpty()){d[0]=d[d.size-2];d[d.lastIndex]=d[1]}}
        fun at(u:Double):Double{
            if(knots.isEmpty())return 0.0
            val v=if(circular)(u+360)%360 else u.coerceIn(0.0,100.0)
            var i=0
            while(i<x.size-2&&v>x[i+1])i++
            val width=x[i+1]-x[i]
            val t=(v-x[i])/width
            return y[i]+(y[i+1]-y[i])*t*t*(3-2*t)+width*t*(1-t)*((1-t)*d[i]-t*d[i+1])
        }
    }
    fun keys(l:Layer943)=l.p.keys.filter{it.startsWith("mix.")}.map{it.substringAfter('.').toInt()}.sorted()
    fun mix(l:Layer943,t:String):String{
        if(l["Animate"]==0)return (l["Mix"]/100.0).toString()
        val times=listOf(0)+keys(l)+1000
        fun value(i:Int)=when(i){0->l["Mix"];1000->l["End"];else->l["mix.$i"]}
        return (l["Mix"]/100.0).toString()+times.zipWithNext().joinToString(""){(a,b)->
            val z="clip(($t-${a*.001})/${(b-a)*.001},0,1)"
            "+(${(value(b)-value(a))*.01})*$z*$z*(3-2*$z)"
        }
    }
    fun polygon(l:Layer943):List<Pair<Int,Int>> = List(l["vertices"]){l["vx$it"] to l["vy$it"]}
    fun trace(l:Layer943,line:List<Pair<Int,Int>>):Boolean{
        if(line.size<3)return false
        // Keep the corners that differ most from the current polyline.
        val keep=sortedSetOf(0,line.lastIndex)
        while(keep.size<16){
            var best=9.0;var found=-1
            for((i,j) in keep.zipWithNext()){
                val (x,y)=line[i];val a=line[j].first-x;val b=line[j].second-y
                for(k in i+1 until j){
                    val dx=line[k].first-x;val dy=line[k].second-y
                    val t=((dx*a+dy*b).toDouble()/max(1,a*a+b*b)).coerceIn(0.0,1.0)
                    val e=(dx-t*a).pow(2)+(dy-t*b).pow(2)
                    if(e>best){best=e;found=k}
                }
            }
            if(found<0)break
            keep.add(found)
        }
        val p=keep.map{line[it]}.distinct()
        if(p.size<3||abs((p+p.first()).zipWithNext().sumOf{(a,b)->a.first*b.second-a.second*b.first})<100)return false
        val cx=p.map{it.first}.average().roundToInt()/10
        val cy=p.map{it.second}.average().roundToInt()/10
        l.path.clear();l["X"]=cx;l["Y"]=cy;l["Shape"]=4;l["vertices"]=p.size
        p.forEachIndexed{i,v->l["vx$i"]=v.first-10*cx;l["vy$i"]=v.second-10*cy}
        return true
    }
    fun inside(l:Layer943,x:String,y:String):String{
        val p=polygon(l)
        require(p.size in 3..16)
        val edges=(p+p.first()).zipWithNext().filter{it.first.second!=it.second.second}
        val crossings=edges.joinToString("+"){(a,b)->
            val m=(b.first-a.first).toDouble()/(b.second-a.second)
            "not(eq(gt(${a.second},ld(1)),gt(${b.second},ld(1))))*lt(ld(0),${a.first}+(ld(1)-(${a.second}))*($m))"
        }
        return "(st(0,1000*$x);st(1,1000*$y);mod($crossings,2))"
    }

    fun balance(rgb:DoubleArray):IntArray?{
        if(rgb.any{it !in .055..0.95})return null
        val a=rgb.map{Prism942.linear(it)}
        val y=.2126*a[0]+.7152*a[1]+.0722*a[2]
        if(a.any{y/it !in .45..2.2})return null
        return IntArray(3){(1000*y/a[it]).roundToInt()}
    }
    data class Calibration(val matrix:IntArray,val before:Double,val after:Double,val n:Int)
    // Fit an RGB matrix in linear light with a small identity prior. Reserve six patches.
    fun calibrate(a:List<DoubleArray>,b:List<DoubleArray>):Calibration?{
        if(a.size!=24||b.size!=24)return null
        val valid=a.indices.filter{i->a[i].all{it in .025..0.975}&&b[i].all{it in .025..0.975}}
        val train=valid.filter{it%4!=1};val test=valid-train.toSet()
        if(train.size<10||test.size<3)return null
        fun linear(c:List<DoubleArray>)=c.map{rgb->DoubleArray(3){Prism942.linear(rgb[it])}}
        val x=linear(a);val y=linear(b)
        val q=Array(3){r->DoubleArray(6){c->
            train.sumOf{x[it][r]*(if(c<3)x[it][c] else y[it][c-3])}+if(c%3==r).0002 else 0.0
        }}
        for(i in 0..2){
            val k=(i..2).maxBy{abs(q[it][i])}
            val tmp=q[i];q[i]=q[k];q[k]=tmp
            val z=q[i][i]
            if(abs(z)<.002)return null
            for(j in 0..5)q[i][j]/=z
            for(r in 0..2)if(r!=i){
                val f=q[r][i]
                for(j in 0..5)q[r][j]-=f*q[i][j]
            }
        }
        val mat=IntArray(9){(q[it%3][3+it/3]*10000).roundToInt()}
        if(mat.indices.any{if(it%4==0)mat[it] !in 4000..20000 else abs(mat[it])>6500})return null
        fun error(apply:Boolean)=sqrt(test.sumOf{i->(0..2).sumOf{j->
            val v=if(apply)(0..2).sumOf{k->x[i][k]*mat[3*j+k]*.0001} else x[i][j]
            (v-y[i][j]).pow(2)
        }}/(3*test.size))
        val old=error(false);val next=error(true)
        if(next>=old||next>.06)return null
        return Calibration(mat,old,next,test.size)
    }
}
