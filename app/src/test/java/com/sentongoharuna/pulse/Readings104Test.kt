package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Readings104Test {
    @Test fun thinnerDefaults(){
        val r=Rings104()
        assertTrue(r.stroke<2f)
        assertEquals(4f,r.copy(width=100).stroke,0f)
        assertEquals(0f,r.copy(width=0).stroke,0f)
        assertEquals(0,r.copy(opacity=0).alpha)
        assertEquals(255,r.copy(opacity=100).alpha)
    }
    @Test fun independentlyColourBorders(){
        val c=Rings104(follow=false,fixed=718)
        for(ink in Rings104.palette){
            assertEquals(718,c.border(ink))
            assertEquals(ink,c.ink(ink))
        }
        assertEquals(42,Rings104().ink(42))
        assertEquals(85,c.copy(follow=true,colours=List(6){85}).border(0xffffb54a.toInt()))
    }
    @Test fun capacityAndStrengthAreDifferent(){
        assertNull(Readings104.bars(null))
        assertNull(Readings104.bars(Int.MIN_VALUE))
        assertNull(Readings104.bars(0))
        assertEquals(listOf(1,2,3,4),listOf(-90,-75,-67,-55).map{Readings104.bars(it)})
        assertEquals("Enable Wi-Fi or data",Readings104.advise(Link104("Wi-Fi","Offline",dbm=-45)))
        assertEquals("Sign in to Wi-Fi",Readings104.advise(Link104("Wi-Fi","Sign in",dbm=-80)))
    }
    @Test fun elapsedSessionUsesWeightedMean(){
        val w=TrafficWindow104()
        assertTrue(w.accept(500,200,500))
        assertTrue(w.accept(250,100,1000))
        assertEquals(500L,w.meanIn)
        assertEquals(200L,w.meanOut)
        assertEquals(1000L,w.peakIn)
        assertEquals(400L,w.peakOut)
        assertFalse(w.accept(-1,200,1000))
        assertFalse(w.accept(20,100,8000))
        assertEquals(1050L,w.total)
    }
    @Test fun timeOfPublication(){
        assertEquals("",Readings104.age(0,100))
        assertEquals("",Readings104.age(200,100))
        assertEquals("just now",Readings104.age(1,60))
        assertEquals("1m ago",Readings104.age(1,60001))
        assertEquals("1h ago",Readings104.age(1,3600001))
        assertEquals("1d ago",Readings104.age(1,86400001))
    }
}
