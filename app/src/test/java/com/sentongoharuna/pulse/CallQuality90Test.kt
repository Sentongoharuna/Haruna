package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class CallQuality90Test {
    @Test fun gradualRecoveryAndImmediateEmergency(){
        val rate=Rate90()
        fun good()=rate.sample(9000000.0,.07,.004)
        assertEquals(0,rate.sample(300000.0,.1,.0))
        for(tier in 1..4){
            repeat(2){assertEquals(tier-1,good())}
            assertEquals(tier,good())
        }
        assertEquals(3,rate.sample(7000000.0,.1,.0))
        repeat(6){assertEquals(3,rate.sample(9000000.0,.1,-1.0))}
        assertEquals(2,rate.sample(2300000.0,.1,.0))
        assertEquals(1,rate.sample(9000000.0,.1,.04))
        assertEquals(0,rate.sample(9000000.0,.6,.0))
    }
    @Test fun staleCountersCannotClaimFullHD(){
        val tx=Stream90(true)
        val m=mutableMapOf("ssrc" to 1,"frameWidth" to 1080,"frameHeight" to 1920,"bytesSent" to 100,"framesEncoded" to 10)
        assertEquals("—",tx.read(m,1000))
        m["bytesSent"]=500100;m["framesEncoded"]=40
        assertEquals("1080×1920  30 fps  4000 kb/s FHD",tx.read(m,2000))
        assertEquals("—",tx.read(m,3000))
        m["ssrc"]=2;m["framesEncoded"]=80;m["bytesSent"]=600100
        assertEquals("—",tx.read(m,4000))
        assertEquals("—",tx.read(null,5000))
    }
    @Test fun receiveUsesDecodedFrames(){
        val rx=Stream90(false)
        val m=mutableMapOf("frameWidth" to 1280,"frameHeight" to 720,"bytesReceived" to 0,"framesDecoded" to 0)
        rx.read(m,50)
        m["bytesReceived"]=250000;m["framesDecoded"]=48
        assertEquals("1280×720  24 fps  1000 kb/s",rx.read(m,2050))
        m["framesDecoded"]=1
        assertEquals("—",rx.read(m,3050))
    }
}
