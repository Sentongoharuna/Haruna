package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Engine13Test {
    @Test fun motion(){
        assertFalse(Engine13.supported(7,true,true,true,false))
        assertFalse(Engine13.supported(2,false,true,true,true))
        assertTrue(Engine13.motionFlags(1,true,true,true).isEmpty())
        assertEquals(setOf(52,56),Engine13.motionFlags(6,true,false,false))
        assertEquals(setOf(54),Engine13.motionFlags(7,false,true,false))
        assertEquals("Tilting",Engine13.shake(.4f,0f,0f,.4f,0f))
    }
    @Test fun rate(){
        assertEquals(10000000,Engine13.bitrate(10000000,0,99,99,32000000))
        assertEquals(12000000,Engine13.bitrate(10000000,1,90,90,12000000))
        assertEquals(60L,Engine13.minutes(3984000000L,7488000,1))
        assertEquals(30L,Engine13.minutes(3984000000L,7488000,2))
    }
    @Test fun cadence(){
        val c=Cadence13()
        for(i in 0..25)c.sample(i*40000L,10000)
        assertEquals(25.0,c.fps,.01);assertEquals(2000000,c.bps)
        c.sample(1120000,30);c.sample(1260000,30);assertTrue(c.slow)
        for(i in 1..52)c.sample(1260000L+i*40000,2000)
        assertFalse(c.slow)
    }
}
