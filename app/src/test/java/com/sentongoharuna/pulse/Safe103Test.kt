package com.sentongoharuna.pulse

import java.io.File
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Safe103Test{
    @get:Rule val dir=TemporaryFolder()
    private val key=SecretKeySpec(ByteArray(32){it.toByte()},"AES")
    private val id=Safe103.id()
    @Test fun multiBlockRoundTrip(){
        for(kind in 1..3){
            val input=dir.newFile()
            input.writeBytes(ByteArray(listOf(1,262144,524309)[kind-1]){(it%197).toByte()})
            val ticket=Safe103.prepare(key,id)
            val f=File(dir.root,"$kind.du")
            Safe103.seal(input,f,ticket,kind)
            assertTrue(ticket.bytes.all{it==0.toByte()})
            assertEquals(kind,Safe103.open(f,id,key,null))
            val output=dir.newFile()
            assertEquals(kind,Safe103.open(f,id,key,output))
            assertArrayEquals(input.readBytes(),output.readBytes())
        }
    }
    @Test fun damagedOrMisdirectedCopiesFailClosed(){
        val src=dir.newFile().apply{writeBytes(ByteArray(330000){it.toByte()})}
        val dst=File(dir.root,"sealed")
        Safe103.seal(src,dst,Safe103.prepare(key,id),2)
        val complete=dst.readBytes()
        val output=File(dir.root,"opened")
        fun reject(){
            assertTrue(runCatching{Safe103.open(dst,id,key,output)}.isFailure)
            assertFalse(output.exists())
        }
        for(i in listOf(0,7,36,67,75,98,complete.lastIndex)){
            dst.writeBytes(complete.clone().apply{this[i]=(this[i].toInt() xor 1).toByte()})
            reject()
        }
        dst.writeBytes(complete.copyOf(complete.size-1));reject()
        dst.writeBytes(complete+0.toByte());reject()
        dst.writeBytes(complete)
        assertTrue(runCatching{Safe103.open(dst,Safe103.id(),key,output)}.isFailure)
        assertTrue(runCatching{Safe103.open(dst,id,SecretKeySpec(ByteArray(32),"AES"),output)}.isFailure)
        var ticks=0
        assertTrue(runCatching{Safe103.open(dst,id,key,output){ticks++==0}}.isFailure)
        assertFalse(output.exists())
    }
}
