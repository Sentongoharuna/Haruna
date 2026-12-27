package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Quality102Test {
    private val frame=Quality102.Read(140,29,18,3,6,80)
    @Test fun flat(){
        assertEquals(Quality102.Read(73,0,0,0,0,100),Quality102.read(IntArray(900){73},30))
    }
    @Test fun metrics(){
        val r=Quality102.read(IntArray(900){if(it%30<15)0 else 255},30)
        assertTrue(r.contrast>=126&&r.bright==50&&r.noise==0)
    }
    @Test fun halos(){
        val q=Quality102.Recipe(detail=100)
        assertEquals(0f,Quality102.adjust(q,0x888888,136,0,255,36,78),.001f)
        assertEquals(0f,Quality102.adjust(q,0x888888,136,136,136,136,136),.001f)
        assertTrue(Quality102.adjust(q,0x888888,136,108,144,125,135)>0)
    }
    @Test fun bypass(){
        assertEquals(0f,Quality102.adjust(Quality102.Recipe(3,100,100),0x888888,136,108,144,125,135),0f)
    }
    @Test fun noise(){
        fun recipe(n:Int)=Quality102.recipe(2,0,0,80,null,frame.copy(noise=n),65)
        assertTrue(recipe(18).detail<recipe(0).detail)
    }
    @Test fun warmth(){
        fun read(t:Int)=Quality102.adjust(Quality102.Recipe(texture=t),0xa98775,136,108,144,125,135)
        assertTrue(read(100)<read(0))
    }
    @Test fun benchmark(){
        val b=Bench102();b.begin("a",0)
        assertNull(b.add("a",frame,20,90))
        repeat(8){assertNull(b.add("a",if(it==0)frame.copy(detail=91) else frame,100L+it,0))}
        assertEquals(18,b.add("a",frame,2700,0)?.detail)
        assertNull(b.key)
    }
    @Test fun expiry(){
        val b=Bench102();b.begin("a",0)
        b.add("b",frame,10,0);assertNull(b.key)
        b.begin("a",1);assertNull(b.add("a",frame,32000,0));assertNull(b.key)
    }
    @Test fun haze(){
        val h=Haze102()
        repeat(4){assertFalse(h.sample(frame,500L*it,false))}
        assertTrue(h.sample(frame,2000,false))
        assertFalse(h.sample(frame,2100,true))
        assertFalse(h.sample(frame,6000,false))
    }
    @Test fun framing(){
        assertTrue(Quality102.sameFrame(1080,1920,3840,2160).startsWith("Matching"))
        assertTrue(Quality102.sameFrame(4000,3000,1920,1080).startsWith("Different"))
    }
    @Test fun boundedStall(){
        val cadence=Cadence973()
        cadence.frame(10L,100L)
        assertFalse(cadence.briefStall102(9200L))
        cadence.frame(33000010L,130L)
        assertFalse(cadence.briefStall102(4000L))
        assertTrue(cadence.briefStall102(10000L))
        cadence.clear();assertFalse(cadence.briefStall102(10000L))
    }
}
