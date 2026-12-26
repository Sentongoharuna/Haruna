package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Detail995Test {
    @Test fun detailByDefault(){
        assertEquals(2560,Detail995.width(Detail995.DEFAULT,0,0,false))
        assertEquals(2560,Detail995.width(-3,0,0,false))
        assertEquals(2560,Detail995.width(2560,0,0,false))
        assertEquals(640,Detail995.width(640,0,0,false))
    }
    @Test fun stressReducesInSteps(){
        assertEquals(1920,Detail995.width(2560,0,1,true))
        assertEquals(1280,Detail995.width(1920,0,2,true))
        assertEquals(640,Detail995.width(1920,0,3,true))
        assertEquals(1280,Detail995.width(1920,1,0,false))
        assertEquals(640,Detail995.width(1920,2,0,false))
        assertEquals(640,Detail995.width(640,1,2,true))
    }
    @Test fun fallbackTerminates(){
        assertEquals(listOf(2560,1920,1280,640),generateSequence(2560,Detail995::next).take(10).toList())
        assertNull(Detail995.next(640))
    }
    @Test fun previewSizeFromBoundStream(){
        assertEquals("1920 × 1080",Detail995.display(1080,1920,1920))
        assertTrue(Detail995.display(1280,720,1920).contains("below"))
        assertTrue(Detail995.display(1440,1080,1920).contains("below"))
        assertEquals("Waiting for camera",Detail995.display(0,0,1920))
    }
    @Test fun preferMainOverWidestOrTele(){
        val main=Detail995.lensScore(true,24.0,true,2160)
        assertTrue(main>Detail995.lensScore(true,13.0,false,2160))
        assertTrue(main>Detail995.lensScore(true,75.0,false,2160))
        assertTrue(main>Detail995.lensScore(false,26.0,true,2160))
        assertTrue(Detail995.lensScore(true,null,false,720)>Detail995.lensScore(false,26.0,true,2160))
    }
    @Test fun edgeContrastIsRelative(){
        val pattern=IntArray(64){if((it%8+it/8)%2==0)-1 else 0}
        assertEquals(255.0,Detail995.contrast(pattern,8),.01)
        assertEquals(0.0,Detail995.contrast(IntArray(64){0xffaaaaaa.toInt()},8),.01)
        assertEquals(0.0,Detail995.contrast(intArrayOf(),0),.01)
    }
}
