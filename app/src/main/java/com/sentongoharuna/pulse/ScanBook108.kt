package com.sentongoharuna.pulse

import java.io.File
import java.util.*
import java.util.zip.*
import kotlin.math.*

internal object ScanBook108 {
    // A shadow spanning most of the middle of the page is more likely a seam than type.
    fun spine(luma:IntArray,w:Int,h:Int):Float {
        require(w>=16 && h>=16 && luma.size==w*h)
        val scores=DoubleArray(w)
        val r=max(1,w/150)
        for(x in w/3..2*w/3){
            for(y in h/10 until h*9/10){
                val v=(-r..r).sumOf{d->luma[y*w+x+d]}/(2*r+1)
                val sides=(luma[y*w+x-w/10]+luma[y*w+x+w/10])/2
                scores[x]+= (sides-v).coerceIn(-25,100)
            }
            scores[x]=scores[x]/h-abs(x.toDouble()/w-.5)*48
        }
        val best=scores.indices.maxByOrNull{scores[it]}!!
        return if(scores[best]>=9)best.toFloat()/w else .5f
    }
    data class Entry(val title:String,val number:Int?,val chapter:Boolean,val warnings:List<String>)
    fun contents(pages:List<String>):List<Entry> {
        val seen=mutableMapOf<String,Int>()
        var previous:Int?=null
        val heading=Regex("""^(chapter|part|section|book|preface|introduction|appendix|prologue|epilogue)\b""",RegexOption.IGNORE_CASE)
        val numeral=Regex("""^(?:page\s*)?[-–— ]*(\d{1,4})[-–— ]*$""",RegexOption.IGNORE_CASE)
        return pages.mapIndexed{i,text->
            val lines=text.lines().map{it.trim()}.filter{it.isNotBlank()}
            val num=listOfNotNull(lines.lastOrNull(),lines.firstOrNull()).firstNotNullOfOrNull{numeral.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull()}
            val label=lines.take(5).firstOrNull{it.length<110 && heading.containsMatchIn(it)}
            val problems=mutableListOf<String>()
            val last=previous
            if(last!=null && num!=null && num>last+1)problems+="Check missing pages ${last+1} to ${num-1}"
            if(num!=null && num==last)problems+="Repeated page number"
            previous=num
            val key=lines.filterNot{numeral.matches(it)}.joinToString("").lowercase().filter{it.isLetterOrDigit()}
            if(key.length>=18){
                val first=seen.getOrPut(key){i}
                if(first!=i)problems+="Same text as scan ${first+1}"
            }
            if(key.isBlank())problems+="No recognised text"
            Entry(label?:"Page ${num?:i+1}",num,label!=null,problems)
        }
    }
    fun epub(file:File,title:String,pages:List<String>,ready:()->Unit){
        require(pages.isNotEmpty() && pages.all{it.isNotBlank()})
        val entries=contents(pages)
        val id="urn:uuid:"+UUID.randomUUID()
        val now=java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'",Locale.US).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date())
        fun esc(s:String)=ScanBrief108.xml(s)
        val name=esc(title.ifBlank{"DU Book"})
        ZipOutputStream(file.outputStream().buffered()).use{zip->
            fun put(path:String,data:String,stored:Boolean=false){
                ready()
                val bytes=data.toByteArray()
                val entry=ZipEntry(path)
                if(stored){
                    entry.method=ZipEntry.STORED
                    entry.size=bytes.size.toLong()
                    entry.crc=CRC32().apply{update(bytes)}.value
                }
                zip.putNextEntry(entry);zip.write(bytes);zip.closeEntry()
            }
            put("mimetype","application/epub+zip",true)
            put("META-INF/container.xml","""<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="book.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""")
            val manifest=StringBuilder()
            val spine=StringBuilder()
            val nav=StringBuilder()
            fun html(page:String,body:String)="""<!DOCTYPE html><html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>$page</title></head><body>$body</body></html>"""
            for((i,text) in pages.withIndex()){
                val label=esc(entries[i].title)
                manifest.append("""<item id="p$i" href="p$i.xhtml" media-type="application/xhtml+xml"/>""")
                spine.append("""<itemref idref="p$i"/>""")
                nav.append("""<li><a href="p$i.xhtml">$label</a></li>""")
                val body=text.lines().joinToString(""){line->
                    val tag=if(entries[i].chapter && line.trim()==entries[i].title)"h1" else "p"
                    "<$tag>"+esc(line)+"</$tag>"
                }
                put("p$i.xhtml",html(label,body))
            }
            put("nav.xhtml",html(name,"""<nav epub:type="toc"><h1>$name</h1><ol>$nav</ol></nav>"""))
            put("book.opf","""<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="uid">$id</dc:identifier><dc:title>$name</dc:title><dc:language>und</dc:language><meta property="dcterms:modified">$now</meta></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>$manifest</manifest><spine><itemref idref="nav"/>$spine</spine></package>""")
        }
    }
}
