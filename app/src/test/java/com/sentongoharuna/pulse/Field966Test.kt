package com.sentongoharuna.pulse

import java.io.File
import kotlin.math.roundToLong
import org.junit.Assert.*
import org.junit.Test

class Field966Test {
    @Test fun fractionalCadence(){
        for(n in listOf(24,30,60)){
            val rate=n*1000.0/1001
            val times=(0 until (rate*120).toInt()).map{(it*1e6/rate).roundToLong()}
            assertEquals(rate,Field966.window(times,120),.00001)
            assertTrue(Field966.worst(times.reversed(),rate) in 0.0..0.0001)
            assertEquals(0.0,Field966.window(times.take(500),120),0.0)
        }
    }

    @Test fun localDelayWithCleanAverage(){
        val times=(0..900).map{(it*1e6/30).roundToLong()+if(it in 200..400)15000L else 0L}
        assertEquals(30.0,Field966.window(times,30),0.0)
        assertTrue(Field966.worst(times,30.0)>.09)
    }

    @Test fun requireEveryMeasurement(){
        fun verdict(period:Double=29.97,file:Double=29.97,worst:Double=.001,clean:Boolean=true,
                    complete:Boolean=true,hot:Boolean=false)=
            Field966.judge(29.97,120,file,29.97,period,worst,clean,complete,hot)
        val ok=verdict()
        assertTrue(ok.startsWith("Rate measured"))
        for(v in listOf(verdict(0.0),verdict(30.0),verdict(file=29.98),verdict(worst=.2),verdict(worst=-1.0),
            verdict(clean=false),verdict(complete=false),verdict(hot=true),verdict(Double.NaN)))assertNotEquals(ok,v)
    }

    @Test fun onlyAllowCompatibleSignals(){
        fun checkSignal(pixel:String="yuv420p10le",transfer:String="unknown",range:String="tv",matrix:String="bt2020nc")=
            Field966.conflict(pixel,matrix,"bt2020",transfer,range)
        assertNull(checkSignal())
        assertNull(checkSignal(range="pc",transfer=""))
        for(t in listOf("arib-std-b67","smpte2084","bt709"))assertNotNull(checkSignal(transfer=t))
        assertNotNull(checkSignal("yuv420p"))
        assertNotNull(checkSignal(range=""))
        assertNotNull(checkSignal(matrix="bt709"))
    }

    @Test fun importChecksCubeStructureAndProfile(){
        val f=File.createTempFile("field966",".cube")
        try{
            val cube="LUT_3D_SIZE 2\n"+"0 0 0\n".repeat(8)
            fun read(text:String)=Field966.importCube(text.byteInputStream(),f)
            assertEquals(2,read(cube))
            for(bad in listOf(cube.dropLast(6),"DOMAIN_MAX 1 2 1\n"+cube,"# Apple Log\n"+cube))
                assertTrue(runCatching{read(bad)}.isFailure)
        }finally{f.delete()}
    }

    @Test fun budgetIncludesReserve(){
        assertEquals(2100000000L,Field966.estimate(120,2160,100,30))
        assertTrue(Field966.estimate(120,2160,0,60)>Field966.estimate(120,2160,0,30))
    }
}
