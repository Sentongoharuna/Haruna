package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.util.*

class Details112Test {
    @Test fun weekendIgnoresFirstColumn(){
        assertEquals(listOf(Calendar.SUNDAY,Calendar.SATURDAY),(1..7).filter{Calendar112.weekend(it)})
    }
    @Test fun dateWheelSurvivesDst(){
        val a=Calendar.getInstance(TimeZone.getTimeZone("America/New_York"))
        a.set(2026,2,7,12,0)
        val b=(a.clone() as Calendar).apply{add(Calendar.DATE,2)}
        assertEquals(2,Calendar112.offset(a,b))
        assertEquals(-2,Calendar112.offset(b,a))
    }
    @Test fun monthToDayToWeek(){
        val d=Calendar112.cycle(TilePrefs106(offset=3),true)
        assertEquals(1,d.view111)
        assertEquals(0,d.offset)
        assertEquals(2,Calendar112.cycle(d,true).view111)
    }
    @Test fun explicitClocksOverrideSystem(){
        assertEquals("h:mm:ss a",Clock112.pattern(1,true))
        assertEquals("HH:mm:ss",Clock112.pattern(2,false))
        for(system in listOf(true,false))assertEquals(Clock112.pattern(if(system)2 else 1,system),Clock112.pattern(0,system))
    }
    @Test fun pauseResumeKeepsProgress(){
        val running=TilePrefs106().timer("start15",10000L)
        val paused=running.timer("pause",70000L)
        assertEquals(840000L,paused.pause112)
        val resumed=paused.timer("resume",800000L)
        assertEquals(840000L,resumed.remaining(800000L))
        assertEquals(running.progress(70000L),resumed.progress(800000L))
        assertEquals(0L,resumed.timer("cancel",801000L).end)
    }
    @Test fun quickStartLeavesCustomTimerAlone(){
        val saved=TilePrefs106(start=4,end=444444,repeat111=2)
        for(op in listOf("pause","resume","start15","cancel"))assertEquals(saved,saved.timer(op,555))
    }
}
