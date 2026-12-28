package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Phone104Test {
    private val amy=Person76(1,"Amy Lee","0771234567")
    private val bob=Person76(2,"Bob Hill","0776543210")
    @Test fun exactNumberWins(){
        val partial=Person76(3,"Other","07712345678")
        assertEquals(amy,rank104(listOf(partial,amy),amy.phone,emptyMap()).first())
    }
    @Test fun aliasesAndInitials(){
        val book=listOf(amy,bob)
        assertEquals(bob,rank104(book,"883",mapOf(bob.key to "Studio")).first())
        assertEquals(amy,rank104(book,"25",emptyMap()).first())
        assertEquals(amy,rank104(book,"533",emptyMap()).first())
    }
    @Test fun emptyMatchAndDefaults(){
        assertTrue(rank104(emptyList(),"2",emptyMap()).isEmpty())
        assertFalse(Skin104().names)
        assertFalse(Skin104().snippets)
        assertEquals(7,Skin104().stack.toSet().size)
    }
}
