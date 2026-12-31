package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*
import java.io.*
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

class Scan1086Test {
    @Test fun jumpAndValidate(){
        assertEquals(0..0,scanRange108("1","1",1))
        assertEquals(1998..2000,scanRange108("1999","2001",2001))
        listOf("","-2","0","6","9999999999999","x").forEach{
            assertTrue(runCatching{scanRange108(it,"5",5)}.isFailure)
        }
        assertTrue(runCatching{scanRange108("1","9",8)}.isFailure)
    }
    @Test fun largeStreamAndCancellation(){
        var remaining=131000007
        val input=object:InputStream(){
            override fun read()=error("Use bounded reads")
            override fun read(b:ByteArray,off:Int,len:Int):Int{
                assertTrue(len<=65536)
                if(remaining==0)return -1
                return minOf(len,remaining).also{remaining-=it}
            }
        }
        var total=0L
        val out=object:OutputStream(){
            override fun write(b:Int)=error("Use bounded writes")
            override fun write(b:ByteArray,off:Int,len:Int){total+=len}
        }
        assertEquals(131000007L,copyScan108(input,out){})
        assertEquals(total,131000007L)
        remaining=1000000
        assertTrue(runCatching{copyScan108(input,out){check(remaining==1000000)}}.isFailure)
        assertEquals(1000000-65536,remaining)
    }
    @Test fun pdfBeyondHundred(){
        val f=File.createTempFile("scan",".pdf")
        try{
            var calls=0
            ScanPdf108(PdfPlan108("Range")).save(f,201,byteArrayOf(),{}){
                assertEquals(calls++,it)
                PdfSheet108(Raster108(byteArrayOf(1),1,1),emptyList(),"Test")
            }
            assertTrue(f.readText(Charsets.ISO_8859_1).contains("/Count 201"))
            assertEquals(201,calls)
        }finally{f.delete()}
    }
    @Test fun wordAndWorkbook(){
        val parts=OfficeCopy108.parse("A & B\n\nItem  |  Total\n<tax>  |  =2+2")
        assertEquals(listOf("<tax>","=2+2"),parts.last().cells)
        for(k in listOf(ScanOutput108.WORD,ScanOutput108.TABLE,ScanOutput108.TEXT)){
            val file=File.createTempFile("scan","."+k.ext)
            try{
                OfficeCopy108.write(file,k,2){parts}
                if(k==ScanOutput108.TEXT){assertTrue(file.readText().contains("\u000c"));continue}
                ZipFile(file).use{z->
                    val parser=DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    z.entries().asSequence().forEach{entry->z.getInputStream(entry).use{parser.parse(it)}}
                    val word=k==ScanOutput108.WORD
                    val xml=z.getInputStream(z.getEntry(if(word)"word/document.xml" else "xl/worksheets/sheet1.xml")).bufferedReader().readText()
                    assertTrue(xml.contains("&lt;tax&gt;") && xml.contains("A &amp; B"))
                    assertTrue(xml.contains("=2+2") && !xml.contains("<f>"))
                    assertTrue(if(word)xml.contains("<w:tbl>") && xml.contains("w:br") else xml.contains("inlineStr"))
                }
            }finally{file.delete()}
        }
    }
}
