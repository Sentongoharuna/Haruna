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
               val q:Still14.Recipe,val mask:FloatArray?,val bg:Image16.Soft?)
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
    fun render(r:ContentResolver,plan:Plan,progress:(Int)->Unit={},active:()->Boolean):Bitmap{
        val sources=mutableListOf<Source>()
        var out:Bitmap?=null
        try{
            val offsets=plan.shifts
            require(plan.sources.size==offsets.size+1)
            for((i,u) in plan.sources.withIndex()){
                check(active())
                if(i==0||offsets[i-1].residual<=25)sources+=Source(r,u)
            }
            val w=sources.first().w;val h=sources.first().h
            require(sources.all{it.w==w&&it.h==h}&&w>=32&&h>=32)
            val sx=w.toDouble()/plan.w;val sy=h.toDouble()/plan.h
            val shifts=offsets.filter{it.residual<=25}.map{it.copy(dx=(it.dx*sx).roundToInt(),dy=(it.dy*sy).roundToInt())}
            val pad=4+(shifts.filter{it.residual<=25}.maxOfOrNull{abs(it.dy)}?:0)

            val ram=Runtime.getRuntime()
            val budget=ram.maxMemory()-ram.totalMemory()+ram.freeMemory()
            val spare=budget-w.toLong()*h*4-32000000L
            val perRow=w.toLong()*(sources.size*4+if(plan.mask==null)22 else 34)
            val limit=spare/perRow-2*pad
            require(limit>=12){"Memory"}
            val rows=min((500000/w).coerceIn(12,192),limit.toInt())
            val result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            out=result
            for(y in 0 until h step rows){
                check(active())
                val top=max(0,y-pad)
                val bottom=min(h,y+rows+pad)
                val arrays=sources.map{it.rows(top,bottom)}
                val aligned=if(arrays.size==1)arrays[0] else Still14.fuse(arrays,w,plan.q.program,shifts,active).pixels
                val mask=plan.mask?.let{Image16.matte(it,plan.w,plan.h,w,h,top,bottom-top)}
                val bg=plan.bg?.render(w,h,top,bottom-top,active)
                val developed=Still14.develop(aligned,w,plan.q,mask,bg,top,h,active)
                result.setPixels(developed,(y-top)*w,w,0,y,w,min(rows,h-y))
                progress(min(y+rows,h)*100/h)
            }
            out=null
            return result
        }finally{out?.recycle();sources.forEach{it.decoder.recycle()}}
    }
}
