package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class GlassProfile93Test {
    @Test fun precisionDialStepsAndGap(){
        for (n in 2..120) for(i in 0 until n)
            assertEquals(i,DialScale93.index(DialScale93.angle(i,n),n))
        assertEquals(4,DialScale93.index(60f,5))
        assertEquals(0,DialScale93.index(120f,5))
    }
    private val defaults=GlassProfile93.clean(emptyMap<String,Int>())
    @Test fun defaultGlassAndClassicAreSeparate(){
        assertEquals(0,defaults["base"])
        val updated=defaults+mapOf("palette" to 4,"reach" to 2)
        val classic=GlassProfile93.decode(updated+("base" to 1))
        assertEquals(updated,GlassProfile93.decode(classic+("base" to 0)))
    }
    @Test fun everyChoiceRoundTrips(){
        for((key,opt) in GlassProfile93.options)for(value in opt.labels.indices){
            val draft=defaults+(key to value)
            assertEquals(draft,GlassProfile93.decode(draft))
        }
    }
    @Test fun rejectMalformedOrPrivateData(){
        for(input in listOf(defaults+("account" to 1),defaults-"base",defaults+("power" to -1),
            defaults+("pace" to 3000),defaults+("base" to "0"))){
            assertTrue(runCatching{GlassProfile93.decode(input)}.isFailure)
        }
    }
    @Test fun preserveDefaultsOnInvalidLocalValues(){
        assertEquals(defaults,GlassProfile93.clean(mapOf("palette" to 6,"reach" to -1,"bogus" to "no")))
    }
    @Test fun userPowerAndCaptureConstraints(){
        assertEquals(1,GlassProfile93.budget(1,false,false,false))
        assertEquals(2,GlassProfile93.budget(1,true,false,false))
        assertEquals(2,GlassProfile93.budget(1,false,true,false))
        assertEquals(2,GlassProfile93.budget(0,false,false,true))
    }
    @Test fun boundedExpansion(){
        assertEquals((0..4).toList(),(-12..26).map(GlassProfile93::clampLevel).distinct())
    }
}
