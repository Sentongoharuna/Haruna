package com.sentongoharuna.pulse

import android.content.ContentResolver
import android.graphics.*
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlin.math.*

/** One output bitmap, bounded decoding stripes, one registration across all stripes. */
@Suppress("DEPRECATION")
internal object NativePhoto15 {
    class Plan(val sources:List<Uri>,val w:Int,val h:Int,val shifts:List<Still14.Offset>,
               val q:Still14.Recipe,val mask:FloatArray?,val bg:IntArray?)
    private class Source(r:ContentResolver,u:Uri){
        val ex=r.openInputStream(u)!!.use{ExifInterface(it)}
        val decoder=checkNotNull(r.openInputStream(u)!!.use{BitmapRegionDecoder.newInstance(it,false)})
        val m=Matrix().apply{
            if(ex.isFlipped)postScale(-1f,1f)
            postRotate(ex.rotationDegrees.toFloat())
        }
        private val full=RectF(0f,0f,decoder.width.toFloat(),decoder.height.toFloat()).apply{m.mapRect(this)}
        val w=full.width().roundToInt()
        val h=full.height().roundToInt()
        private val inverse=Matrix().also{
            val translated=Matrix(m).apply{postTranslate(-full.left,-full.top)}
            check(translated.invert(it))
        }
        fun rows(top:Int,end:Int):IntArray{
            val r=RectF(0f,top.toFloat(),w.toFloat(),end.toFloat())
            inverse.mapRect(r)
            val box=Rect().also{r.round(it)}
            val raw=checkNotNull(decoder.decodeRegion(box,null))
            val image=Bitmap.createBitmap(raw,0,0,raw.width,raw.height,m,false)
            try{
                check(image.width==w&&image.height==end-top)
                return IntArray(w*(end-top)).also{image.getPixels(it,0,w,0,0,w,end-top)}
            }finally{if(raw!==image)raw.recycle();image.recycle()}
        }
    }
    fun render(r:ContentResolver,plan:Plan,active:()->Boolean):Bitmap{
        val sources=mutableListOf<Source>()
        var out:Bitmap?=null
        try{
            for(u in plan.sources){check(active());sources+=Source(r,u)}
            val w=sources.first().w;val h=sources.first().h
            require(sources.all{it.w==w&&it.h==h}&&w>=32&&h>=32)
            val sx=w.toDouble()/plan.w;val sy=h.toDouble()/plan.h
            val shifts=plan.shifts.map{it.copy(dx=(it.dx*sx).roundToInt(),dy=(it.dy*sy).roundToInt())}
            val pad=4+(shifts.filter{it.residual<=25}.maxOfOrNull{abs(it.dy)}?:0)
            val rows=(500000/w).coerceIn(24,192)
            val ram=Runtime.getRuntime()
            val budget=ram.maxMemory()-ram.totalMemory()+ram.freeMemory()
            require(w.toLong()*h*4+w.toLong()*(rows+2*pad)*42+32000000<budget){"Memory"}
            val result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            out=result
            for(y in 0 until h step rows){
                check(active())
                val top=max(0,y-pad)
                val bottom=min(h,y+rows+pad)
                val arrays=sources.map{it.rows(top,bottom)}
                val aligned=if(arrays.size==1)arrays[0] else Still14.fuse(arrays,w,plan.q.program,shifts,active).pixels
                fun at(i:Int)=((i/w+top)/sy).toInt().coerceAtMost(plan.h-1)*plan.w+
                    ((i%w)/sx).toInt().coerceAtMost(plan.w-1)
                val mask=plan.mask?.let{p->FloatArray(aligned.size){p[at(it)]}}
                val bg=plan.bg?.let{p->IntArray(aligned.size){p[at(it)]}}
                val developed=Still14.develop(aligned,w,plan.q,mask,bg,top,h,active)
                result.setPixels(developed,(y-top)*w,w,0,y,w,min(rows,h-y))
            }
            out=null
            return result
        }finally{out?.recycle();sources.forEach{it.decoder.recycle()}}
    }
}
