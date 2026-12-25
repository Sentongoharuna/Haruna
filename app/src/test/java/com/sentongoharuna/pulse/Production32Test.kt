package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Production32Test {
    @Test fun stereoTracksAreIndependent(){
        assertEquals(0 to -6,Stereo32.peaks(shortArrayOf(100,10,Short.MIN_VALUE,16384),4))
        assertEquals(-90 to -90,Stereo32.peaks(shortArrayOf(0,0,32767),3))
    }
    @Test fun highlightWindowsBounded(){
        val s=SoundLog9732()
        s.add(.25,200);s.add(.999,300);s.add(.50,600);s.add(.1,1010)
        s.add(.2,3600000)
        assertEquals(mapOf(0 to 0,1 to -20),s.seconds)
    }
    @Test fun estimateIncludesSound(){
        assertEquals(90L,Review32.estimate(60000,12,false))
        assertEquals(92L,Review32.estimate(60000,12,true))
    }
    @Test fun offsetsKeepSignAndLimits(){
        assertTrue(Review32.sync(-100000,1100000,1000000).contains("within"))
        assertTrue(Review32.sync(100001,1000000,1000000).contains("Review"))
        assertTrue(Review32.sync(null,null,100).contains("No audio"))
    }
    @Test fun gainNeedsSamples(){
        assertTrue(Review32.advice(-100,0,0,0).contains("Waiting"))
        assertTrue(Review32.advice(-1,1,0,1).contains("Lower"))
        assertTrue(Review32.advice(-34,0,15,16).contains("Move"))
    }
    @Test fun rankingPenalisesMovementAndClipping(){
        val v=Vision32.Reading(40,124,0,intArrayOf(0,10,20))
        assertTrue(v.score(0,100)>v.score(30,100))
        assertTrue(v.score(0,100)>v.score(0,10))
        assertTrue(v.score(0)>v.copy(clip=80).score(0))
        assertEquals(10,v.change(v.copy(small=intArrayOf(10,20,30))))
    }
    @Test fun sixProductionRoutes(){
        assertEquals(6,Crew32.genres.size)
        for((i,g) in Crew32.genres.withIndex()){
            assertEquals(i,Crew32.topic("I am filming a $g"))
            assertTrue(Crew32.scenes[i].size>=3)
            assertEquals(3,Review32.profiles[Crew32.audio[i]].size)
        }
        assertEquals(-1,Crew32.topic("What about light?"))
    }
    @Test fun curveTweenUsesBothKnotSets(){
        val a=Tone972.base();val b=Tone972.preset(1)
        val mid=Tone972.morph(a,b,0,50)
        assertEquals(35,mid[45]);assertEquals(128,mid[128])
        assertEquals(25,Tone972.morph(a,b,0,100)[45])
    }
    @Test fun neutralGrainPreserved(){
        val f=Layer943()
        assertEquals(100,f["Shadow grain"]);assertEquals(100,f["Highlight grain"])
    }
}
