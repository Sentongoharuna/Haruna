package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class FieldMath9732Test{
    @Test fun lumaEndpoints(){
        assertEquals(255,FieldLevels9732.luma(-1))
        assertEquals(0,FieldLevels9732.luma(0))
        assertEquals(128,FieldLevels9732.luma(0x808080))
        assertEquals(54,FieldLevels9732.luma(0xff0000))
    }
    @Test fun exposureStatistics(){
        val data=FieldLevels9732()
        for(i in 0..255)data.add(i*0x010101)
        assertEquals(127.5,data.mean(),.001)
        assertEquals(127,data.percentile(.50));assertEquals(243,data.percentile(.95))
        assertEquals(25.0,data.percent(0..63),.001)
        assertTrue(data.rgb.all{it.sum()==256})
    }
    @Test fun displayMasks(){
        assertEquals(0,FieldLevels9732.mask(235,1,8,240))
        assertNotEquals(0,FieldLevels9732.mask(240,1,8,240))
        assertNotEquals(0,FieldLevels9732.mask(8,2,8,240))
        assertEquals(0,FieldLevels9732.mask(12,2,8,240))
        assertNotEquals(FieldLevels9732.mask(20,3,8,240),FieldLevels9732.mask(200,3,8,240))
    }
    @Test fun avoidInventedSilence(){
        val s=SoundLog9732()
        s.add(null,0);s.add(Double.NaN,10);s.add(-1.0,20)
        assertEquals(0,s.samples);assertEquals(-100,s.latest)
        assertEquals(-1L,s.firstRisk)
    }
    @Test fun quietSegmentsIgnoreHoles(){
        val s=SoundLog9732()
        listOf(0L,500,1200,4500,5100).forEach{s.add(0.0,it)}
        assertEquals(1200L,s.longest)
        s.add(null,5400);s.add(.001,6100);s.add(1.0,6500);s.add(.9,7100)
        assertEquals(6500L,s.firstRisk);assertEquals(0,s.ceiling)
        assertEquals(2,s.loud);assertEquals(6,s.quiet)
    }
    @Test fun rollingWindow(){
        val s=SoundLog9732()
        repeat(120){s.add(.1,it*200L)}
        s.add(.01,24000)
        assertEquals(72,s.series().size);assertEquals(-20,s.series().first())
        assertEquals(-40,s.series().last())
    }
    @Test fun customThresholds(){
        val s=SoundLog9732();s.floor=-25;s.risk=-10
        s.add(.05,100);s.add(.5,500)
        assertEquals(1,s.quiet);assertEquals(1,s.loud);assertEquals(-6,s.ceiling)
    }
    @Test fun shotTimerAndEndOfList(){
        assertEquals("01:42",FieldMath9732.clock(102042))
        assertEquals(-2800L,FieldMath9732.remaining(4,6800))
        assertEquals(2,FieldMath9732.next(3,1));assertEquals(2,FieldMath9732.next(3,2))
    }
    @Test fun guideAnchorsStayInside(){
        assertEquals(25f,FieldMath9732.shift(100f,25),0f)
        assertEquals(0f,FieldMath9732.shift(-30f,120),0f)
        assertEquals(50f,FieldMath9732.shift(50f,130),0f)
    }
}
