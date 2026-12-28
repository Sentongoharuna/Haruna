package com.sentongoharuna.pulse

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class Atlas110Test {
    private val f=WorldFeeds103

    @Test fun aircraftPositionAndUnits(){
        val row=f.parse(f.AIR,"""{"states":[["id"," KEY ",null,100,101,33.1,0.25,600,false,50],["x",null,null,0,0,200,99]]}""").single()
        assertEquals(100000L,row.published)
        assertEquals(0.25,row.lat!!,0.0001)
        assertTrue(row.title.contains("KEY") && row.title.contains("600 m") && row.title.contains("180 km/h"))
    }
    @Test fun marineSentinels(){
        val row=f.parse(f.AIS,"""{"features":[{"geometry":{"coordinates":[24,60]},"properties":{"mmsi":123,"sog":102.3,"cog":360,"timestampExternal":12000}},{"geometry":{"coordinates":[24,91]},"properties":{}}]}""").single()
        assertEquals(12000L,row.published)
        assertTrue("123" in row.title && "kn" !in row.title && "360" !in row.title)
    }
    @Test fun timeAndSourceState(){
        val b=Bulletin103(f.ISS,emptyList(),10000,false)
        assertEquals(60000L,Atlas110.utc("1970-01-01T00:01"))
        assertEquals(0L,Atlas110.utc("2026-02-30T09:10"))
        assertEquals("Fetched",Atlas110.status(b,11000))
        assertEquals("Delayed",Atlas110.status(b,610001))
        assertEquals("Failed · cached",Atlas110.status(b.copy(failed=true),11000))
        assertEquals("Waiting",Atlas110.status(b.copy(at=0),11000))
        assertEquals("Check clock",Atlas110.status(b,9900))
    }
    @Test fun reportCheck(){
        val n=News103("Flood strikes Kampala suburb 3 injured",published=1000)
        val a=Bulletin103("A",listOf(n),2000,false)
        val b=a.copy(source="B",records=listOf(n.copy(title=n.title.replace("3","4"))))
        assertTrue(Atlas110.summary(n,a,listOf(a,b)).startsWith("Figures differ"))
        assertTrue(Atlas110.summary(n,a,listOf(a,b.copy(records=listOf(News103("Other city 8 injured"))))).startsWith("Single"))
        assertTrue(Atlas110.summary(n,a,listOf(a,a.copy(source="C"))).startsWith("Related"))
    }
    @Test fun orbitGeometry(){
        val o=Atlas110.Orbit(JSONObject("""{"EPOCH":"2026-01-10T12:00:00.000","NORAD_CAT_ID":25544,"MEAN_MOTION":15.55,"INCLINATION":51.63,"MEAN_ANOMALY":0,"ARG_OF_PERICENTER":0,"RA_OF_ASC_NODE":30}"""))
        val fix=o.position(o.epoch)
        assertEquals(0.0,fix.lat,0.0001)
        assertTrue(fix.lon in -180.0..180.0)
        assertEquals(o.epoch,o.pass(o.epoch,fix.lat to fix.lon)!!)
    }
    @Test fun receiptsRespectDirectionAndPeer(){
        val row=JSONObject().put("from","a").put("ack.b","read").put("ack.c","delivered")
        assertEquals("Read",Contact110.delivery(row,"a","b"))
        assertEquals("Delivered",Contact110.delivery(row,"a","c"))
        assertEquals("Unread",Contact110.delivery(row,"b","a"))
        assertEquals("Opened",Contact110.delivery(row.put("seen",true),"b","a"))
    }
}
