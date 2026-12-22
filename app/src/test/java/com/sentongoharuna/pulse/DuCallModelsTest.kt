package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class DuCallModelsTest {
    @Test fun contactHitsPreserveOffsets(){
        assertEquals(listOf(5..9),duHits("+256 70 12 55","7012",true))
        assertEquals(listOf(0..1,4..5),duHits("DU, du","du"))
        assertTrue(duHits("123","()",true).isEmpty())
        assertTrue(duHits("0789","name",true).isEmpty())
    }
    @Test fun ackAfterRetryIsIdempotent(){
        val a=DuJournal("1");val b=DuJournal("1")
        val m=a.write("hello")
        m.state=DuDelivery.Failed
        assertTrue(b.received(m.id,m.body))
        assertFalse(b.received(m.id,m.body))
        assertEquals(1,b.lines.size)
        assertEquals(1,a.unsent().size)
        a.delivered(m.id);a.delivered(m.id)
        assertTrue(a.unsent().isEmpty())
        assertEquals("Me: hello",a.snapshot())
        assertEquals("Peer: hello",b.snapshot())
        assertTrue(DuJournal("2").lines.isEmpty())
    }
    @Test fun consentIsBoundAndSingleUse(){
        val token=DuExportGrant("call","peer","request",50,"approved")
        assertNull(token.take("call","peer",1))
        assertFalse(token.approve("other","peer","request",2))
        assertFalse(token.approve("call","wrong","request",2))
        assertFalse(token.approve("call","peer","stale",2))
        assertTrue(token.approve("call","peer","request",3))
        assertEquals("approved",token.take("call","peer",4))
        assertNull(token.take("call","peer",5))
        assertFalse(DuExportGrant("c","p","r",20,"").approve("c","p","r",21))
    }
    @Test fun handoffChecksBothMediaPathsAndCopy(){
        val g=DuMoveGate("tx",500)
        assertFalse(g.ready("tx",1))
        g.local=true;g.copied=true
        assertFalse(g.ready("tx",2))
        g.other=true
        assertFalse(g.ready("stale",3))
        assertTrue(g.ready("tx",4))
        assertFalse(g.ready("tx",500))
        g.cancelled=true
        assertFalse(g.ready("tx",5))
    }
    @Test fun noteAndDraftExcluded(){
        val a=DuJournal("1")
        a.restoreSent("abc","ok")
        a.note="secret";a.draft="private"
        a.write("undelivered")
        assertEquals("Me: ok",a.snapshot())
    }
}
