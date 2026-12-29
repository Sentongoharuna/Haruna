package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Rush125Test {
    @Test fun modes(){
        assertEquals(120000L,RushClock125.start(1,20).left)
        assertEquals(180000L,RushClock125.start(1,28).left)
        assertEquals(270000L,RushClock125.start(2,28).left)
        assertEquals(90000L,RushClock125.start(3,20).left)
        assertFalse(RushClock125.start(0,20).toggle(100L,1L).running)
    }
    @Test fun pauseResume(){
        val t=RushClock125.start(1,20).toggle(200,2).toggle(15200,2)
        assertFalse(t.running)
        assertEquals(105000L,t.at(25000,2).left)
        assertEquals(104000L,t.toggle(30000,2).at(31000,2).left)
    }
    @Test fun expiryAndBoot(){
        val t=RushClock125.start(3,20).toggle(101,1)
        assertFalse(t.at(2,1).running)
        assertFalse(t.at(200,2).running)
        assertTrue(t.at(90101,1).expired)
        assertFalse(t.toggle(90102,1).running)
    }
    @Test fun arrows(){
        assertEquals(34,RushClock125.neighbor(26,73))
        for(cell in 0..63){
            val neighbors=(71..74).map{RushClock125.neighbor(cell,it)}.filter{it>=0}.sorted()
            assertEquals((0..63).filter{Orchard124.adjacent(cell,it)},neighbors)
        }
        assertEquals(-1,RushClock125.neighbor(-1,71))
    }
}
