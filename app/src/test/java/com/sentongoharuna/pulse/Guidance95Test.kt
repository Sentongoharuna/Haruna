package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Guidance95Test {
    @Test fun batteryNeedsARealTrend(){
        assertNull(Guidance95.batteryMinutes(93,92,500000))
        assertNull(Guidance95.batteryMinutes(93,89,30000))
        assertNull(Guidance95.batteryMinutes(60,65,600000))
        assertEquals(120,Guidance95.batteryMinutes(63,60,360000))
    }
    @Test fun recordingEstimateKeepsAReserve(){
        assertNull(Guidance95.recordingMinutes(400000000,0))
        assertEquals(0L,Guidance95.recordingMinutes(100000000,4000000))
        assertEquals(10L,Guidance95.recordingMinutes(500000000,4000000))
    }
    @Test fun shutterAdviceUsesMeasuredFps(){
        assertNull(Guidance95.shutter(0.0,8000000))
        assertNull(Guidance95.shutter(25.0,20000000))
        assertTrue(Guidance95.shutter(30.0,10000000)!!.contains("108°"))
    }
    @Test fun heatWinsOverSetupTips(){
        assertNull(Guidance95.dangers(null,null,null))
        assertEquals("Phone hot",Guidance95.dangers(3,20000,5)?.title)
        assertEquals("Storage nearly full",Guidance95.dangers(1,20000,5)?.title)
        assertEquals(2,Guidance95.dangers(2,null,60)?.priority)
    }
    @Test fun corpusAndFallback(){
        val rows=Lessons95.rows
        assertEquals(29,rows.size)
        assertTrue(rows.all{it.size==5 && it.all(String::isNotBlank)})
        val model=Search95(rows.map{it.joinToString(" ")})
        assertEquals("Protect the bright window",rows[model.suggest("clipping blown window")!!][0])
        assertNull(model.suggest("zzzz"))
        assertNull(Search95(listOf("bright lights","bright lights")).suggest("bright lights"))
    }
    @Test fun oldLessonsRemainAvailable(){
        assertTrue(Coach87.count89()>=129)
        assertEquals("Fix a quiet phone",Coach87.suggestion("How can I get incoming calls?"))
        assertEquals("Manage a transfer",Coach87.suggestion("Pause a video upload"))
        assertEquals("Verify a chat",Coach87.suggestion("","Chat"))
        assertEquals("Boresha mwanga",Coach87.suggestion("mwanga"))
        assertNull(Coach87.suggestion("zzzzzzz"))
    }
}
