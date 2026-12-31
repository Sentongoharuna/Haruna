package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.*
import android.system.Os
import android.system.OsConstants
import java.io.*
import java.util.zip.*
import kotlin.math.*

internal fun copyScan108(input:InputStream,out:OutputStream,check:()->Unit):Long {
    val buffer=ByteArray(65536)
    var total=0L
    while(true){
        check()
        val n=input.read(buffer)
        if(n<0)return total
        out.write(buffer,0,n)
        total+=n
    }
}

internal fun scanRange108(first:String,last:String,total:Int):IntRange {
    val start=requireNotNull(first.trim().toIntOrNull())
    val end=requireNotNull(last.trim().toIntOrNull())
    require(start in 1..total && end in start..total)
    return start-1 until end
}

/** All access, including close, runs on the scanner's single worker. */
internal class ScanStream108 private constructor(private val pdf:PdfRenderer,private val temp:File?):Closeable {
    val count=pdf.pageCount
    override fun close(){try{pdf.close()}finally{temp?.delete()}}
    companion object {
        fun open(c:Context,uri:Uri,check:()->Unit=::scannerReady108):ScanStream108 {
            check()
            var file:File?=null
            var fd=requireNotNull(c.contentResolver.openFileDescriptor(uri,"r"))
            try{
                // Cloud document providers may give us a pipe. Only those need staging.
                if(runCatching{Os.lseek(fd.fileDescriptor,0L,OsConstants.SEEK_SET)}.isFailure){
                    val cache=File.createTempFile("desk108-source-",".pdf",c.cacheDir)
                    file=cache
                    ParcelFileDescriptor.AutoCloseInputStream(fd).use{src->
                        cache.outputStream().use{out->
                            var remaining=0
                            copyScan108(src,out){
                                check()
                                if(remaining--<=0){
                                    if(c.cacheDir.usableSpace<12L*1024*1024)throw IOException("Storage low")
                                    remaining=63
                                }
                            }
                        }
                    }
                    fd=ParcelFileDescriptor.open(cache,ParcelFileDescriptor.MODE_READ_ONLY)
                }
                check()
                val renderer=PdfRenderer(fd)
                if(renderer.pageCount<=0){renderer.close();error("No pages")}
                return ScanStream108(renderer,file)
            }catch(e:Throwable){fd.close();file?.delete();throw e}
        }
    }
    fun <T> page(index:Int,edge:Int=2400,layer:Boolean=false,read:(Bitmap,String?)->T):T{
        scannerReady108()
        pdf.openPage(index).use{p->
            require(p.width>0 && p.height>0)
            val ratio=edge.toDouble()/max(p.width,p.height)
            val image=Bitmap.createBitmap(max(1,(ratio*p.width).roundToInt()),max(1,(ratio*p.height).roundToInt()),Bitmap.Config.ARGB_8888)
            try{
                image.eraseColor(Color.WHITE)
                p.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                scannerReady108()
                val text=if(layer && Build.VERSION.SDK_INT>=35)runCatching{
                    p.textContents.joinToString("\n"){it.text}.takeIf{it.isNotBlank() && it.length<=160000}
                }.getOrNull() else null
                return read(image,text)
            }finally{image.recycle()}
        }
    }
    fun <T> process(index:Int,clean:Boolean,guard:()->Unit,mode:Int=PaperFinish108.MAGIC,read:(Bitmap)->T):T{
        return page(index,2200){raw,_->
            guard()
            if(!clean)return@page read(raw)
            require(min(raw.width,raw.height)>=64)
            val frame=ScanPixels108.inspect(raw)
            // Keep margins of digital PDFs, diagrams and spreads unless one bright page
            // is clearly separated from darker surroundings.
            val paper=frame.main?.takeIf{p->
                !p.clipped && p.area>=.28f && p.tone-frame.mean>9 &&
                    frame.papers.drop(1).none{it.area>.08f}
            }
            val b=if(paper==null)raw else ScanPixels108.correct(raw,Correction108(paper),2200)
            try{
                val w=b.width;val h=b.height
                require(min(w,h)>=64)
                val pixels=IntArray(w*h)
                b.getPixels(pixels,0,w,0,0,w,h)
                PaperGeometry109.finish(pixels,w,h,PaperFinish108.preset(mode),true,null,guard)
                b.setPixels(pixels,0,w,0,0,w,h)
                guard()
                read(b)
            }finally{if(b!==raw)b.recycle()}
        }
    }
    fun export(out:File,range:IntRange,kind:ScanOutput108,clean:Boolean,mode:Int=PaperFinish108.MAGIC,progress:(Int)->Unit){
        markedExport(out,range,kind,clean,mode,emptyMap(),progress)
    }
    fun markedExport(out:File,range:IntRange,kind:ScanOutput108,clean:Boolean,mode:Int,marks:Map<Int,List<Seal1092>>,progress:(Int)->Unit){
        val n=range.last-range.first+1
        fun <T> process(i:Int,read:(Bitmap)->T):T{
            progress(range.first+i+1)
            return this.process(range.first+i,clean,{progress(0)},mode){image->
                val layers=marks[range.first+i]
                if(layers.isNullOrEmpty())read(image) else{
                    val copy=Seal1092.applyTo(image,layers)
                    try{read(copy)}finally{copy.recycle()}
                }
            }
        }
        when(kind){
            ScanOutput108.PDF,ScanOutput108.SEARCH->{
                val plan=PdfPlan108("DU scan",search=kind==ScanOutput108.SEARCH,numbering="")
                ScanPdf108(plan).save(out,n,byteArrayOf(),{progress(0)}){i->
                    process(i){b->scanSheet108(b,plan.search,range.first+i+1)}
                }
            }
            ScanOutput108.SLIDES->ScanSlides109.write(out,n){i->process(i){b->ScanFiles108.encode(b,94)}}
            ScanOutput108.JPEG->ZipOutputStream(out.outputStream().buffered()).use{zip->
                repeat(n){i->process(i){b->
                    zip.putNextEntry(ZipEntry("Page-${range.first+i+1}.jpg"))
                    check(b.compress(Bitmap.CompressFormat.JPEG,94,zip))
                    zip.closeEntry()
                }}
            }
            else->OfficeCopy108.write(out,kind,n){i->
                process(i){b->
                    val words=mutableListOf<Ink108>()
                    val reading=ScanRead108.local(b,words)
                    ScanLayout108.analyse(words).parts.ifEmpty{OfficeCopy108.parse(reading.text)}
                }
            }
        }
    }
}

internal fun scanSheet108(image:Bitmap,search:Boolean,num:Int):PdfSheet108{
    val words=mutableListOf<Ink108>()
    if(search)ScanRead108.local(image,words)
    scannerReady108()
    return PdfSheet108(ScanFiles108.encode(image,94),words,"Page $num")
}
