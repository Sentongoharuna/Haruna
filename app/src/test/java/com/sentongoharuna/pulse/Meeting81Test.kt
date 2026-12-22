package com.sentongoharuna.pulse
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class Meeting81Test {
    @Test fun isolatedBadReadingsDoNotStopVideo(){
        val guard=LinkGuard81()
        repeat(4){
            repeat(5){assertFalse(guard.sample(.7,0.0,-1.0))}
            assertFalse(guard.sample(.02,0.0,-1.0))
        }
        repeat(5){assertFalse(guard.sample(.1,.01,90000.0))}
        assertTrue(guard.sample(.1,.01,90000.0))
    }
    @Test fun highLossAndDelayTriggerFallback(){
        for(v in listOf(.8 to .0,.01 to .2)){
            val g=LinkGuard81()
            repeat(5){assertFalse(g.sample(v.first,v.second,-1.0))}
            assertTrue(g.sample(v.first,v.second,-1.0))
        }
    }
    @Test fun recoveryRequiresSustainedGoodReadings(){
        val tracker=Recovery82()
        repeat(15){assertFalse(tracker.next(true))}
        assertFalse(tracker.next(false))
        repeat(15){assertFalse(tracker.next(true))}
        assertTrue(tracker.next(true))
    }
    @Test fun readableTotals(){
        assertEquals("01:02:03",Reports81.duration(3723000))
        assertEquals("2.50 MB",Reports81.size(2500000))
        assertEquals("Unavailable",Reports81.size(-1))
    }
    @Test fun adjacentMeetingsAreAllowed(){
        val busy=listOf(10L*Slots83.hour to 11L*Slots83.hour)
        assertFalse(Slots83.clashes(9L*Slots83.hour,busy))
        assertTrue(Slots83.clashes(10L*Slots83.hour,busy))
        val options=Slots83.alternatives(10L*Slots83.hour,java.util.TimeZone.getTimeZone("UTC"),busy)
        assertEquals(11L*Slots83.hour,options.first())
        assertEquals(4,options.size)
    }
    @Test fun followUpsStopAfterTheSeventhDay(){
        val due=100L*Slots83.hour
        assertEquals(due-Slots83.hour,Follow83.nextTime(due,0))
        assertEquals(due,Follow83.nextTime(due,due-Slots83.hour))
        assertEquals(due+24L*Slots83.hour,Follow83.nextTime(due,due))
        assertEquals(Long.MAX_VALUE,Follow83.nextTime(due,due+7*24L*Slots83.hour))
    }
}
