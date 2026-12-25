package com.sentongoharuna.pulse

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class Tone972Test {
    @Test fun autumnKnotsAndContinuousShoulder(){
        val a=Tone972.table(Tone972.preset(1),0)
        for((i,v) in listOf(0 to 11,45 to 25,128 to 128,191 to 209,255 to 237))assertEquals(v.toDouble(),a[i],1e-8)
        for(i in 1..255)assertTrue(a[i]>=a[i-1])
    }
    @Test fun bypassAndNeutral(){
        for(p in listOf(Tone972.base(),Tone972.preset(3).apply{put("Amount",0);put("Stock",28)})){
            val orig=doubleArrayOf(.25,.5,.9);val copy=orig.clone()
            Tone972.Engine(p).map(copy)
            assertArrayEquals(orig,copy,.000001)
        }
    }
    @Test fun recipesStayDistinctAndInRange(){
        val looks=mutableSetOf<Int>()
        for(i in 1..10){
            val p=Tone972.preset(i)
            assertEquals(p,Tone972.decode(Tone972.encode(p)))
            val v=doubleArrayOf(.83,.56,.22)
            Tone972.Engine(p).map(v);looks.add(Tone972.pack(v))
            for(id in 17..46){
                p["Stock"]=id
                val f=doubleArrayOf(.17,.41,.33)
                Tone972.Engine(p).map(f)
                assertTrue(f.all{it in 0.0..1.0})
            }
        }
        assertEquals(10,looks.size)
    }
    @Test fun rejectsBadKnotsAndMissingCubes(){
        for(key in listOf("p1.256","p0.66","Stock","Cube A","__proto__"))
            assertTrue(runCatching{Tone972.decode(Tone972.encode(mapOf(key to if(key=="Cube A")75 else 888)))}.isFailure)
    }
    @Test fun portableLayerRoundTrip(){
        val p=Tone972.preset(10)
        val r=Recipe943()
        Tone972.put(r.layers.first(),p)
        val l=Recipe943.read(r.encode()).layers.first()
        assertEquals(p,Tone972.from(l))
        val v=doubleArrayOf(.8,.3,.7)
        Paint943.Table(l).map(v)
        assertEquals(v[0],v[1],1e-6);assertEquals(v[1],v[2],1e-6)
    }
    @Test fun movieExportAxes(){
        val lut=MonitorCube942(0,100,0,Tone972.Engine(Tone972.base())).mediaCube()
        assertEquals(0xffff0000.toInt(),lut[32][0][0])
        assertEquals(0xff00ff00.toInt(),lut[0][32][0])
        assertEquals(0xff0000ff.toInt(),lut[0][0][32])
        assertEquals(0xff4080bf.toInt(),lut[8][16][24])
    }
    @Test fun importedCubeOrder(){
        val f=File.createTempFile("grade",".cube")
        try{
            f.writeText("LUT_3D_SIZE 2\n"+(0..7).joinToString("\n"){"${it/4} ${it/2%2} ${it%2}"})
            val p=Tone972.base().apply{putAll(Tone972.readCube(f,'B'));put("Cube B",100)}
            val v=doubleArrayOf(.7,.4,.2)
            Tone972.Engine(Tone972.decode(Tone972.encode(p))).map(v)
            assertArrayEquals(doubleArrayOf(.2,.4,.7),v,.005)
        }finally{f.delete()}
    }
    @Test fun shadowsAndColourOrdering(){
        val p=Tone972.preset(1);p["Stock"]=22
        fun grade():Int {
            val v=doubleArrayOf(.3,.6,.22)
            Tone972.Engine(p).map(v)
            return Tone972.pack(v)
        }
        val after=grade();p["Before"]=1;assertNotEquals(after,grade())
        p["Cube A"]=0
        val v=doubleArrayOf(.3,.6,.22)
        Tone972.Engine(p).map(v)
        val lut=MonitorCube942(0,100,0,Tone972.Engine(p))
        val rgb=lut.pixel(0xff4d9938.toInt())
        for(i in 0..2)assertEquals(v[i],((rgb shr (16-8*i)) and 255)/255.0,.025)
    }
}
