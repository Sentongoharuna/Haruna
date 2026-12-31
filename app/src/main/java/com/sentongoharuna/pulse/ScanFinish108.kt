package com.sentongoharuna.pulse

import android.graphics.*
import java.io.File
import kotlin.math.*

internal fun scannerReady108(){
    check(!Thread.currentThread().isInterrupted && !ScanPixels108.busy()){"Scanner paused for recording"}
}

internal data class Finish108(val image:Bitmap,val marks:List<Paper108.Mark>,val merged:Int=0,val alignment:Float=0f){
    companion object{
        private fun Bitmap.pixels()=IntArray(width*height).also{getPixels(it,0,width,0,0,width,height)}
        private fun second(file:File,w:Int,h:Int):IntArray{
            scannerReady108()
            val raw=ScanPixels108.decode(file)
            val next=try{
                val sheet=ScanPixels108.inspect(raw).main?:Sheet108.Paper(Sheet108.full,1f,0)
                require(abs(sheet.ratio(raw.width,raw.height)*h/w-1)<.14f)
                ScanPixels108.correct(raw,Correction108(sheet),max(w,h))
            }finally{raw.recycle()}
            val resized=Bitmap.createScaledBitmap(next,w,h,true)
            if(next!==resized)next.recycle()
            return try{resized.pixels()}finally{resized.recycle()}
        }
        fun render(src:Bitmap,edit:Correction108,r:PageTone108,alternate:File?=null,preview:Boolean=false,restore:Boolean=false):Finish108{
            scannerReady108()
            val page=ScanPixels108.correct(src,edit,if(preview)1050 else 2600)
            val w=page.width;val h=page.height
            if(!restore && r==PageTone108() && alternate==null){
                // Keep inspection bounded on full-size, untouched pages.
                val scale=min(1f,880f/max(w,h))
                val small=Bitmap.createScaledBitmap(page,max(1,(w*scale).roundToInt()),max(1,(h*scale).roundToInt()),true)
                val marks=Paper108.inspect(small.pixels(),small.width,small.height).map{m->
                    Paper108.Mark((m.x/scale).toInt(),(m.y/scale).toInt(),(m.right/scale).toInt(),(m.bottom/scale).toInt(),m.fault)
                }
                if(small!==page)small.recycle()
                return Finish108(page,marks)
            }
            val pixels=page.pixels()
            val merged=if(alternate!=null){
                val b=second(alternate,w,h)
                Paper108.merge(pixels,b,w,h,::scannerReady108)
            }else 0
            val shift=if(restore)ClearPage108.align(pixels,w,h,::scannerReady108) else 0f
            val marks=Paper108.inspect(pixels,w,h)
            if(restore && r.mode<PaperFinish108.MAGIC)ClearPage108.flatten(pixels,w,h,::scannerReady108)
            scannerReady108()
            if(restore || r!=PageTone108() || merged>0){
                Paper108.apply(pixels,w,h,r,::scannerReady108)
                page.setPixels(pixels,0,w,0,0,w,h)
            }
            if(r.enlarge && max(w,h)<1800){
                scannerReady108()
                val factor=min(2f,2000f/max(w,h))
                val scaled=Bitmap.createScaledBitmap(page,(w*factor).roundToInt(),(h*factor).roundToInt(),true)
                if(scaled!==page)page.recycle()
                return Finish108(scaled,marks.map{m->
                    Paper108.Mark((m.x*factor).toInt(),(m.y*factor).toInt(),(m.right*factor).toInt(),(m.bottom*factor).toInt(),m.fault)
                },merged,shift)
            }
            return Finish108(page,marks,merged,shift)
        }
    }
    fun alert()=marks.map{it.fault.label}.distinct().joinToString(" · ")
    fun overlay():Bitmap{
        val copy=image.copy(Bitmap.Config.ARGB_8888,true)
        val layer=Canvas(copy)
        val ink=Paint()
        for(m in marks){
            ink.color=when(m.fault){
                Paper108.Fault.GLARE->0x80ffb000.toInt()
                Paper108.Fault.EDGE->0x88cf1656.toInt()
                Paper108.Fault.SHADE->0x8816b8cc.toInt()
            }
            layer.drawRect(m.x.toFloat(),m.y.toFloat(),m.right.toFloat(),m.bottom.toFloat(),ink)
        }
        return copy
    }
}
