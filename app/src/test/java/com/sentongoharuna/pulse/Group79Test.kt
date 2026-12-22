package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray

class Group79Test{
    @Test fun noGuessingOrRapidSpeakerChanges(){
        val f=Floor79()
        assertEquals("",f.next(mapOf("east" to .003),2000))
        assertEquals("",f.next(mapOf("east" to .1),2700))
        assertEquals("east",f.next(mapOf("east" to .1),3400))
        assertEquals("east",f.next(mapOf("east" to .1,"west" to .2),4100))
        assertEquals("west",f.next(mapOf("east" to .1,"west" to .2),4800))
        assertEquals("",f.next(mapOf("east" to .001),5500))
    }
    @Test fun silenceRestoresTheGrid(){
        val f=Floor79()
        f.next(mapOf("office" to .3),100)
        assertEquals("office",f.next(mapOf("office" to .3),700))
        assertEquals("",f.next(mapOf("office" to 0.0),3800))
    }
    @Test fun bitrateCaps(){
        assertEquals(2,budget79(2,2,false))
        assertEquals(1,budget79(3,2,false))
        assertEquals(0,budget79(4,2,true))
        assertEquals(0,budget79(2,0,false))
    }
    @Test fun distinctReceipts(){
        val line=Line79("home","Checking",false,recipients=setOf("a","b"),at=300L)
        assertTrue(line.at==300L)
        line.pending.remove("a");line.pending.remove("a")
        assertTrue(line.status().contains("1/2"))
        line.pending.remove("b")
        assertTrue(line.status().contains("Delivered"))
    }
    @Test fun memberPrivilegesDefaultOff(){
        val member=JSONObject().put("name","d").put("session","second")
        val p=seats79(JSONObject().put("members",JSONArray().put(member))).getValue("d")
        assertFalse(p.co || p.mic || p.cam || p.approved)
    }
}
