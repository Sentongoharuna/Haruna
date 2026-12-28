package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Alien105Test {
    @Test fun storedOverridesAndDefaults(){
        val a=Pulse105(3,77,2,false,true)
        assertEquals(a,Pulse105.read(a.serial()))
        assertEquals(a,Pulse105.read("bad",a))
        assertEquals(Pulse105(4,10,0,false,false),Pulse105.read("999,-1,-1,0,0"))
        assertEquals(Pulse105(),Pulse105.read(null))
    }
    @Test fun profilesHaveDifferentRhythms(){
        val frames=(0..4).map{Pulse105(it,70).frames(false)}
        assertEquals(5,frames.distinct().size)
        assertTrue(frames.flatten().all{it in 0..70})
        assertEquals(frames[3],Pulse105(0,70).frames(true))
        assertEquals(setOf(70),Pulse105(4,70).frames(true).toSet())
    }
    @Test fun operationDoesNotOverrideConnectivity(){
        val mobile=Link104("Mobile","Online",cell=3)
        assertEquals("Mobile  ·  3 of 4",mobile.signal)
        assertEquals("OFFLINE",mobile.copy(status="Offline").light(feed="TRANSFER").first)
        assertEquals("SYNC",mobile.light(feed="SYNC").first)
        assertTrue(mobile.explain("TRANSFER",1).contains("file"))
        assertEquals(4,listOf("TRANSFER","SYNC","ALERT","").map{mobile.light(feed=it).second}.distinct().size)
    }
}
