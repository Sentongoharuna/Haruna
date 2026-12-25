package com.sentongoharuna.pulse
import kotlin.math.*
import org.junit.Test
import org.junit.Assert.*

class Studio942Test {
    @Test fun allTwelveLooks(){
        val signatures=mutableSetOf<List<Int>>()
        for(id in 1..12){
            val result=mutableListOf<Int>()
            for(i in 0..64){
                val r=i/64.0
                val x=doubleArrayOf(r,.31,.23)
                Prism942.map(x,id)
                assertTrue(x.all{it.isFinite()&&it in 0.0..1.0})
                if(id==12)assertEquals(x[0],x[2],1e-6)
                result.add(Prism942.rgb(r,.31,.23,id,100,0))
                assertEquals(Prism942.rgb(r,.31,.23,0,100,0),Prism942.rgb(r,.31,.23,id,0,0))
            }
            assertTrue(signatures.add(result))
        }
        assertEquals(12,signatures.size)
    }
    @Test fun transferAndReference(){
        assertEquals(.409,Prism942.signal(.18),.002)
        assertEquals(.18,Prism942.linear(Prism942.signal(.18)),.0001)
        assertEquals(1.0,Prism942.hlg(1.0),1e-6)
        assertEquals(.083333,Prism942.hlg(.5),1e-5)
        assertEquals(.203,Prism942.hlg(.75).pow(1.2),.001)
        for(peak in listOf(600,1000,1500)){
            var prev=-1.0
            for(i in 0..1023){
                val x=DoubleArray(3){i/1023.0}
                Prism942.map(x,0,inputHlg=true,peak=peak)
                assertTrue(x[0]>=prev-1e-8)
                assertEquals(x[0],x[2],1e-5)
                prev=x[0]
            }
        }
    }
    @Test fun blackWhiteAndHeadroom(){
        assertEquals(0.0,Prism942.code(64.0,true,10),0.0)
        assertEquals(1.0,Prism942.code(940.0,true,10),0.0)
        assertTrue(Prism942.code(1023.0,true,10)>1)
        assertEquals(1.0,Prism942.code(255.0,false,8),0.0)
        assertTrue(Prism942.code(0.0,true,8)<0)
        val white=doubleArrayOf(1.2,1.2,1.2)
        Prism942.map(white,0,shoulder=70)
        assertTrue(white[0] in .75..1.0)
    }
    @Test fun focus(){
        assertEquals(.5,Prism942.progress(.5,true),0.0)
        assertEquals(1.0,Prism942.progress(1.5,false),0.0)
        assertTrue(Prism942.progress(.25,true)<.25)
        assertEquals(2.0,Prism942.panSeconds(20000000),.001)
    }
    @Test fun labInversion(){
        for(i in 0..1023){
            val x=i/1023.0
            val v=CineMath94.encodeStudy(Prism942.hlg(x)/Prism942.hlg(.75))
            assertEquals(x,Prism942.labToHlg(v),1e-6)
        }
    }
    @Test fun thermalState(){
        assertEquals(Heat942.Action.PAUSE,Heat942.action(0,false,false,true))
        assertEquals(Heat942.Action.PAUSE,Heat942.action(0,false,true,false))
        assertEquals(Heat942.Action.RUN,Heat942.action(0,true,true,false))
        assertEquals(Heat942.Action.THROTTLE,Heat942.action(2,false,false,false))
        for(level in 2..6){
            assertEquals(Heat942.Action.THROTTLE,Heat942.action(level,false,false,false))
            assertEquals(Heat942.Action.THROTTLE,Heat942.action(level,true,true,false))
            assertEquals(Heat942.Action.PAUSE,Heat942.action(level,false,true,false))
            assertTrue(Heat942.warning(level).isNotEmpty())
        }
    }
    @Test fun previewCubeParity(){
        val c=MonitorCube942(3,100,0)
        for(p in listOf(0x007f80,0x123456,0x83901f,0xffffff,0x000000,0x4fafcb)){
            val q=c.pixel(p)
            val expected=Prism942.rgb((p shr 16)/255.0,((p shr 8) and 255)/255.0,(p and 255)/255.0,3,100,0)
            for(i in listOf(0,8,16))assertTrue(abs((q shr i and 255)-(expected shr i and 255))<=2)
        }
    }
}
