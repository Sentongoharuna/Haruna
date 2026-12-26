package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Release34Test {
    @Test fun compareOriginalSamples(){
        assertTrue(Receipt34.compare(300,300).contains("accounted"))
        assertTrue(Receipt34.compare(300,298).startsWith("2 fewer"))
        assertTrue(Receipt34.compare(300,301).contains("1 additional"))
        assertTrue(Receipt34.compare(0,0).contains("unavailable"))
        assertTrue(Receipt34.compare(1,-1).contains("unavailable"))
    }
    @Test fun compressionEvidencePerChannel(){
        val p=Plateau34()
        repeat(8){i->
            p.add(0,if(i%2==0)32767 else -32768,i.toLong())
            p.add(1,if(i<2)0 else -26000+i,i.toLong())
        }
        assertEquals(1,p.runs)
        assertEquals(2L,p.at)
        assertEquals(6,p.longest)
        repeat(4){p.add(0,30000,8L+it)}
        assertEquals(2,p.runs)
        assertEquals(2L,p.at)
    }
    @Test fun noPlateauOnSilenceOrShortPeak(){
        val p=Plateau34()
        repeat(20){p.add(0,if(it<3)32767 else 0,it.toLong())}
        assertEquals(0,p.runs)
        assertEquals(-1L,p.at)
    }
    @Test fun localTurns(){
        val p=Prompt34()
        fun prompt()=p.build("what next?","Shoot",null,0,0,25,1,0,0,-3,0)
        repeat(5){p.add("Turn"+it,"r".repeat(500))}
        val s=prompt()
        assertFalse(s.contains("Turn1"))
        assertTrue(s.contains("Turn2"))
        assertTrue(s.endsWith("what next?"))
        assertFalse(s.contains("ISO")||s.contains("dBFS")||s.contains("r".repeat(311)))
        p.clear()
        assertFalse(prompt().contains("Turn"))
    }
    @Test fun signalEvidence(){
        assertTrue(Radio34.signal(emptyList()).contains("No BLE signal"))
        assertTrue(Radio34.signal(listOf(-91,-48,-85)).contains("Weak"))
        assertTrue(Radio34.signal(listOf(-51,-62,-79)).contains("Variable"))
        assertTrue(Radio34.signal(listOf(-65,-42)).contains("-53.5 dBm"))
        assertTrue(Radio34.signal(listOf(-57,-50,-58)).contains("-57 dBm"))
    }
    @Test fun depthRequiresStableSubjectInSameTake(){
        val gate=Subject34()
        val fleck=FloatArray(10000){if(it<50).95f else 0f}
        val ghost=FloatArray(10000){.70f}
        val person=FloatArray(10000){if(it in 100..1800).97f else .04f}
        assertFalse(gate.accept(fleck,1,0))
        assertFalse(gate.accept(ghost,1,150))
        assertFalse(gate.accept(person,1,300))
        assertFalse(gate.accept(person,1,450))
        assertTrue(gate.accept(person,1,550))
        assertFalse(gate.accept(person,2,600))
        assertFalse(gate.accept(person,2,1300))
        assertFalse(gate.accept(person,2,1500))
        assertTrue(gate.accept(person,2,1550))
        assertFalse(gate.accept(fleck,2,1600))
        assertFalse(gate.accept(person,2,1700))
    }
}
