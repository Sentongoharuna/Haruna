package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Engine104Test {
    @Test fun presetsPortableAndFinite(){
        for(i in Film104.names.indices){
            val p=Tone972.base()+Film104.preset(i)
            assertTrue(Film104.preset(i).all{(k,v)->Film104.valid(k,v)})
            val e=Tone972.Engine(p)
            assertEquals(Film104.names[i],e.finish104!!.scene)
            for(r in 0..8)for(g in 0..8)for(b in 0..8){
                val pixel=doubleArrayOf(r/8.0,g/8.0,b/8.0)
                e.map(pixel)
                assertTrue(pixel.all{it in 0.0..1.0})
            }
        }
        assertFalse(Film104.valid("du104.Detail",101))
        assertNull(Film104.engine(Film104.preset(1)+("Amount" to 0)))
        assertNull(Film104.engine(Film104.preset(1)+("m98.log" to 1)))
    }
    @Test fun neutralBypassAndHighlights(){
        val v=doubleArrayOf(.1,.6,.8);val ref=v.copyOf()
        Tone972.Engine(Tone972.base()).map(v)
        assertArrayEquals(ref,v,1e-7)
        val e=Tone972.Engine(Tone972.base()+Film104.preset(1))
        var last=-1.0
        for(i in 0..256){
            val p=DoubleArray(3){i/256.0};e.map(p)
            assertTrue(p[0]>last);last=p[0]
        }
        assertTrue(last in .88.. .999)
    }
    @Test fun autumnProtectsWarmChroma(){
        val e=Film104.engine(Film104.preset(6))!!
        val plant=doubleArrayOf(.22,.62,.15);e.map(plant,.22,.62,.15)
        assertTrue(plant[0]>.35&&plant[1]<.62)
        val skin=doubleArrayOf(.1,.21,.31);e.map(skin,.33,.23,.15)
        assertTrue(skin[0]>skin[2])
        val out=e.delivery(Layer943(),true)
        assertTrue(out["Grain size"]>1&&out["Guard"]>=78)
        assertTrue(e.shader(false,"frame","uv").contains("duPixel104"))
    }
    @Test fun hlgRoundTrip(){
        for(n in 0..1024){
            val code=n/1024.0
            val du=CineMath94.encodeStudy(Prism942.hlg(code)/Prism942.hlg(.75))
            assertEquals(code,Prism942.labToHlg(du),.000001)
        }
        assertTrue(Log104.filter(false,0).contains("gbrp16le"))
        assertTrue(runCatching{Log104.filter(true,10)}.isFailure)
    }
    @Test fun ratePressureDecays(){
        val b=Budget104()
        var t=1000000L
        repeat(30){t+=40000000;b.sample(t,25,1000)}
        assertFalse(b.reduce(1010))
        repeat(3){t+=90000000;b.sample(t,25,1050)}
        assertTrue(b.reduce(1200));assertFalse(b.reduce(6000))
        assertEquals(3,b.spikes)
    }
    @Test fun startDriftGapsAndSilence(){
        val s=Sync104()
        for(i in 0..500){
            s.sample(true,i*40000L,25.0)
            s.sample(false,i*40000L+187000L+(if(i>140)150000L else 0L))
        }
        assertEquals(187000L,s.offset!!);assertEquals(150000L,s.drift!!)
        assertTrue(s.windows>=8&&s.peak>=120000)
        val text=s.report(true)
        assertTrue("audio gaps" in text&&"startup offset" in text&&"possible drift" in text)
        val silent=Sync104()
        repeat(40){silent.sample(true,it*40000L,25.0)}
        assertTrue("missing audio" in silent.report(true))
        assertFalse("Check" in silent.report(false))
        silent.sample(true,2000000L,25.0)
        assertTrue("frame timing" in silent.report(false))
    }
}
