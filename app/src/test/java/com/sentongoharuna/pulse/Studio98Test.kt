package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.nio.*
import kotlin.math.*

class Studio98Test{
    @Test fun cutoffDrainsOnlyPreviouslyCapturedPackets(){
        val gate=androidx.camera.video.AudioDrain98{_,_,_,_->}
        var stops=0
        assertTrue(gate.allow(1_000_000))
        val token=gate.request(2_000_000){stops++}!!
        assertTrue(gate.allow(1_600_000))
        assertEquals(0,stops)
        assertTrue(gate.allow(1_960_000))
        assertTrue(gate.allow(2_000_000))
        assertFalse(gate.allow(2_000_001))
        gate.release(token)
        assertEquals(1,stops)
        gate.reset()
        assertTrue(gate.allow(3_000_000))
        val next=gate.request(4_000_000){stops++}!!
        gate.release(token)
        assertEquals(1,stops)
        gate.release(next)
        assertEquals(2,stops)
        gate.reset();gate.allow(3_000_000)
        assertNull(gate.request(3_100_000){fail()})
        val backlog=gate.request(9_000_000){stops++}!!
        for(i in 1L..150L)assertTrue(gate.allow(3_000_000L+i*40_000L))
        assertEquals(3,stops)
        assertFalse(gate.allow(9_040_000))
        gate.release(backlog)
        assertEquals(3,stops)
        assertTrue(gate.summary().contains("6000 ms"))
        gate.reset();gate.allow(3_000_000)
        gate.pause()
        assertNull(gate.request(4_000_000){fail()})
    }
    @Test fun pressureRelaxesAfterRecovery(){
        val flow=Flow35()
        flow.begin()
        flow.encoded(false,0L)
        for(i in 0..5)flow.encoded(true,33000L*i)
        assertTrue(flow.lagging())
        for(i in 6..80){
            flow.encoded(false,33000L*i)
            flow.encoded(true,33000L*i)
        }
        assertFalse(flow.lagging())
        flow.encoded(true,3000000L)
        assertTrue(flow.lagging())
        flow.begin()
        assertFalse(flow.lagging())
    }
    @Test fun lateAudioPrecedesNewPart(){
        val order=Interleave98(setOf(0,1))
        val saved=mutableListOf<Long>()
        fun send(track:Int,pts:Long)=order.put(Packet98(track,pts,0,byteArrayOf(1),track==0)){saved+=it.time}
        send(0,0);send(1,10);send(0,100);send(0,200)
        send(1,50);send(1,90);send(1,110);send(1,150)
        order.drain(true){saved+=it.time}
        assertEquals(listOf(0L,10L,50L,90L,100L,110L,150L,200L),saved)
    }
    @Test fun jitterWithoutDeviceClock(){
        val clock=androidx.camera.video.CaptureClock36(48000)
        var last=0L
        repeat(12000){i->
            val ideal=1_000_000_000L+i*10_002_000L
            val t=clock.packet(480,0,ideal+10_000_000L+if(i%11==3)30_000_000L else 0L)
            assertTrue(t>last)
            assertTrue(abs(t-ideal)<2_000_000L)
            last=t
        }
        assertEquals(0,clock.jumps)
    }
    @Test fun windowStartsAtSyncAndStaysBounded(){
        val window=Roll98(3,64)
        val out=mutableListOf<Long>()
        for(i in 0..109)window.push(Packet98(0,i*100000L,0,ByteArray(1),i%10==0)){out.add(it.time)}
        assertTrue(out.isEmpty())
        assertEquals(2900000L,window.span)
        window.keep()
        window.push(Packet98(1,11000000,0,byteArrayOf(0),false)){out.add(it.time)}
        assertEquals((80..110).map{it*100000L},out)
    }
    @Test fun memoryLimitAndDiscard(){
        val w=Roll98(10,12)
        repeat(10){w.push(Packet98(0,it*1L,0,ByteArray(5),it==0)){fail()}}
        assertEquals(0L,w.span)
        w.discard()
        w.push(Packet98(1,20,0,ByteArray(1),true)){fail()}
    }
    @Test fun meterTracksReferenceToneAndSilence(){
        val m=Loudness98(48000,1)
        assertTrue(m.moment.isNaN())
        repeat(40){m.feed(ShortArray(4800){(3276.8*sin(it*2*PI/48)).roundToInt().toShort()})}
        assertEquals(-23.0,m.integrated,.15)
        assertEquals(-23.0,m.shortTerm,.15)
        assertEquals(-20.0,20*log10(m.peak),.05)
        repeat(40){m.feed(ShortArray(4800))}
        assertTrue(m.moment< -70)
        assertTrue(m.integrated in -24.0..-22.9)
    }
    @Test fun stereoRoutingAndLimiting(){
        val a=shortArrayOf(-2200,1500,2300,7800)
        Mixer98(48000,Mix98(mode=1)).process(a,2)
        assertArrayEquals(shortArrayOf(1500,-2200,7800,2300),a)
        Mixer98(48000,Mix98(mode=2)).process(a,2)
        assertArrayEquals(shortArrayOf(-350,-350,5050,5050),a)
        val full=shortArrayOf(32767,-32768)
        Mixer98(48000,Mix98(left=12,right=12,limit=true)).process(full,2)
        assertTrue(full.all{abs(it.toInt()) in 29160..29165})
    }
    @Test fun humRejectsMains(){
        val samples=ShortArray(48000){(10000*sin(it*2*PI*50/48000)).toInt().toShort()}
        Mixer98(48000,Mix98(hum=50)).process(samples,1)
        assertTrue(samples.takeLast(2400).maxOf{abs(it.toInt())}<15)
    }
    @Test fun waveHeader(){
        val b=ByteBuffer.wrap(Vault98.header(192000,48000,2)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(192036,b.getInt(4));assertEquals(48000,b.getInt(24))
        assertEquals(192000,b.getInt(28));assertEquals(192000,b.getInt(40))
        assertEquals(4,b.getShort(32).toInt())
    }
    @Test fun ltcRequiresConsecutiveBcdAndLosesLock(){
        val d=Ltc98(48000,25)
        var phase=-18000
        fun edge(length:Int){repeat(length-1){d.sample(phase)};phase=-phase;d.sample(phase)}
        for(f in 0..4){
            for(i in 0..79){
                val bit=when(i){
                    in 0..3 -> f and (1 shl i)!=0
                    16,32,48 -> true
                    in 64..79 -> 0xbffc and (1 shl (i-64))!=0
                    else -> false
                }
                if(bit){edge(12);edge(12)}else edge(24)
            }
        }
        assertEquals("01:01:01:04",d.label)
        repeat(5000){d.sample(0)}
        assertEquals("Searching",d.label)
    }
}
