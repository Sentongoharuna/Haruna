package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class CallPolicy91Test {
    @Test fun expiryAndCancellation(){
        fun live(active:String?,until:Long=2,alerts:Boolean=true)=CallPolicy91.current("a",active,"caller",until,1,alerts)
        assertTrue(live("a"))
        assertFalse(live("b"))
        assertFalse(live(null))
        assertFalse(live("a",1))
        assertFalse(live("a",2,false))
        assertFalse(CallPolicy91.current("","","caller",3,1,true))
        assertFalse(CallPolicy91.current("a","a","",3,1,true))
    }
    @Test fun lockPrivacy(){
        assertTrue(CallPolicy91.hide(true,false))
        assertFalse(CallPolicy91.hide(true,true))
        assertFalse(CallPolicy91.hide(false,false))
    }
    @Test fun quality(){
        assertEquals("Measuring",CallPolicy91.grade(.1,null,.0))
        assertEquals("Measuring",CallPolicy91.grade(-1.0,.0,.0))
        assertEquals("Good",CallPolicy91.grade(.08,.001,.01))
        assertEquals("Fair",CallPolicy91.grade(.08,.01,.04))
        assertEquals("Poor",CallPolicy91.grade(.08,.0,.09))
        assertEquals("Poor",CallPolicy91.grade(.08,.08,null))
    }
}
