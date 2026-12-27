package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*

class Field16Test {
    private val lens=Lens101("0","Main",100,null,2,false,"JPEG","Photo")
    private val point=Point101(.5f,.5f)
    @Test fun reorderedVideo(){
        val t=Track16()
        for(i in 0 until 45 step 3)for(b in listOf(0,2,1))t.put((i+b)*40000L)
        t.finish()
        assertEquals(45L,t.count)
        assertEquals(40000L,t.step)
        assertEquals(0,t.gaps)
        assertEquals(0,t.repeats)
        assertEquals(1800000L,t.length(0))
        assertEquals(1800000L,t.length(5500000))
    }
    @Test fun extendedRecording(){
        val t=Track16(true)
        // More than two hours of AAC sample timestamps.
        for(i in 0..360000)t.put(i*21333L+if(i<220000)0 else 187000L)
        t.finish()
        assertEquals(1,t.gaps)
        assertEquals(208333L,t.gap)
        assertEquals(219999L*21333,t.where)
        assertEquals(360001L,t.count)
    }
    @Test fun shortAndRepeated(){
        val t=Track16()
        for(x in longArrayOf(0,0,33000,66000,300000))t.put(x)
        t.finish();t.finish()
        assertEquals(1,t.repeats);assertEquals(1,t.gaps)
        assertEquals(330000L,t.length(330000L))
    }
    @Test fun adverseOffsets(){
        assertTrue("first clap" in Timing16.advice(187000,187000,4000000,120,21000))
        assertTrue("coverage changed" in Timing16.advice(-70000,70000,5000000,150,21000))
        assertTrue("longest gap" in Timing16.advice(0,0,5000000,150,196000))
        assertEquals("−15 ms",Timing16.offset(-14600))
        assertEquals("+15 ms",Timing16.offset(14600))
    }
    @Test fun adaptiveRate(){
        val t=Track16()
        for(i in 0 until 250)t.put(if(i<100)i*40000L else 4000000L+(i-100)*33000L)
        t.finish()
        assertEquals(33000L,t.step);assertEquals(0,t.gaps)
    }
    @Test fun foregroundDoesNotTintBlur(){
        val p=IntArray(88*88){if(it%88<32)0xffff0000.toInt() else 0xff007f00.toInt()}
        val m=FloatArray(p.size){if(it%88<32)1f else 0f}
        val bg=Image16.soften(p,88,m){true}
        val image=bg.render(88,88,0,88){true}
        assertEquals(0xff007f00.toInt(),image[32])
        assertArrayEquals(image,bg.render(88,88,0,39){true}+bg.render(88,88,39,49){true})
    }
    @Test fun matteKeepsPixelCentres(){
        val m=floatArrayOf(0f,1f,0f,1f)
        val image=Image16.matte(m,2,2,5,5)
        assertEquals(.5f,image[2],.001f)
        assertTrue(image[1] in .09f.. .11f)
        assertArrayEquals(image,Image16.matte(m,2,2,5,5,0,3)+Image16.matte(m,2,2,5,5,3,2),0f)
    }
    @Test fun isoluminantMovement(){
        val ref=IntArray(4096){0xffff0000.toInt()}
        val moved=IntArray(4096){0xff008300.toInt()}
        val r=Still14.fuse(listOf(ref,moved),64,1)
        assertTrue(r.protected>0)
        assertArrayEquals(ref,r.pixels)
    }
    @Test fun limitHalos(){
        assertEquals(0f,Image16.sharpen(200,90,110,150,180,true),0f)
        assertEquals(0f,Image16.sharpen(30,31,33,32,32,true),0f)
        assertTrue(Image16.sharpen(110,50,140,100,90,true)>0)
    }
    @Test fun subjectSurvivesLightChange(){
        val x=Follow101()
        x.select(point)
        val patch=IntArray(132*132){(it*19+it/132*41)%155+30}
        assertEquals(point,x.follow(patch,132,132,100))
        assertEquals(point,x.follow(IntArray(patch.size){patch[it]+36},132,132,300))
        assertNull(x.follow(IntArray(patch.size){100},132,132,500))
    }
    @Test fun exposureRamp(){
        val x=Inspection101()
        val a=IntArray(128*128){it%128+24}
        x.read(a,128,128,point,lens,60)
        assertEquals(0,x.read(IntArray(a.size){a[it]+30},128,128,point,lens,60).movement)
    }
    @Test fun changesRequireConfirmation(){
        val h=CoachHold16()
        val a=Guide15.Tip("Backlit","Test","",1,.67f)
        val b=Guide15.Tip("Move","Reframe","",0)
        assertEquals(a,h.read(a,200))
        val waiting=h.read(b,500)
        assertEquals(0f,waiting.delta,0f);assertEquals(-1,waiting.style)
        assertEquals(b,h.read(b,1100))
        val stale=b.copy(style=-1)
        assertEquals(stale,h.read(stale,1150))
        assertEquals(a,h.read(a,1200))
    }
    @Test fun avoidStackWithDimMovingSubject(){
        val s=Scene101(60,65,40,25,35,false,"Moving",lens)
        assertEquals(0,Guide15.advice(Guide15.Topic.Motion,s,null,null).style)
    }
    @Test fun cancelledBlurStops(){
        val bg=Image16.Soft(intArrayOf(-1),1,1)
        assertTrue(runCatching{bg.render(64,64,0,64){false}}.isFailure)
    }
}
