package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Interview124Test {
    private fun vector(i:Int)=DoubleArray(128){if(it==i)1.0 else 0.0}
    @Test fun returningVoice(){
        val groups=InterviewVoice124()
        assertEquals("Speaker 1",groups.label(vector(2),306))
        assertEquals("Speaker 2",groups.label(vector(5),303))
        assertEquals("Speaker 1",groups.label(vector(2),280))
        assertEquals("",groups.label(vector(2).apply{set(5,1.0)},290))
        assertEquals("Speaker 1",InterviewVoice124().label(vector(5),301))
    }
    @Test fun weakMatches(){
        val groups=InterviewVoice124()
        for(v in listOf(doubleArrayOf(),DoubleArray(128),vector(3).apply{set(1,Double.NaN)}))
            assertEquals("",groups.label(v,300))
        assertEquals("",groups.label(vector(1),20))
    }
    private val words=listOf(Word123(100,250,"first",voice="Speaker 1"),Word123(300,500,"second",voice="Speaker 2"))
    private val script=Script123(words)
    @Test fun split(){
        assertEquals(listOf("Speaker 1","Speaker 2"),script.lines.map{it.speaker})
        val cut=Cut121(start=0,end=600)
        val book=Book121("a","b",600,0,listOf(cut))
        assertEquals("",script.fill(book).cuts.single().speaker)
    }
    @Test fun preserve(){
        val cut=Cut121(start=0,end=300,speaker="Host",note="secret")
        val book=Book121("a","b",600,0,listOf(cut),listOf(cut.id))
        assertEquals("Host",script.fill(book).cuts.single().speaker)
        assertEquals("Speaker 1",script.fill(book.update(cut.copy(speaker="",answer="verified"))).cuts.single().speaker)
    }
    @Test fun orderAndPrivacy(){
        val silent=Cut121(start=800,end=2000,note="private",prompt="unpublished")
        val clips=listOf(script.lines[1],silent,script.lines[0])
        assertEquals(listOf(Subtitle124(0,200,"second","Speaker 2"),Subtitle124(1400,1550,"first","Speaker 1")),subtitles124(clips,true))
        assertTrue(subtitles124(clips,false).all{it.speaker.isBlank()})
    }
    @Test fun correction(){
        val clip=script.lines.first().copy(answer="new ".repeat(50),start=0,end=5000)
        val cues=subtitles124(listOf(clip),true)
        assertEquals(clip.answer.trim(),cues.joinToString(" "){it.text})
        assertTrue(cues.zipWithNext().all{it.first.end<=it.second.start})
        assertEquals(5000L,cues.last().end)
    }
}
