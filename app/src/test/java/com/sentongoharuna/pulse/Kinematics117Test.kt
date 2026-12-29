package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Kinematics117Test {
    @Test fun blinkAndInterval(){
        val c=BlinkClock117()
        c.read(0,28f,28f,true)
        assertNull(c.read(95,5f,8f,true))
        assertEquals(93L,c.read(188,28f,28f,true)?.duration)
        c.read(270,6f,8f,true)
        assertEquals(167L,c.read(355,28f,28f,true)?.interval)
        assertEquals(2,c.count)
        assertNull(c.rate)
    }
    @Test fun gapsAndOneEyeDoNotCount(){
        val c=BlinkClock117()
        c.read(1,27f,27f,true);c.read(90,9f,26f,true);c.read(175,27f,27f,true)
        c.read(250,6f,6f,true);c.read(700,27f,27f,true)
        c.read(805,8f,5f,true);c.read(905,30f,29f,false)
        assertEquals(0,c.count)
    }
    @Test fun estimateNeedsTenSeconds(){
        val c=BlinkClock117()
        for(i in 0..100)c.read(i*100L,if(i==5)6f else 28f,if(i==5)7f else 27f,true)
        assertEquals(6f,c.rate!!,.01f)
    }
    @Test fun aspectCorrectShoulders(){
        assertEquals(45f,Geometry117.slope(V117(0f,0f),V117(.2f,.1f),.5f),.01f)
        assertEquals(45f,Geometry117.slope(V117(.2f,.1f),V117(0f,0f),.5f),.01f)
    }
    @Test fun fingerFlexionAndMissingPoints(){
        val origin=V117(0f,0f)
        assertEquals(90f,Geometry117.bend(origin,V117(0f,1f),V117(1f,1f),1f)!!,.001f)
        assertEquals(0f,Geometry117.bend(origin,V117(0f,.5f),V117(0f,1f),1f)!!,.001f)
        assertTrue(Geometry117.fingers(listOf(origin),1f).all{it==null})
    }
    @Test fun crossedWristsRemainAnonymous(){
        val wrists=mapOf(0 to V117(.2f,.3f),1 to V117(.3f,.3f))
        assertNull(Geometry117.closest(V117(.25f,.3f),wrists,1f,.12f))
        assertNull(Geometry117.closest(V117(.6f,.3f),wrists,1f,.12f))
        assertEquals(1,Geometry117.closest(V117(.31f,.3f),wrists,1f,.12f))
    }
    private fun fake(id:Int,extent:Float=.2f):Face117 {
        val p=MutableList(478){V117(.5f,.5f)}
        p[234]=V117(.5f-extent/2,.5f);p[454]=V117(.5f+extent/2,.5f)
        return Face117(id,p,null,180f,false)
    }
    @Test fun distanceIsRelative(){
        val track=Track117()
        track.measure(0,fake(3),emptyMap(),emptyList(),1f,1000)
        val sample=track.measure(1101,fake(3,.3f),emptyMap(),emptyList(),1f,1000)
        assertEquals(50f,sample.size,.001f)
        assertNull(sample.slope);assertNull(sample.near)
    }
    @Test fun handApproachRequiresRepeatedMatch(){
        val hand=Finger117(1,4,List(21){V117(.5f,.5f)},emptyList(),emptyList())
        val track=Track117()
        fun read(t:Long,h:Finger117)=track.measure(t,fake(4),emptyMap(),listOf(h),1f,100)
        assertFalse(read(0,hand.copy(owner=null)).entry)
        assertFalse(read(300,hand).entry)
        assertTrue(read(600,hand).entry)
        assertFalse(read(900,hand).entry)
    }
    @Test fun intervalsRemainSeparate(){
        val h=History117()
        for(id in 1..2){
            val track=Track117()
            for(t in listOf(1L,200L,15100L)){
                val obs=track.measure(t,fake(id),emptyMap(),emptyList(),1f,100)
                h.add(t,obs,if(t<1000)"Question" else "Answer")
            }
        }
        assertEquals(2,h.lanes.size)
        assertEquals(2,h.lanes.getValue(1).segments.size)
        assertEquals(2,h.lanes.getValue(2).questions.getValue("Question").frames)
        assertNull(h.lanes.getValue(1).questions.getValue("Answer").average(1))
    }
    @Test fun segmentLabels(){
        val turns=Turns47()
        assertNull(turns.phase117());turns.tap(10);assertEquals("Q1   Question",turns.phase117())
        turns.tap(500);assertNull(turns.phase117());turns.tap(600);assertEquals("Q1   Answer",turns.phase117())
        turns.tap(2000);assertNull(turns.phase117())
    }
    @Test fun excludeFaceSizePoseArtifacts(){
        val face=fake(1)
        fun valid(a:V117,b:V117)=Geometry117.plausiblePose(face,mapOf(11 to a,12 to b),1f)
        assertTrue(valid(V117(.34f,.74f),V117(.66f,.78f)))
        assertFalse(valid(V117(.49f,.51f),V117(.51f,.54f)))
        assertFalse(valid(V117(.34f,.51f),V117(.66f,.52f)))
        assertFalse(valid(V117(.44f,.56f),V117(.56f,.94f)))
    }
    @Test fun changingHandTracksDoesNotInventMotion(){
        val track=Track117()
        fun sample(t:Long,id:Int,x:Float):Float?{
            val h=Finger117(id,1,List(21){V117(x,.65f)},emptyList(),emptyList())
            return track.measure(t,fake(1),emptyMap(),listOf(h),1f,100).heat[5]
        }
        assertNull(sample(100,2,.05f))
        assertNull(sample(400,1,.9f))
        assertEquals(0f,sample(700,1,.9f)!!,.01f)
        assertTrue(sample(1000,1,.8f)!!>0f)
    }
}
