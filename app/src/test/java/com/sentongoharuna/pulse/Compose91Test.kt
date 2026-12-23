package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Compose91Test {
    @Test fun boundedDecode(){
        assertEquals(4,Compose91.sample(4000,3000,1700))
        assertEquals(1,Compose91.sample(300,550,960))
        assertTrue(runCatching{Compose91.sample(0,400,960)}.isFailure)
        assertTrue(runCatching{Compose91.sample(5000000,1,960)}.isFailure)
    }
    @Test fun publicPoll(){
        assertEquals(listOf("Pick","Yes","No"),Compose91.options(" Pick | Yes | No"))
        for(s in listOf("Only","A|B","A||B","A|yes|Yes","A|1|2|3|4|5|6|7"))assertTrue(Compose91.options(s).isEmpty())
    }
    @Test fun swipeDirection(){
        assertTrue(Compose91.swipe(88f,-4f,64))
        assertFalse(Compose91.swipe(-88f,4f,64))
        assertFalse(Compose91.swipe(69f,68f,64))
    }
    @Test fun groupOnlyExactNumbers(){
        assertEquals("+256700123456",Compose91.phoneKey("+256 (700) 123-456"))
        assertNotEquals(Compose91.phoneKey("0700123456"),Compose91.phoneKey("+256700123456"))
        assertTrue(Compose91.phoneKey("112").isEmpty())
        assertTrue(Compose91.phoneKey("0700123456,55").isEmpty())
    }
}
