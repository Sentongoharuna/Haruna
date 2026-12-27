package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Frame1031Test {
    @Test fun safeAcrossSizes(){
        for(d in 0..3)for(hand in listOf(true,false))for(reach in listOf(true,false))
        for(w in listOf(280,360,412,580,670,884,1130))for(h in listOf(300,412,586,750,950)){
            val z=Frame1031.zone(w,h,1f,hand,d,reach)
            assertTrue(z.left>=0&&z.top>=0&&z.width>0&&z.height>0)
            assertTrue(z.x(-50)>=0&&z.x(1020)+z.width<=w)
            assertTrue(z.y(-50)>=0&&z.y(1020)+z.height<=h)
            assertEquals(z.left.toFloat(),z.clampX(-2f),0f)
            assertEquals(z.maxY.toFloat(),z.clampY(5000f),0f)
        }
    }
    @Test fun foldLeavesCentre(){
        val l=Frame1031.zone(1768,2208,2.5f,true,1,false)
        val r=Frame1031.zone(1768,2208,2.5f,false,1,false)
        assertTrue(l.right<884&&r.left>884)
        assertEquals(l.width,r.width)
    }
    @Test fun phoneReservesShutter(){
        val z=Frame1031.zone(1080,1920,2.5f,false,2,false)
        assertTrue(z.bottom<=1920-400&&z.top>=155)
    }
    @Test fun compactVsPro(){
        val a=Frame1031.zone(1440,2600,3f,true,0,false)
        val b=Frame1031.zone(1440,2600,3f,true,2,false)
        assertTrue(a.width<b.width&&a.height<b.height)
    }
}
