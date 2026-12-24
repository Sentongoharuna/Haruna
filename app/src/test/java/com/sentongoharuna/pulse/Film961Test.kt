package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*
import kotlin.math.abs

class Film961Test{
    @Test fun stableLibrary(){
        assertEquals("Blockbuster",Prism942.names[3])
        assertEquals("Pearl of Africa",Prism942.names[16])
        assertEquals("DU Kampala Gold",Prism942.names[Film961.DEFAULT])
        assertEquals(30,Film961.names.distinct().size)
        assertEquals(10,Film961.collections.size)
        assertEquals(47,Prism942.names.size)
    }
    @Test fun looksAreDistinctAndBounded(){
        val signatures=mutableSetOf<List<Int>>()
        for(i in 17..46){
            val samples=mutableListOf<Int>()
            val table=Paint943.Table(Layer943().apply{this["Look"]=i})
            for(j in 0..32){
                val src=doubleArrayOf(j/32.0,.43,1.0-j/32.0)
                val copy=src.copyOf();Prism942.map(copy,i,0);assertArrayEquals(src,copy,0.0)
                val v=src.copyOf();Prism942.map(v,i)
                assertTrue(v.all{it.isFinite()&&it in 0.0..1.0})
                if(i>=44)assertEquals(v[0],v[2],.00001)
                val out=src.copyOf();table.map(out)
                assertArrayEquals(v,out,.002)
                samples+=Prism942.rgb(src[0],src[1],src[2],i,100,0)
            }
            assertTrue(signatures.add(samples))
        }
    }
    @Test fun hdrAndSdrApplyStockAfterConversion(){
        for(i in 17..46){
            val v=doubleArrayOf(.84,.58,.33)
            val other=v.copyOf()
            Prism942.map(v,i,inputHlg=true)
            Prism942.map(other,0,inputHlg=true);Film961.apply(other,i,100)
            assertArrayEquals(v,other,1e-8)
            val shader=Film961.shader(i,75,"cameraTex","coord")
            assertTrue("texture2D(cameraTex, coord)" in shader && "0.75" in shader)
        }
    }
    @Test fun cameraXOutputContract(){
        // CameraX 1.7 Program2D requires an active uAlphaScale location even on SDR.
        for(id in 17..46)for(mix in 5..100 step 5){
            val src=Film961.shader(id,mix,"sTexture","vTextureCoord")
            assertTrue("uniform float uAlphaScale;" in src)
            assertTrue("vec4(develop(v),uAlphaScale)" in src)
            assertTrue("texture2D(sTexture, vTextureCoord)" in src)
        }
    }
    @Test fun matchPreviewAndPrint(){
        for(i in 17..46){
            val lut=MonitorCube942(i,70,0)
            for(rgb in listOf(0xff243d80.toInt(),0xffb4865a.toInt(),0xff428644.toInt())){
                val direct=doubleArrayOf(((rgb shr 16) and 255)/255.0,((rgb shr 8) and 255)/255.0,(rgb and 255)/255.0)
                Film961.apply(direct,i,70)
                val p=lut.pixel(rgb)
                for(c in 0..2)assertTrue(abs(((p shr (16-8*c)) and 255)-direct[c]*255)<3)
            }
        }
    }
    @Test fun sensorIntervals(){
        assertEquals(41708333L,Film961.period(24,true))
        assertEquals(33366667L,Film961.period(30,true))
        assertEquals(16683333L,Film961.period(60,true))
        assertEquals(20854167L,Film961.exposure(24,true,180))
        assertTrue(runCatching{Film961.rate(25,true)}.isFailure)
    }
    @Test fun ratesAndLighting(){
        assertEquals(listOf(24,25,30,50,60,120),Film961.captureRates(listOf(25,30,24,50,60,30,120,0,999)))
        for(i in listOf(24,25,30,50,60))assertEquals(i*2,Film961.nearestShutter(i,0))
        assertEquals(50,Film961.nearestShutter(24,50))
        assertEquals(60,Film961.nearestShutter(30,60))
        assertEquals(100,Film961.nearestShutter(60,50))
        assertEquals(8,Film961.ratios.size)
        assertEquals(Film961.ratios.size,Film961.aspects.size)
    }
}
