package com.sentongoharuna.pulse

import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import java.util.UUID

internal data class PdfPlan108(
    val title:String,val author:String="",val subject:String="",val keywords:String="",
    val widthMm:Int=210,val heightMm:Int=297,val quality:Int=88,val dpi:Int=200,
    val search:Boolean=true,val archive:Boolean=false,val bookmarks:Boolean=true,
    val numbering:String="{n} / {total}"
){
    fun number(index:Int,total:Int)=numbering.replace("{n}",(index+1).toString()).replace("{total}",total.toString())
    init{
        require(widthMm in 40..1000 && heightMm in 40..1000 && quality in 35..100 && dpi in 72..600)
        require(!archive || !search)
    }
}

internal data class Raster108(val jpeg:ByteArray,val w:Int,val h:Int)
internal data class PdfSheet108(val raster:Raster108,val lines:List<Ink108>,val bookmark:String,val footer:Raster108?=null)

/** One JPEG in memory at a time. PDF/A-2b uses opaque sRGB raster pages with XMP.
 * Searchable exports use invisible, Unicode-mapped text at the recognised coordinates. */
internal class ScanPdf108(private val plan:PdfPlan108,
    private val forms:List<List<Pair<String,String>>> = emptyList(), private val certify:Boolean=false){
    private fun appearance(text:String):String{
        // Helvetica is available in PDF viewers. Preserve the full Unicode value in /V.
        val bytes=text.take(110).map{if(it.code in 32..126)it.code.toByte() else 63.toByte()}.toByteArray()
        return hex(bytes)
    }
    private val offsets=mutableListOf(0L)
    private lateinit var out:RandomAccessFile
    private fun reserve():Int{offsets+=0L;return offsets.lastIndex}
    private fun write(s:String)=out.write(s.toByteArray(Charsets.ISO_8859_1))
    private fun begin(n:Int){offsets[n]=out.filePointer;write("$n 0 obj\n")}
    private fun obj(n:Int,s:String){begin(n);write("$s\nendobj\n")}
    private fun stream(n:Int,props:String,data:ByteArray){
        begin(n);write("<< $props /Length ${data.size} >>\nstream\n");out.write(data);write("\nendstream\nendobj\n")
    }
    private fun hex(data:ByteArray):String{
        val digits="0123456789ABCDEF"
        return buildString(data.size*2){for(b in data){append(digits[(b.toInt() shr 4) and 15]);append(digits[b.toInt() and 15])}}
    }
    private fun unicode(s:String)="<FEFF"+hex(s.toByteArray(Charsets.UTF_16BE))+">"
    private fun number(d:Double)=String.format(Locale.US,"%.4f",d)
    private fun image(img:Raster108):Int{
        val id=reserve()
        stream(id,"/Type /XObject /Subtype /Image /Width ${img.w} /Height ${img.h} /BitsPerComponent 8 /ColorSpace /DeviceRGB /Filter /DCTDecode",img.jpeg)
        return id
    }
    private fun metadata():String{
        val x=ScanBrief108
        return """<?xpacket begin="﻿" id="W5M0MpCehiHzreSzNTczkc9d"?>
<x:xmpmeta xmlns:x="adobe:ns:meta/"><rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
<rdf:Description rdf:about="" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:pdfaid="http://www.aiim.org/pdfa/ns/id/" xmlns:pdf="http://ns.adobe.com/pdf/1.3/" pdfaid:part="2" pdfaid:conformance="B">
<dc:format>application/pdf</dc:format>
<dc:title><rdf:Alt><rdf:li xml:lang="x-default">${x.xml(plan.title)}</rdf:li></rdf:Alt></dc:title>
<dc:creator><rdf:Seq><rdf:li>${x.xml(plan.author)}</rdf:li></rdf:Seq></dc:creator>
<dc:description><rdf:Alt><rdf:li xml:lang="x-default">${x.xml(plan.subject)}</rdf:li></rdf:Alt></dc:description>
<pdf:Keywords>${x.xml(plan.keywords)}</pdf:Keywords></rdf:Description>
</rdf:RDF></x:xmpmeta>
<?xpacket end="w"?>"""
    }
    private fun font(symbols:List<String>):Int{
        val id=reserve();val charProc=reserve();val cmap=reserve()
        stream(charProc,"","1000 0 d0".toByteArray())
        val mappings=buildString{
            append("/CIDInit /ProcSet findresource begin\n12 dict begin\nbegincmap\n/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n/CMapName /DUText def\n/CMapType 2 def\n1 begincodespacerange\n<00> <FF>\nendcodespacerange\n")
            symbols.withIndex().chunked(95).forEach{batch->
                append("${batch.size} beginbfchar\n")
                for((index,s) in batch)append("<"+hex(byteArrayOf((index+1).toByte()))+"> <"+hex(s.toByteArray(Charsets.UTF_16BE))+">\n")
                append("endbfchar\n")
            }
            append("endcmap\nCMapName currentdict /CMap defineresource pop\nend end")
        }
        stream(cmap,"",mappings.toByteArray())
        val names=symbols.indices.map{"/g$it"}
        obj(id,"<< /Type /Font /Subtype /Type3 /FontBBox [0 0 1000 1000] /FontMatrix [0.001 0 0 0.001 0 0] "+
            "/CharProcs << "+names.joinToString(" "){"$it $charProc 0 R"}+" >> /Encoding << /Type /Encoding /Differences [1 "+names.joinToString(" ")+"] >> "+
            "/FirstChar 1 /LastChar ${names.size} /Widths ["+"1000 ".repeat(names.size)+"] /Resources << >> /ToUnicode $cmap 0 R >>")
        return id
    }
    private fun symbols(s:String):List<String>{
        val out=ArrayList<String>()
        var i=0
        while(i<s.length){val n=Character.charCount(s.codePointAt(i));out+=s.substring(i,i+n);i+=n}
        return out
    }
    fun save(file:File,count:Int,profile:ByteArray,checkReady:()->Unit,page:(Int)->PdfSheet108){
        require(count in 1..100)
        RandomAccessFile(file,"rw").use{f->
            out=f;f.setLength(0);offsets.clear();offsets+=0L
            write("%PDF-1.7\n%âãÏÓ\n")
            val catalog=reserve();val tree=reserve();val info=reserve()
            val pages=List(count){reserve()}
            val outline=if(plan.bookmarks)reserve() else 0
            val items=if(plan.bookmarks)List(count){reserve()} else emptyList()
            var extra=if(plan.bookmarks)"/Outlines $outline 0 R /PageMode /UseOutlines" else ""
            if(plan.archive){
                require(profile.size>128)
                val icc=reserve();val xmp=reserve();val intent=reserve()
                stream(icc,"/N 3",profile)
                stream(xmp,"/Type /Metadata /Subtype /XML",metadata().toByteArray())
                obj(intent,"<< /Type /OutputIntent /S /GTS_PDFA1 /OutputConditionIdentifier (sRGB) /DestOutputProfile $icc 0 R >>")
                extra+=" /Metadata $xmp 0 R /OutputIntents [$intent 0 R]"
            }
            val widgets=pages.map{mutableListOf<Int>()}
            if(certify || forms.isNotEmpty()){
                require(!plan.archive && (forms.isEmpty() || forms.size==count))
                val font=reserve()
                obj(font,"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>")
                val resources="/Font << /Helv $font 0 R >>"
                if(certify){
                    val sig=reserve();val widget=reserve()
                    widgets[0]+=widget
                    obj(widget,"<< /Type /Annot /Subtype /Widget /FT /Sig /T (DU Signature) /Rect [0 0 0 0] /F 132 /P ${pages.first()} 0 R /V $sig 0 R >>")
                    obj(sig,"<< /Type /Sig /Filter /Adobe.PPKLite /SubFilter /adbe.pkcs7.detached /ByteRange [0 0000000000 0000000000 0000000000] /Contents <"+"0".repeat(65536)+"> >>")
                }
                for((i,fields) in forms.withIndex()){
                    require(fields.size<=11 && plan.widthMm==210 && plan.heightMm==297)
                    fields.forEachIndexed{j,(label,value)->
                        val id=reserve();widgets[i]+=id
                        val ap=reserve()
                        val bottom=842-135-j*62
                        val point=minOf(12.0,490.0/(.62*maxOf(1,value.length)))
                        val draw="q 0.95 0.96 0.98 rg 0 0 505 29 re f Q BT /Helv ${number(point)} Tf 0 g 6 9 Td <${appearance(value)}> Tj ET"
                        stream(ap,"/Type /XObject /Subtype /Form /BBox [0 0 505 29] /Resources << $resources >>",draw.toByteArray())
                        val name="p${i+1}_${j+1}_"+label.replace('.',' ')
                        obj(id,"<< /Type /Annot /Subtype /Widget /FT /Tx /F 4 /T ${unicode(name)} /TU ${unicode(label)} /V ${unicode(value)} /DA (/Helv 0 Tf 0 g) /P ${pages[i]} 0 R /Rect [45 $bottom 550 ${bottom+29}] /AP << /N $ap 0 R >> >>")
                    }
                }
                val refs=widgets.flatten().joinToString(" "){"$it 0 R"}
                extra+=" /AcroForm << /DR << $resources >> /DA (/Helv 0 Tf 0 g) /Fields [$refs]"+(if(certify)" /SigFlags 3" else "")+" >>"
            }
            obj(catalog,"<< /Type /Catalog /Pages $tree 0 R $extra >>")
            obj(tree,"<< /Type /Pages /Count $count /Kids ["+pages.joinToString(" "){"$it 0 R"}+"] >>")
            obj(info,"<< /Title ${unicode(plan.title)} /Author ${unicode(plan.author)} /Subject ${unicode(plan.subject)} /Keywords ${unicode(plan.keywords)} >>")
            if(plan.bookmarks)obj(outline,"<< /Type /Outlines /Count $count /First ${items.first()} 0 R /Last ${items.last()} 0 R >>")
            val w=plan.widthMm*72.0/25.4;val h=plan.heightMm*72.0/25.4
            for(i in pages.indices){
                checkReady()
                val sheet=page(i)
                val photo=image(sheet.raster)
                val foot=sheet.footer?.let{image(it)}
                val gap=if(foot!=null)minOf(24.0,h*.12) else 0.0
                val scale=minOf(w/sheet.raster.w,(h-gap)/sheet.raster.h)
                val pw=scale*sheet.raster.w;val ph=scale*sheet.raster.h
                val left=(w-pw)/2;val base=gap+(h-gap-ph)/2
                val content=StringBuilder()
                var fonts=""
                if(plan.search){
                    val codes=sheet.lines.flatMap{symbols(it.s)}.distinct()
                    val map=mutableMapOf<String,Pair<Int,Byte>>()
                    codes.chunked(240).forEachIndexed{j,chunk->
                        fonts+=" /F$j ${font(chunk)} 0 R"
                        chunk.forEachIndexed{k,v->map[v]=j to (k+1).toByte()}
                    }
                    for(line in sheet.lines){
                        val text=symbols(line.s)
                        if(text.isEmpty())continue
                        val dx=(line.r-line.x)*pw/text.size
                        val dy=line.height*ph
                        val y=base+(1-line.b)*ph
                        var k=0
                        while(k<text.size){
                            val group=map.getValue(text[k]).first
                            val start=k
                            while(k<text.size && map.getValue(text[k]).first==group)k++
                            val data=ByteArray(k-start){map.getValue(text[start+it]).second}
                            content.append("BT /F$group 1 Tf 3 Tr ${number(dx)} 0 0 ${number(dy)} ${number(left+line.x*pw+start*dx)} ${number(y)} Tm <${hex(data)}> Tj ET\n")
                        }
                    }
                }
                content.append("q ${number(pw)} 0 0 ${number(ph)} ${number(left)} ${number(base)} cm /PageImage Do Q\n")
                if(foot!=null)content.append("q ${number(w)} 0 0 ${number(gap)} 0 0 cm /Footer Do Q\n")
                val stream=reserve()
                stream(stream,"",content.toString().toByteArray())
                val images="/PageImage $photo 0 R"+(if(foot!=null)" /Footer $foot 0 R" else "")
                val annots=if(widgets[i].isEmpty())"" else "/Annots ["+widgets[i].joinToString(" "){"$it 0 R"}+"]"
                obj(pages[i],"<< /Type /Page $annots /Parent $tree 0 R /MediaBox [0 0 ${number(w)} ${number(h)}] /Resources << /XObject << $images >> /Font << $fonts >> >> /Contents $stream 0 R >>")
                if(plan.bookmarks){
                    val links=(if(i>0)"/Prev ${items[i-1]} 0 R " else "")+(if(i+1<count)"/Next ${items[i+1]} 0 R" else "")
                    obj(items[i],"<< /Title ${unicode(sheet.bookmark)} /Parent $outline 0 R $links /Dest [${pages[i]} 0 R /Fit] >>")
                }
            }
            checkReady()
            val pos=f.filePointer
            write("xref\n0 ${offsets.size}\n0000000000 65535 f \n")
            for(v in offsets.drop(1)){check(v>0);write(v.toString().padStart(10,'0')+" 00000 n \n")}
            val id=UUID.randomUUID().toString().replace("-","")
            write("trailer\n<< /Size ${offsets.size} /Root $catalog 0 R /Info $info 0 R /ID [<$id> <$id>] >>\nstartxref\n$pos\n%%EOF\n")
        }
    }
}
