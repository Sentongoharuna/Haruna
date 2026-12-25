package com.sentongoharuna.pulse

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class Safety9712Test{
    @Test fun safetyReserves(){
        assertNull(Safety9712.reason(false,2,400000000L))
        assertEquals("Storage reserve", Safety9712.reason(false,2,400000000L,220000000))
        assertEquals("Storage reserve", Safety9712.reason(false,0,0))
        assertNull(Safety9712.reason(false,-1,null))
        assertNull(Safety9712.reason(false,-1,-1))
        assertEquals("Thermal protection",Safety9712.reason(false,3,null))
        assertEquals("Call interruption",Safety9712.reason(true,3,null))
    }
    @Test fun startupAndMidTakeFreeze(){
        assertFalse(Safety9712.progressExpired(13000,3000,0))
        assertTrue(Safety9712.progressExpired(13001,3000,0))
        assertFalse(Safety9712.progressExpired(18000,3000,14000))
        assertTrue(Safety9712.progressExpired(24001,3000,14000))
    }
    @Test fun monitorSizeStaysWithinBounds(){
        for((w,h) in listOf(1920 to 1080, 1080 to 1920, 1768 to 2208, 620 to 410)){
            val (x,y)=Safety9712.monitor(w,h,true)
            assertTrue(x<=minOf(640,w)&&y<=minOf(640,h))
            assertEquals(w.toDouble()/h,x.toDouble()/y,.004)
            assertEquals(w to h,Safety9712.monitor(w,h,false))
        }
    }
    @Test fun copyCannotReplaceEvidence(){
        val old=JSONObject().put("test965",true).put("build971","x").put("created",3)
            .put("codec","HEVC").put("fileFps",60).put("verdict966","Rate measured for this take")
        val copy=Safety9712.asCopy(old,"take.mp4",42)
        assertFalse(Safety9712.eligible(copy))
        assertEquals(42L,copy.getLong("created"))
        assertFalse(copy.getBoolean("test965"))
        for(key in listOf("build971","fileFps","verdict966"))assertFalse(copy.has(key))
        assertTrue(old.getBoolean("test965"))
        assertEquals("HEVC",copy.getString("codec"))
    }
    @Test fun interruptionSurvivesInspection(){
        val take=JSONObject().put("state","pending")
        assertTrue(Safety9712.interrupted(take))
        take.put("state","inspected")
        assertFalse(Safety9712.interrupted(take))
        take.put("captureInterrupted9712",true)
        assertTrue(Safety9712.interrupted(take))
        assertFalse(Safety9712.eligible(take))
    }
    @Test fun warmTakeCanContinueWithoutACertification(){
        for(level in 3..6){
            val j=JSONObject().put("heatPeak",level)
            assertTrue(Safety9712.canContinue(j))
            assertFalse(Safety9712.eligible(j))
            assertFalse(Safety9712.canContinue(j.put("stalled",true)))
        }
    }
    @Test fun noPassForIncompleteEvidence(){
        assertTrue(Safety9712.eligible(JSONObject().put("audio",true).put("fileAudio",true)))
        for(key in listOf("audio","stalled","captureInterrupted9712"))
            assertFalse(Safety9712.eligible(JSONObject().put(key,true)))
        for(key in listOf("lostBuffers9712","captureFailures9712","heatPeak"))
            assertFalse(Safety9712.eligible(JSONObject().put(key,3)))
    }
}
