package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Range12Test {
    @Test fun inverse(){
        for(i in 0..1000){
            val t=i/1000f
            assertEquals(t,Range12.fraction(.6f,30f,Range12.zoom(.6f,30f,t)),.00001f)
        }
        assertEquals(0f,Range12.fraction(1f,1f,1f),0f)
    }
    @Test fun unconfirmed(){
        assertEquals("Unconfirmed",Range12.source(null,3f,1f))
        assertEquals("Unconfirmed",Range12.source(3f,1f,1f))
        assertEquals("Native range",Range12.source(3f,3f,1f))
        assertTrue(Range12.source(1f,1f,1.3f).contains("crop"))
        assertTrue(Range12.source(1f,3f,1f).startsWith("Digital"))
    }
    @Test fun lightBoundary(){
        assertTrue(Range12.boundary(3f,40,0)<Range12.boundary(3f,120,0))
        assertTrue(Range12.boundary(1f,180,56)<Range12.boundary(1f,180,0))
    }
    @Test fun rocker(){
        assertEquals(0f,Range12.pace(-.04f,2),0f)
        assertEquals(-Range12.pace(.6f,1),Range12.pace(-.6f,1),.00001f)
        assertTrue(Range12.pace(.7f,2)>Range12.pace(.7f,1))
    }
    @Test fun sizeControl(){
        assertEquals(1f,Range12.hold(1f,.4f,.2f,.95f,.5f),0f)
        assertEquals(1f,Range12.hold(1f,.4f,.405f,.5f,.5f),0f)
        assertEquals(1.07f,Range12.hold(1f,.4f,.2f,.5f,.5f),0f)
        assertTrue(Range12.hold(2f,.2f,.4f,.5f,.5f)<2f)
    }
    @Test fun isoLimit(){
        assertEquals(217,Range12.iso(200,500,100,800))
        assertEquals(200,Range12.iso(200,500,100,200))
        assertEquals(100,Range12.iso(100,10,100,800))
    }
    private fun gray(n:Int)=-16777216+65793*n
    private fun read(p:IntArray)=Range12.measure(p,64,64,Point101(.5f,.5f),.4f)
    @Test fun preserveDarkTones(){
        val d=read(IntArray(4096){gray(42)})
        assertEquals(0f,d.ev,0f);assertEquals(42,d.subject)
        val c=Range12.lift(0xff603018.toInt())
        assertTrue(kotlin.math.abs((c shr 16 and 255)/2-(c shr 8 and 255))<=1)
    }
    @Test fun lighting(){
        val d=read(IntArray(4096){if(it%64 in 20..44)gray(58) else gray(255)})
        assertTrue(d.bright>20&&d.subject==58&&d.surround>140)
        assertTrue(d.advice.contains("window"))
        assertTrue(read(IntArray(4096){if(it%64<32)0xff857064.toInt() else 0xff646985.toInt()}).mixed)
    }
    @Test fun shadowLimits(){
        for(i in listOf(0,3,151,200,255))assertEquals(gray(i),Range12.lift(gray(i)))
        assertTrue(Range12.lift(gray(52))>gray(52))
    }
    @Test fun registration(){
        assertEquals(gray(125),Range12.mix(gray(50),gray(100),gray(150),gray(200),.5f,.5f))
        assertEquals(gray(50),Range12.mix(gray(50),gray(100),gray(150),gray(200),0f,0f))
    }
    @Test fun frequency(){
        assertTrue(Range12.lightHz(50).contains("1/100"))
        assertTrue(Range12.lightHz(60).contains("1/120"))
        assertTrue(Range12.lightHz(0).contains("unconfirmed"))
    }
}
