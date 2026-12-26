package com.sentongoharuna.pulse

import androidx.camera.video.CaptureClock36
import org.junit.Assert.*
import org.junit.Test

class Sync36Test {
    @Test fun tenMinuteSampleClocksWithJitter(){
        for(rate in listOf(8000,16000,44100,48000)){
            val clock=CaptureClock36(rate)
            val origin=1_000_000_000L
            val block=if(rate<44100)320 else 1024
            repeat(rate*600/block){i->
                val pts=origin+i.toLong()*block*1_000_000_000L/rate
                val read=origin+(i+1L)*block*1_000_000_000L/rate+(i%3)*4_000_000L
                assertEquals(pts,clock.packet(block,pts,read))
            }
            assertEquals(0,clock.jumps)
        }
    }

    @Test fun aSingleSlowReadDoesNotShiftSpeech(){
        val c=CaptureClock36(48000)
        for(i in 0..30){
            val t=1_000_000_000L+i*20_000_000L
            val now=maxOf(t+20_000_000L,if(i>=2)1_320_000_000L else 0L)
            assertEquals(t,c.packet(960,t,now))
        }
        assertEquals(0,c.jumps)
    }

    @Test fun stalledMicRecoversAndDoesNotCarryTimeBetweenTakes(){
        val c=CaptureClock36(16000)
        val flow=Flow35()
        flow.begin()
        repeat(60){i->
            val old=1_000_000_000L+i*20_000_000L
            val actual=old+if(i<10)0L else 1_983_000_000L
            val stamp=c.packet(320,old,actual+20_000_000L)
            if(i>=12)assertEquals(actual,stamp)
            flow.input(16000,320,stamp,c.jumps)
        }
        assertEquals(1,c.jumps)
        assertTrue(flow.finish().contains("longest gap 1983 ms"))
        c.reset()
        assertEquals(0,c.jumps)
        assertEquals(100_000_000L,c.packet(320,0,120_000_000L))
        flow.begin()
        assertFalse(flow.finish().contains("Mic   "))
    }

    @Test fun earlierFoldTakeAndInternalGapsCannotGetACleanReport(){
        val s=TakeCheck28.Summary(72,7_751_000L,275000,5_768_000L,false,25,45000,80000)
        assertTrue(Review32.syncCheck(s).contains("-1983 ms"))
        assertTrue(s.early)
        assertTrue(Review32.syncCheck(s.copy(audioEnd=s.span)).contains("within"))
        assertTrue(Review32.syncCheck(s.copy(audioEnd=s.span,audioGap=700000)).contains("continuity"))
        assertTrue(Review32.syncCheck(s.copy(audioEnd=null)).contains("No audio"))
        assertTrue(Review32.syncCheck(s.copy(audioEnd=s.span+150000)).contains("last frame"))
    }
}
