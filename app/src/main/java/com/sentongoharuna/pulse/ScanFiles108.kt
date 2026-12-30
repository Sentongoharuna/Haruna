package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.*

internal object ScanFiles108{
    fun read(file:File):DocScan108{
        scannerReady108()
        val page=ScanPixels108.decode(file)
        try{
            val scale=min(1f,1024f/max(page.width,page.height))
            val sw=max(1,(scale*page.width).roundToInt());val sh=max(1,(scale*page.height).roundToInt())
            val small=Bitmap.createScaledBitmap(page,sw,sh,true)
            val pixels=IntArray(sw*sh)
            small.getPixels(pixels,0,sw,0,0,sw,sh)
            if(small!==page)small.recycle()
            val regions=ScanLayout108.regions(pixels,sw,sh)
            scannerReady108()
            val text=File(file.parentFile,file.nameWithoutExtension+".txt")
            val saved=text.isFile
            val positions=mutableListOf<Ink108>()
            // An edited transcript takes precedence. Do not reintroduce deleted text.
            val data=if(saved)text.readText() else ScanRead108.local(page,positions).text
            require(data.length<=160000)
            val words=positions.ifEmpty{ScanLayout108.transcript(data)}
            scannerReady108()
            return DocScan108(ScanLayout108.analyse(words,regions,saved),words,saved)
        }finally{page.recycle()}
    }
    private fun encode(image:Bitmap,quality:Int):Raster108{
        val out=ByteArrayOutputStream()
        check(image.compress(Bitmap.CompressFormat.JPEG,quality,out))
        return Raster108(out.toByteArray(),image.width,image.height)
    }
    private fun footer(label:String,plan:PdfPlan108):Raster108?{
        if(label.isBlank())return null
        val h=64
        val w=(plan.widthMm*72/25.4*h/min(24.0,plan.heightMm*72/25.4*.12)).roundToInt()
        val bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        try{
            val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=29f;textAlign=Paint.Align.CENTER}
            if(ink.measureText(label)>w-16)ink.textSize*= (w-16)/ink.measureText(label)
            Canvas(bitmap).apply{drawColor(Color.WHITE);drawText(label,w*.5f,43f,ink)}
            return encode(bitmap,94)
        }finally{bitmap.recycle()}
    }
    fun pdf(c:Context,out:File,files:List<File>,docs:List<DocScan108>,plan:PdfPlan108){
        val profile=if(plan.archive)c.assets.open("scan108-sRGB.icc").use{it.readBytes()} else byteArrayOf()
        ScanPdf108(plan).save(out,files.size,profile,::scannerReady108){index->
            val bitmap=ScanPixels108.decode(files[index])
            try{
                val scale=min(1.0,min(plan.widthMm/25.4*plan.dpi/bitmap.width,plan.heightMm/25.4*plan.dpi/bitmap.height))
                val resize=Bitmap.createScaledBitmap(bitmap,max(1,(bitmap.width*scale).roundToInt()),max(1,(bitmap.height*scale).roundToInt()),true)
                val rgb=try{encode(resize,plan.quality)}finally{if(resize!==bitmap)resize.recycle()}
                scannerReady108()
                val doc=docs.getOrNull(index)
                val label=doc?.layout?.title?.take(80).orEmpty().ifBlank{"Page ${index+1}"}
                PdfSheet108(rgb,doc?.ink.orEmpty(),label,footer(plan.number(index,files.size),plan))
            }finally{bitmap.recycle()}
        }
    }
}
