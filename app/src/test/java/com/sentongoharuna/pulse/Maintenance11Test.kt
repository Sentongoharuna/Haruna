package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Maintenance11Test {
    @Test fun accurateEndpoints(){
        assertEquals(120 to 950,Note11.selection(1000,100,950,true,120))
        assertEquals(100 to 930,Note11.selection(1000,100,950,false,930))
    }
    @Test fun respectMinimum(){
        for(duration in listOf(100,350,351,305000)){
            for(ms in listOf(-1,0,20,350,duration+20)){
                val (lo,hi)=Note11.selection(duration,0,duration,true,ms)
                val (l,h)=Note11.selection(duration,lo,hi,false,ms)
                assertTrue(l>=0&&h<=duration&&h-l>=minOf(350,duration))
            }
        }
    }
    @Test fun illustratedHeaders(){
        assertEquals("Sound",Finish11.category("Voice notes"))
        assertEquals("Phone",Finish11.category("Recent calls"))
        assertEquals("Messages",Finish11.category("Messages"))
        assertEquals("Gallery",Finish11.category("Scan to PDF"))
        assertEquals("Settings",Finish11.category("Settings"))
    }
}
