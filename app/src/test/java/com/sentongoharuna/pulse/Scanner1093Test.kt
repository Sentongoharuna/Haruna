package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Scanner1093Test {
    @Test fun portableMarksRoundTrip(){
        val sample=ByteArray(8192){it.toByte()}
        val pass="sample for transfer only".toCharArray()
        val blob=SigningStore1093.portable(sample,pass,true)
        assertFalse(blob.contentEquals(sample))
        assertArrayEquals(sample,SigningStore1093.portable(blob,pass,false))
        assertTrue(runCatching{SigningStore1093.portable(blob,"wrong test password".toCharArray(),false)}.isFailure)
    }
    @Test fun rejectIncompleteFilesAndShortPasswords(){
        assertTrue(runCatching{SigningStore1093.portable(byteArrayOf(0),"short".toCharArray(),true)}.isFailure)
        assertTrue(runCatching{SigningStore1093.portable(ByteArray(6),"backup password".toCharArray(),false)}.isFailure)
    }
}
