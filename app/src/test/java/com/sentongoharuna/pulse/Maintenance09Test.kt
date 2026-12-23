package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Maintenance09Test{
    @Test fun allAlertOrders(){
        assertEquals(24,Order09.ranks.toSet().size)
        for(i in 0..23)assertEquals(listOf(0,1,2,3),Order09.order(i).sorted())
        assertEquals(Order09.order(0),Order09.order(99))
    }
    @Test fun previousAppearanceImportsSafely(){
        val current=GlassProfile93.clean(mapOf("base" to 1,"palette" to 5,"touch" to 2))
        assertEquals(current,GlassProfile93.decode(current-"rank"))
        assertTrue(runCatching{GlassProfile93.decode((current-"rank")+("number" to 5))}.isFailure)
        assertTrue(runCatching{GlassProfile93.decode(current+("rank" to 24))}.isFailure)
    }
    @Test fun avoidConflatingEqualSimAndDuTimestamps(){
        assertEquals(listOf(false to 1,true to 0,true to 1,false to 0),Order09.merge(listOf(2L,8L),listOf(8L,4L)))
    }
    @Test fun duOnlyAndHistoryCap(){
        val times=(0L..190L).toList()
        val items=Order09.merge(emptyList(),times)
        assertEquals(100,items.size)
        assertEquals(true to 190,items.first())
        assertEquals(true to 91,items.last())
    }
    @Test fun sixWidgetBreakpoints(){
        assertEquals(0 to 1,Order09.widget(44,44))
        assertEquals(0 to 2,Order09.widget(100,44))
        assertEquals(0 to 4,Order09.widget(100,98))
        assertEquals(0 to 0,Order09.widget(210,98))
        assertEquals(1 to 0,Order09.widget(210,153))
        assertEquals(2 to 0,Order09.widget(210,236))
    }
}
