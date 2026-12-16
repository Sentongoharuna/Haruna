package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import kotlin.math.*

/** All readings are on rendered RGB pixels, not a sensor exposure meter. */
internal object ClarityPixels22 {
    data class Recipe(val shadow:Int,val roll:Int,val edge:Int,val clean:Int) {
        val active get()=shadow+roll+edge+clean>0
        fun videoGraph():String {
            val fx=mutableListOf<String>()
            if(clean>0){
                // Share the five-frame temporal filter already shipped on both Android ABIs.
                val k=clean/100.0
                val a=String.format(java.util.Locale.US,"%.4f",.005+k*.055)
                val b=String.format(java.util.Locale.US,"%.4f",.015+k*.105)
                fx+="atadenoise=0a=$a:0b=$b:1a=$a:1b=$b:2a=$a:2b=$b:s=5"
            }
            if(shadow+roll>0){
                val k=fmt20(shadow*.005)
                val h=fmt20(roll*.004)
                fx+="lutyuv=y='clip(val+($k*(235-val)-$h*(val-16))*(val-16)*(235-val)/47961,16,235)'"
            }
            if(edge>0)fx+="unsharp=3:3:"+fmt20(edge*.008)+":3:3:0"
            return fx.joinToString(",")
        }
    }
    data class Stats(val y:Int,val hi:Double,val lo:Double,val rgb:IntArray,val tops:DoubleArray,val zones:IntArray) {
        val detail get()=zones[4]
        fun signature()=listOf(y,detail,rgb[0],rgb[1],rgb[2]).joinToString(",")
    }
    fun stats(b:Bitmap,white:Int=245,black:Int=12):Stats {
        val w=b.width;val h=b.height
        require(w>=9 && h>=9){"Image too small for a nine-zone reading"}
        val row=IntArray(w);val sums=LongArray(3);val top=IntArray(3)
        var high=0;var low=0;var sum=0L
        for(y in 0 until h){
            b.getPixels(row,0,w,0,y,w,1)
            for(c in row){
                val v=EngineImage.luma(c)
                if(v>=white)high++
                if(v<=black)low++
                sum+=v
                for(i in 0..2){
                    val value=c shr (16-8*i) and 255
                    sums[i]+=value.toLong();if(value>=white)top[i]++
                }
            }
        }
        val n=w*h
        val zones=IntArray(9){i->
            val x=i%3;val y=i/3
            IslandAnalysis.read(b,Rect(x*w/3,y*h/3,(x+1)*w/3,(y+1)*h/3)).detail
        }
        return Stats((sum/n).toInt(),high*100.0/n,low*100.0/n,IntArray(3){(sums[it]/n).toInt()},DoubleArray(3){top[it]*100.0/n},zones)
    }
    // Keep a sliding window of rows instead of two full integer copies of a large photograph.
    fun edit(b:Bitmap,r:Recipe):Bitmap {
        val w=b.width;val h=b.height
        val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val rows=Array(3){IntArray(w)}
        val result=IntArray(w)
        fun read(y:Int){b.getPixels(rows[y%3],0,w,0,y,w,1)}
        read(0)
        for(y in 0 until h){
            if(y+1<h)read(y+1)
            val here=rows[y%3];val above=rows[max(0,y-1)%3];val below=rows[min(h-1,y+1)%3]
            for(x in 0 until w){
                val c=here[x];val lum=EngineImage.luma(c)
                val l=EngineImage.luma(here[max(0,x-1)]);val q=EngineImage.luma(here[min(w-1,x+1)])
                val u=EngineImage.luma(above[x]);val d=EngineImage.luma(below[x])
                val localMin=min(min(l,q),min(u,d));val localMax=max(max(l,q),max(u,d))
                val delta=lum-(l+q+u+d)*.25
                val flat=(1.0-max((localMax-localMin).toDouble(),abs(delta)*2.0)/34.0).coerceIn(0.0,1.0)
                val soften=-delta*(r.clean*.008)*flat
                val boost=(delta*r.edge*.009*(1-flat)).coerceIn(-9.0,9.0)
                    .coerceIn((min(lum,localMin)-lum-2).toDouble(),(max(lum,localMax)-lum+2).toDouble())
                val t=lum/255.0
                val adjust=(soften+boost+255*t*(1-t)*(r.shadow*.005*(1-t)-r.roll*.004*t)).roundToInt()
                val red=c shr 16 and 255;val g=c shr 8 and 255;val blue=c and 255
                val k=adjust.coerceIn(-minOf(red,g,blue),255-maxOf(red,g,blue))
                result[x]=Color.rgb(red+k,g+k,blue+k)
            }
            out.setPixels(result,0,w,0,y,w,1)
        }
        return out
    }
    fun overlay(b:Bitmap,tool:Int,s:Stats,white:Int,black:Int,r:Recipe):Bitmap {
        val out=if(tool in 89..92)edit(b,r) else b.copy(Bitmap.Config.ARGB_8888,true)
        val w=out.width;val h=out.height
        val canvas=Canvas(out)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{
            textAlign=Paint.Align.CENTER;textSize=min(w,h)/10f;strokeWidth=1.5f;color=Color.WHITE
        }
        if(tool==85 || tool==86 || tool==87){
            val row=IntArray(w)
            for(y in 0 until h){
                out.getPixels(row,0,w,0,y,w,1)
                for(x in 0 until w){
                    val v=EngineImage.luma(row[x])
                    val c=row[x]
                    if(tool==87){
                        val red=Color.red(c)>=white;val green=Color.green(c)>=white;val blue=Color.blue(c)>=white
                        row[x]=if(!red && !green && !blue)Color.rgb(v/3,v/3,v/3)
                            else Color.rgb(if(red)255 else 0,if(green)255 else 0,if(blue)255 else 0)
                    }else if((tool==85 && v>=white)||(tool==86 && v<=black))
                        row[x]=if((x+y)%8<4)0xff14202c.toInt() else if(tool==85)0xffffb744.toInt() else 0xff5ae6ff.toInt()
                }
                out.setPixels(row,0,w,0,y,w,1)
            }
        }else if(tool==88 || tool==94){
            for(i in 0..8){
                if(tool==94 && i!=4)continue
                val x=(i%3+.5f)*w/3;val y=(i/3+.5f)*h/3
                paint.style=Paint.Style.STROKE;paint.color=if(i==4)0xff74edcf.toInt() else 0xffdceaff.toInt()
                canvas.drawRect(x-w/6f,y-h/6f,x+w/6f,y+h/6f,paint)
                paint.style=Paint.Style.FILL;paint.color=0xdc07131e.toInt()
                canvas.drawCircle(x,y,paint.textSize*1.02f,paint)
                paint.color=Color.WHITE;canvas.drawText(s.zones[i].toString(),x,y+paint.textSize*.35f,paint)
            }
        }else if(tool in 89..92){
            val left=Rect(0,0,w/2,h)
            canvas.drawBitmap(b,left,left,null);canvas.drawLine(w*.5f,0f,w*.5f,h.toFloat(),paint)
        }
        return out
    }
    fun photo(e:Engine20,u:Uri,r:Recipe):String{
        require(r.active){"Raise an active slider first"}
        val source=StudioMedia19.photo(e.a,u,4608)
        val edited=try{edit(source,r)}finally{source.recycle()}
        return try{
            val copy=StudioMedia19.savePhoto(e.a,edited)
            e.put("pair22source",u.toString());e.put("pair22copy",copy.toString());e.put("imageOut",copy.toString())
            "JPEG copy saved   •   "+edited.width+" × "+edited.height+"\nOpen Review 100 to compare."
        }finally{edited.recycle()}
    }
    fun cadence(t:LongArray,target:Int):String {
        require(t.size>=3 && t.last()>t.first()){"Need more distinct video timestamps"}
        val steps=LongArray(t.size-1){t[it+1]-t[it]}
        val order=steps.sortedArray()
        val p95=order[ceil(.95*order.size).toInt()-1]
        val slow=steps.indices.maxByOrNull{steps[it]} ?:0
        val fps=steps.size*1e6/(t.last()-t.first())
        val count=steps.count{it>1500000.0/target}
        return fmt20(fps)+" fps mean   /   "+target+" fps target\n"+count+" long intervals   •   "+steps.count{it==0L}+
            " repeated timestamps\n95th percentile "+fmt20(p95/1000.0)+" ms\nLongest "+fmt20(steps[slow]/1000.0)+" ms near "+StudioLive19.time((t[slow]-t[0])/1000)+
            if(t.size==500000)"\nFirst 500,000 samples only" else ""
    }
    data class Pick(val ms:Long,val image:Stats,val score:Double)
    fun scan(e:Engine20,u:Uri,count:Int):List<Pick>{
        val span=ClarityExport.info(e.a,u).duration
        require(span>0){"No clip duration"}
        return EngineMedia.reader(e.a,u){reader->
            List(count){i->
                val ms=span*(2*i+1)/(2*count)
                val b=EngineMedia.frame(reader,ms,360)
                val st=try{stats(b)}finally{b.recycle()}
                Pick(ms,st,st.detail*.6+st.zones.average()*.4-(st.hi+st.lo)*.35)
            }
        }
    }
}
