package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Signal104Test{
    private val wifi=Link104("Wi-Fi","Online",handle=1)
    @Test fun validationBeforeBilling(){
        assertEquals("ONLINE",wifi.light().first)
        assertEquals("METERED",wifi.copy(metered=true).light().first)
        assertEquals("SAVER",wifi.copy(saver=true,metered=true).light().first)
        for(status in listOf("Sign in","Offline","Unknown","Local only","Unverified")){
            assertEquals(status.uppercase(java.util.Locale.US),wifi.copy(status=status,metered=true).light(feed="SYNC").first)
        }
    }
    @Test fun statesHaveAccessibleLabels(){
        assertEquals("SAVED",wifi.light(feed="SAVED").first)
        assertEquals("RINGING",wifi.copy(status="Offline").light("RINGING").first)
        assertNotEquals(wifi.light().second,wifi.light(feed="ALERT").second)
        assertEquals("IN CALL",wifi.light("IN CALL").first)
    }
    @Test fun countersMeasureElapsedTime(){
        assertEquals(600L,Link104.rate(200L,1100L,1500L))
        assertEquals(0L,Link104.rate(200L,200L,1000L))
        assertNull(Link104.rate(-1L,80L,1000L))
        assertNull(Link104.rate(100L,80L,1000L))
        assertNull(Link104.rate(1L,10L,0L))
        assertNull(Link104.rate(1L,10L,6000L))
    }
    @Test fun missingMetricsStayUnknown(){
        assertEquals("Unavailable",wifi.down)
        assertEquals("Signal unavailable",wifi.signal)
        assertEquals("Unavailable",Link104.volume(-1L))
        assertEquals("0 B",Link104.volume(0L))
        assertEquals("24.0 Mbps",Link104.speed(24000))
        assertEquals("1.20 Gbps",Link104.speed(1200000))
        assertEquals("1.50 GB",Link104.volume(1500000000))
    }
}
