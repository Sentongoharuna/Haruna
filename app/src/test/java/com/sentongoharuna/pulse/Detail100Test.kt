package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Detail100Test {
    @Test fun sensorMapChoosesPixelsOverMarketingLabel(){
        val offered=listOf(8160 to 6120,12000 to 9000,16320 to 12240)
        val modes=offered.map{Detail100.Size(it.first,it.second,true)}
        assertEquals(modes[2],Detail100.largest(modes.reversed()))
        assertEquals(modes.first(),Detail100.largest(modes.take(1)))
        assertNull(Detail100.largest(emptyList()))
        assertFalse(Detail100.largest(listOf(modes[0],modes[0].copy(maxMode=false)))!!.maxMode)
    }
    @Test fun separateActionCodecAndFrameRate(){
        fun rate(hevc:Boolean=false,action:Boolean=false,hz:Int=30)=Detail100.rate(2160,hz,hevc,action,1,300000000)!!
        assertTrue(rate(action=true)>rate())
        assertTrue(rate(hevc=true)<rate())
        assertTrue(rate(hz=60)>rate())
        assertEquals(38,Detail100.rate(2160,60,false,true,1,38999999))
        assertNull(Detail100.rate(720,24,false,false,2000001,2999999))
    }
    @Test fun portraitAndDarkProfiles(){
        assertEquals(0 to 3,Detail100.processing(2,100,false,false))
        assertEquals(0 to 2,Detail100.processing(3,1200,false,false))
        assertEquals(1 to 3,Detail100.processing(1,100,false,false))
        assertEquals(0 to 3,Detail100.processing(1,100,false,true))
        assertEquals(0 to 1,Detail100.processing(1,600,true,false))
        assertTrue(PicturePolicy994.cinematic("detail100.profile.2"))
        assertFalse(PicturePolicy994.cinematic("mark.0.group.C"))
    }
    @Test fun pullHitsAllMarks(){
        val p=listOf(0f,1f,5f,2f)
        for(s in listOf(true,false))for(i in p.indices)assertEquals(p[i],Detail100.sequence(p,i/3.0,s),.001f)
        assertEquals(3f,Detail100.sequence(p,.5,true),.001f)
        assertEquals(2f,Detail100.sequence(p,1.2,true),.001f)
        assertTrue(Detail100.sequence(p,.08,true)<Detail100.sequence(p,.08,false))
    }
    @Test fun movesWithTargetAndStopsWhenLost(){
        val t=Detail100.Tracker()
        fun target(x:Int)=IntArray(40*40){if(it%40 in x-3..x+3&&it/40 in 16..24)240 else 10}
        t.reset(Detail100.Point(.5f,.5f))
        assertNotNull(t.step(target(20),40,40))
        assertEquals(.65f,t.step(target(26),40,40)!!.x,.001f)
        assertNull(t.step(IntArray(1600),40,40))
        assertTrue(t.lost)
        assertNull(t.step(target(26),40,40))
        t.reset(Detail100.Point(.4f,.4f))
        assertNull(t.step(IntArray(1600),40,40))
    }
    @Test fun hazeNeedsPersistentEvidenceAcrossViews(){
        val check=Detail100.Check()
        repeat(5){assertFalse(check.read(IntArray(100){0x606060},10).contains("smudges"))}
        assertTrue(check.read(IntArray(100){0x909090},10).contains("smudges"))
        assertTrue(check.read(IntArray(100){0},10).contains("Dark"))
        val ramp=IntArray(96*96){(it%96+48)*0x10101}
        repeat(2){assertFalse(check.read(ramp,96).contains("softness"))}
        assertTrue(check.read(ramp,96).contains("softness"))
        assertFalse(check.read(IntArray(100){if(it%2==0)0 else -1},10).contains("softness"))
    }
}
