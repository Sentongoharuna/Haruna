package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Catalog1077Test {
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
