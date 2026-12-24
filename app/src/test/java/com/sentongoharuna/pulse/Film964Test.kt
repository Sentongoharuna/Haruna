package com.sentongoharuna.pulse

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class Film964Test{
    @Test fun revisionsBranch(){
        val h=Revisions964()
        repeat(29){h.push(it.toString())}
        assertEquals(24,h.previous)
        assertEquals("27",h.move(-1))
        h.push("27")
        assertEquals("28",h.move(1))
        h.move(-1);h.push("new")
        assertNull(h.move(1));assertEquals("27",h.move(-1))
    }
    @Test fun suggestedStocks(){
        for(c in listOf(0,0xffffff,0xff0000,0x007700,0x888888)){
            val ids=Film964.recommendations(IntArray(10){c}).second
            assertTrue(ids.all{Film961.valid(it)})
            assertEquals(3,ids.distinct().size)
        }
    }
    @Test fun boundedPrint(){
        val f=Layer943()
        val v=doubleArrayOf(.2,.5,.8);val orig=v.clone()
        Film964.chemistry(f,v);assertArrayEquals(orig,v,1e-10)
        for(k in Film964.keys.take(3)){
            f.p.clear();f[k]=60
            val x=orig.clone();Film964.chemistry(f,x)
            assertFalse(x.contentEquals(orig));assertTrue(x.all{it in 0.0..1.0})
        }
    }
    @Test fun stockBlend(){
        fun sample(a:Int,b:Int,mix:Int):DoubleArray{
            val layer=Layer943()
            layer["Look"]=a;layer["Second stock"]=b;layer["Stock blend"]=mix
            return doubleArrayOf(.33,.46,.65).also{Paint943.Table(layer).map(it)}
        }
        val a=sample(20,18,0);val b=sample(18,20,0);val c=sample(20,18,50)
        assertArrayEquals(DoubleArray(3){(a[it]+b[it])/2},c,.000001)
        assertArrayEquals(b,sample(20,18,100),.000001)
    }
    @Test fun cubeIsCreativeOnly(){
        val tmp=File.createTempFile("grade964",".cube")
        try{
            val r=Recipe943();r.layers.first()["Look"]=20
            Film964.creative(tmp,r,33)
            assertEquals(33,Render943.validate(tmp))
            assertTrue(runCatching{Render943.checkedInput(tmp,"Samsung Log 2020")}.isFailure)
            r.layers.first()["Shape"]=1
            assertTrue(runCatching{Film964.creative(tmp,r,33)}.isFailure)
        }finally{tmp.delete()}
    }
    @Test fun timing(){
        assertTrue(Film964.timing("30000/1001",4).startsWith("Rate matches"))
        assertTrue(Film964.timing("30/1",4).contains("rounding"))
        assertTrue(Film964.timing("0/0",3).contains("unavailable"))
        val good="Requested rate measured"
        assertFalse(Film964.capture(good,good,20.0,1,false).contains("both streams"))
        assertFalse(Film964.capture(good,"",20.0,0,false).contains("both streams"))
        assertTrue(Film964.capture(good,good,20.0,0,false).contains("both streams"))
    }
    @Test fun comparison(){
        for(kind in 1..3)assertTrue(Review964(kind).comparison)
        assertFalse(Review964(4).comparison)
        assertTrue(Review964(5).frame)
        assertTrue(runCatching{Review964(1,-2.0)}.isFailure)
    }
}
