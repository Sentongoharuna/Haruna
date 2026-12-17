package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** Local axes from the measured mesh. All three coordinates are expressed in
 * frame widths. Reject incomplete or degenerate depth instead of guessing. */
internal class Axes51 private constructor(private val pts:List<V>,private val right:V,private val down:V,private val scale:Float){
    private data class V(val x:Float,val y:Float,val z:Float){
        operator fun minus(b:V)=V(x-b.x,y-b.y,z-b.z)
        operator fun times(a:Float)=V(x*a,y*a,z*a)
        fun dot(b:V)=x*b.x+y*b.y+z*b.z
        fun length()=sqrt(dot(this))
        fun unit():V? = length().takeIf{it>.0001f && it.isFinite()}?.let{this*(1/it)}
    }
    fun x(i:Int,j:Int)=(pts[i]-pts[j]).dot(right)*scale
    fun y(i:Int,j:Int)=(pts[i]-pts[j]).dot(down)*scale
    fun distance(i:Int,j:Int)=(pts[i]-pts[j]).length()*scale
    companion object{
        fun make(p:List<PointF>,z:FloatArray,aspect:Float):Axes51? {
            if(p.size<478 || z.size<478 || aspect<=0f)return null
            val pts=List(478){V(p[it].x,p[it].y/aspect,z[it])}
            val right=(pts[263]-pts[33]).unit() ?:return null
            val nose=pts[2]-pts[168]
            val down=(nose-right*nose.dot(right)).unit() ?:return null
            val width=(pts[454]-pts[234]).length()
            if(!width.isFinite() || width<.025f)return null
            return Axes51(pts,right,down,100f/width)
        }
    }
}

/** Estimate common image translation on textured patches outside face rectangles.
 * With moving scenery, a close-up or a cut this can be ambiguous. Require a
 * majority of independent matches on both sides and report gaps explicitly. */
internal class Background51{
    private val w=128
    private val h=96
    private val small=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    private val canvas=Canvas(small)
    private val filter=Paint(Paint.FILTER_BITMAP_FLAG)
    private val dst=Rect(0,0,w,h)
    private var old=IntArray(w*h)
    private var now=IntArray(w*h)
    private var boxes=listOf<RectF>()
    private var at=-1L
    fun reset(){at=-1L;boxes=emptyList()}
    fun close(){small.recycle()}
    fun sample(b:Bitmap,ms:Long,faces:List<RectF>):PointF?{
        canvas.drawBitmap(b,null,dst,filter)
        small.getPixels(now,0,w,0,0,w,h)
        for(i in now.indices)now[i]=Color.green(now[i])
        val shifts=mutableListOf<Triple<Int,Int,Int>>()
        if(at>=0 && ms-at in 1..330){
            for(y in 12..84 step 18)for(x in 12..116 step 13){
                val ux=x.toFloat()/w;val uy=y.toFloat()/h
                if((boxes+faces).any{ux in it.left-.055f..it.right+.055f && uy in it.top-.075f..it.bottom+.075f})continue
                val base=y*w+x
                var contrast=0
                for(j in -3..3)for(i in -3..3)contrast+=abs(old[base+j*w+i]-old[base])
                if(contrast<380)continue
                var best=Int.MAX_VALUE;var second=Int.MAX_VALUE;var bx=0;var by=0
                for(dy in -4..4)for(dx in -5..5){
                    var err=0
                    val delta=dy*w+dx
                    for(j in -3..3)for(i in -3..3){
                        val k=base+j*w+i
                        err+=abs(old[k]-now[k+delta])
                    }
                    if(err<best){second=best;best=err;bx=dx;by=dy}else if(err<second)second=err
                }
                if(best<720 && second-best>max(15,best/12))shifts+=Triple(bx,by,x)
            }
        }
        val swap=old;old=now;now=swap;boxes=faces;at=ms
        if(shifts.size<4)return null
        val mid=shifts.size/2
        val u=shifts.map{it.first}.sorted()[mid];val v=shifts.map{it.second}.sorted()[mid]
        val votes=shifts.filter{abs(it.first-u)<=1 && abs(it.second-v)<=1}
        if(votes.size<4 || votes.size*5<shifts.size*3 || votes.maxOf{it.third}-votes.minOf{it.third}<w/3)return null
        return PointF(u.toFloat()/w,v.toFloat()/h)
    }
}

internal fun exposure51(b:Bitmap,x:Float,y:Float,r:Float):Float{
    var sum=0
    for(i in -1..1)for(j in -1..1){
        val p=b.getPixel(((x+r*i)*b.width).toInt().coerceIn(0,b.width-1),
            (y*b.height+r*j*b.width).toInt().coerceIn(0,b.height-1))
        sum+=Color.red(p)*54+Color.green(p)*183+Color.blue(p)*19
    }
    return sum/(256f*9)
}
