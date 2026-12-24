package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class GlassMix16Test{
    @Test fun transparencyIncreasesWithoutChangingOtherLayers(){
        val m=GlassMix16(blur=35)
        for(i in 1..99){
            val a=m.copy(clear=i)
            val b=m.copy(clear=i+1)
            assertTrue(a.fill()>b.fill())
            assertEquals(a.shadeAlpha(),b.shadeAlpha())
            assertEquals(a.blurRadius(3f),b.blurRadius(3f),0f)
        }
        assertEquals(0,m.copy(clear=100).fill())
        assertEquals(252,m.copy(clear=1).fill())
    }
    @Test fun transparentOverlayIsTheDefault(){
        val m=GlassMix16()
        assertTrue(m.live && m.cinema)
        assertEquals(100,m.clear)
        assertEquals(0,m.fill())
        assertEquals(0,m.blur)
        assertEquals(0,m.shadeAlpha())
    }
    @Test fun effectBounds(){
        assertEquals(0f,GlassMix16().blurRadius(3f),0f)
        assertEquals(72f,GlassMix16(blur=105).blurRadius(3f),.001f)
        assertEquals(0,GlassMix16(shade=-1).shadeAlpha())
        assertEquals(216,GlassMix16(shade=101).shadeAlpha())
    }
}
