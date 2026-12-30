package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.security.KeyPairGenerator
import java.util.Date
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

class Scan1084Test{
    private val bill="""FIELD SUPPLY
Invoice No. FS-408
Invoice date 12/04/2027
Paper UGX 10,000
Folder 15,000
Subtotal 25,000
VAT 18% 4,500
Total UGX 29,500
Due date 30/04/2027"""
    @Test fun invoice(){
        val e=ScanRecords108.expense(bill)
        assertEquals("Invoice",e.kind)
        assertEquals("FIELD SUPPLY",e.merchant)
        assertEquals("Work supplies",e.category)
        assertEquals("FS-408",e.ref)
        assertEquals("2027-04-30",e.deadline)
        assertEquals("2027-04-12",e.issued)
        assertEquals("UGX",e.code)
        assertEquals(BigDecimal(4500),e.tax)
        assertEquals("Matches line items",e.check)
        assertEquals("Difference 50",ScanRecords108.expense(bill.replace("29,500","29,550")).check)
    }
    @Test fun expenseGroups(){
        val e=ScanRecords108.expense("Lake Cafe\nReceipt #W112\nLunch USD 10.50\nVAT included 1.50\nTotal USD 10.50")
        assertEquals("Receipt",e.kind)
        assertEquals("Matches line items",e.check)
        val report=ScanRecords108.report(listOf(e,ScanRecords108.expense(bill)))
        assertTrue(report.any{"USD 10.50" in it} && report.any{"UGX 29500" in it})
        assertEquals("Mixed",ScanRecords108.expense(bill+"\nUSD").code)
        assertEquals("Insufficient detail",ScanRecords108.expense("Receipt\nTotal 900").check)
    }
    @Test fun cleanRecords(){
        val csv=ScanRecords108.records(listOf(mapOf("Name" to "=1+1"),mapOf("Address" to "a,b")))
        assertTrue(csv.contains("'=1+1"));assertTrue(csv.contains("\"a,b\""))
        assertEquals(3,csv.lines().size)
        assertNull(ScanRecords108.date("31/02/2027"))
        assertEquals("2027-04-30",ScanRecords108.date("30 April 2027"))
    }
    @Test fun fields(){
        val ink=ScanLayout108.transcript("Application\nName: Sam\nDate: 30/04/2027\nDistrict: ____\nVisit: [ ] No [x] Yes\nRef No. A-22")
        val m=ScanRecords108.fields(DocScan108(ScanLayout108.analyse(ink,saved=true),ink,true))
        assertEquals("Sam",m["Name"]);assertEquals("2027-04-30",m["Date"])
        assertEquals("",m["District"]);assertEquals("Yes",m["Visit"]);assertEquals("A-22",m["Reference"])
    }
    @Test fun bubbles(){
        val pixels=IntArray(320*200){-1}
        for(c in listOf(40,90,140,190))for(x in c-11..c+11)for(y in 39..61){
            val d=(x-c)*(x-c)+(y-50)*(y-50)
            if(d<=100 && (d>49 || c==90))pixels[y*320+x]=0xff000000.toInt()
        }
        val marks=ScanLayout108.regions(pixels,320,200)
        assertEquals(4,marks.size)
        val m=ScanRecords108.fields(DocScan108(Structure108(emptyList(),1,marks),emptyList()))
        assertEquals("B",m["Mark row 1"])
    }
    private val sheet=PdfSheet108(Raster108(byteArrayOf(2,3),1,1),emptyList(),"One")
    @Test fun createFields(){
        val f=File.createTempFile("form",".pdf")
        try{
            ScanPdf108(PdfPlan108("Form",search=false),listOf(listOf("Name" to "Sample"))).save(f,1,byteArrayOf(),{}){sheet}
            val pdf=f.readText(Charsets.ISO_8859_1)
            for(token in listOf("/FT /Tx","/AcroForm","/Annots","/AP <<","/Subtype /Widget"))assertTrue(token in pdf)
        }finally{f.delete()}
    }
    @Test fun certificateRoundTrip(){
        val keys=KeyPairGenerator.getInstance("RSA").apply{initialize(2048)}.generateKeyPair()
        val name=X500Name("CN=DU test")
        val now=System.currentTimeMillis()
        val holder=JcaX509v3CertificateBuilder(name,java.math.BigInteger.ONE,Date(now-10000),Date(now+3600000),name,keys.public)
            .build(JcaContentSignerBuilder("SHA256withRSA").build(keys.private))
        val cert=JcaX509CertificateConverter().getCertificate(holder)
        val f=File.createTempFile("signature",".pdf")
        try{
            ScanPdf108(PdfPlan108("Signed",search=false),certify=true).save(f,1,byteArrayOf(),{}){sheet}
            ScanCertificate108.sign(f,keys.private,listOf(cert)){}
            assertEquals(cert,ScanCertificate108.verify(f){}.certificate)
            java.io.RandomAccessFile(f,"rw").use{it.seek(f.length()-120);it.write(90)}
            assertTrue(runCatching{ScanCertificate108.verify(f){}}.isFailure)
            f.appendText("changed")
            assertTrue(runCatching{ScanCertificate108.verify(f){}}.isFailure)
        }finally{f.delete()}
    }
}
