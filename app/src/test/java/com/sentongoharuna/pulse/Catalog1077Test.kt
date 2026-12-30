package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Catalog1077Test {
    @Test fun allDirectChoicesRoundTripAndOnlyAffectOneSetting(){
        val base=Format108()
        assertEquals(7,Choice1077.options.size)
        for((k,items) in Choice1077.options){
            val forms=items.indices.map{requireNotNull(Choice1077.change(base,k,it))}
            assertEquals(items.size,forms.distinct().size)
            for(f in forms){
                assertEquals(f,Format108.decode(f.encode()))
                assertTrue(f.encode().zip(base.encode()).count{it.first!=it.second}<=1)
            }
            assertNull(Choice1077.change(base,k,-1))
            assertNull(Choice1077.change(base,k,items.size))
        }
        assertNull(Choice1077.change(base,"not-an-option",0))
    }
    @Test fun neverLaunchFromAnExpiredStudy(){
        val card=Catalog1077.Card("actions1074.row0","Inbox","Chat86Activity","")
        val pages=mapOf("row0" to Page108.Section("Inbox","","","",null))
        assertEquals("row0",Catalog1077.route(card,pages))
        assertEquals(Pages1072.STATUS,Catalog1077.route(card,emptyMap()))
    }
    @Test fun forecastsAreRelativeToTheProviderSnapshot(){
        val card=Catalog1077.Card("forecast1072+1","Second hour","","")
        val pages=listOf("forecast1072123","forecast1072456").associateWith{Page108.Section(it,"","","",null)}
        assertEquals("forecast1072456",Catalog1077.route(card,pages))
        assertEquals("personal",Catalog1077.route(card,emptyMap()))
    }
    @Test fun dependenciesAreOrderedAndRespectTheVisibleSnapshot(){
        val card=Catalog1077.Card("focus.0","Conversation","","conversation1072* thread0 row0")
        assertEquals(listOf("row0"),card.matches(setOf("shield","row0")))
        assertEquals(listOf("conversation10720","thread0","row0"),card.matches(setOf("row0","conversation10720","thread0")))
    }
}
