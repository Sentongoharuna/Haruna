package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Camera973Test {
    @Test fun allSevenDefaultsAreLinkedAndOpaque(){
        val slots=IconLook973().slots
        assertEquals(7,slots.size)
        for(row in slots){assertEquals(1,row[3]);assertEquals(100,row[5])}
        slots[0][1]=0
        assertNotEquals(0,slots[1][1])
    }
    @Test fun everyPresetRoundTripsWithoutCollisions(){
        val data=IconLook973.presets.indices.map{IconLook973.preset(it).encode()}
        assertEquals(10,data.distinct().size)
        data.forEach{assertEquals(it,IconLook973.decode(it).encode())}
    }
    @Test fun rejectPartialCorruptOrNonportableInput(){
        val raw=IconLook973().encode()
        for(bad in listOf(raw.dropLast(3),raw+"|",raw.replaceFirst("DU973.1","DU973.2"),raw.replaceFirst(",100,",",101,"),raw.repeat(30),""))
            assertTrue(runCatching{IconLook973.decode(bad)}.isFailure)
    }
    @Test fun previewNeedsEvidenceBeforeRetry(){
        val c=Cadence973()
        assertFalse(c.stalled(50000))
        repeat(11){c.frame((it+1)*33333333L,it*33L)}
        assertFalse(c.stalled(6800));assertTrue(c.stalled(6900))
        c.clear();assertFalse(c.stalled(50000))
    }
    @Test fun skipOldSensorFramesAndRecoverFromTwoDelays(){
        val c=Cadence973()
        repeat(18){c.frame((it+1)*33333333L,it*33L)}
        c.frame(1,900)
        assertEquals(18,c.samples);assertEquals(0L,c.until)
        c.frame(700000000,1000);assertEquals(0L,c.until)
        c.frame(800000000,1100);assertEquals(5600L,c.until);assertEquals(2,c.gaps)
        c.clear();assertEquals(0L,c.until)
    }
    @Test fun distinguishEncoderStorageAndDeviceFaults(){
        assertTrue(Performance973.recording(3).contains("Storage"))
        assertTrue(Performance973.recording(6).contains("Encoder"))
        assertNull(Performance973.cameraError(null))
        assertTrue(Performance973.opening(SecurityException()).contains("permission"))
    }
}
