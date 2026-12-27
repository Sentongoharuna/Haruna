package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class RecordRecovery9721Test {
    @Test fun everyPressureLevelAllowsCaptureAndShedsOptionalWork(){
        for(level in -2..6){
            assertEquals(level>=3,RecordPressure9721.reduceExtras(level))
            assertNotEquals(Heat942.Action.PAUSE,Heat942.action(level,true,true,true))
            assertNotEquals(Heat942.Action.PAUSE,Heat942.action(level,false,false,false))
        }
    }
    @Test fun thermalWarningsDoNotDemandAnotherPress(){
        assertFalse(RecordPressure9721.needsPrompt(emptyList()))
        assertFalse(RecordPressure9721.needsPrompt(listOf("THERMAL MEASURED SEVERE","THERMAL CRITICAL")))
        assertTrue(RecordPressure9721.needsPrompt(listOf("THERMAL SEVERE","LOW STORAGE")))
    }
    @Test fun monitoringBudgetRestoresWithoutChangingCameraRate() {
        assertEquals(340L,RecordPressure9721.delay(0,340))
        assertEquals(1200L,RecordPressure9721.delay(2,340))
        assertEquals(2600L,RecordPressure9721.delay(3,340))
        assertEquals(3800L,RecordPressure9721.delay(3,3800))
        assertEquals(340L,RecordPressure9721.delay(1,340))
    }
}
