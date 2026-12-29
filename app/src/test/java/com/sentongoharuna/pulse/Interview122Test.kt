package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class Interview122Test{
    private val a=Cut121(start=1200,end=4200,speaker="A",prompt="Why?",answer="One\nreason",note="Private")
    private val b=Cut121(start=1000,end=1800,speaker="B",answer="First")
    private val rows=listOf(a,b)
    @Test fun reserve(){assertEquals(0L,InterviewPlan122.minutes(1024,8,false))}
    @Test fun copies(){
        val bytes=1073741824L+1200000000
        assertEquals(20L,InterviewPlan122.minutes(bytes,8,false))
        assertEquals(10L,InterviewPlan122.minutes(bytes,8,true))
    }
    @Test(expected=IllegalArgumentException::class) fun invalidRate(){InterviewPlan122.minutes(100L,0,true)}
    @Test fun rundown(){
        val list=InterviewPlan122.segments("01:30 Intro\n\nQuestion?\n  00:08 Close ")
        assertEquals(158000L,InterviewPlan122.budget(list))
        assertEquals("Intro\nQuestion?\nClose",InterviewPlan122.script(list))
        assertTrue(InterviewPlan122.rundown(list).contains("02:30     Close"))
    }
    @Test fun scriptPreservation(){
        assertEquals("99:92 Invalid",InterviewPlan122.segments("99:92 Invalid").single().title)
        assertEquals(0L,InterviewPlan122.budget(emptyList()))
    }
    @Test fun union(){assertEquals(3200L,Delivery122.covered(rows+rows))}
    @Test fun gaps(){assertEquals(3800L,Delivery122.covered(listOf(b,a.copy(start=1801,end=4801))))}
    @Test fun speaker(){assertEquals(listOf("A" to 3000L,"B" to 800L),Delivery122.speakers(rows+rows))}
    @Test fun overlap(){assertEquals(a,Delivery122.issues(rows).single().first)}
    @Test fun missing(){assertTrue(Delivery122.issues(listOf(Cut121(start=1,end=8))).first().second.contains("No caption"))}
    @Test fun density(){assertTrue(Delivery122.issues(listOf(a.copy(answer="a".repeat(61)))).first().second.contains("characters/s"))}
    @Test fun srt(){
        val s=Delivery122.captions(listOf(a,b.copy(start=0,end=1100)))
        assertTrue(s.startsWith("1\r\n00:00:00,000 --> 00:00:01,100"))
        assertTrue(s.contains("One reason"))
        assertFalse(s.contains("Private") || s.contains("Why?"))
    }
    @Test(expected=IllegalArgumentException::class) fun emptySrt(){Delivery122.captions(listOf(a.copy(answer="")))}
    @Test(expected=IllegalArgumentException::class) fun overlappingSrt(){Delivery122.captions(rows)}
    @Test fun noNote(){assertFalse(Delivery122.transcript(rows).contains("Private"))}
    @Test fun hash(){assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",Delivery122.digest("abc".byteInputStream()))}
    @Test(expected=InterruptedException::class) fun yield(){Delivery122.digest("abc".byteInputStream()){throw InterruptedException()}}
    @Test fun bundle(){
        val file=File.createTempFile("test",".zip")
        val report=File.createTempFile("test",".pdf")
        try{
            report.writeText("Fixture")
            Delivery122.bundle(file,report,rows,false,false)
            ZipFile(file).use{z->
                assertNull(z.getEntry("Transcript.txt"))
                assertEquals(3,z.size())
                val csv=z.getInputStream(z.getEntry("Edits.csv")).readBytes()
                assertFalse(String(csv).contains("Private") || String(csv).contains("Why?"))
                assertTrue(z.getInputStream(z.getEntry("SHA256SUMS.txt")).bufferedReader().readText().contains(Delivery122.digest(csv.inputStream())))
            }
            Delivery122.bundle(file,report,rows,true,false)
            ZipFile(file).use{assertNotNull(it.getEntry("Transcript.txt"))}
        }finally{file.delete();report.delete()}
    }
}
