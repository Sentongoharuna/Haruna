package com.sentongoharuna.pulse
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID
class VideoPolicy78Test{
    @Test fun requiresFreshAnswer(){
        val gate=VideoGate78()
        val id=UUID.randomUUID().toString()
        assertTrue(gate.request(id,true,10))
        assertFalse(gate.valid(id))
        assertFalse(gate.accept(id,true,15))
        assertFalse(gate.accept(UUID.randomUUID().toString(),false,15))
        assertTrue(gate.accept(id,false,20))
        assertTrue(gate.valid(id))
        gate.clear();assertFalse(gate.valid(id))
        assertFalse(gate.request(id,false,22))
    }
    @Test fun expiryAndCollision(){
        val g=VideoGate78()
        val id=UUID.randomUUID().toString()
        assertTrue(g.request(id,false,1))
        assertFalse(g.request(UUID.randomUUID().toString(),true,20))
        assertFalse(g.accept(id,true,30001))
        assertFalse(g.valid(id))
    }
    @Test fun fastReductionAndDelayedRecovery(){
        val r=Rate78()
        assertEquals(0,r.sample(3000000.0,.1,.12))
        repeat(2){assertEquals(0,r.sample(2500000.0,.05,0.0))}
        assertEquals(1,r.sample(2500000.0,.05,0.0))
        repeat(3){r.sample(2500000.0,.05,.01)}
        assertEquals(2,r.level)
        assertEquals(1,r.sample(850000.0,.1,.01))
        assertEquals(0,r.sample(380000.0,.1,.01))
        assertEquals(0,r.sample(-1.0,-1.0,-1.0))
    }
}
