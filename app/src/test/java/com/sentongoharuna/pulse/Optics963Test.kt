package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Optics963Test {
    @Test fun neutralDefaults(){
        val f=Layer943()
        assertFalse(Optics963.active(f))
        assertEquals(0,f["Colour target"])
        assertEquals(0,f["Delivery fps"])
        assertEquals(50,f["Centre Y"])
        assertEquals(2,f["Gauge"])
        f["Halation"]=1
        assertTrue(Optics963.active(f))
        assertEquals(4,Optics963.gauges.distinct().size)
    }
    @Test fun colourRoundTrips(){
        for(i in 0..3)for(v in listOf(doubleArrayOf(.7,.3,.2),doubleArrayOf(.4,.6,.8),doubleArrayOf(.01,.01,.01))){
            val encoded=v.clone()
            Optics963.convert(encoded,i)
            if(i!=0)assertFalse(encoded.contentEquals(v))
            Optics963.normalize(encoded,i)
            assertArrayEquals(v,encoded,.0001)
        }
    }
    @Test fun legalOutputAndWhite(){
        for(index in 0..4){
            val white=DoubleArray(3){1.0}
            Optics963.convert(white,index)
            for(x in white)assertEquals(if(index==4).75 else 1.0,x,.000001)
            for(r in 0..10)for(g in 0..10)for(b in 0..10){
                val rgb=doubleArrayOf(r*.1,g*.1,b*.1)
                Optics963.convert(rgb,index)
                assertTrue(rgb.all{it in 0.0..1.0})
            }
        }
    }
    @Test fun noLogGuess(){
        assertEquals(0,Optics963.incoming("bt2020nc","bt2020","unknown"))
        assertEquals(0,Optics963.incoming("bt2020nc","bt2020","smpte2084"))
        assertEquals(3,Optics963.incoming("bt2020nc","bt2020","bt2020-10"))
        assertEquals(2,Optics963.incoming("bt709","smpte432","iec61966-2-1"))
    }
    @Test fun isolateHighlights(){
        val f=Layer943()
        fun light(value:Double)=DoubleArray(3){value}.also{Optics963.spill(it,f)}
        assertArrayEquals(DoubleArray(3),light(.5),.00001)
        assertTrue(light(.9)[0]>light(.85)[0])
        f["Halo hue"]=240
        assertTrue(light(.9)[2]>light(.9)[0])
        f["Halo colour"]=0
        assertEquals(light(.8)[1],light(.8)[2],.00001)
    }
    @Test fun lockGrainAndTiming(){
        assertEquals(Optics963.texture(20,false,5),Optics963.texture(20,false,8))
        assertNotEquals(Optics963.texture(20,true,5),Optics963.texture(20,true,8))
        for((i,rate) in Optics963.rates.withIndex())if(i>0){
            assertEquals("1:"+rate.substringBefore("/"),Optics963.timebase(i))
        }
    }
}
