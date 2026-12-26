package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Nodes984Test {
    @Test fun compressedMasksAreExactAndBounded(){
        val plane=ByteArray(Mask984.PIXELS)
        Mask984.stamp(plane,0,0,14,true)
        Mask984.stamp(plane,0,0,6,false)
        assertEquals(0,plane[0].toInt())
        assertEquals(255,plane[9].toInt() and 255)
        val text=Mask984.encode(plane)
        assertArrayEquals(plane,Mask984.decode(text))
        for(invalid in listOf("",text.dropLast(10),"00".repeat(70001),"zz"))
            assertTrue(runCatching{Mask984.decode(invalid)}.isFailure)
    }

    @Test fun peopleRequireEvidenceAndUseConfidence(){
        assertTrue(runCatching{Mask984.people(FloatArray(2),2,1)}.isFailure)
        val alpha=Mask984.people(floatArrayOf(0f,1f),2,1)
        assertTrue(Mask984.centre(alpha).first in 74..75)
        assertEquals(0,alpha.first().toInt())
        assertEquals(-1,alpha.last().toInt())
    }

    @Test fun copyKeepsMaskAndIndependentMotion(){
        val l=Layer943()
        l["Shape"]=1
        val alpha=Mask984.raster(l)
        assertEquals(-1,alpha[128*256+128].toInt())
        assertEquals(0,alpha[0].toInt())
        Mask984.attach(l,alpha,50,50)
        l.pin(0,20,30);l.pin(1000,80,70)
        val other=l.outside971()
        assertEquals(1,other["Invert"])
        assertEquals(l.stencil,other.stencil)
        other.pin(1000,40,50)
        assertEquals(30 to 40,other.point(500))
        assertEquals(50 to 50,l.point(500))
        assertTrue(l.expression(5.0,null).contains("T/5.0"))
        assertFalse(l.expression(5.0,500).contains("T/"))
    }

    @Test fun correctionsStillReplaceAtLimit(){
        val l=Layer943()
        repeat(60){l.pin(it,10,10)}
        l.pin(4,20,20)
        assertEquals(Mask984.LIMIT,l.path.size)
        assertEquals(20 to 20,l.point(4))
    }

    @Test fun trackingUsesNeighbourhoodAndRejectsFlatFrames(){
        val rng=java.util.Random(17)
        val old=IntArray(64*64){if(it%64 in 28..36 && it/64 in 28..36)90 else rng.nextInt(255)}
        val moved=IntArray(old.size){old[(it-3-64*2+old.size)%old.size]}
        assertEquals(35 to 34,Mask984.follow(old,moved,64,64,32,32))
        assertNull(Mask984.follow(IntArray(old.size),moved,64,64,32,32))
    }

    @Test fun skinKeyIsNotBoundToOneExposure(){
        for(scale in listOf(.3,.9)){
            assertTrue(Mask984.skin(doubleArrayOf(scale,scale*.7,scale*.5),24,18)>.9)
            assertEquals(0.0,Mask984.skin(doubleArrayOf(scale,scale,scale),24,18),0.0)
        }
    }

    @Test fun branchesKeepTheirInputWhenFirstNodeIsBypassed(){
        val layers=List(4){Layer943()}
        layers[1]["Parallel"]=1;layers[2]["Parallel"]=1
        layers[0].on=false
        assertEquals(listOf(listOf(0,1,2),listOf(3)),Nodes984.groups(layers))
        val b=StringBuilder()
        Nodes984.append(b,java.io.File("."),layers,5.0,null,-1){_,_->"null"}
        assertFalse(b.contains("lane0"))
        assertTrue(b.contains("lane1")&&b.contains("lane2"))
        assertTrue(b.contains("A+(B-A)/2"))
        assertEquals(6,Nodes984.blends.indices.map{Nodes984.blend(it)}.distinct().size)
    }
}
