package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Widgets1076Test {
    @Test fun focusThenReturnToWorld(){
        val origin=Map1076.State()
        val focus=origin.shift("focus")
        assertEquals(Map1076.Viewport(12.0,179.0,16.0),focus.view(12.0,179.0))
        assertEquals(origin,focus.shift("focus"))
        assertEquals(-175.375,focus.shift("east").view(12.0,179.0).lon,0.001)
        assertEquals(175.375,focus.shift("west").view(12.0,-179.0).lon,0.001)
    }
    @Test fun boundedZoomAndPan(){
        var s=Map1076.State()
        repeat(10){s=s.shift("in")}
        assertEquals(64.0,s.view(0.0,0.0).zoom,0.0)
        assertEquals(90-90.0/64,s.shift("north").view(90.0,0.0).lat,0.0)
        repeat(10){s=s.shift("out")}
        assertEquals(Map1076.Viewport(0.0,0.0,1.0),s.view(34.0,44.0))
    }
    @Test fun changeFixResetsPan(){
        val origin=Map1076.State().shift("in")
        assertEquals(origin,origin.shift("north").shift("east").shift("prev").shift("next"))
        assertEquals(origin,origin.shift("unsupported"))
    }
    @Test fun ignoreInterruptedCounters(){
        assertNull(Link104.rate(128,0,1000))
        assertNull(Link104.rate(1,999,6000))
        assertEquals(512L,Link104.rate(128,1152,2000))
    }
    @Test fun finiteWatch(){
        assertTrue(Tracks115.isWatching(605000,5000))
        assertFalse(Tracks115.isWatching(605000,4999))
        assertFalse(Tracks115.isWatching(605000,605000))
    }
}
