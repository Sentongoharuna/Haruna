package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Orbit107Test {
    @Test fun differentToolsHaveTheirOwnSymbols(){
        assertEquals(Mark107.entries.size, Mark107.entries.map{it.line}.distinct().size)
        assertEquals(Mark107.PHONE,Orbit107.deck[8])
        assertEquals(Mark107.CHAT,Orbit107.deck[1])
        assertEquals(Mark107.SAT,Orbit107.world[8])
        assertEquals(Mark107.STORM,Orbit107.world[5])
        assertEquals(13,Orbit107.world.size)
    }
    @Test fun offlineAndCallReasonsWinOverReportCounts(){
        val offline=Link104("No link","Offline")
        assertTrue(offline.explain(offline.light(feed="ALERT").first,12,"2 reports").contains("No link"))
        assertTrue(offline.explain(offline.light(call="RINGING").first,8).contains("Incoming"))
        val on=Link104("Wi-Fi","Online")
        assertTrue(on.explain(on.light(feed="SAVED").first,12).contains("refresh"))
        assertEquals("3/4 feeds",on.explain(on.light().first,12,"3/4 feeds"))
    }
    @Test fun reducedDataAndMeteredAreDifferent(){
        val limited=Link104("Mobile","Online",metered=true,saver=true)
        assertTrue(limited.explain(limited.light().first,11).contains("Saver"))
        assertTrue(limited.explain(limited.copy(saver=false).light().first,11).contains("charges"))
    }
}
