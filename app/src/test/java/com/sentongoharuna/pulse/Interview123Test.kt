package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class Interview123Test{
    private fun pcm(vararg data:Int)=ByteBuffer.allocate(data.size*2).order(ByteOrder.LITTLE_ENDIAN).apply{
        data.forEach{putShort(it.toShort())};flip()
    }
    private fun unpack(bytes:ByteArray)=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().let{
        List(it.remaining()){_->it.get().toInt()}
    }
    @Test fun signed(){assertEquals(listOf(-32768,0,32767),unpack(Mono123(16000,1).convert(pcm(-32768,0,32767),2)))}
    @Test fun stereo(){assertEquals(listOf(0,110),unpack(Mono123(16000,2).convert(pcm(44,-44,120,100),2)))}
    @Test fun downsample(){assertEquals(listOf(6,9),unpack(Mono123(48000,1).convert(pcm(3,6,9,9,9,9),2)))}
    @Test fun upsample(){assertEquals(listOf(-1,-1,41,41),unpack(Mono123(8000,1).convert(pcm(-1,41),2)))}
    @Test fun fraction(){
        val mono=Mono123(44100,1)
        val a=mono.convert(pcm(*IntArray(173){9}),2)
        val b=mono.convert(pcm(*IntArray(268){9}),2)
        assertEquals(List(160){9},unpack(a+b))
    }
    @Test fun floats(){
        val f=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).apply{putFloat(1f);putFloat(-1f);flip()}
        assertEquals(listOf(32767,-32767),unpack(Mono123(16000,1).convert(f,4)))
    }
    @Test(expected=IllegalArgumentException::class) fun invalid(){Mono123(16000,0)}
    private val words=listOf(Word123(0,300,"first"),Word123(380,720,"answer",true),Word123(1600,2000,"second"))
    private val result=Script123(words)
    private val original=Book121("1","test",3000,0,emptyList())
    @Test fun gaps(){
        assertEquals(listOf("first answer","second"),result.lines.map{it.answer})
        assertTrue(result.lines.first().tags.contains("Check"))
        assertEquals("Automatic",result.lines.last().tags)
    }
    @Test fun noCues(){assertEquals(result.lines,result.fill(original).cuts)}
    @Test fun protectedText(){
        val a=Cut121(start=0,end=800,answer="Reviewed",note="Confidential",marked=true)
        val b=Cut121(start=800,end=2100,tags="Budget",prompt="Next")
        val book=original.update(a).update(b).toggle(b.id).toggle(a.id)
        val updated=result.fill(book)
        assertEquals(a,updated.cuts.first())
        assertEquals(book.reel,updated.reel)
        assertEquals("second",updated.ordered().first().answer)
        assertTrue(updated.ordered().first().tags.startsWith("Budget"))
        assertEquals(updated,result.fill(updated))
    }
    @Test fun boundaries(){
        val book=original.update(Cut121(start=0,end=550)).update(Cut121(start=550,end=1200))
        assertEquals(listOf("first","answer"),result.fill(book).cuts.map{it.answer})
    }
    @Test fun silence(){assertEquals(original,Script123(emptyList()).fill(original))}
    @Test fun captions(){assertTrue(Delivery122.captions(result.lines).contains("00:00:01,600 --> 00:00:02,000"))}
    @Test fun longSpeech(){
        val script=Script123(List(120){Word123(it*400L,it*400L+300,"speech")})
        assertTrue(script.lines.all{it.length<=5500 && it.answer.length<=68})
        assertEquals(120,script.lines.sumOf{it.answer.split(" ").size})
    }
}
