package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Coach951Test {
    private val rules=Rules951
    @Test fun stageAndProjectStateIsIndependent(){
        assertEquals(rules.jobs.size,rules.extra.size)
        val keys=rules.jobs.indices.flatMap{j->
            assertEquals(6,rules.extra[j].size)
            Guidance95.stages.indices.map{n->rules.taskKey(j,n,0)}
        }
        assertEquals(keys.size,keys.toSet().size)
        assertEquals("check/0/0",keys.first())
    }
    @Test fun combinedLimitUsesShorterResource(){
        assertTrue(rules.runtime(null,25).contains("pending"))
        assertTrue(rules.runtime(48,25).contains("25 min"))
        assertTrue(rules.runtime(12,25).contains("storage limited"))
    }
    @Test fun warningsNeedASustainedTrend(){
        assertNull(rules.heat(399,360,1000,2))
        assertNull(rules.heat(389,390,120000,2))
        assertNotNull(rules.heat(398,380,120000,2))
        assertNull(rules.heat(398,380,120000,3))
    }
    @Test fun powerRiskReflectsInputs(){
        val load=rules.load(2160,60,true,true,80)
        listOf("4K","frame rate","HDR","grade","blur").forEach{assertTrue(load.contains(it))}
        assertFalse(rules.load(720,25,false,false,0).contains("blur"))
    }
    @Test fun useNeutralCentreCautiously(){
        assertNull(rules.cast(8.0,100.0,100.0))
        assertNull(rules.cast(130.0,128.0,129.0))
        assertTrue(rules.cast(180.0,154.0,127.0)!!.contains("warm"))
        assertTrue(rules.cast(126.0,184.0,130.0)!!.contains("green"))
    }
    @Test fun measuredFaceEdge(){
        assertNotNull(rules.head(-.01f))
        assertNull(rules.head(.15f))
        assertNotNull(rules.head(.42f))
    }
    @Test fun gradesFollowScene(){
        assertTrue(Session951.scene(IntArray(256){0x070707}).contains("Night"))
        assertTrue(Session951.scene(IntArray(256){0xffffff}).contains("clipping risk"))
        assertTrue(Session951.scene(IntArray(256){0xe6e6e6}).contains("retain detail"))
        assertTrue(Session951.scene(IntArray(256){0x808080},true).contains("Portrait"))
    }
    @Test fun hdrExportAndNoUpscaling(){
        assertTrue(rules.export(2,2160,true,true).contains("Main10"))
        assertTrue(rules.export(0,720,true,false).contains("Tone-map"))
        assertTrue(rules.export(1,720,false,false).contains("720p"))
    }
    @Test fun soundSummaryIgnoresInvalidLevels(){
        val l=Levels951()
        repeat(24){l.feed(Double.NaN);l.feed(-1.0)}
        assertTrue(l.summary().contains("Insufficient"))
        repeat(30){l.feed(.055)}
        assertTrue(l.summary().contains("Persistent"))
        l.feed(.99)
        assertTrue(l.summary().contains("distortion"))
    }
    @Test fun diagnosisDoesNotCopySensitiveErrors(){
        val secret="user@example.com"
        listOf(java.io.FileNotFoundException(secret),java.net.UnknownHostException(secret),SecurityException(secret),java.net.SocketTimeoutException(secret)).forEach{assertFalse(rules.transfer(it).contains(secret))}
    }
    @Test fun skillAndLanguage(){
        assertTrue(rules.explain("Set ISO",0,"ISO").contains("sensitivity"))
        assertEquals("Set ISO",rules.explain("Set ISO",1,"ISO"))
        assertTrue(rules.explain("Check",2,"shutter").contains("180"))
        assertTrue(Teaching951.rows.all{it.size==5})
        assertEquals(0,Teaching951.follow("why"))
        assertEquals(-1,Teaching951.follow("previous step"))
        assertTrue(Teaching951.expand("too dim","Camera").contains("low light"))
    }
}
