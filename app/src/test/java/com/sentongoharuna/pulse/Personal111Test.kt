package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.util.Calendar

class Personal111Test {
    @Test fun skipFailedAndOld(){
        assertNull(Servers111.score(1000,820,960,100))
        assertNull(Servers111.score(100000000,120,0,20))
        assertNull(Servers111.score(100,120,0,20))
        assertNull(Servers111.score(500,0,0,20))
    }
    @Test fun preferFasterRecent(){
        assertTrue(Servers111.score(2000,1000,0,100)!!<Servers111.score(2000,1000,0,400)!!)
    }
    @Test fun duration(){
        assertEquals("25:04:05",Servers111.clock((25*3600+245)*1000L))
    }
    private fun time(d:Int)=Calendar.getInstance().apply{clear();set(2026,Calendar.JANUARY,d,14,15)}.timeInMillis
    @Test fun missedDaily(){
        assertEquals(time(13) to time(14),Journal111.next(time(1),time(2),time(13),1))
    }
    @Test fun missedWeekly(){
        assertEquals(time(9) to time(16),Journal111.next(time(1),time(2),time(10),2))
    }
    @Test fun onceOnly(){
        assertEquals(time(1) to time(2),Journal111.next(time(1),time(2),time(15),0))
        assertEquals(0L to 0L,Journal111.next(0,0,time(15),1))
    }
    @Test fun monthly(){
        val after=Journal111.next(time(1),time(2),time(3),3)
        assertEquals(time(2) to time(33),after)
    }
    @Test fun weatherCodes(){
        assertEquals("Thunderstorm",Sky111.condition(95))
        assertEquals("Clear",Sky111.condition(0))
        assertEquals("—",Sky111.value(Double.NaN,"km"))
        assertEquals("24°C",Sky111.value(23.6,"°C"))
    }
    @Test fun weatherClock(){
        val h=JSONObject("""{"time":[3600,7200,10800]}""")
        assertEquals(0,Sky111.hour(h,7199999L))
        assertEquals(1,Sky111.hour(h,7200000L))
        assertEquals(-1,Sky111.hour(h,14400000L))
    }
    @Test fun calendarNavigation(){
        val p=TilePrefs106(monday=false,counts=true,view111=1,repeat111=2,photo111=true)
        assertEquals(p,p.move(1,false).move(-1,false))
    }
}
