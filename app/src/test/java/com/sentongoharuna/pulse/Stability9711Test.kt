package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToLong

class Stability9711Test {
    private fun take(seconds:Int,hz:Double,omit:Int=-1):Timeline9711{
        val scan=Timeline9711(hz)
        for(i in 0 until (seconds*hz).roundToLong().toInt()){
            if(i!=omit)scan.add((i*1e6/hz).roundToLong())
        }
        scan.finish()
        return scan
    }
    @Test fun supportsHourLongCadence(){
        for(n in listOf(24,30,60)){
            val hz=Film961.rate(n,true)
            val t=take(3600,hz)
            assertTrue(t.clean(3600))
            assertEquals(hz,t.measured,.00001)
        }
    }
    @Test fun lossAfterOldSampleLimit(){
        val t=take(1800,60.0,80000)
        assertEquals(1L,t.omitted)
        assertEquals(1,t.gaps)
        assertFalse(t.clean(1800))
    }
    @Test fun shortenedRecordingIsIncomplete(){
        assertFalse(take(118,30.0).clean(120))
        assertFalse(take(30,30.0).clean(1800))
    }
    @Test fun handlesPresentationOrder(){
        val t=Timeline9711(25.0)
        for(i in 0 until 750 step 3)for(index in listOf(i,i+2,i+1))t.add(index*40000L)
        t.finish()
        assertTrue(t.clean(30))
        assertEquals(0L,t.omitted)
    }
    @Test fun lateAndDuplicateSamplesFail(){
        val t=Timeline9711(25.0)
        repeat(750){t.add(it*40000L)}
        t.add(0)
        t.add(749*40000L)
        t.finish()
        assertFalse(t.sorted);assertFalse(t.clean(30));assertEquals(1,t.repeats)
    }
    @Test fun roundedRatesAreNotCertified(){
        for(n in listOf(24,30,60)){
            val t=Timeline9711(Film961.rate(n,true))
            repeat(120*n){t.add((it*1e6/n).roundToLong())}
            t.finish()
            assertFalse(t.clean(120))
        }
    }
    @Test fun estimatesNeedMeasurements(){
        assertNull(Stability9711.trend(Float.NaN,.90f,40))
        assertNull(Stability9711.trend(.67f,.45f,30))
        assertNull(Stability9711.trend(.60f,.75f,5))
        assertEquals(60,Stability9711.trend(.50f,.75f,60))
        assertEquals(120,Stability9711.trend(.25f,.50f,60))
    }
    @Test fun budgets(){
        assertTrue(Stability9711.rate(40000000,100000000)>100000000)
        assertEquals(40000000L,Stability9711.rate(40000000,0))
        assertTrue(Stability9711.planned(3600,320)>172_000_000_000L)
        assertFalse(Stability9711.rollingTest(-1))
        assertTrue(Stability9711.rollingTest(3600))
        assertFalse(Stability9711.rollingTest(999))
    }
}
