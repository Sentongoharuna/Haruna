package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.*
import android.view.*
import java.io.File
import java.util.zip.*
import kotlin.math.*

internal data class Leaf108(val file:File,val label:String,val layer:String?=null,val rotation:Int=0,val selected:Boolean=true)

internal object ScanPages108{
    fun writePage(dir:File,image:Bitmap):File{
        scannerReady108()
        val target=File.createTempFile("desk108-page-",".jpg",dir)
        try{
            target.outputStream().use{check(image.compress(Bitmap.CompressFormat.JPEG,96,it))}
            return target
        }catch(e:Throwable){target.delete();throw e}
    }
    fun importPdf(c:Context,uris:List<Uri>,room:Int):List<Leaf108>{
        val pages=mutableListOf<Leaf108>()
        try{
            for((index,uri) in uris.withIndex()){
                scannerReady108()
                val local=File.createTempFile("desk108-source-",".pdf",c.cacheDir)
                try{
                    requireNotNull(c.contentResolver.openInputStream(uri)).use{src->
                        local.outputStream().use{out->
                            val chunk=ByteArray(65536)
                            var size=0
                            while(true){
                                scannerReady108()
                                val n=src.read(chunk);if(n<0)break
                                size+=n;require(size<=120000000)
                                out.write(chunk,0,n)
                            }
                        }
                    }
                    ParcelFileDescriptor.open(local,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->
                        PdfRenderer(fd).use{pdf->
                            require(pdf.pageCount in 1..(room-pages.size))
                            for(i in 0 until pdf.pageCount){
                                scannerReady108()
                                pdf.openPage(i).use{page->
                                    val scale=2400.0/max(page.width,page.height)
                                    val bitmap=Bitmap.createBitmap((page.width*scale).roundToInt().coerceAtLeast(1),(page.height*scale).roundToInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
                                    try{
                                        bitmap.eraseColor(Color.WHITE)
                                        page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        val layer=if(Build.VERSION.SDK_INT>=35)runCatching{
                                            page.textContents.joinToString("\n"){it.text}.takeIf{it.isNotBlank() && it.length<=160000}
                                        }.getOrNull() else null
                                        pages+=Leaf108(writePage(c.cacheDir,bitmap),"PDF ${index+1}   /   Page ${i+1}",layer)
                                    }finally{bitmap.recycle()}
                                }
                            }
                        }
                    }
                }finally{local.delete()}
            }
            return pages
        }catch(e:Throwable){pages.forEach{it.file.delete()};throw e}
    }
    fun image(page:Leaf108):Bitmap{
        val b=ScanPixels108.decode(page.file)
        if(page.rotation==0)return b
        return try{Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{setRotate(page.rotation.toFloat())},true)}finally{b.recycle()}
    }
    fun preview(page:Leaf108):Bitmap{
        val b=image(page)
        val ratio=min(1.0,1000.0/max(b.width,b.height))
        val small=Bitmap.createScaledBitmap(b,max(1,(ratio*b.width).toInt()),max(1,(ratio*b.height).toInt()),true)
        if(small!==b)b.recycle()
        return small
    }
    fun pdf(file:File,pages:List<Leaf108>,split:Boolean){
        fun save(dest:File,group:List<Leaf108>){
            val plan=PdfPlan108("DU pages",search=group.any{!it.layer.isNullOrBlank()},numbering="")
            ScanPdf108(plan).save(dest,group.size,byteArrayOf(),::scannerReady108){i->
                val p=group[i]
                val bmp=image(p)
                try{
                    PdfSheet108(ScanFiles108.encode(bmp,94),ScanLayout108.transcript(p.layer.orEmpty()),p.label)
                }finally{bmp.recycle()}
            }
        }
        if(!split){save(file,pages);return}
        ZipOutputStream(file.outputStream().buffered()).use{zip->
            for((i,p) in pages.withIndex()){
                val part=File.createTempFile("desk108-part-",".pdf",file.parentFile)
                try{
                    save(part,listOf(p))
                    zip.putNextEntry(ZipEntry("page-${(i+1).toString().padStart(3,'0')}.pdf"))
                    part.inputStream().use{it.copyTo(zip)}
                    zip.closeEntry()
                }finally{part.delete()}
            }
        }
    }
    fun text(page:Leaf108):String{
        page.layer?.let{return it}
        val txt=File(page.file.parentFile,page.file.nameWithoutExtension+".txt")
        if(txt.isFile)return txt.readText()
        val bmp=image(page)
        return try{ScanRead108.local(bmp).text}finally{bmp.recycle()}
    }
    fun replace(dir:File,page:Leaf108,area:RectF,value:String):Leaf108{
        require(area.width()>.01f && area.height()>.005f)
        val original=image(page)
        val b=original.copy(Bitmap.Config.ARGB_8888,true)
        original.recycle()
        try{
            val r=rect(area,b)
            val c=Canvas(b)
            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE}
            c.drawRect(r,pen)
            pen.color=Color.BLACK;pen.textSize=r.height()*.8f
            if(pen.measureText(value)>r.width())pen.textSize*=r.width()/pen.measureText(value)
            c.clipRect(r);c.drawText(value,r.left,r.centerY()-(pen.ascent()+pen.descent())*.5f,pen)
            // Never carry an obsolete invisible text layer into an edited image.
            return Leaf108(writePage(dir,b),page.label,null,0,page.selected)
        }finally{b.recycle()}
    }
    private fun rect(r:RectF,b:Bitmap)=RectF(r.left*b.width,r.top*b.height,r.right*b.width,r.bottom*b.height)
    fun seam(small:Bitmap):Float{
        val w=small.width;val h=small.height
        val pixels=IntArray(w*h)
        small.getPixels(pixels,0,w,0,0,w,h)
        for(i in pixels.indices)pixels[i]=Color.green(pixels[i])
        return ScanBook108.spine(pixels,w,h)
    }
    fun halves(dir:File,page:Leaf108,seam:Float,curve:Int):List<Leaf108>{
        val b=image(page)
        val results=mutableListOf<Leaf108>()
        try{
            val x=(seam.coerceIn(.25f,.75f)*b.width).roundToInt()
            for(left in listOf(true,false)){
                val part=Bitmap.createBitmap(b,if(left)0 else x,0,if(left)x else b.width-x,b.height)
                try{
                    val output=Bitmap.createBitmap(part.width,part.height,Bitmap.Config.ARGB_8888)
                    try{
                        val cols=32;val rows=24
                        val vertices=FloatArray((cols+1)*(rows+1)*2)
                        var k=0
                        for(y in 0..rows)for(i in 0..cols){
                            val u=i.toFloat()/cols;val v=y.toFloat()/rows
                            val inside=if(left)u else 1f-u
                            val power=curve/100f
                            vertices[k++]=(u+(if(left)-1 else 1)*power*.24f*inside*inside*(1-inside))*part.width
                            vertices[k++]=(v+power*.14f*inside*inside*(2*v-1))*part.height
                        }
                        Canvas(output).drawBitmapMesh(part,cols,rows,vertices,0,null,0,Paint(Paint.FILTER_BITMAP_FLAG))
                        results+=Leaf108(writePage(dir,output),if(left)"Left page" else "Right page")
                    }finally{output.recycle()}
                }finally{part.recycle()}
            }
            return results
        }catch(e:Throwable){results.forEach{it.file.delete()};throw e}
        finally{b.recycle()}
    }
    fun cardPdf(out:File,sides:List<File>,masks:List<List<RectF>>,type:Int,scale:Int){
        require(sides.size in 1..2 && scale in 90..110)
        val plan=PdfPlan108("Document copy",search=false,bookmarks=false,numbering="")
        ScanPdf108(plan).save(out,1,byteArrayOf(),::scannerReady108){
            val sheet=Bitmap.createBitmap(2100,2970,Bitmap.Config.ARGB_8888)
            try{
                val canvas=Canvas(sheet);canvas.drawColor(Color.WHITE)
                val width=when(type){1->125f;3->90f;else->85.60f}*scale/10
                val height=when(type){1->88f;3->50f;else->53.98f}*scale/10
                val pen=Paint(Paint.FILTER_BITMAP_FLAG).apply{color=Color.BLACK}
                sides.forEachIndexed{i,f->
                    scannerReady108()
                    val b=ScanPixels108.decode(f)
                    try{
                        val src=b.copy(Bitmap.Config.ARGB_8888,true)
                        try{
                            val mask=Canvas(src)
                            masks[i].forEach{r->mask.drawRect(rect(r,src).apply{inset(-3f,-3f)},pen)}
                            val left=(2100-width)/2;val top=260f+i*(height+160f)
                            canvas.drawBitmap(src,null,RectF(left,top,left+width,top+height),pen)
                        }finally{src.recycle()}
                    }finally{b.recycle()}
                }
                pen.textSize=32f
                canvas.drawText("50 mm",800f,2700f,pen)
                canvas.drawRect(800f,2730f,800f+5f*scale,2735f,pen)
                PdfSheet108(ScanFiles108.encode(sheet,97),emptyList(),"Copy")
            }finally{sheet.recycle()}
        }
    }
}

/** Draws rectangles in image coordinates, independent of letterboxing or a Fold resize. */
internal class ScanArea108(c:Context,private val bitmap:Bitmap,val boxes:MutableList<RectF>,private val single:Boolean=false):View(c){
    private val fit=RectF()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var from:PointF?=null
    private var pending:RectF?=null
    var spine:Float?=null
        set(value){field=value;invalidate()}
    override fun onDraw(canvas:Canvas){
        val s=min(width.toFloat()/bitmap.width,height.toFloat()/bitmap.height)
        val dx=(width-bitmap.width*s)/2;val dy=(height-bitmap.height*s)/2
        fit.set(dx,dy,width-dx,height-dy)
        canvas.drawBitmap(bitmap,null,fit,null)
        paint.color=if(single)0x77ffbb00 else Color.BLACK
        for(r in boxes+listOfNotNull(pending)){
            canvas.drawRect(fit.left+r.left*fit.width(),fit.top+r.top*fit.height(),fit.left+r.right*fit.width(),fit.top+r.bottom*fit.height(),paint)
        }
        spine?.let{val x=fit.left+it*fit.width();paint.color=honey108;canvas.drawRect(x-2,fit.top,x+2,fit.bottom,paint)}
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(spine!=null || fit.isEmpty)return false
        val x=((e.x-fit.left)/fit.width()).coerceIn(0f,1f)
        val y=((e.y-fit.top)/fit.height()).coerceIn(0f,1f)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{
                if(!fit.contains(e.x,e.y))return false
                parent.requestDisallowInterceptTouchEvent(true);from=PointF(x,y)
            }
            MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                val p=from?:return false
                val r=RectF(min(x,p.x),min(y,p.y),max(x,p.x),max(y,p.y))
                pending=r
                if(e.actionMasked==MotionEvent.ACTION_UP){
                    if(r.width()>.01f && r.height()>.005f){if(single)boxes.clear();boxes.add(r)}
                    pending=null;from=null
                    parent.requestDisallowInterceptTouchEvent(false)
                }
            }
            MotionEvent.ACTION_CANCEL->{pending=null;from=null}
        }
        invalidate();return true
    }
}
