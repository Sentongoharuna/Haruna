package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class PhonePlus104Test{
    private val dialled=Event76("+256771111111",150000000L,73,2,"office","")
    @Test fun redialSkipsWithheldIncomingAndServiceCodes(){
        assertEquals(dialled,Numbers104.last(listOf(dialled.copy(number=""),dialled.copy(kind=1),dialled.copy(number="*150#"),dialled)))
        assertNull(Numbers104.last(listOf(dialled.copy(number="07123;999"))))
    }
    @Test fun historyFiltersAreIntersected(){
        assertTrue(Numbers104.matches(dialled,"office",1,dialled.at+86400000))
        assertFalse(Numbers104.matches(dialled,"work",1,dialled.at))
        assertFalse(Numbers104.matches(dialled,"office",1,dialled.at+86400001))
        assertTrue(Numbers104.matches(dialled,"",0,dialled.at+8000000000))
        assertTrue(Numbers104.summary(listOf(dialled,dialled.copy(kind=3,seconds=0))).contains("1 missed  ·  01:13"))
    }
    @Test fun topicsAreCaseInsensitiveAndExclusionsWin(){
        assertTrue(Instruments104.allowed("Kampala headlines","Entebbe, kampala","traffic"))
        assertFalse(Instruments104.allowed("Kampala Traffic","Entebbe, kampala","traffic, traffic jam"))
        assertFalse(Instruments104.allowed("World","local",""))
        assertTrue(Instruments104.allowed("Local","",""))
    }
    @Test fun themesDefaultToPrivate(){
        assertFalse(Skin104().names)
        assertFalse(Skin104().snippets)
        assertFalse(Skin104().news)
        assertEquals(0,Skin104().city)
    }
}
