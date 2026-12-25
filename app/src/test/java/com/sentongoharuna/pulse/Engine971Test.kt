package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Engine971Test {
    @Test fun rotatedRasterKeepsResolution(){
        assertTrue(Engine971.matches(1280,720,720,1280))
        assertTrue(Engine971.matches(1280,720,1280,720))
        assertFalse(Engine971.matches(1280,720,720,1278))
        assertFalse(Engine971.matches(3840,2160,1920,1080))
        assertFalse(Engine971.matches(0,0,0,0))
    }
    @Test fun ratioDoesNotImplyEightK(){
        assertTrue(Engine971.gate(4032,3024,4080,3060))
        assertFalse(Engine971.gate(3840,2160,4080,3060))
        assertFalse(Engine971.gate(1280,960,0,0))
        assertFalse(Engine971.eight(7680,3240))
        assertTrue(Engine971.eight(4320,7680))
    }
    @Test fun neverInventRates(){
        assertEquals(listOf(24,30),Engine971.fixedRates(33333334L,listOf(24,30,50,60)))
        assertEquals(emptyList<Int>(),Engine971.fixedRates(0L,listOf(15,120)))
        assertEquals(listOf(25,50),Engine971.fixedRates(20000000L,listOf(25,50,60)))
    }
    @Test fun workload(){
        assertFalse(Engine971.pressure(0,Float.NaN,-1))
        assertTrue(Engine971.pressure(1,.9f,1))
        assertTrue(Engine971.pressure(1,Float.NaN,0))
        assertEquals(640,Engine971.width(1280,false,true))
        assertEquals(1280,Engine971.width(1280,false,false))
        assertEquals(640,Engine971.width(1280,true,false))
    }
    @Test fun storage(){
        assertEquals(0L,Engine971.minutes(200_000_000,80000000))
        assertEquals(1L,Engine971.minutes(940_000_000,80000000))
        assertEquals(340000000L,Engine971.guard(80000000))
    }
    @Test fun hardware(){
        assertNull(Engine971.recommend(false,false,true,true,true))
        assertEquals("HEVC",Engine971.recommend(true,true,false,false,true))
        assertEquals("AVC",Engine971.recommend(true,true,true,false,true))
        assertTrue(Engine971.speed(2160,60,true)>Engine971.speed(2160,25,true))
    }
    @Test fun independentMasks(){
        val subject=Layer943()
        subject["Shape"]=4;subject["vertices"]=3;subject["vx1"]=83;subject["Exposure"]=75;subject["Saturation"]=19
        subject.pin(100,20,20)
        val outer=subject.outside971()
        assertEquals(1,outer["Invert"]);assertEquals(0,outer["Saturation"])
        assertEquals(83,outer["vx1"]);assertEquals(subject.path,outer.path)
        outer.path.clear();outer["vx1"]=15
        assertEquals(1,subject.path.size);assertEquals(83,subject["vx1"])
        assertEquals(0,outer.outside971()["Invert"])
    }
}
