package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class RecordRecovery9721Test {
    @Test fun noStaleBlockAfterRecovery() {
        for(level in listOf(3,4,5,6)){
            assertTrue(RecordPressure9721.blocked(level))
            assertNotNull(RecordPressure9721.reason(level))
            for(safe in 0..2){
                assertFalse(RecordPressure9721.blocked(safe))
                assertNull(RecordPressure9721.reason(safe))
            }
        }
        assertNotNull(RecordPressure9721.reason(-2))
        assertNull(RecordPressure9721.reason(-1))
    }
    @Test fun monitoringBudgetRestoresWithoutChangingCameraRate() {
        assertEquals(340L,RecordPressure9721.delay(0,340))
        assertEquals(1200L,RecordPressure9721.delay(2,340))
        assertEquals(2600L,RecordPressure9721.delay(3,340))
        assertEquals(3800L,RecordPressure9721.delay(3,3800))
        assertEquals(340L,RecordPressure9721.delay(1,340))
    }
}
