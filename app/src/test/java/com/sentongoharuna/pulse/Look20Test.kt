package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Look20Test {
    @Test fun oldAndCurrentRings(){
        val old=CardPaint17.decode("0,24,3,68,1,1")
        assertEquals(CardPaint17(rim=3),old)
        for(i in 0..100){
            val p=CardPaint17(line=i,radius=100-i,pressed=-16777216+i)
            assertEquals(p,CardPaint17.decode(p.encode()))
        }
    }
    @Test fun malformedRings(){
        for(s in listOf("101,0,0","1,-2,0","1,2,1","0,1,-16777217","0,2,3,4"))
            assertNull(CardPaint17.decode("0,24,3,68,1,1,"+s))
    }
    @Test fun stableControlNames(){
        val k=Look20.token("choice/example/one")
        assertEquals(65,k.length)
        assertEquals(k,Look20.token(k))
        assertNotEquals(k,Look20.token("choice/example/two"))
        assertFalse(k.contains("example"))
    }
    @Test fun selectingDefaultPreservesSavedLook(){
        val raw=GlassMix16(steady=false,shade=78,clear=13,accent=-63245)
        val look=Look20(raw,true,1,true,false,emptyMap())
        assertEquals(GlassMix16(),look.active)
        assertEquals(raw,look.copy(steady=false).active)
    }
}
