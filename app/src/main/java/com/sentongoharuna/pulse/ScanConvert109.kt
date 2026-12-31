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
                val used=mutableSetOf<String>()
                for((idx,path) in parts.withIndex()){
                    val body=SpannableStringBuilder()
                    val rows=mutableListOf<Map<Int,String>>()
                    var row=mutableMapOf<Int,String>()
                    var first=0;var bold=false;var italic=false;var size=1f
                    var paragraph=0;var alignment=Layout.Alignment.ALIGN_NORMAL
                    fun style(span:Any,start:Int){
                        if(start<body.length)body.setSpan(span,start,body.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    val refs=linkedSetOf<String>()
                    var cell="";var col=0;var firstCell=0
                    parse(path){p,e->
                        if(e==2)when(p.name){
                            "p"->{paragraph=body.length;alignment=Layout.Alignment.ALIGN_NORMAL}
                            "r"->{first=body.length;bold=false;italic=false;size=1f}
                            "b"->bold=p.attributeCount==0 || p.getAttributeValue(0)!="0"
                            "i"->italic=true
                            "sz"->if(word && p.attributeCount>0)size=((p.getAttributeValue(0).toFloatOrNull()?:24f)/24f).coerceIn(.75f,3f)
                            "jc"->if(word && p.attributeCount>0)alignment=when(p.getAttributeValue(0)){
                                "center"->Layout.Alignment.ALIGN_CENTER
                                "right","end"->Layout.Alignment.ALIGN_OPPOSITE
                                else->Layout.Alignment.ALIGN_NORMAL
                            }
                            "rPr"->if(!excel && !word){
                                bold=p.getAttributeValue(null,"b")=="1"
                                italic=p.getAttributeValue(null,"i")=="1"
                                size=((p.getAttributeValue(null,"sz")?.toFloatOrNull()?:1200f)/1200f).coerceIn(.75f,3f)
                            }
                            "t"->body.append(p.nextText())
                            "tab"->body.append('\t')
                            "br"->body.append('\n')
                            "blip"->for(i in 0 until p.attributeCount)if(p.getAttributeName(i)=="embed")refs+=p.getAttributeValue(i)
                            "row"->{col=0;row=mutableMapOf()}
                            "c"->{
                                cell=p.getAttributeValue(null,"t").orEmpty()
                                val letter=p.getAttributeValue(null,"r").orEmpty().takeWhile{it in 'A'..'Z'}.take(3)
                                val target=letter.fold(0){a,b->a*26+(b-'A'+1)}
                                firstCell=body.length
                                col=max(col+1,target)
                            }
                            "v"->if(excel){
                                val value=p.nextText()
                                body.append(if(cell=="s")strings[value.toInt()] else value)
                            }
                        }
                        if(e==3)when(p.name){
                            "r"->if(!excel){
                                if(bold)style(android.text.style.StyleSpan(Typeface.BOLD),first)
                                if(italic)style(android.text.style.StyleSpan(Typeface.ITALIC),first)
                                if(size!=1f)style(android.text.style.RelativeSizeSpan(size),first)
                            }
                            "p"->{
                                body.append('\n')
                                if(alignment!=Layout.Alignment.ALIGN_NORMAL)style(android.text.style.AlignmentSpan.Standard(alignment),paragraph)
                            }
                            "tc"->if(word && body.endsWith("\n"))body.replace(body.length-1,body.length,"    |    ")
                            "tr"->if(word)body.append('\n')
                            "row"->if(excel){require(rows.size<10000);rows+=row;body.append('\n')}
                            "c"->if(excel){row[col]=body.substring(firstCell,body.length);body.append('\t')}
                        }
                        require(body.length<=250000)
                    }
                    val w=if(word)595 else 842
                    val h=if(word)842 else 595
                    if(excel && rows.isNotEmpty())SheetGrid109.print(rows,paint,::page) else if(body.isNotBlank()){
                        val layout=StaticLayout.Builder.obtain(body,0,body.length,paint,w-72).setIncludePad(false).setLineSpacing(3f,1f).build()
                        var line=0
                        while(line<layout.lineCount){
                            val top=layout.getLineTop(line)
                            val end=layout.getLineForVertical(top+h-72)
                            val last=if(layout.height-top<=h-72)layout.lineCount else end.coerceAtLeast(line+1)
                            val words=(line until last).mapNotNull{j->
                                val value=body.substring(layout.getLineStart(j),layout.getLineEnd(j)).trimEnd()
                                if(value.isEmpty())null else Ink108(value,(36+layout.getLineLeft(j))/w,
                                    (36f+layout.getLineTop(j)-top)/h,(36+layout.getLineRight(j))/w,(36f+layout.getLineBottom(j)-top)/h)
                            }
                            page(w,h,words){canvas->
                                canvas.translate(36f,36f)
                                canvas.clipRect(0,0,w-72,min(h-72,layout.getLineTop(last)-top))
                                canvas.translate(0f,-top.toFloat());layout.draw(canvas)
                            }
                            line=last
                        }
                    }
                    val links=path.substringBeforeLast('/')+"/_rels/"+path.substringAfterLast('/')+".rels"
                    if(refs.isNotEmpty() && links in entries){
                        val media=mutableMapOf<String,String>()
                        parse(links){p,e->
                            if(e==2 && p.name=="Relationship" && p.getAttributeValue(null,"TargetMode")!="External"){
                                val target=p.getAttributeValue(null,"Target").orEmpty().removePrefix("../")
                                if(target.matches(Regex("media/[^/]+")))media[p.getAttributeValue(null,"Id")]=path.substringBefore('/')+"/"+target
                            }
                        }
                        for(ref in refs){
                            val key=media[ref]?:continue
                            if(word && !used.add(key))continue
                            val bytes=data(key)
                            val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                            BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
                            if(opts.outWidth<=0 || opts.outHeight<=0)continue
                            opts.inSampleSize=1
                            while(max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1800)opts.inSampleSize*=2
                            opts.inJustDecodeBounds=false
                            val bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)?:continue
                            try{
                                pixels+=bitmap.width.toLong()*bitmap.height;require(pixels<=24000000)
                                val wide=bitmap.width>bitmap.height
                                val pw=if(wide)842 else 595;val ph=if(wide)595 else 842
                                page(pw,ph){canvas->
                                    val dest=RectF()
                                    val source=RectF(0f,0f,bitmap.width.toFloat(),bitmap.height.toFloat())
                                    Matrix().apply{setRectToRect(source,RectF(18f,18f,pw-18f,ph-18f),Matrix.ScaleToFit.CENTER);mapRect(dest,source)}
                                    canvas.drawBitmap(bitmap,null,dest,Paint(Paint.FILTER_BITMAP_FLAG))
                                }
                            }finally{bitmap.recycle()}
                        }
                    }
                    if(n==0 && idx==parts.lastIndex)error("No supported data")
                }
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
