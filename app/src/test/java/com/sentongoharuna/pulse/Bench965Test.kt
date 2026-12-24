package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Bench965Test {
    @Test fun safeInput(){
        assertEquals("SDR · BT.709",Bench965.tagged("bt709","bt709","bt709","tv",false))
        assertNull(Bench965.tagged("bt709","bt709","bt709","unknown",false))
        assertNull(Bench965.tagged("bt2020nc","bt2020","unknown","tv",false))
        assertNull(Bench965.tagged("bt2020nc","bt2020","arib-std-b67","tv",false))
        assertNotNull(Bench965.tagged("bt2020nc","bt2020","arib-std-b67","tv",true))
        assertNull(Bench965.tagged("bt2020nc","bt2020","smpte2084","tv",true))
    }
    @Test fun timing(){
        for(hz in listOf(24,30,60)){
            val rate=Film961.rate(hz,true)
            val pts=(0..(hz*30)).map{(it*1e6/rate).toLong()}
            val report=Bench965.cadence(pts.reversed(),rate,false)
            assertTrue(report.contains("~0 missing"))
            assertTrue(Bench965.cadence(pts.drop(1)+pts.last(),rate,true).contains("1 repeats"))
            assertTrue(Bench965.cadence(pts-pts[5],rate,true).contains("~1 missing"))
        }
    }
    @Test fun verdict(){
        val state="Requested rate measured"
        fun read(gaps:Int=0,sensor:Double=30.0,len:Double=31.0,sync:String="Silent")=
            Bench965.verdict(len,state,state,30.0,sensor,gaps,false,sync,false)
        assertTrue(read().contains("Silent"))
        assertTrue(read(1).contains("gaps"))
        assertTrue(read(sensor=29.97).contains("difference"))
        assertTrue(read(len=10.0).contains("Short"))
        assertTrue(read(sync="Audio start · check sync").contains("Check audio"))
    }
    @Test fun economy(){
        assertTrue(Bench965.economy(true,2,85))
        assertTrue(Bench965.economy(true,1,20))
        assertFalse(Bench965.economy(true,1,-1))
        assertFalse(Bench965.economy(false,2,12))
    }
    @Test fun rgb(){
        assertEquals("Mean absolute difference   /   8-bit RGB\nR 127.50    G 0.00    B 1.00",
            Bench965.delta(intArrayOf(0xff0000,2),intArrayOf(0,0)))
    }
    @Test fun verify(){
        val source=ByteArray(262147){it.toByte()}
        val key=Bench965.fingerprint(source.inputStream())
        assertArrayEquals(key,Bench965.fingerprint(source.inputStream()))
        source[200000]=0
        assertFalse(key.contentEquals(Bench965.fingerprint(source.inputStream())))
    }
}
