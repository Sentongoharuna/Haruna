package com.sentongoharuna.pulse

import android.Manifest.permission.*
import org.junit.Assert.*
import org.junit.Test

class WidgetAccess107Test {
    private fun list(sdk:Int,dialer:Boolean=false)=WidgetAccess107Activity.groups(sdk,dialer).values.flatten()

    @Test fun versionGates(){
        assertFalse(BLUETOOTH_CONNECT in list(30))
        assertTrue(BLUETOOTH_CONNECT in list(31))
        assertFalse(POST_NOTIFICATIONS in list(32))
        assertFalse(NEARBY_WIFI_DEVICES in list(32))
        assertTrue(list(33).containsAll(listOf(POST_NOTIFICATIONS,NEARBY_WIFI_DEVICES)))
    }
    @Test fun restrictedLogAndNoWrites(){
        for(sdk in 24..36){
            val p=list(sdk)
            assertFalse(READ_CALL_LOG in p)
            assertTrue(READ_CALL_LOG in list(sdk,true))
            assertFalse(WRITE_CONTACTS in p || WRITE_CALENDAR in p)
            assertEquals(p.size,p.distinct().size)
            assertTrue(p.containsAll(listOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION,READ_CALENDAR,READ_CONTACTS,CAMERA,RECORD_AUDIO)))
        }
    }
    @Test fun gridsHaveNativeTargets(){
        assertEquals(41,Ids126.providers.toSet().size)
        for(i in 1..40){
            assertTrue(Grids107.height[i]>300)
            assertTrue(Grids107.cells[i].size in 1..Ids126.hits.size)
            Grids107.cells[i].forEachIndexed{j,n->assertTrue(n in 1..Ids126.hits[j].size)}
        }
    }
}
