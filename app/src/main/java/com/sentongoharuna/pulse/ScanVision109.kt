package com.sentongoharuna.pulse

import android.graphics.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import java.io.File
import kotlin.math.*

internal object ScanVision109 {
    private fun gray(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
    fun pixels(image:Bitmap)=IntArray(image.width*image.height).also{image.getPixels(it,0,image.width,0,0,image.width,image.height)}
    fun qr(image:Bitmap):String{
        val source=RGBLuminanceSource(image.width,image.height,pixels(image))
        for(s in listOf(source,source.invert())){
            scannerReady108()
            try{return com.google.zxing.qrcode.QRCodeReader().decode(BinaryBitmap(HybridBinarizer(s)),mapOf(DecodeHintType.TRY_HARDER to true)).text}
            catch(_:ReaderException){}
        }
        return ""
    }
    fun objects(image:Bitmap):Pair<Bitmap,Int>{
        val scale=min(1f,1000f/max(image.width,image.height))
        val b=Bitmap.createScaledBitmap(image,max(1,(image.width*scale).roundToInt()),max(1,(image.height*scale).roundToInt()),true)
        val pic=b.copy(Bitmap.Config.ARGB_8888,true)
        if(b!==image)b.recycle()
        val canvas=Canvas(pic)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=3f;textSize=18f}
        val regions=components(pixels(pic),pic.width,pic.height,::scannerReady108)
        for((i,r) in regions.withIndex()){
            paint.color=honey108;paint.style=Paint.Style.STROKE
            canvas.drawRect(r[0].toFloat(),r[1].toFloat(),r[2].toFloat(),r[3].toFloat(),paint)
            paint.style=Paint.Style.FILL
            val x=r[0].toFloat();val y=max(21,r[1]).toFloat()
            canvas.drawRect(x,y-21,x+40,y+2,paint);paint.color=Color.BLACK
            canvas.drawText((i+1).toString(),x+3,y-2,paint)
        }
        return pic to regions.size
    }
    /** Flood fill on a plain contrasting surface. Discard the background and clipped blobs. */
    fun components(p:IntArray,w:Int,h:Int,guard:()->Unit={}):List<IntArray>{
        val bg=(0 until w).map{gray(p[it])}.sorted()[w/2]
        val mask=BooleanArray(p.size){abs(gray(p[it])-bg)>55}
        val q=IntArray(p.size)
        val list=mutableListOf<IntArray>()
        for(i in mask.indices){
            if(i%16384==0)guard()
            if(!mask[i])continue
            var n=0;var head=0;var l=w;var t=h;var r=0;var b=0
            fun add(j:Int){if(mask[j]){mask[j]=false;q[n++]=j}}
            add(i)
            while(head<n){
                val j=q[head++];val x=j%w;val y=j/w
                l=min(l,x);r=max(r,x);t=min(t,y);b=max(b,y)
                if(x>0)add(j-1)
                if(x<w-1)add(j+1)
                if(y>0)add(j-w)
                if(y<h-1)add(j+w)
            }
            if(l>0 && t>0 && r<w-1 && b<h-1 && r-l>=5 && b-t>=5 &&
                n>=max(30,p.size/2200) && n*6>(r-l)*(b-t))list+=intArrayOf(l,t,r,b)
        }
        return list
    }
    /** Fit a replacement surface to the surrounding paper, rejecting dark strokes. */
    fun patch(p:IntArray,w:Int,h:Int,left:Int,top:Int,right:Int,bottom:Int,guard:()->Unit={}){
        val x0=left.coerceIn(0,w-1);val y0=top.coerceIn(0,h-1)
        val x1=right.coerceIn(x0+1,w);val y1=bottom.coerceIn(y0+1,h)
        fun sample(x:Int,y:Int):Int{
            val s=mutableListOf<Int>()
            for(j in max(0,y-4)..min(h-1,y+4))for(i in max(0,x-4)..min(w-1,x+4)){
                if(i !in x0 until x1 || j !in y0 until y1)s+=p[j*w+i]
            }
            return if(s.isEmpty())-1 else s.sortedBy{gray(it)}[s.size*3/4]
        }
        val a=sample(x0,y0);val b=sample(x1,y0);val c=sample(x0,y1);val d=sample(x1,y1)
        for(y in y0 until y1){
            guard()
            val v=(y-y0).toFloat()/(y1-y0)
            for(x in x0 until x1){
                val u=(x-x0).toFloat()/(x1-x0)
                fun channel(k:Int):Int{
                    fun value(z:Int)=z shr k and 255
                    return (((1-u)*value(a)+u*value(b))*(1-v)+((1-u)*value(c)+u*value(d))*v).roundToInt()
                }
                p[y*w+x]=-0x1000000 or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
            }
        }
    }
    fun improve(p:IntArray,mode:String,guard:()->Unit={}){
        val hist=Array(3){IntArray(256)}
        if(mode=="Old photo")for(c in p)for(k in 0..2)hist[k][c shr (k*8) and 255]++
        fun quantile(k:Int,q:Int):Int{
            var n=0
            for(j in 0..255){n+=hist[k][j];if(n>p.size*q/1000)return j}
            return 255
        }
        val low=IntArray(3){quantile(it,6)}
        val high=IntArray(3){quantile(it,994)}
        val invert=mode=="Blueprint" && p.indices.step(83).count{gray(p[it])<130}>p.size/166
        for(i in p.indices){
            if(i%16384==0)guard()
            val c=p[i];val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
            fun level(x:Int,k:Int):Int{
                val span=high[k]-low[k]
                return if(span<42)x else ((x-low[k])*255/span).coerceIn(0,255)
            }
            p[i]=when(mode){
                "Old photo"-> -0x1000000 or (level(r,2) shl 16) or (level(g,1) shl 8) or level(b,0)
                "Blueprint"->{
                    val v=((if(invert)255-gray(c) else gray(c))*14/10-50).coerceIn(0,255)
                    -0x1000000 or (v*65793)
                }
                "Remove answers"->if(b-max(r,g)>16 || r-max(b,g)>25)-1 else c
                else->c
            }
        }
    }
    // Require a distinctive overlap. Never guess a seam when the content is blank.
    fun overlap(a:IntArray,b:IntArray,w:Int,h:Int,guard:()->Unit={}):Int{
        var best=12.0;var rows=0
        for(n in h*9/10 downTo max(8,h/10)){
            if(n%32==0)guard()
            var diff=0;var ink=0;var count=0
            for(y in 0 until n step max(1,n/42))for(x in 0 until w step max(1,w/36)){
                val i=y*w+x
                val first=gray(a[(h-n)*w+i]);val second=gray(b[i])
                diff+=abs(first-second);count++
                if(abs(second-gray(b[0]))>30)ink++
            }
            val score=diff.toDouble()/count
            if(ink>count/70 && score<best){rows=n;best=score}
        }
        return rows
    }
    fun stitch(files:List<File>):Bitmap{
        require(files.size in 2..10)
        val parts=mutableListOf<Bitmap>()
        try{
            var height=0;var width=0;var prev=IntArray(0)
            val cuts=mutableListOf<Int>()
            for(f in files){
                val raw=ScanPixels108.decode(f)
                val scale=min(1.0,sqrt(4800000.0/(files.size*raw.width*raw.height)))
                val b=Bitmap.createScaledBitmap(raw,(raw.width*scale).roundToInt(),(raw.height*scale).roundToInt(),true)
                if(b!==raw)raw.recycle()
                parts+=b
                width=b.width
                require(b.width==parts.first().width && b.height==parts.first().height)
                val next=pixels(b)
                val skip=if(prev.isEmpty())0 else overlap(prev,next,width,b.height,::scannerReady108)
                cuts+=skip;prev=next;height+=b.height-skip
            }
            val result=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
            val layer=Canvas(result)
            var y=0
            for((i,b) in parts.withIndex()){
                scannerReady108()
                layer.drawBitmap(b,0f,(y-cuts[i]).toFloat(),null)
                y+=b.height-cuts[i]
            }
            return result
        }finally{parts.forEach{it.recycle()}}
    }
}
