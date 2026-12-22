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
}
