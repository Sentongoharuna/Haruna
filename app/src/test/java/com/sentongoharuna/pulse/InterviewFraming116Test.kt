package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class InterviewFraming116Test {
    private val guest=Subject116(1,.36f,.1f,.14f,.2f,0f)
    private val second=guest.copy(id=2,x=.77f)
    private val close=Presets116.shots[0]
    @Test fun anchorAndBorders(){
        for(i in 0..10)for(j in 0..10)for(shot in Presets116.shots){
            val a=guest.copy(x=.07f+i*.086f,top=j*.08f)
            val box=Framing116.compose(listOf(a),shot)
            assertTrue(box.x>=0 && box.y>=0 && box.x+box.size<=1.00001f && box.y+box.size<=1.00001f)
            assertTrue(box.x<=a.x-a.w/2+.0001f && box.x+box.size>=a.x+a.w/2-.0001f)
            assertTrue(box.y<=a.top+.0001f && box.y+box.size>=a.top+a.h-.0001f)
        }
    }
    @Test fun twoShotIncludesBoth(){
        val box=Framing116.compose(listOf(guest,second),Presets116.shots[3])
        assertTrue(box.x<=.29f && box.x+box.size>=.84f)
    }
    @Test fun voiceNeedsBothSignals(){
        val f=Framing116()
        for(i in 1..30){
            f.follow(i*100L,listOf(guest,second.copy(lips=i%2*.23f)),1,close,i>14,true,true)
            if(i<=20)assertEquals(-1,f.speaker)
        }
        assertEquals(2,f.speaker)
        f.follow(3200,listOf(guest),1,close,true,true,true)
        assertEquals(-1,f.speaker)
    }
    @Test fun holdThenReturn(){
        val f=Framing116()
        val before=f.follow(10,listOf(guest),1,close,false,false,true)
        assertEquals(before,f.follow(300,emptyList(),-1,close,false,false,true))
        val after=f.follow(1800,emptyList(),-1,close,false,false,true)
        assertTrue(after.size>before.size)
        assertEquals(4,f.recovered(listOf(guest.copy(id=4))))
        assertEquals(-1,f.recovered(listOf(guest,guest.copy(id=4))))
    }
    @Test fun backOffWhenBusy(){
        assertTrue(Presets116.budget(3,0,true)>Presets116.budget(0,0,true))
        assertTrue(Presets116.budget(0,520,true)>Presets116.budget(0,0,true))
    }
}
