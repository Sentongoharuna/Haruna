package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class Scan1082Test{
    private fun item(s:String,x:Float,y:Float,width:Float=.2f,h:Float=.02f)=Ink108(s,x,y,x+width,y+h)
    private fun doc(s:String):DocScan108{
        val data=ScanLayout108.transcript(s)
        return DocScan108(ScanLayout108.analyse(data,saved=true),data,true)
    }
    @Test fun tableAndEquation(){
        val data=listOf(item("Invoice",.1f,.04f),item("Item",.1f,.2f),item("Total",.6f,.2f),
            item("Book",.1f,.3f),item("20.00",.6f,.3f),item("x² = 25",.1f,.6f),item("1. Source",.1f,.95f))
        val page=ScanLayout108.analyse(data)
        assertEquals("Invoice",page.title)
        assertEquals(listOf("Book","20.00"),page.table.last().cells)
        assertTrue(page.parts.any{it.kind=="Equation"})
        assertEquals("Footnote",page.parts.last().kind)
        assertTrue(ScanBrief108.html(listOf(DocScan108(page,data))).contains("<td>Book</td>"))
    }
    @Test fun orderTwoColumns(){
        val data=(1..4).flatMap{i->
            listOf(item("The left article line $i.",.06f,.12f*i,.35f),item("The right article line $i.",.54f,.12f*i,.35f))
        }
        val page=ScanLayout108.analyse(data)
        assertEquals(2,page.columns)
        assertTrue(page.text.indexOf("left article line 4") in 0 until page.text.indexOf("right article line 1"))
    }
    @Test fun paragraphsAndLabels(){
        val data=listOf(item("Page title",.1f,.1f),item("A para-",.1f,.2f),item("graph.",.1f,.23f),
            item("Signature",.1f,.55f),item("Official seal",.1f,.87f))
        val page=ScanLayout108.analyse(data)
        assertTrue(page.text.contains("A paragraph."))
        assertEquals(listOf("Signature label","Stamp label"),page.marks.map{it.s})
    }
    @Test fun markDetection(){
        val p=IntArray(300*310){0xffffffff.toInt()}
        fun square(x:Int,y:Int,size:Int,colour:Int){
            for(i in 0 until size)for(j in 0 until size)if(minOf(i,j,size-1-i,size-1-j)<2)p[(y+j)*300+x+i]=colour
        }
        square(8,15,16,0xff000000.toInt());square(8,80,16,0xff000000.toInt())
        for(i in 0..12)p[300*(82+i)+10+i]=0xff000000.toInt()
        square(130,165,40,0xff1030de.toInt())
        val regions=ScanLayout108.regions(p,300,310).map{it.s}
        assertEquals(listOf("Empty box","Checked box","Possible stamp"),regions)
    }
    @Test fun noClaimsForEmptyText(){
        val docs=listOf(doc(""))
        assertTrue(ScanBrief108.answer(docs,"who pays?").isEmpty())
        assertEquals("Document",docs.first().category)
        assertTrue(ScanBrief108.summary(docs).isEmpty())
    }
    @Test fun sourceBoundAnswers(){
        val docs=listOf(doc("Service contract\nJohn Smith must pay UGX 25,000 by 14 April 2027."),doc("Renewal\nThe agreement expires on 18 May 2027."))
        assertEquals(2,ScanBrief108.answer(docs,"When does it expire?").first().page)
        assertTrue(ScanBrief108.answer(docs,"satellites").isEmpty())
        assertEquals("Contract",docs.first().category)
        assertTrue(docs.first().name.contains("14-April-2027"))
        assertEquals(setOf(1,2),ScanBrief108.summary(docs).map{it.page}.toSet())
        assertEquals(1,ScanBrief108.extract(docs,"Actions").first().page)
        assertEquals(2,ScanBrief108.extract(docs,"Deadlines").size)
        assertTrue(ScanBrief108.extract(docs,"Names & figures").any{it.value=="UGX 25,000"})
        assertTrue(ScanBrief108.extract(docs,"Clauses").first().value.contains("must pay"))
    }
    @Test fun compareRepeatedLines(){
        assertEquals(listOf("−  A","+  B"),ScanBrief108.changes("A\nA\nC","A\nC\nB"))
    }
    @Test fun htmlIsInert(){
        val html=ScanBrief108.html(listOf(doc("<script>alert(1)</script>")))
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("&lt;script&gt;"))
    }
    @Test fun documentPlan(){
        assertEquals("2 / 4",PdfPlan108("Plan").number(1,4))
        assertTrue(runCatching{PdfPlan108("Bad",widthMm=-5)}.isFailure)
        assertTrue(runCatching{PdfPlan108("Bad",archive=true,search=true)}.isFailure)
    }
    @Test fun pdfOffsetsAndInterruption(){
        val file=File.createTempFile("scan1082",".pdf")
        val sheet=PdfSheet108(Raster108(byteArrayOf(1,2,3),80,90),listOf(item("Invoice",.1f,.1f)),"Invoice")
        try{
            ScanPdf108(PdfPlan108("A")).save(file,2,byteArrayOf(),{}){sheet}
            val text=file.readText(Charsets.ISO_8859_1)
            assertTrue(text.contains("/Count 2"))
            assertTrue(text.contains("/ToUnicode"))
            val offset=text.substringAfter("startxref\n").substringBefore('\n').toInt()
            assertTrue(text.substring(offset).startsWith("xref"))
            var count=0
            assertTrue(runCatching{ScanPdf108(PdfPlan108("B")).save(file,3,byteArrayOf(),{check(count==0)}){count++;sheet}}.isFailure)
            assertEquals(1,count)
        }finally{file.delete()}
    }
}
