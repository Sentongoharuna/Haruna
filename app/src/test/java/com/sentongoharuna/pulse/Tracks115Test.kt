package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Tracks115Test {
    @Test fun observedCourseSurvivesCache(){
        val entry=WorldFeeds103.parse(WorldFeeds103.AIR,"""{"states":[["id","TST",null,200,202,34,0,700,false,55,271.75]]}""").single()
        assertEquals(271.75,News103.from(entry.json()).course!!,.001)
        assertNull(News103.from(entry.copy(course=null).json()).course)
        assertNull(Tracks115.bearing(360.0))
        assertNull(Tracks115.bearing(-1.0))
        assertNull(Tracks115.bearing(Double.NaN))
        assertEquals(0.0,Tracks115.bearing(0.0)!!,0.0)
    }
    @Test fun seaCourse(){
        val entry=WorldFeeds103.parse(WorldFeeds103.AIS,"""{"features":[{"geometry":{"coordinates":[24.95,60.1]},"properties":{"mmsi":123,"cog":161.0}}]}""").single()
        assertEquals(161.0,entry.course!!,0.0)
        assertEquals(0.0,Tracks115.sea.xy(entry)!!.second,0.0)
    }
    @Test fun projection(){
        val n=News103("T",lat=1.0,lon=36.0)
        val pos=Tracks115.air.xy(n)!!
        assertEquals(.111195,pos.first,.000001)
        assertEquals(-.111195,pos.second,.000001)
        assertNull(Tracks115.air.xy(n.copy(lat=null)))
        assertNull(Tracks115.air.xy(n.copy(lon=Double.NaN)))
    }
    @Test fun watchExpiry(){
        assertTrue(Tracks115.isWatching(600100,100))
        assertFalse(Tracks115.isWatching(600100,600100))
        assertFalse(Tracks115.isWatching(600100,0))
        assertEquals("Time unknown",Tracks115.clock(null,0L))
        assertEquals("12 min",Tracks115.clock(News103("x",published=1000),721000))
    }
}
