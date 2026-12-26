package com.sentongoharuna.pulse

import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import kotlin.math.*

/** A source-space alpha plane. Recipes contain no source RGB or media URI. */
internal object Mask984 {
    const val N=256
    const val PIXELS=N*N
    const val LIMIT=36
    private const val HEX="0123456789abcdef"
    fun encode(bytes:ByteArray):String{
        require(bytes.size==PIXELS)
        val out=ByteArrayOutputStream()
        DeflaterOutputStream(out).use{it.write(bytes)}
        return buildString{for(b in out.toByteArray()){
            append(HEX[(b.toInt() and 255) shr 4]);append(HEX[b.toInt() and 15])
        }}
    }
    fun decode(s:String):ByteArray{
        require(s.length in 2..140000 && s.length%2==0)
        val bytes=ByteArray(s.length/2){s.substring(2*it,2*it+2).toInt(16).toByte()}
        val data=ByteArray(PIXELS)
        InflaterInputStream(bytes.inputStream()).use{z->
            var n=0
            while(n<data.size){
                val count=z.read(data,n,data.size-n);require(count>0);n+=count
            }
            require(z.read()==-1)
        }
        return data
    }
    fun attach(l:Layer943,bytes:ByteArray,x:Int,y:Int){
        l.stencil=encode(bytes);l["Shape"]=5;l["Origin X"]=x;l["Origin Y"]=y
        l["X"]=x;l["Y"]=y;l["Feather"]=12;l["Invert"]=0
        l.path.clear()
    }
    fun people(map:FloatArray,w:Int,h:Int):ByteArray{
        require(map.size==w*h)
        val data=ByteArray(PIXELS){i->
            val confidence=map[(i/N*h/N)*w+(i%N*w/N)]
            (((confidence-.18f)/.64f).coerceIn(0f,1f)*255).roundToInt().toByte()
        }
        require(data.count{(it.toInt() and 255)>128}>64){"No person detected. Try a clearer frame."}
        return data
    }
    fun centre(bytes:ByteArray):Pair<Int,Int>{
        var x=0L;var y=0L;var sum=0L
        bytes.forEachIndexed{i,v->val w=v.toInt() and 255;sum+=w;x+=w*(i%N);y+=w*(i/N)}
        if(sum==0L)return 50 to 50
        return (100*x/sum/N).toInt() to (100*y/sum/N).toInt()
    }
    fun stamp(data:ByteArray,x:Int,y:Int,r:Int,add:Boolean){
        for(j in max(0,y-r)..min(N-1,y+r))for(i in max(0,x-r)..min(N-1,x+r)){
            if((i-x)*(i-x)+(j-y)*(j-y)<=r*r)data[j*N+i]=if(add)255.toByte() else 0
        }
    }
    /** Bake geometry only, keeping inversion, motion, feather and opacity editable. */
    fun raster(l:Layer943):ByteArray{
        if(l["Shape"]==5)return decode(requireNotNull(l.stencil))
        val poly=if(l["Shape"]==4)Refine943.polygon(l) else emptyList()
        return ByteArray(PIXELS){i->
            val x=(i%N+.5)/N-l["X"]*.01;val y=(i/N+.5)/N-l["Y"]*.01
            val u=x/max(.01,l["Width"]*.01);val v=y/max(.01,l["Height"]*.01)
            val a=when(l["Shape"]){
                1->if(u*u+v*v<=1)255 else 0
                2->if(max(abs(u),abs(v))<=1)255 else 0
                3->(255*(-v/max(.01,l["Feather"]*.01)).coerceIn(0.0,1.0)).roundToInt()
                4->{
                    var inside=false
                    for(j in poly.indices){
                        val (ax,ay)=poly[j];val (bx,by)=poly[(j+1)%poly.size]
                        if((ay>1000*y)!=(by>1000*y) && 1000*x<ax+(bx-ax)*(1000*y-ay)/(by-ay))inside=!inside
                    }
                    if(inside)255 else 0
                }
                else->0
            }
            a.toByte()
        }
    }
    // A plain centre can be surrounded by textured detail. Only accept a fallback
    // displacement when multiple nearby patches independently agree in both directions.
    fun follow(prev:IntArray,next:IntArray,w:Int,h:Int,x:Int,y:Int):Pair<Int,Int>?{
        fun sample(u:Int,v:Int):Pair<Int,Int>?{
            val p=Paint943.follow(prev,next,w,h,u,v)?:return null
            val back=Paint943.follow(next,prev,w,h,p.first,p.second)?:return null
            if(abs(back.first-u)>1||abs(back.second-v)>1)return null
            return p.first-u to p.second-v
        }
        val shift=sample(x,y)?:run{
            val votes=listOfNotNull(sample(x-6,y),sample(x+6,y),sample(x,y-6),sample(x,y+6))
            votes.firstOrNull{a->votes.count{b->abs(a.first-b.first)<=1&&abs(a.second-b.second)<=1}>max(1,votes.size/2)}
        }?:return null
        return (x+shift.first to y+shift.second).takeIf{it.first in 0 until w && it.second in 0 until h}
    }
    // No fixed complexion brightness target. Use chroma and adjustable hue tolerance.
    fun skin(v:DoubleArray,hue:Int,width:Int):Double{
        val c=v.max()-v.min()
        val distance=Paint943.delta(Paint943.hue(v[0],v[1],v[2]),hue.toDouble())
        val w=(1-distance/width.coerceIn(1,90)).coerceIn(0.0,1.0)
        return w*w*(3-2*w)*(c/.055).coerceIn(0.0,1.0)
    }
}
