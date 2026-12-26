package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Verification35Test{
    @Test fun encoderOutputAndWriterAreIndependent(){
        val flow=Flow35()
        flow.begin()
        repeat(18000){i->
            flow.encoded(true,1_000_000L+i*1_000_000L/30)
            if(i !in 4..5)flow.write(true)
        }
        repeat(28000){i->flow.encoded(false,1_025_000L+i*21333L);flow.write(false)}
        val report=flow.finish()
        assertTrue(report.contains("18000 → 17998"))
        assertTrue(report.contains("28000 → 28000"))
        assertTrue(report.contains("25 ms start"))
        flow.begin()
        assertTrue(flow.finish().contains("no encoder callbacks"))
    }
    @Test fun timestampDiscontinuity(){
        val f=Flow35()
        f.begin()
        listOf(0L,33000L,166000L).forEach{f.encoded(true,it);f.write(true)}
        assertTrue(f.finish().contains("133 ms at 33 ms"))
    }
    @Test fun harmonicsAndSilence(){
        for(rate in listOf(16000,48000)){
            fun wave(frequency:Int,h:Double)=ShortArray(rate/10){
                val x=2*PI*frequency*it/rate
                (12000*(sin(x)+h*sin(3*x))).roundToInt().toShort()
            }
            assertEquals(2.0,Tone35.ratio(wave(1000,.02),rate)!!,.02)
            assertTrue(Tone35.ratio(wave(1000,0.0),rate)!!<.01)
            assertNull(Tone35.ratio(wave(500,0.0),rate))
            assertNull(Tone35.ratio(ShortArray(rate/10),rate))
        }
    }
    @Test fun extendedOfflineFollowups(){
        val session=Dialogue33()
        var topic="setup"
        fun ask(q:String):String{
            topic=session.understand(q,-1,topic)
            return session.compose(q,topic,"",0)
        }
        assertTrue(ask("25 fps at 180°").contains("1/50"))
        repeat(25){
            assertTrue(ask("at 50 instead?").contains("1/100"))
            assertTrue(ask("why?").contains("frame rate"))
            assertTrue(ask("at 25 instead?").contains("1/50"))
            assertTrue(ask("repeat").contains("1/50"))
        }
        ask("start over")
        assertEquals(0,session.fps)
    }
}
