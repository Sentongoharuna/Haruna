package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Rules76Test{
    @Test fun keyboard(){
        assertEquals("264625286",Rules76.t9("Ámina Kato"))
        val p=Person76(5,"Amina Kato","+256 700 000 000","Kivu")
        assertTrue(Rules76.match(p,"26462"))
        assertTrue(Rules76.match(p,"0700"))
        assertTrue(Rules76.match(p,"kivu"))
        assertFalse(Rules76.match(p,"978987"))
    }
    @Test fun paste(){
        assertEquals(listOf("+256700000000","0711000011"),Rules76.paste("Try +256 700 000 000 or (0711) 000 011."))
        assertEquals(emptyList<String>(),Rules76.paste("Order 3021"))
    }
    @Test fun hours(){
        assertFalse(Rules76.within(1,13,9,17,false))
        assertTrue(Rules76.within(7,11,9,17,true))
        assertTrue(Rules76.within(4,2,22,7,false))
        assertFalse(Rules76.within(5,17,8,17,true))
    }
    @Test fun routes(){
        assertEquals("A",Rules76.route("A","B","C","+44123456"))
        assertEquals("B",Rules76.route("","B","C","+256700000000"))
        assertEquals("C",Rules76.route("","B","C","+44123456"))
    }
    @Test fun safety(){
        assertEquals("+256700000000;1",Rules76.dial("+256 700 000 000","1",true))
        assertEquals("0700000000,2",Rules76.dial("0700000000","2",false))
        assertNull(Rules76.dial("112","333",false))
        assertNull(Rules76.dial("0700000000","3;",true))
        assertNull(Rules76.dial("07+00","",true))
        assertEquals("02:09",Rules76.clock(129999))
    }
}
