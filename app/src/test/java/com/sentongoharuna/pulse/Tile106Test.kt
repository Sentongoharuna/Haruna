package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class Tile106Test {
    @Test fun timerBounds(){
        val timer=TilePrefs106(start=100,end=220)
        assertEquals(0,timer.progress(99));assertEquals(50,timer.progress(160))
        assertEquals(100,timer.progress(229));assertEquals(0L,timer.remaining(222))
        assertEquals(1L,timer.remaining(219))
        assertEquals(0,TilePrefs106().progress(500))
    }
    @Test fun breakpoints(){
        assertTrue(TileSize106(135,80).compact)
        assertFalse(TileSize106(180,420).month)
        assertTrue(TileSize106(240,150).chart)
        assertFalse(TileSize106(240,150).controls)
        assertTrue(TileSize106(280,320).month)
        assertFalse(TileSize106(280,320,2).month)
        assertFalse(TileSize106(320,320,1).controls)
    }
    @Test fun weekAcrossYear(){
        val today=GregorianCalendar(2025,0,1,14,35)
        val mon=Calendar106Model.anchor(today,false,true,0)
        assertEquals(2024,mon.get(Calendar.YEAR))
        assertEquals(30,mon.get(Calendar.DAY_OF_MONTH))
        assertEquals(29,Calendar106Model.anchor(today,false,false,0).get(Calendar.DAY_OF_MONTH))
        assertEquals(14,today.get(Calendar.HOUR_OF_DAY))
        assertFalse(Calendar106Model.same(today,GregorianCalendar(2024,0,1)))
    }
    @Test fun leapAndShortMonths(){
        val march=GregorianCalendar(2024,2,31)
        val feb=Calendar106Model.anchor(march,true,false,-1)
        assertEquals(1,feb.get(Calendar.DAY_OF_MONTH))
        assertEquals(29,feb.getActualMaximum(Calendar.DAY_OF_MONTH))
        assertEquals(4,Calendar106Model.index(feb,false))
        assertEquals(120,TilePrefs106(offset=120).move(1,true).offset)
    }
    @Test fun daylightSavings(){
        val sunday=GregorianCalendar(TimeZone.getTimeZone("America/New_York")).apply{set(2025,2,9,14,0)}
        val next=Calendar106Model.anchor(sunday,false,false,1)
        assertEquals(16,next.get(Calendar.DATE));assertEquals(0,next.get(Calendar.HOUR_OF_DAY))
    }
}
