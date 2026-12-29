package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Interview121Test{
    private val rows=listOf(
        Cue47(0,600,950,3200,"What changed?","Solar power",true),
        Cue47(4000,4700,5000,8100,"How much?","40 units"),
        Cue47(8500,9300,-1,-1,"When?")
    )
    private fun book()=Book121.fromCues("key","private",9000,rows)
    @Test fun cleanOnly(){assertTrue(Book121.fromCues("take","test",3000,emptyList()).cuts.isEmpty())}
    @Test fun boundsAndUnanswered(){
        val first=book().cuts.first()
        assertEquals(350L,first.waitMs)
        assertEquals(600L,first.questionMs)
        assertEquals(950L,first.start)
        assertNull(book().cuts.last().waitMs)
        assertEquals(9000L,book().cuts.last().end)
    }
    @Test fun missingTimes(){
        val b=Book121.fromCues("take","test",4600,rows+listOf(Cue47(-1,0,-1,-1)))
        assertEquals(2,b.cuts.size)
        assertEquals(4600L,b.cuts.last().end)
    }
    @Test fun multiTermSearch(){
        val cut=book().cuts.first().copy(speaker="Guest",tags="Energy",note="Verify")
        assertTrue(cut.matches("ENERGY  guest solar verify"))
        assertFalse(cut.matches("Energy gas"))
    }
    @Test fun starSeeded(){
        val b=book();assertEquals(listOf(b.cuts.first()),b.ordered())
        assertTrue(b.toggle(b.cuts.first().id).reel.isEmpty())
    }
    @Test fun preserveOrder(){
        val b=book();val (x,y)=b.cuts
        val second=b.toggle(y.id).move(y.id,-1)
        assertEquals(listOf(y,x),second.ordered())
        assertEquals(listOf(y),second.remove(x.id).ordered())
        assertEquals(second,second.move(y.id,-1))
    }
    @Test fun trimIsIndependent(){
        val b=book();val x=b.cuts[0]
        val v=b.update(x.copy(start=1100))
        assertEquals(1100L,v.ordered().first().start)
        assertEquals(950L,b.cuts.first().start)
        assertEquals(b.source,v.source)
    }
    @Test(expected=IllegalArgumentException::class) fun invalidRange(){book().update(Cut121(start=4,end=4))}
    @Test(expected=IllegalArgumentException::class) fun beyondDuration(){book().update(Cut121(start=4,end=9100))}
    @Test fun privacy(){
        val c=book().cuts.first().copy(note="hidden")
        val file=Report121.csv(listOf(c),false,false)
        assertFalse(file.contains("hidden"));assertFalse(file.contains("Solar"));assertFalse(file.contains("private"))
        assertFalse(Report121.csv(listOf(c),true,false).contains("hidden"))
        assertTrue(Report121.csv(listOf(c),false,true).contains("hidden"))
    }
    @Test fun spreadsheetSafety(){
        val cut=book().cuts[0].copy(speaker="=2+2",answer="A,\"B\"\nC")
        val s=Report121.csv(listOf(cut),true,false)
        assertTrue(s.contains("'=2+2"));assertTrue(s.contains("A,\"\"B\"\" C"))
    }
    @Test fun editClock(){
        val s=Report121.csv(book().cuts.reversed(),false,false)
        assertTrue(s.lines()[2].contains("00:00:00.500,00:00:03.600"))
        assertEquals("01:02:03.456",Report121.stamp(3723456))
    }
    @Test fun chapters(){
        val b=book()
        val s=Report121.chapters(b.cuts.reversed(),false)
        assertTrue(s.startsWith("WEBVTT\n\n00:00:00.950 --> 00:00:03.200\nChapter 1"))
        assertFalse(s.contains("changed"))
        assertTrue(Report121.chapters(listOf(b.cuts.first().copy(prompt="<B> &")),true).contains("&lt;B&gt; &amp;"))
    }
    @Test(expected=IllegalArgumentException::class) fun noOverlappingChapters(){
        Report121.chapters(book().cuts+Cut121(start=500,end=1500),false)
    }
}
