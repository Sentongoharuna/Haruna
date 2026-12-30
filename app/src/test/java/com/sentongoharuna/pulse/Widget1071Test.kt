package com.sentongoharuna.pulse

import android.Manifest.permission.*
import org.junit.Assert.*
import org.junit.Test

class Widget1071Test {
    @Test fun permissionsMatchSetup(){
        for(sdk in 24..36)for(dialer in listOf(false,true)){
            val allowed=WidgetAccess107Activity.groups(sdk,dialer).values.flatten()
            val all=(1..41).flatMap{n->
                val needed=WidgetChecks1071.permissions(n,sdk,dialer)
                assertEquals(needed.distinct(),needed)
                assertTrue(allowed.containsAll(needed))
                assertEquals(dialer && n in 15..16,READ_CALL_LOG in needed)
                assertEquals(n in setOf(31,33,36,37,40),READ_CALENDAR in needed)
                needed
            }
            assertEquals(allowed.toSet(),all.toSet())
            assertTrue(WidgetChecks1071.permissions(41,sdk,dialer).isEmpty())
        }
    }
    @Test fun navigationIsBoundedAndSkipsReselect(){
        val a=Trail1071.Stop("agenda")
        val b=Trail1071.Stop("entry")
        assertEquals(listOf(a),Trail1071.push(listOf(a),b,"entry"))
        assertEquals(listOf(a,b),Trail1071.push(listOf(a),b,"next"))
        assertEquals(emptyList<Trail1071.Stop>(),Trail1071.push(listOf(a,b),null,"new"))
        var stack=emptyList<Trail1071.Stop>()
        repeat(25){stack=Trail1071.push(stack,Trail1071.Stop("key$it"),"next")}
        assertEquals(16,stack.size)
        assertEquals("key9",stack.first().key)
        assertEquals("key24",stack.last().key)
    }
    @Test fun receiptIsPerCopyAndErrorsAreNotSuccess(){
        Delivery1071.send(1){}
        assertTrue(runCatching{Delivery1071.send(2){error("rejected")}}.isFailure)
        assertTrue(Delivery1071.read(1)!!.accepted)
        assertFalse(Delivery1071.read(2)!!.accepted)
        Delivery1071.clear(1)
        assertNull(Delivery1071.read(1))
        Delivery1071.clear(2)
    }
}
