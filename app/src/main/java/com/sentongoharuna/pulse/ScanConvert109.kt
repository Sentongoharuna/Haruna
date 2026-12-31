package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.text.*
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import org.xmlpull.v1.XmlPullParser
import java.io.*
import java.util.UUID
import java.util.zip.ZipFile
import kotlin.math.*

internal object ScanConvert109 {
    /** Only DU-created, unsigned copies are encrypted. Never rewrite a user's source. */
    fun protect(c:Context,out:File,password:String,write:(File)->Unit){
        require(password.length in 8..64 && password.all{it.code in 32..126})
        val temp=File.createTempFile("desk108-before-",".pdf",c.cacheDir)
        try{
            write(temp)
            scannerReady108()
            PDFBoxResourceLoader.init(c.applicationContext)
            PDDocument.load(temp,MemoryUsageSetting.setupMixed(8L*1024*1024).setTempDir(c.cacheDir)).use{pdf->
                val policy=StandardProtectionPolicy(UUID.randomUUID().toString(),password,AccessPermission())
                policy.encryptionKeyLength=256
                pdf.protect(policy)
                scannerReady108()
                FileOutputStream(out).use{sink->
                    val stream=object:BufferedOutputStream(sink,32768){
                        override fun flush(){scannerReady108();super.flush()}
                        override fun write(b:ByteArray,off:Int,len:Int){scannerReady108();super.write(b,off,len)}
                    }
                    pdf.save(stream)
                }
            }
        }finally{temp.delete()}
    }

    fun stage(c:Context,uri:Uri):File{
        val f=File.createTempFile("desk108-input-",".data",c.cacheDir)
        try{
            requireNotNull(c.contentResolver.openInputStream(uri)).use{src->
                f.outputStream().use{out->
                    copyScan108(src,out){scannerReady108();require(out.channel.position()<96L*1024*1024)}
                }
            }
            return f
        }catch(e:Throwable){f.delete();throw e}
    }
    /** Parse only local OOXML content. Never execute formulas, macros, or follow external links. */
    fun office(input:File,out:File){
        ZipFile(input).use{zip->
            require(zip.size()<6000)
            val entries=zip.entries().asSequence().map{it.name}.toList()
            val word="word/document.xml" in entries
            val excel="xl/workbook.xml" in entries
            val parts=if(word)listOf("word/document.xml") else{
                val pattern=if(excel)Regex("xl/worksheets/sheet(\\d+)\\.xml") else Regex("ppt/slides/slide(\\d+)\\.xml")
                entries.filter{it.matches(pattern)}.sortedBy{pattern.matchEntire(it)!!.groupValues[1].toInt()}
            }
            require(parts.size in 1..150)
            var budget=48L*1024*1024
            fun data(path:String):ByteArray{
                val entry=requireNotNull(zip.getEntry(path))
                require(entry.size in 1..minOf(budget,8L*1024*1024))
                budget-=entry.size
                val bytes=ByteArray(entry.size.toInt())
                DataInputStream(zip.getInputStream(entry)).use{it.readFully(bytes);check(it.read()==-1)}
                return bytes
            }
            fun parse(path:String,visit:(XmlPullParser,Int)->Unit){
                scannerReady108()
                val p=Xml.newPullParser()
                p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true)
                p.setInput(data(path).inputStream(),"UTF-8")
                var i=0
                while(true){
                    val e=p.nextToken()
                    if(e==XmlPullParser.END_DOCUMENT)break
                    require(e!=XmlPullParser.DOCDECL && p.depth<100)
                    if(++i%1024==0)scannerReady108()
                    visit(p,e)
                }
            }
            val strings=mutableListOf<String>()
            if(excel && "xl/sharedStrings.xml" in entries){
                val s=StringBuilder()
                parse("xl/sharedStrings.xml"){p,e->
                    if(e==2 && p.name=="t")s.append(p.nextText())
                    if(e==3 && p.name=="si"){require(strings.size<100000);strings+=s.toString();s.clear()}
                }
            }
            // Stage compressed pages only. Reuse the scanner's Unicode search layer and cancellation checks.
            data class Rendered(val file:File,val w:Int,val h:Int,val text:List<Ink108>)
            val sheets=mutableListOf<Rendered>()
            try{
                var n=0
                val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
                    textSize=if(excel)10f else 12f
                    typeface=if(excel)Typeface.MONOSPACE else Typeface.DEFAULT
                }
                fun page(w:Int,h:Int,words:List<Ink108> = emptyList(),draw:(Canvas)->Unit){
                    scannerReady108()
                    require(++n<=250)
                    val bitmap=Bitmap.createBitmap(w*3,h*3,Bitmap.Config.ARGB_8888)
                    try{
                        val canvas=Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        canvas.scale(3f,3f)
                        draw(canvas)
                        val file=ScanPages108.writePage(requireNotNull(out.absoluteFile.parentFile),bitmap)
                        sheets+=Rendered(file,bitmap.width,bitmap.height,words)
                    }finally{bitmap.recycle()}
                }
                var pixels=0L
                var slideWidth=12192000f;var slideHeight=6858000f
                if(!word && !excel && "ppt/presentation.xml" in entries)parse("ppt/presentation.xml"){p,e->
                    if(e==2 && p.name=="sldSz"){
                        fun dim(key:String)=p.getAttributeValue(null,key)?.toFloatOrNull()?.takeIf{it in 1f..100000000f}
                        slideWidth=dim("cx")?:slideWidth;slideHeight=dim("cy")?:slideHeight
                    }
                }
                val styles=CellStyle1091()
                if(excel){
                    if("xl/styles.xml" in entries)parse("xl/styles.xml",styles::accept)
                    parse("xl/workbook.xml"){p,e->
                        if(e==2 && p.name=="workbookPr")styles.epoch1904=p.getAttributeValue(null,"date1904") in listOf("1","true")
                    }
                }
                for(path in parts){
                    if(excel){
                        val rows=mutableListOf<Map<Int,SheetGrid109.Cell>>()
                        val widths=mutableMapOf<Int,Float>()
                        var row=mutableMapOf<Int,SheetGrid109.Cell>()
                        var cell="";var col=0;var total=0
                        var style:CellStyle1091.Style?=null
                        val value=StringBuilder()
                        parse(path){p,e->
                            fun attr(key:String)=p.getAttributeValue(null,key).orEmpty()
                            if(e==2)when(p.name){
                                "row"->{col=0;row=mutableMapOf()}
                                "col"->{
                                    val start=attr("min").toIntOrNull()?:0;val end=attr("max").toIntOrNull()?:0
                                    val width=attr("width").toFloatOrNull()
                                    if(width!=null && width.isFinite() && start in 1..16384 && end in start..min(16384,start+512))
                                        for(i in start..end)widths[i]=width.coerceIn(6f,60f)
                                }
                                "c"->{
                                    cell=attr("t")
                                    style=styles.get(attr("s").toIntOrNull()?:0)
                                    val letters=attr("r").takeWhile{it in 'A'..'Z'}.take(3)
                                    col=max(col+1,letters.fold(0){a,b->a*26+(b-'A'+1)})
                                    value.clear()
                                }
                                "t"->value.append(p.nextText())
                                "v"->{
                                    val raw=p.nextText()
                                    value.append(when(cell){
                                        "s"->strings[raw.toInt()]
                                        "b"->if(raw=="1")"TRUE" else "FALSE"
                                        "","n"->styles.display(raw,style?.format?:0)
                                        else->raw
                                    })
                                }
                            }
                            if(e==3)when(p.name){
                                "row"->{require(rows.size<10000);rows+=row}
                                "c"->{
                                    total+=1+value.length;require(total<=250000)
                                    row[col]=SheetGrid109.Cell(value.toString(),style,cell=="" || cell=="n")
                                }
                            }
                        }
                        if(rows.isNotEmpty())SheetGrid109.print(rows,widths,paint,::page)
                        continue
                    }
                    val flow=OfficeFlow1091(word,slideWidth,slideHeight)
                    parse(path,flow::accept)
                    val links=path.substringBeforeLast('/')+"/_rels/"+path.substringAfterLast('/')+".rels"
                    val media=mutableMapOf<String,String>()
                    if(links in entries)parse(links){p,e->
                        if(e==2 && p.name=="Relationship" && p.getAttributeValue(null,"TargetMode")!="External"){
                            val target=p.getAttributeValue(null,"Target").orEmpty().removePrefix("../").removePrefix("/"+path.substringBefore('/')+"/")
                            if(target.matches(Regex("media/[^/]+")))media[p.getAttributeValue(null,"Id")]=path.substringBefore('/')+"/"+target
                        }
                    }
                    flow.render(::page){id->
                        scannerReady108()
                        val key=media[id]?:return@render null
                        val bytes=data(key)
                        val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                        BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
                        if(opts.outWidth<=0 || opts.outHeight<=0)return@render null
                        opts.inSampleSize=1
                        while(max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1800)opts.inSampleSize*=2
                        opts.inJustDecodeBounds=false
                        val bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)?:return@render null
                        pixels+=bitmap.width.toLong()*bitmap.height
                        if(pixels>24000000){bitmap.recycle();error("Too many embedded pictures")}
                        bitmap
                    }
                }
                require(sheets.isNotEmpty()){"No supported data"}
                scannerReady108()
                val wide=sheets.first().w>sheets.first().h
                val plan=PdfPlan108("DU Office",widthMm=if(wide)297 else 210,heightMm=if(wide)210 else 297,numbering="")
                ScanPdf108(plan).save(out,sheets.size,byteArrayOf(),::scannerReady108){i->
                    val sheet=sheets[i]
                    PdfSheet108(Raster108(sheet.file.readBytes(),sheet.w,sheet.h),sheet.text,"Page ${i+1}")
                }
            }finally{sheets.forEach{it.file.delete()}}
        }
    }
}
