package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

class Scan1083Test {
    @Test fun spineDetection(){
        val input=IntArray(200*120){if(it%200 in 111..117)30 else 230}
        assertEquals(.57f,ScanBook108.spine(input,200,120),.02f)
        assertEquals(.5f,ScanBook108.spine(IntArray(200*120){230},200,120),.001f)
    }
    @Test fun turnNeedsNewStableContent(){
        fun frame(v:Int)=Sheet108.Frame(listOf(Sheet108.Paper(Sheet108.full.map{Sheet108.Pt(.1f+.8f*it.x,.1f+.8f*it.y)},.64f,180)),160,12.0,IntArray(432){v})
        val gate=Sheet108.Steady()
        gate.hold(frame(100))
        assertFalse(gate.accept(frame(101),100,true))
        assertFalse(gate.accept(frame(100),1400,true))
        assertFalse(gate.accept(frame(125),1800,true))
        assertFalse(gate.accept(frame(125),2000,true))
        assertTrue(gate.accept(frame(126),3000,true))
    }
    @Test fun chaptersAndGaps(){
        val page="Chapter 3\nThese words repeat on a second scan.\n9"
        val entries=ScanBook108.contents(listOf("Cover\n6",page,page))
        assertTrue(entries[1].chapter)
        assertTrue(entries[1].warnings.any{"7 to 8" in it})
        assertTrue(entries[2].warnings.any{"Same text" in it})
    }
    @Test fun epubContents(){
        val f=File.createTempFile("test-book",".epub")
        try{
            ScanBook108.epub(f,"A & B",listOf("Chapter 1 <Title>\nWords","Chapter 2\nWords")){}
            ZipFile(f).use{z->
                val first=z.entries().nextElement()
                assertEquals("mimetype",first.name)
                assertEquals(0,first.method)
                for(path in listOf("META-INF/container.xml","book.opf","nav.xhtml","p0.xhtml","p1.xhtml")){
                    z.getInputStream(z.getEntry(path)).use{DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it)}
                }
                val nav=z.getInputStream(z.getEntry("nav.xhtml")).bufferedReader().readText()
                assertTrue(nav.contains("p1.xhtml") && nav.contains("&lt;Title&gt;"))
            }
        }finally{f.delete()}
    }
    @Test fun passportChecks(){
        val sample="P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<\nL898902C36UTO7408122F1204159ZE184226B<<<<<10"
        val info=requireNotNull(ScanIdentity108.passport(sample))
        assertTrue(info.valid)
        assertEquals("2012-04-15",ScanIdentity108.expiry(sample))
        assertFalse(ScanIdentity108.passport(sample.replace("902","912"))!!.valid)
        assertNull(ScanIdentity108.passport("P<broken"))
    }
    @Test fun dateChecks(){
        assertEquals("2030-07-09",ScanIdentity108.expiry("Valid until 9/7/2030"))
        assertNull(ScanIdentity108.date("2028-02-31"))
        assertNotNull(ScanIdentity108.date("2028-02-29"))
        assertNull(ScanIdentity108.expiry("Birth 2001-01-01"))
    }
    @Test fun fields(){
        assertTrue("press@example.org" in ScanIdentity108.fields("DU\npress@example.org",3))
        assertTrue(ScanIdentity108.fields("Policy ABC 123",4).isNotEmpty())
        assertTrue(ScanIdentity108.fields("Class A\nLicence 44",2).isNotEmpty())
        assertTrue(ScanIdentity108.fields("NIN 000",0).isNotEmpty())
    }
}
