package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import androidx.camera.video.AudioProcessor

class Release33Test {
    @Test fun stereoBytesAreUntouchedAndOverloadsCounted(){
        val meter=Meter33()
        val format=AudioProcessor.AudioFormat(48000,2,2)
        assertSame(format,meter.configure(format))
        val data=ByteBuffer.allocateDirect(12).order(ByteOrder.nativeOrder())
        for(v in listOf(42,42,32767,4096,-32768,-2048))data.putShort(v.toShort())
        data.flip();data.position(4)
        meter.begin();meter.queueInput(data)
        assertEquals(0,meter.left);assertEquals(-18,meter.right)
        assertTrue(meter.stereo)
        val result=meter.getOutput()
        assertSame(data,result);assertEquals(4,result.position())
        assertEquals(32767,result.short.toInt())
        val summary=meter.end()
        assertTrue(summary.contains("2 full-scale"));assertTrue(summary.contains("2 PCM frames"))
        meter.begin();assertEquals("",meter.end())
    }
    @Test fun monoDoesNotInventRightChannel(){
        val meter=Meter33()
        meter.configure(AudioProcessor.AudioFormat(44100,1,2))
        meter.begin()
        meter.queueInput(ByteBuffer.allocate(2).order(ByteOrder.nativeOrder()).apply{putShort(8192);flip()})
        assertEquals(-12,meter.left);assertFalse(meter.stereo)
    }
    @Test fun acousticMarkerRejectsSilenceAndReportsCorrectSample(){
        val x=ShortArray(840);val pulse=Delay33.chirp()
        assertEquals(0.0,Delay33.match(x,600,pulse).second,0.0)
        for(i in 0..239)x[i+210]=(pulse[i*4]/2).toShort()
        val m=Delay33.match(x,600,pulse)
        assertEquals(210,m.first);assertTrue(m.second>.99)
    }
    @Test fun checkpointsResetAcrossSegments(){
        val w=Checkpoint33()
        assertEquals(2,(0..29).count{w.due(it*33333333L)})
        assertTrue(w.due(0));assertFalse(w.due(1));w.reset();assertTrue(w.due(1))
    }
    @Test fun localBalancePreservesDifferentComplexions(){
        for(c in listOf(0x342219,0x674539,0xb08472,0xebc4af)){
            val p=IntArray(1600){c};val y=FieldLevels9732.luma(c)
            val a=Portrait33.sample(p,40,0,0,40,40)!!
            assertEquals(y,a.luma)
            val r=c shr 16
            assertEquals(1f,a.weight(r,c and 255,y),.01f)
            assertTrue(a.change(r,y,a.red) in 0f..7f)
            assertEquals(0f,a.weight(255,255,255),0f)
        }
        assertNull(Portrait33.sample(IntArray(400){0x666666},20,0,0,20,20))
    }
    @Test fun matteRetainsThinEdgesAndBounds(){
        val m=FloatArray(400){if(it%20==10).87f else .05f}
        val p=IntArray(400){if(it%20==10)0x101010 else 0xffffff}
        Portrait33.refine(m,p,20)
        assertTrue(m[210]>.8f && m[209]<.1f)
        assertTrue(m.all{it in 0f..1f})
    }
    @Test fun frameRateAngleAndFollowUpCalculations(){
        val d=Dialogue33()
        fun ask(q:String)=d.compose(q,d.understand(q,-1,"exposure"),"guide",0)
        assertTrue(ask("25 fps 180°").contains("1/50"))
        assertTrue(ask("at 50 instead?").contains("1/100"))
        assertTrue(ask("90 degrees").contains("1/200"))
        assertTrue(ask("why?").contains("angle divided"))
        assertTrue(ask("at 30 fps under 50Hz").contains("1/100"))
        ask("start over");assertEquals(0,d.fps)
    }
    @Test fun interviewAndDeliveryFollowUps(){
        val d=Dialogue33()
        assertEquals("sound",d.understand("What about sound?",-1,"setup"))
        assertEquals("sound",d.understand("outside?",-1,"sound"))
        assertTrue(d.compose("outside?","sound","Interview",0).contains("windscreen"))
        d.understand("12 Mbps",-1,"sound")
        assertEquals("delivery",d.understand("for 5 minutes",-1,"delivery"))
        assertTrue(d.compose("for 5 minutes","delivery","",0).contains("458 MB"))
        assertEquals("clarify",d.understand("unrecognised",-1,"stage"))
    }
}
