package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Match982Test{
    private fun flat(rgb:Int)=Match982.sample(IntArray(49){rgb or (255 shl 24)})
    private val src=flat(0x535353)
    private val target=flat(0x95bdc9)
    private fun m(opts:Match982.Settings)=Match982.fit(src,listOf(target to 100),opts)
    @Test fun offIsExact(){
        val engine=Tone972.Engine(m(Match982.Settings(strength=0)))
        val v=doubleArrayOf(.255,.736,.939)
        val expected=v.clone()
        engine.map(v)
        assertArrayEquals(expected,v,0.0)
    }
    @Test fun movesTowardReference(){
        val e=Match982.Engine(m(Match982.Settings(100,0,0)))
        val next=flat(e.pixel(0xff535353.toInt()))
        for(i in listOf(0,4,5,6))assertTrue(abs(next.d[i]-target.d[i])<abs(src.d[i]-target.d[i]))
    }
    @Test fun darkSkinGuard(){
        fun shift(n:Int):Double{
            val v=doubleArrayOf(.39,.25,.14)
            val orig=v.clone()
            Match982.Engine(m(Match982.Settings(100,n))).map(v)
            return v.indices.sumOf{abs(orig[it]-v[it])}
        }
        assertTrue(shift(100)<shift(0)*.4)
    }
    @Test fun fourWeights(){
        val combined=Match982.blend(listOf(src to 20,target to 20,target to 40,src to 0))
        assertEquals((src.d[0]+3*target.d[0])/4,combined[0],1e-9)
        assertTrue(runCatching{Match982.blend(List(5){src to 1})}.isFailure)
        assertTrue(runCatching{Match982.blend(listOf(src to 0))}.isFailure)
    }
    @Test fun normaliseWithoutReference(){
        val engine=Match982.Engine(Match982.fit(src,emptyList(),Match982.Settings(expose=100)))
        assertTrue(flat(engine.pixel(0xff535353.toInt())).d[0]>src.d[0])
    }
    @Test fun lightingLimitsCrossSceneChanges(){
        val a=m(Match982.Settings(lighting=1));val b=m(Match982.Settings(lighting=0))
        assertTrue(a.getValue("m98.d1")<b.getValue("m98.d1"))
    }
    @Test fun atlasAndStudioAgree(){
        val params=m(Match982.Settings(82,45,1,5,10,26,32))
        val table=MonitorCube942(0,100,0,Tone972.Engine(params))
        val layer=Layer943();Tone972.put(layer,params)
        val editor=Paint943.Table(layer)
        for(i in table.cells.indices step 101){
            val v=doubleArrayOf(i%33/32.0,i/1089/32.0,i/33%33/32.0)
            editor.map(v)
            for(c in 0..2){
                assertTrue(v[c] in 0.0..1.0)
                assertEquals(v[c],((table.cells[i] shr (16-8*c)) and 255)/255.0,.005)
            }
        }
    }
    @Test fun softwareLogRoundTrip(){
        val encoder=Tone972.Engine(Match982.log())
        for(i in 0..1024){
            val x=i/1024.0
            val v=DoubleArray(3){x}
            encoder.map(v)
            Profile982.normalize(v,Profile982.DU)
            assertEquals(x,v[0],.00026)
        }
    }
    @Test fun logC3GreyAndBlack(){
        assertEquals(.18,Profile982.arri(.3910068),.0001)
        assertEquals(0.0,Profile982.arri(.092809),1e-7)
        val v=DoubleArray(3){.3910068}
        Profile982.normalize(v,Profile982.ARRI)
        v.forEach{assertEquals(Prism942.signal(.18),it,.001)}
    }
    @Test fun pqAndGamut(){
        assertEquals(100.0,Profile982.nits(.50807842),.001)
        assertEquals(10000.0,Profile982.nits(1.0),1e-5)
        for(i in 1..3){
            val v=doubleArrayOf(.52,.41,.39)
            Optics963.convert(v,i);Profile982.normalize(v,i)
            assertArrayEquals(doubleArrayOf(.52,.41,.39),v,.0001)
        }
    }
    @Test fun doNotGuessLogFromGamut(){
        assertTrue(Profile982.identify("unknown","bt2020nc","bt2020","yuv420p10le","").startsWith("Unspecified"))
        assertEquals("Sony S-Log3",Profile982.hint("Gamma=S-Log3"))
        assertTrue(Profile982.identify("smpte2084","bt2020nc","bt2020","yuv420p10le","").contains("HDR10"))
        assertEquals("HLG10",Profile982.identify("arib-std-b67","bt2020nc","bt2020","yuv420p10le",""))
    }
}
