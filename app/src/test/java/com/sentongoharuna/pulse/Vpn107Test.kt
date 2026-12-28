package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Vpn107Test {
    @Test fun greenRequiresRecentHandshake(){
        assertEquals("Awaiting peer",Vpn107.status(0,1))
        assertEquals("Connected",Vpn107.status(1000,181000))
        assertEquals("Check peer",Vpn107.status(1000,181001))
        assertEquals("Check peer",Vpn107.status(1001,1000))
    }
    @Test fun limitsImportSize(){
        val b=ByteArray(131072)
        assertArrayEquals(b,Profile107.read(b.inputStream()))
        assertTrue(runCatching{Profile107.read((b+1.toByte()).inputStream())}.isFailure)
    }
}
