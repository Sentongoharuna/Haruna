package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** Bounded analysis. Candidates always go to the operator before placement. */
internal class MarkVision1093(image:Bitmap){
    private val scale=min(1f,900f/max(image.width,image.height))
    private val w=max(1,(image.width*scale).roundToInt())
    private val h=max(1,(image.height*scale).roundToInt())
    private val tone=IntArray(w*h)
    init{
        scannerReady108()
        val b=Bitmap.createScaledBitmap(image,w,h,true)
        b.getPixels(tone,0,w,0,0,w,h)
        if(b!==image)b.recycle()
    }
    private fun colour(v:Int):Boolean{
        val r=Color.red(v);val g=Color.green(v);val b=Color.blue(v)
        return maxOf(r,g,b)-minOf(r,g,b)>48 && minOf(r,g,b)<177
    }
    private fun dark(v:Int)=Color.alpha(v)>95 && (Color.red(v)+Color.green(v)*2+Color.blue(v)<610 || colour(v))
    fun lines():List<RectF>{
        val found=mutableListOf<RectF>()
        for(y in h/5 until h){
            if(y%50==0)scannerReady108()
            var start=0
            for(x in 0..w){
                if(x<w && dark(tone[y*w+x]))continue
                val span=x-start
                if(span in max(16,w/7)..w*4/5 && found.none{abs(it.bottom*h-y)<6 && abs(it.left*w-start)<12}){
                    val top=max(0,y-h/16)
                    var free=0
                    for(row in top until y-2 step 3)for(col in start until x step 3)if(!dark(tone[row*w+col]))free++
                    if(free*9>span*(y-top)*.66f)found+=RectF(start.toFloat()/w,top.toFloat()/h,x.toFloat()/w,y.toFloat()/h)
                }
                start=x+1
            }
        }
        return found.asReversed().take(12)
    }
    fun regions(stamp:Boolean):List<RectF>{
        // Group neighbouring strokes in small blocks, retaining shape and ink density.
        val step=max(2,max(w,h)/180)
        val cols=(w+step-1)/step
        val grid=IntArray(cols*((h+step-1)/step))
        for(i in tone.indices)if(dark(tone[i]))grid[i/w/step*cols+i%w/step]++
        val q=IntArray(grid.size)
        val result=mutableListOf<Pair<Float,RectF>>()
        for(seed in grid.indices){
            if(grid[seed]==0)continue
            scannerReady108()
            q[0]=seed;grid[seed]=0
            var count=1;var current=0;var l=w;var t=h;var r=0;var b=0
            while(current<count){
                val p=q[current++];val x=p%cols;val y=p/cols
                l=min(l,x*step);t=min(t,y*step);r=max(r,(x+1)*step);b=max(b,(y+1)*step)
                for(dy in -1..1)for(dx in -2..2){
                    val j=p+dy*cols+dx
                    if(x+dx in 0 until cols && j in grid.indices && grid[j]>0){grid[j]=0;q[count++]=j}
                }
            }
            r=min(w,r);b=min(h,b)
            val width=r-l;val height=b-t;val shape=width.toFloat()/height
            if(width<w/15 || width>w*.79 || height<h/40 || height>h*.47)continue
            if(if(stamp)shape !in .54f..4.5f else shape !in 1.25f..8f)continue
            var ink=0;var coloured=0
            for(y in t until b)for(x in l until r){
                val v=tone[y*w+x]
                if(dark(v)){ink++;if(colour(v))coloured++}
            }
            val density=ink.toFloat()/(width*height)
            if(ink<30 || density !in 0.018f..0.63f)continue
            val score=coloured.toFloat()/ink*3 + b.toFloat()/h + width.toFloat()/w +
                (if(stamp)1/(1+abs(shape-1)) else 1/(1+abs(shape-3))) - density
            result+=score to RectF(max(0,l-1).toFloat()/w,max(0,t-1).toFloat()/h,min(w,r+1).toFloat()/w,min(h,b+1).toFloat()/h)
        }
        return result.sortedByDescending{it.first}.take(8).map{it.second}
    }
}
internal fun roundStamp1093(company:String,centre:String,lower:String,logo:Bitmap?,colour:Int,weight:Float):Bitmap{
    val art=Bitmap.createBitmap(800,800,Bitmap.Config.ARGB_8888)
    val c=Canvas(art)
    val p=Paint(3).apply{color=colour;style=Paint.Style.STROKE;strokeWidth=weight}
    c.drawCircle(400f,400f,383f,p);p.strokeWidth=weight/2;c.drawCircle(400f,400f,279f,p)
    p.style=Paint.Style.FILL;p.isFakeBoldText=true
    fun arc(s:String,top:Boolean){
        p.textSize=69f
        if(p.measureText(s)>890)p.textSize*=890/p.measureText(s)
        val r=if(top)310f else 353f
        val path=Path().apply{addArc(400-r,400-r,400+r,400+r,180f,if(top)180f else -180f)}
        c.drawTextOnPath(s,path,(Math.PI.toFloat()*r-p.measureText(s))/2,0f,p)
    }
    arc(company,true);arc(lower,false)
    if(logo!=null){
        val scale=min(360f/logo.width,265f/logo.height)
        val dx=logo.width*scale/2;val dy=logo.height*scale/2
        c.drawBitmap(logo,null,RectF(400-dx,340-dy,400+dx,340+dy),Paint(3))
    }
    p.textAlign=Paint.Align.CENTER;p.textSize=if(logo==null)78f else 49f
    if(p.measureText(centre)>410)p.textSize*=410/p.measureText(centre)
    c.drawText(centre,400f,if(logo==null)420f else 543f,p)
    return art
}
