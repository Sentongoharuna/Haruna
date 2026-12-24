package com.sentongoharuna.pulse
import org.junit.Assert.*
import org.junit.Test

class Cine94Test {
    @Test fun cinemaAngle(){
        assertEquals(20000000L,CineMath94.shutter(25,180))
        assertEquals(10000000L,CineMath94.shutter(50,180))
        assertEquals(180.0,CineMath94.degrees(24,CineMath94.shutter(24,180)),.001)
    }
    @Test fun exposureAndND(){
        assertEquals(3.0,CineMath94.ndStops(2500000,100,20000000,100),.0001)
        assertEquals(0.0,CineMath94.ndStops(20000000,400,20000000,100),.0001)
        assertEquals(0L,CineMath94.minutes(240000000L,100000000))
        assertEquals(59L,CineMath94.minutes(45256000000L,100000000))
    }
    @Test fun researchCurveIsReversible(){
        val ramp=(0..4096).map{it/256.0}
        var old = -1.0
        for(s in ramp){
            val code=CineMath94.encodeStudy(s)
            assertTrue(code>old)
            assertEquals(s,CineMath94.decodeStudy(code),1e-10)
            old=code
        }
        assertTrue(runCatching{CineMath94.encodeStudy(-1.0)}.isFailure)
    }
    @Test fun frameTimes(){
        val s=CineMath94.cadence(listOf(0L,80000,40000,120000),25)
        assertTrue(s.contains("25.00 fps")&&s.contains("0 gaps"))
        assertTrue(CineMath94.cadence(listOf(0L,40000,40000,120000),25).contains("1 gaps · 1 repeated"))
    }
    @Test fun timingWarning(){
        assertFalse(CineMath94.timing(listOf(0L,80000,40000,120000),25).warning)
        assertTrue(CineMath94.timing(listOf(0L,40000,40000,120000),25).warning)
        assertTrue(CineMath94.timing(listOf(0L,20000,80000,120000),25).warning)
        assertTrue(CineMath94.timing(listOf(0L),0).warning)
    }
    @Test fun meter(){
        val m=CineMath94.meter(IntArray(400){if(it<40)0xfffefe19.toInt()else 0xff808080.toInt()},20)
        assertEquals(50.2,m.grey,.1)
        assertEquals(listOf(10.0,10.0,0.0),m.clipped)
        assertTrue(runCatching{CineMath94.meter(IntArray(400){-1},20).gains(FloatArray(4){1f})}.isFailure)
    }
    @Test fun wbLimits(){
        assertTrue(CineMath94.wb(5500,0).all{it in 1f..4f})
        assertTrue(runCatching{CineMath94.normalise(6.0,1.0,1.5)}.isFailure)
    }
}
