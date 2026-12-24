package com.sentongoharuna.pulse

import java.io.File
import kotlin.math.abs
import org.junit.Test
import org.junit.Assert.*

class Studio943Test {
    @Test fun noAdjustmentsPreserveColour(){
        val t=Paint943.Table(Layer943())
        for(i in 0..255){
            val v=doubleArrayOf(i/255.0,.22,.73);val orig=v.copyOf()
            t.map(v)
            assertArrayEquals(orig,v,.0004)
        }
    }
    @Test fun oneStopDoublesLight(){
        val t=Paint943.Table(Layer943().apply{this["Exposure"]=100})
        val a=DoubleArray(3){Prism942.signal(.18)}
        t.map(a)
        assertEquals(.36,Prism942.linear(a[0]),.00001)
    }
    @Test fun keyframeRepair(){
        val a=Layer943()
        a.pin(1000,90,70);a.pin(0,10,10);a.pin(500,10,70);a.pin(500,30,50)
        assertEquals(3,a.path.size)
        assertEquals(60 to 60,a.point(750))
        assertEquals(20 to 30,a.point(250))
        a["Shape"]=1
        assertTrue(a.expression(5.0,null).contains("T/5.0"))
        assertFalse(a.expression(5.0,200).contains("T/5.0"))
    }
    @Test fun warmColoursWrap(){
        assertEquals(2.0,Paint943.delta(359.0,1.0),.00001)
        assertEquals(120.0,Paint943.hue(.1,.5,.1),.00001)
        assertEquals(0.0,Paint943.soft(32.0,30.0),.0001)
        assertEquals(.6,Paint943.curve(.4,.4,.2),.0001)
    }
    @Test fun protectSample(){
        val l=Layer943().apply{this["Exposure"]=80;this["Protect"]=100;this["Hue width"]=5}
        val a=doubleArrayOf(.7,.3,.3);val b=a.copyOf()
        Paint943.Table(l).map(a);assertArrayEquals(b,a,.0001)
        val c=doubleArrayOf(.1,.5,.1);Paint943.Table(l).map(c)
        assertTrue(c[1]>.5)
    }
    @Test fun findFeature(){
        val v=IntArray(48*48)
        val w=IntArray(v.size)
        for(i in 18..26)for(j in 18..26){
            v[i*48+j]=(i*73+j*104)%256
            w[(i+4)*48+j+7]=v[i*48+j]
        }
        assertEquals(29 to 26,Paint943.follow(v,w,48,48,22,22))
        assertNull(Paint943.follow(v,w,48,48,8,8))
    }
    @Test fun chartGains(){
        val a=List(24){DoubleArray(3){.43}}
        val b=List(24){doubleArrayOf(.43,.45,.41)}
        val gain=Paint943.chart(a,b)!!
        assertEquals(1000,gain[0]);assertTrue(gain[1]>1000&&gain[2]<1000)
        assertNull(Paint943.chart(a,List(24){DoubleArray(3){.99}}))
    }
    @Test fun distinctLooks(){
        val seen=mutableSetOf<List<Int>>()
        for(id in 1..16){
            val values=(0..255).map{Prism942.rgb(it/255.0,.48,.35,id,100,0)}
            assertTrue(seen.add(values))
            val v=doubleArrayOf(.4,.3,.2)
            Prism942.map(v,id,0)
            assertArrayEquals(doubleArrayOf(.4,.3,.2),v,.00001)
        }
    }
    @Test fun cubeGeometryAndRejection(){
        val f=File.createTempFile("studio943",".cube")
        try{
            for(size in listOf(33,65)){
                Paint943.write(f,size,Paint943.Table(Layer943())::map)
                assertEquals(size,Render943.validate(f))
            }
            f.writeText("LUT_3D_SIZE 2\n0 0 0\n")
            assertTrue(runCatching{Render943.validate(f)}.isFailure)
            f.writeText("LUT_3D_SIZE 2\n"+"NaN 0 0\n".repeat(8))
            assertTrue(runCatching{Render943.validate(f)}.isFailure)
        }finally{f.delete()}
    }
}
