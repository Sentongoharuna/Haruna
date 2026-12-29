package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer

class Interview119Test {
    private fun track(vararg samples:Int):Sound119{
        val sound=Sound119(1000,1)
        samples.forEachIndexed{i,s->
            val b=ByteBuffer.allocate(200)
            repeat(100){b.putShort(s.toShort())}
            b.rewind()
            sound.read(b,2,i*100000L)
        }
        return sound.finish()
    }
    @Test fun decibelScale(){
        assertEquals(-6.0206,db119(.5),.0001)
        assertEquals("−∞",level119(0.0))
    }
    @Test fun thresholdAndGap(){
        val t=track(0,0,16384,0,0,0,1000,0)
        val v=t.section(0,800,-42,200)
        assertEquals(2,v.gaps.size)
        assertEquals(500L,v.quiet)
        assertEquals(Gap119(300,600),v.longest)
        assertEquals(.5,v.peak,.00001)
    }
    @Test fun halfOpenIntervals(){
        val t=track(0,16384,32767,0)
        assertEquals(200L,t.section(0,150,-42,100).frames+t.section(150,200,-42,100).frames)
        assertEquals(100L,t.section(200,400,-42,100).hot)
        assertTrue(t.section(0,200,-42,100).hot==0L)
    }
    @Test fun stereoFloat(){
        val t=Sound119(1000,2)
        val samples=ByteBuffer.allocate(800)
        repeat(100){samples.putFloat(.25f).putFloat(.5f)}
        samples.rewind()
        t.read(samples,4,0)
        val v=t.finish().section(0,100,-42,200)
        assertEquals(.25,v.left,.000001);assertEquals(.5,v.right,.000001)
        assertEquals(kotlin.math.sqrt(.15625),v.rms,.00001)
    }
    @Test fun noFalsePauseAcrossDiscontinuity(){
        val t=Sound119(1000,1)
        t.read(ByteBuffer.allocate(200),2,0)
        t.read(ByteBuffer.allocate(200),2,3000000)
        assertEquals(0L,t.finish().section(0,3200,-45,200).quiet)
    }
    @Test fun muteAndMissingStatus(){
        val m=Monitor119()
        for(i in 0..16)m.sample(i*100L,0.0,-42)
        assertTrue(m.message(-3).startsWith("Low"))
        m.sample(1700,null,-42)
        assertEquals(0L,m.quiet)
        m.sample(1800,.99,-42);m.sample(1900,.125,-42)
        assertEquals(.99,m.peak,0.0)
        assertEquals(.125,m.current,0.0)
    }
    @Test fun noDoubleCountOnSplitBuffer(){
        val t=Sound119(1000,1)
        t.read(ByteBuffer.allocate(68),2,0)
        t.read(ByteBuffer.allocate(162),2,34000)
        assertEquals(115L,t.finish().section(0,116,-42,100).frames)
    }
    @Test fun deferReordersStars(){
        val t=Turns47()
        t.reset("A\nB");t.star119()
        assertTrue(t.defer119());assertEquals("B",t.current119)
        assertFalse(t.starred119)
        for(i in 1..4)t.tap(i*500L)
        assertTrue(t.starred119)
        t.reset("C");assertFalse(t.starred119)
    }
    @Test fun insertDuringAnswer(){
        val t=Turns47()
        t.reset("A\nB")
        listOf(100L,400L,900L).forEach{t.tap(it)}
        t.insert119("Probe")
        assertEquals("A",t.current119);assertEquals(500L,t.elapsed119(1400))
        assertFalse(t.defer119())
        t.tap(2100);assertEquals("Probe",t.current119);assertEquals("B",t.next119)
        assertEquals("A",t.finish(2400).single().question)
    }
    @Test fun stoppedAnswer(){
        val t=Turns47();t.reset("Q");t.star119()
        listOf(100L,400L,900L).forEach{t.tap(it)}
        val done=t.review119(2950).single()
        assertTrue(done.flag);assertEquals(2950L,done.a1)
        assertFalse(t.finish(2950).single().flag)
    }
    @Test fun contextualPrompts(){
        assertTrue(Prompts119.probes("How MUCH was spent?")[0].contains("records"))
        assertTrue(Prompts119.probes("",true)[0].contains("detail"))
        assertTrue(Prompts119.coach("When? Why?").startsWith("Split"))
        assertTrue(Prompts119.coach("Isn't that true?").contains("neutral"))
    }
    @Test fun unscriptedFollowUp(){
        val t=Turns47();t.reset("")
        t.tap(500);t.insert119("Why?")
        assertEquals("",t.current119);assertEquals("Why?",t.next119)
    }
}
