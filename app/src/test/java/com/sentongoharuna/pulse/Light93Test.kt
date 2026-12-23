package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Light93Test{
    @Test fun keepsHighlightsAndBlacks(){
        for(l in 0..26){
            val curve=(0..255).map{Light93.tone(it,l)}
            assertEquals(16,curve[16])
            assertEquals(235,curve[235])
            assertTrue(curve.zipWithNext().all{(a,b)->a<=b})
            assertTrue(curve.all{it in 0..255})
        }
    }
    @Test fun backlightIsBounded(){
        val frame=IntArray(64*36){if(it%64 in 20..43 && it/64 in 7..28)55 else 210}
        val light=Light93()
        assertEquals(26,light.step(frame,false,true).lift)
        assertEquals(23,light.step(IntArray(64*36){150},false,true).lift)
        assertEquals(0,light.step(frame,false,false).lift)
    }
    @Test fun correctionIgnoresFlatScenes(){
        val light=Light93()
        repeat(5){
            val answer=light.step(IntArray(64*36){80},true,true)
            assertEquals(Light93.Choice(0.0,0.0,0),answer)
        }
    }
    @Test fun panOffsetsAreBounded(){
        val light=Light93()
        val rng=java.util.Random(42)
        val scene=IntArray(64*36){rng.nextInt(200)+16}
        repeat(10){t->
            val result=light.step(IntArray(scene.size){i->scene[(i-2*t+scene.size)%scene.size]},true,false)
            if(t>0)assertTrue(result.x>0 && result.x<=.05)
            assertEquals(0.0,result.y,.00001)
        }
    }
}
