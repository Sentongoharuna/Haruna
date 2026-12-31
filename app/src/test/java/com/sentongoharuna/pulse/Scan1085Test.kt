package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*
import kotlin.math.*

class Scan1085Test {
    private val w=640
    private val h=820
    private fun gray(n:Int)=-0x1000000 or n*65793
    private fun page(offset:(Int)->Int):IntArray{
        val p=IntArray(w*h){gray(230)}
        for(y in 85..700 step 41)for(x in 50..585){
            if(x%13<4 || x%81<11)continue
            for(k in 0..10)p[(y+offset(x)+k)*w+x]=gray(28)
        }
        return p
    }
    @Test fun residualTiltInBothDirections(){
        for(sign in listOf(-1,1)){
            val p=page{((it-w/2)*.04*sign).roundToInt()}
            val shift=ClearPage108.align(p,w,h){}
            assertTrue("shift $shift",shift>8)
            for(x in listOf(61,180,344,527)){
                assertTrue((p[90*w+x] and 255)<50)
                assertTrue((p[74*w+x] and 255)>200)
            }
        }
    }
    @Test fun curvedLinesComeCloserToOneBaseline(){
        val p=page{(sin(it*2*PI/w)*4).roundToInt()}
        fun spread():Int{
            val tops=(55..575).mapNotNull{x->(74..96).firstOrNull{(p[it*w+x] and 255)<105}}
            return tops.max()-tops.min()
        }
        val before=spread()
        ClearPage108.align(p,w,h){}
        assertTrue("spread $before -> ${spread()}",spread()<before)
    }
    @Test fun noRotationOnBlankOrSparsePage(){
        val p=IntArray(w*h){gray(240)}
        for(x in 30..610)p[(x/20+120)*w+x]=gray(25)
        val before=p.clone()
        assertEquals(0f,ClearPage108.align(p,w,h){},0f)
        assertArrayEquals(before,p)
    }
    @Test fun suppressShadowButKeepInkAndColouredSeal(){
        val p=IntArray(w*h){gray(if(abs(it%w-w/2)<38)173 else 232)}
        p[w*200+320]=gray(32)
        p[w*201+320]=0xff1389ed.toInt()
        ClearPage108.flatten(p,w,h){}
        assertTrue(p[320] and 255>=245)
        assertEquals(gray(32),p[w*200+320])
        assertEquals(0xff1389ed.toInt(),p[w*201+320])
    }
    @Test fun yieldsAtRecordingGuard(){
        for(mode in 0..1){
            var calls=0
            val stop={check(++calls<3)}
            try{
                val p=page{0}
                if(mode==0)ClearPage108.flatten(p,w,h,stop) else ClearPage108.align(p,w,h,stop)
                fail()
            }catch(e:IllegalStateException){assertEquals(3,calls)}
        }
    }
    @Test fun orderAndParagraphs(){
        val text=FreshCopy108.paragraphs(listOf(
            Ink108("words",.31f,.3f,.44f,.34f),Ink108("Aligned",.1f,.3f,.29f,.34f),
            Ink108("Heading",.1f,.1f,.44f,.18f),Ink108("continue here.",.1f,.36f,.41f,.4f)
        ),"fallback")
        assertEquals("Heading\n\nAligned words continue here.",text)
        assertEquals("original",FreshCopy108.paragraphs(emptyList(),"original"))
    }
}
