package com.sentongoharuna.pulse

import java.nio.FloatBuffer
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class Scan1091Test {
    @Test fun repeatedLettersRequireABlank() {
        val output=FloatBuffer.wrap(floatArrayOf(.1f,.9f,.02f,.98f,.96f,.04f,.12f,.88f))
        assertEquals(listOf("a" to .98f,"a" to .88f), Pen1091.decode(output,listOf("","a")))
    }

    @Test fun ruledPaperDoesNotProduceAnExtraLine() {
        val p=IntArray(200*100){-1}
        for(y in 0..99)for(x in 0..199){
            if(y==43 || x in 17..68 && (y in 20..33 || y in 70..82))p[y*200+x]=0
        }
        val lines=Pen1091.strips(p,200,100){}
        assertEquals(2,lines.size)
        assertTrue(lines.first().bottom<43 && lines.last().top>43)
    }

    @Test fun onlyFlagDayNumbersWithAnExplicitMonth() {
        assertEquals(7..8,Pen1091.invalidDay("Friday 74 May"))
        assertEquals(0..1,Pen1091.invalidDay("31 April"))
        assertNull(Pen1091.invalidDay("29 February"))
        assertNull(Pen1091.invalidDay("Balance 74 UGX"))
    }

    @Test fun dateEpochAndFormats() {
        val style=CellStyle1091()
        assertEquals("1970-01-01",style.display("25569",14))
        style.epoch1904=true
        assertEquals("1904-01-01",style.display("0",14))
        assertEquals("68%",style.display("0.68",9))
        style.custom[164]="\"UGX\" #,##0"
        assertEquals("UGX 42,400",style.display("42400",164))
        assertEquals("ID 0006",style.display("ID 0006",164))
    }

    @Test fun ridgeShadowLightensButInkRemains() {
        val p=IntArray(400*400){(95+abs(it%400-200)*5).coerceAtMost(250)*0x10101 or (255 shl 24)}
        for(x in 70..330)p[400*180+x]=0xff050505.toInt()
        assertTrue(FoldRepair1091.repair(p,400,400,true){}>0)
        assertTrue((p[400*90+200] and 255)>200)
        assertEquals(5,p[400*180+200] and 255)
    }

    @Test fun bentBandsMoveBackTowardsThePrintedBaseline() {
        val w=640
        val h=880
        val px=IntArray(w*h){-1}
        for(x in 36..604){
            val shift=(14-abs(320-x)/8).coerceAtLeast(0)
            for(row in 80..800 step 60)for(t in 0..4)px[w*(row+t+shift)+x]=0xff000000.toInt()
        }
        fun darkest()=(437..463).minBy{px[w*it+320] and 255}
        val before=darkest()
        assertTrue(FoldRepair1091.unbend(px,w,h){}>2f)
        assertTrue(abs(darkest()-440)<abs(before-440))
        assertEquals(0,px[w*440+100] and 255)
    }

    @Test fun paleRulesRevealTheCreaseEvenWhenPrintingIsSparse() {
        val w=800
        val h=960
        val page=IntArray(w*h){-1}
        for(x in 60..740){
            val shift=(10-abs(400-x)/6).coerceAtLeast(0)
            for(row in 180..780 step 100){
                if(x !in 378..392)page[w*(row+shift)+x]=0xffaaaaaa.toInt()
            }
        }
        assertTrue(FoldRepair1091.unbend(page,w,h){}>=8)
        assertTrue((page[380*w+400] and 255)<210)
        assertEquals(170,page[380*w+74] and 255)
    }

    @Test(expected=InterruptedException::class) fun foldRepairChecksRecordingGuard() {
        FoldRepair1091.repair(IntArray(40000),200,200,true){throw InterruptedException()}
    }
}
