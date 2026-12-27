package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Sync105Test {
    private fun pkt(t:Long,key:Boolean=false)=Packet98(if(key)0 else 1,t,if(key)1 else 0,ByteArray(20),key)
    @Test fun earlyAudioKeptOnlyAtOrAfterFirstPicture(){
        for(earlyKeep in listOf(false,true)){
            val roll=Roll98(2,1000000).apply{videoTrack=0}
            val out=mutableListOf<Long>()
            for(p in listOf(pkt(0),pkt(20000),pkt(40000),pkt(18000,true),pkt(60000))){
                if(earlyKeep&&p.key)roll.keep()
                roll.push(p){out.add(it.time)}
            }
            roll.keep();roll.flush{out.add(it.time)}
            assertEquals(listOf(18000L,20000L,40000L,60000L),out)
        }
    }
    @Test fun rollingPreservesOverlapOnEviction(){
        val roll=Roll98(2,1000000).apply{videoTrack=0}
        val out=mutableListOf<Long>()
        for(p in listOf(pkt(0,true),pkt(8000),pkt(1510000),pkt(1500000,true),pkt(2500000)))roll.push(p){fail()}
        roll.keep();roll.flush{out.add(it.time)}
        assertEquals(listOf(1500000L,1510000L,2500000L),out)
    }
    @Test fun batchedWriteIsNotClockDrift(){
        val m=Sync104()
        for(i in 0L..100){m.sample(true,i*20000);m.sample(false,i*20000)}
        for(i in 101L..350)m.sample(true,i*20000)
        for(i in 101L..350)m.sample(false,i*20000)
        assertTrue(m.peak>120000)
        assertFalse("possible drift" in m.report(true))
        m.sample(false,7500000)
        assertTrue("possible drift" in m.report(true))
    }
    private val c=Sync105.Clock(325000,284000,2500000,75,48000,2,21333,0,1280,720,"video/avc",emptyList())
    @Test fun defaultPreservesTimeAndFitsBoundaries(){
        val f=Sync105.Edit().filter(c)
        assertTrue(f.contains("adelay=15600S:all=1"))
        assertTrue(f.endsWith("apad=whole_len=120000,atrim=end_sample=120000"))
        assertFalse("asetrate" in f)
    }
    @Test fun advanceAndDriftAndKeepTail(){
        val f=Sync105.Edit(-425,1000,false,true).filter(c)
        assertTrue("atrim=start_sample=4800" in f)
        assertTrue("asetrate=100100" in f)
        assertTrue("loudnorm" in f)
        assertFalse("end_sample" in f)
        assertFalse("adelay" in Sync105.Edit(-325).filter(c))
    }
    @Test fun invalidEditsRejected(){
        assertTrue(runCatching{Sync105.Edit(2001)}.isFailure)
        assertTrue(runCatching{Sync105.Edit().filter(c.copy(channels=6))}.isFailure)
        assertTrue(runCatching{Sync105.Edit().filter(c.copy(hz=0))}.isFailure)
    }
    @Test fun measureSignal(){
        val w=Watch105(-48,-3)
        repeat(72000){w.frame(0,0,true,48000)}
        assertTrue("Quiet" in w.hint)
        repeat(4800){w.frame(9000,-9000,true,48000)}
        assertTrue("phase" in w.hint)
        repeat(4800){w.frame(0,12000,true,48000)}
        assertTrue("left" in w.hint)
        repeat(4800){w.frame(-32768,32767,true,48000)}
        val report=w.report()
        for(s in listOf("First at 1700","Longest 1500","Peak hold 0","Channel difference","cancellation"))assertTrue(report,s in report)
    }
}
