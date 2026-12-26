package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Lens102Test {
    @Test fun ignoreDistantOrUncalibratedNearLimits(){
        assertFalse(Lens102.nearLimit(true,.1f,.1f))
        assertFalse(Lens102.nearLimit(false,10f,10f))
        assertFalse(Lens102.nearLimit(true,10f,null))
        assertFalse(Lens102.nearLimit(true,10f,1.5f))
        assertTrue(Lens102.nearLimit(true,10f,9.7f))
    }
    @Test fun opticalChoiceRespectsFocusLightAndFraming(){
        val set=listOf(Lens102.Lens("wide",1f,10f,1.8f,9f),Lens102.Lens("tele",3f,2f,3f,4f))
        assertEquals("tele",Lens102.pick(set,3f,100,1f)?.id)
        assertEquals("wide",Lens102.pick(set,3f,100,6f)?.id)
        assertEquals("wide",Lens102.pick(set,3f,2400,1f)?.id)
        assertEquals("wide",Lens102.pick(set,2f,100,1f)?.id)
        assertNull(Lens102.pick(emptyList(),2f,100,1f))
    }
    @Test fun zoomHitsEachPointWithLogSpacing(){
        val p=listOf(.5f,2f,1f,4f)
        for(e in 0..2)for(i in p.indices)assertEquals(p[i],Lens102.path(p,i/3f,e),.001f)
        assertEquals(1f,Lens102.path(p,1f/6,0),.001f)
        assertTrue(Lens102.path(p,.05f,1)<Lens102.path(p,.05f,0))
    }
    @Test fun clippingTakesPriorityOverBacklight(){
        val p=IntArray(3600){0xaaaaaa}
        for(i in 24..36)for(j in 24..36)p[i*60+j]=0x202020
        val v=Lens102.light(p,60,60,.5f,.5f)
        assertTrue(v.backlit&&v.ev(true)>0)
        assertEquals(45,v.knee())
        assertEquals(25,v.copy(whites=7).knee())
        assertEquals(60,v.copy(median=40).knee())
        for(i in 0..240)p[i]=0xffcccc
        assertTrue(Lens102.light(p,60,60,.5f,.5f).ev(true)<0)
    }
    @Test fun faceLiftPreservesWarmthAndWhites(){
        val c=Lens102.develop(0x482a1a,true,true)
        assertTrue((c shr 16 and 255)>72)
        assertEquals(72.0/26,(c shr 16 and 255).toDouble()/(c and 255),.08)
        assertEquals(-1,Lens102.develop(-1,true,true))
        assertEquals(0xff000000.toInt(),Lens102.develop(0,true,false))
    }
    @Test fun residualRejectsFlatCost(){
        assertEquals(.25f,Lens102.phase(4.0,1.0,2.0),.001f)
        assertEquals(0f,Lens102.phase(1.0,1.0,1.0),0f)
    }
}
