package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.*
import java.nio.*

class Followup9811Test{
    private fun sample(t:Long,key:Boolean=false,mic:Boolean=false)=
        Packet98(if(mic)1 else 0,t*1000,if(key)1 else 0,byteArrayOf(2,3),key)

    @Test fun late187AlignedAtNextRealKeyframe(){
        val r=Roll98(5,99999)
        val out=mutableListOf<Packet98>()
        r.push(sample(0,true)){fail()}
        for(t in 187L..2270 step 40)r.push(sample(t,mic=true)){fail()}
        r.push(sample(2000,true)){fail()}
        r.keep()
        r.push(sample(2280)){out.add(it)}
        assertTrue(out.first().key)
        assertEquals(2000000L,out.first().time)
        assertEquals(27000L,out[1].time-out[0].time)
        assertEquals(2280000L,out.last().time)
        assertTrue(r.startReport.contains("187 ms"))
    }
    @Test fun noPostKeepTrimming(){
        for(gap in listOf(5L,80L,187L)){
            val r=Roll98(5,200)
            val out=mutableListOf<Long>()
            r.push(sample(0,true)){fail()}
            r.push(sample(gap,mic=true)){fail()}
            r.keep()
            r.push(sample(200,true)){out.add(it.time)}
            assertEquals(listOf(0L,gap*1000,200000L),out)
        }
    }
    @Test fun continuityAcrossRepeatedShortTakes(){
        repeat(500){i->
            val w=Roll98(3,8000)
            repeat(240){j->w.push(sample(j*40L,j%25==0)){fail()}}
            if(i%3==0)w.discard() else w.keep()
            val a=mutableListOf<Packet98>()
            w.flush{a+=it}
            assertEquals(i%3==0,a.isEmpty())
            if(a.isNotEmpty())assertTrue(a.first().key && a.last().time-a.first().time<=3000000L)
            w.flush{fail()}
        }
    }
    @Test fun interruptedJournal(){
        val bytes=ByteArrayOutputStream()
        val stream=DataOutputStream(bytes)
        Journal9811.put(stream,sample(100,true))
        Journal9811.put(stream,sample(101,mic=true))
        val all=bytes.toByteArray()
        for(n in all.size/2 until all.size){
            val d=DataInputStream(all.copyOf(n).inputStream())
            assertEquals(100000L,Journal9811.read(d)!!.time)
            assertNull(Journal9811.read(d))
        }
        all[16]=11
        assertNull(Journal9811.read(DataInputStream(all.inputStream())))
    }
    @Test fun headerPacked24(){
        val b=ByteBuffer.wrap(Vault98.header(288000,48000,2,24)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(288036,b.getInt(4));assertEquals(288000,b.getInt(28))
        assertEquals(6,b.getShort(32).toInt());assertEquals(24,b.getShort(34).toInt())
        assertEquals(288000,b.getInt(40))
    }
    @Test fun midnightAndTenMinuteExceptions(){
        assertEquals(2589407,Ltc98.index(23,59,59,29,30,true))
        assertEquals(17982,Ltc98.index(0,10,0,0,30,true))
        assertEquals(-1,Ltc98.index(0,1,0,1,30,true))
        assertEquals(1800,Ltc98.index(0,1,0,2,30,true))
        assertEquals(1800,Ltc98.index(0,1,0,0,30,false))
    }
    @Test fun biphaseDropLock(){
        val d=Ltc98(48000,2997)
        var sign=-17000
        fun edge(k:Int){repeat(k-1){d.sample(sign)};sign=-sign;d.sample(sign)}
        fun frame(m:Int,s:Int,f:Int){
            val bits=BooleanArray(80)
            fun put(pos:Int,n:Int,v:Int){repeat(n){bits[pos+it]=(v shr it and 1)==1}}
            for((i,v) in listOf(f,s,m,0).withIndex()){
                put(16*i,4,v%10);put(16*i+8,3,v/10)
            }
            bits[10]=true;put(64,16,0xbffc)
            for(b in bits)if(b){edge(10);edge(10)}else edge(20)
        }
        frame(0,59,28);frame(0,59,29);frame(1,0,2)
        assertEquals("00:01:00;02",d.label)
        frame(1,0,1)
        assertEquals(1,d.losses)
    }
    @Test fun headphoneDetection(){
        val buf=ShortArray(19000)
        assertNull(Loop9811.find(buf,buf.size))
        Loop9811.sweep.copyInto(buf,8976)
        assertEquals(8976,Loop9811.find(buf,buf.size))
    }
}
