package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*
import android.app.Notification
import android.app.usage.UsageEvents.Event

class Sources1078Test {
    @Test fun inventory(){
        val all=1..41
        assertEquals(41,all.map{Audit1078.line(it)}.filter{it.isNotBlank()}.distinct().size)
        assertEquals(listOf(15,16,17,18,30,31,33,36,37,40),all.filter{Device1078.sources(it).isNotEmpty()})
        assertEquals(20,all.flatMap{n->Device1078.sources(n).map{n to it.key}}.distinct().size)
    }
    @Test fun overnight(){
        val day=Device1078.ActivityDay(100)
        day.accept(50,Event.SCREEN_INTERACTIVE)
        day.accept(130,Event.SCREEN_NON_INTERACTIVE)
        day.accept(150,Event.SCREEN_INTERACTIVE)
        day.accept(152,Event.KEYGUARD_HIDDEN)
        assertEquals(50L,day.total(170))
        assertEquals(1,day.wakes)
        assertEquals(1,day.unlocks)
    }
    @Test fun notificationFilter(){
        assertTrue(Device1078.eligible(0,0,false))
        assertFalse(Device1078.eligible(Notification.FLAG_GROUP_SUMMARY,0,false))
        assertFalse(Device1078.eligible(0,Notification.VISIBILITY_SECRET,false))
        assertFalse(Device1078.eligible(0,0,true))
    }
}
