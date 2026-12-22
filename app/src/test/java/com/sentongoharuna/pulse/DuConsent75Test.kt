package com.sentongoharuna.pulse

import com.sentongoharuna.du.Device75
import java.security.KeyPairGenerator
import java.security.Signature
import org.junit.Assert.*
import org.junit.Test

class DuConsent75Test {
    @Test fun allMustConsentAndTheAudienceCannotChange(){
        val v=DuCaptionVote()
        val pair=setOf("a","b")
        v.start("one",pair)
        assertFalse(v.accept("one","a"))
        assertFalse(v.accept("one","outsider"))
        assertTrue(v.accept("one","b"))
        assertFalse(v.allowed("one",pair+"new"))
        assertFalse(v.allowed("one",setOf("a","new")))
        v.reset()
        assertFalse(v.allowed("one",pair))
        v.start("two",pair+"new")
        assertFalse(v.accept("one","b"))
        assertFalse(v.accept("two","a"))
        assertFalse(v.accept("two","b"))
        assertTrue(v.accept("two","new"))
    }
    @Test fun summaryEditsAndWithdrawalsInvalidateApprovals(){
        val s=DuShare75()
        val old=s.propose("a","old")
        val current=s.propose("a","new  text\nexact")
        assertNull(s.approve("a",old.id))
        assertNull(s.approve("other",current.id))
        assertEquals("new  text\nexact",s.approve("a",current.id))
        assertNull(s.approve("a",current.id))
        val withdrawn=s.propose("a","withdraw")
        s.clear()
        assertNull(s.approve("a",withdrawn.id))
    }
    @Test fun signedPurposeExpiresAndCannotMoveBetweenCalls(){
        val key=KeyPairGenerator.getInstance("EC").apply{initialize(256)}.generateKeyPair()
        val pub=Device75.hex(key.public.encoded)
        val id=newDuId()
        val signed=Device75.hex(Signature.getInstance("SHA256withECDSA").run{
            initSign(key.private)
            update(Device75.purpose(id,"office","client",100001L,"Site visit").toByteArray())
            sign()
        })
        fun check(call:String=id,to:String="client",text:String="Site visit",at:Long=10,used:Boolean=false,issuer:String="office")=
            DuBusiness75.reason(pub,issuer,signed,call,"office",to,100001L,text,at,used)
        assertEquals("",check())
        assertNotEquals("",check(newDuId()))
        assertNotEquals("",check(to="someone"))
        assertNotEquals("",check(text="Other purpose"))
        assertNotEquals("",check(issuer="other"))
        assertNotEquals("",check(at=100001))
        assertNotEquals("",check(used=true))
    }
    @Test fun lowConfidenceIsMarked(){
        assertEquals("[call?]",duSpoken75("call",0.4))
        assertEquals("[call?]",duSpoken75("call",Double.NaN))
        assertEquals("call",duSpoken75("call",0.98))
    }
    @Test fun deletionDropsDraftAndPendingRetries(){
        val b=DuJournal(newDuId())
        b.draft="pending";b.note="private";b.write("sent");b.eraseText()
        assertTrue(b.unsent().isEmpty() && b.lines.isEmpty() && b.draft.isEmpty())
        assertEquals("private",b.note)
    }
}
