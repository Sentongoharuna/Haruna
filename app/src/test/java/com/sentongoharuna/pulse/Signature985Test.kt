package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class Signature985Test {
    private fun style(id:Int)=Tone972.base().apply{Signature985.select(this,id)}
    private fun grade(id:Int,colour:DoubleArray,p:Map<String,Int> = style(id))=
        colour.clone().also{Tone972.Engine(p).map(it)}

    @Test fun allPrintsDifferAndAreBounded(){
        assertEquals(11,Signature985.looks.size)
        val seen=mutableSetOf<List<Int>>()
        for(id in 0..10){
            val engine=Tone972.Engine(style(id))
            val swatches=mutableListOf<Int>()
            for(i in 0..124){
                val q=doubleArrayOf(i%5*.25,(i/5)%5*.25,i/25*.25)
                engine.map(q)
                assertTrue(q.all{it in 0.0..1.0})
                swatches.add(Tone972.pack(q))
            }
            assertTrue(seen.add(swatches))
        }
    }

    @Test fun zeroStrengthKeepsBaseAndDisablesTexture(){
        val colour=doubleArrayOf(.15,.67,.3)
        for(id in 1..10){
            val p=style(id)
            p["du985.Intensity"]=0
            assertArrayEquals(colour,grade(id,colour,p),1e-10)
            assertEquals(0,Signature985.engine(p)!!.grain)
            p["du985.Intensity"]=100;p["Amount"]=0
            assertArrayEquals(colour,grade(id,colour,p),1e-10)
            assertEquals(0,Signature985.engine(p)!!.mist)
        }
    }

    @Test fun skinWeightWorksAcrossBrightness(){
        for(s in listOf(.25,.45,.8)){
            val c=doubleArrayOf(s,.716*s,.5*s)
            fun drift(n:Int):Double{
                val q=grade(2,c,style(2).apply{put("du985.Skin protection",n)})
                return abs(q[0]-q[1]-c[0]+c[1])+abs(q[2]-q[1]-c[2]+c[1])
            }
            assertTrue(drift(100)<drift(0))
        }
    }

    @Test fun monochromeMixerIsNeutralAndRespondsToRed(){
        val c=doubleArrayOf(.8,.31,.21)
        val a=grade(10,c)
        val b=grade(10,c,style(10).apply{put("du985.Red",90)})
        assertEquals(a[0],a[1],1e-9)
        assertEquals(a[0],a[2],1e-9)
        assertTrue(b[1]>a[1])
    }

    @Test fun adjustmentBoundsAndNonDestructiveReset(){
        val p=Tone972.preset(5).apply{put("Stock",20)}
        val copy=p.toMap()
        Signature985.select(p,9)
        for(k in Signature985.controls)assertTrue(Signature985.valid("du985."+k,Signature985.value(p,k)))
        assertFalse(Signature985.valid("du985.Look",11))
        assertFalse(Signature985.valid("du985.Unknown",1))
        Signature985.select(p,0)
        assertEquals(copy,p)
    }

    @Test fun spatialTextureFollowsStrength(){
        val flat=IntArray(1024){0xff808080.toInt()}
        Signature985.engine(style(9))!!.spatial(flat,32)
        assertTrue(flat.distinct().size>6)
        assertTrue(flat.all{(it and 255)==(it shr 8 and 255)})
        assertEquals(18,Signature985.engine(style(7))!!.mist)
    }

    @Test fun gamutUsesSourceAndDestinationPrimaries(){
        val red=0xff0000
        for(src in listOf(2,3,Scopes985.HLG,Profile982.PQ)){
            assertTrue(Scopes985.Gamut(src,0).outside(red))
            assertFalse(Scopes985.Gamut(src,3).outside(red))
            assertFalse(Scopes985.Gamut(src,0).outside(0x878787))
        }
        assertTrue(Scopes985.Gamut(3,2).outside(0x00ff00))
        assertFalse(Scopes985.Gamut(2,2).outside(red))
        assertNull(Scopes985.read(intArrayOf(red),250,null,3,0).gamut)
    }

    @Test fun limitsAndComparisonsDistinguishNearAndClipped(){
        assertEquals(0xff0000,Scopes985.limits(0xfb8877,250) and 0xffffff)
        assertEquals(0,Scopes985.limits(0xfb8877,255))
        val a=Scopes985.read(intArrayOf(0xff8080,0xfa8000),250)
        assertEquals(listOf(50.0,0.0,0.0),a.high)
        assertEquals(listOf(0.0,0.0,50.0),a.low)
        assertEquals(listOf(100.0,0.0,50.0),a.near)
        assertEquals(0,Scopes985.heat(0x777777,null))
        assertEquals(0,Scopes985.heat(0x123456,0x123456) ushr 24)
        assertTrue(Scopes985.heat(0x123456,0x553456) ushr 24>0)
    }

    @Test fun everyPaletteHasSixDistinctExposureBands(){
        for(p in Scopes985.palettes.indices){
            assertEquals(6,listOf(2f,10f,41f,65f,85f,99f).map{Scopes985.falseRGB(it,.409f,p)}.distinct().size)
        }
    }

    @Test fun reportMeasuresColourConsistency(){
        val a=Scopes985.read(intArrayOf(0,0xffffff),250)
        val b=Scopes985.read(intArrayOf(0xff0000),250)
        assertEquals(50.0,a.ire,1e-6)
        val text=Scopes985.summary(listOf(a,b),2,250,a)
        assertTrue(text.contains("28.7 IRE"))
        assertTrue(text.contains("Display P3"))
        assertTrue(text.contains("Balance drift"))
    }
}
