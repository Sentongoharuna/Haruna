package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Scan1090Test {
    private val w=640
    private val h=840
    private fun page(angle:Double):IntArray{
        val a=angle*PI/180
        return IntArray(w*h){i->
            val x=i%w-w/2;val y=i/w-h/2
            val u=(x*cos(a)+y*sin(a)+200).roundToInt()
            val v=(y*cos(a)-x*sin(a)+240).roundToInt()
            if(u in 0..400 && v in 0..464 && u%68<50 && u%8<6 && v%40<13)-0x1000000 else -1
        }
    }
    @Test fun measuresInkSeparatelyFromPaperEdges(){
        for(angle in listOf(-31.0,-18.5,-4.3,1.0,7.2,22.6,37.0)){
            val p=page(angle)
            val actual=PaperGeometry109.finish(p,w,h,PageTone108(4),true,null){}.first
            assertEquals(angle,actual.toDouble(),.3)
            assertEquals(0.0,PaperGeometry109.tilt(p,w,h){}.toDouble(),.3)
            assertTrue(p.count{it==-0x1000000}>11000)
        }
    }
    @Test fun flatOrSparsePagesStayUntouched(){
        for(p in listOf(page(0.0),IntArray(w*h){-1},IntArray(w*h){if(it/w==90)-0x1000000 else -1})){
            val old=p.copyOf()
            assertEquals(0f,PaperGeometry109.level(p,w,h,4,PaperGeometry109.tilt(p,w,h){},null){},0f)
            assertArrayEquals(old,p)
        }
    }
    @Test fun paleDeskWithDarkWriting(){
        val p=IntArray(w*h){val x=it%w;val y=it/w
            when{
                x !in 72..565 || y !in 80..760->209
                x in 120..498 && y in 135..660 && y%33<12 && x%16<11->25
                else->240
            }
        }
        val q=PaperGeometry109.inspect(p,w,h){}.main!!.q
        assertEquals(73f,q.first().x*(w-1),2f)
        assertEquals(759f,q[2].y*(h-1),2f)
    }
    @Test fun twoSheetsRemainSeparate(){
        val p=IntArray(w*h){if(it/w in 110..510 && (it%w in 40..300 || it%w in 340..600))220 else 40}
        assertEquals(2,PaperGeometry109.inspect(p,w,h){}.papers.size)
    }
    @Test fun blankReferenceProtectsPrintedStrokes(){
        val blank=page(0.0)
        val filled=blank.copyOf()
        for(x in 160..280)filled[438*w+x]=-0x1000000
        assertEquals(121,AnswerSheet109.clear(filled,blank,w,h){})
        assertArrayEquals(blank,filled)
    }
    @Test(expected=IllegalArgumentException::class)
    fun unrelatedReferenceRejected(){AnswerSheet109.clear(page(20.0),page(0.0),w,h){}}
    @Test(expected=InterruptedException::class)
    fun recordingCanPreemptGeometry(){
        PaperGeometry109.finish(page(21.0),w,h,PageTone108(4),true,null){throw InterruptedException()}
    }
    @Test fun straightAnswerRulesRemainLevelBesidePrintedQuestions(){
        val p=IntArray(w*h){-1}
        for(y in 140..720 step 85){
            for(x in 44..288)if(x%10<7)for(j in 3..17)p[(y-j)*w+x]=-0x1000000
            for(x in 346..586)for(j in 0..2)p[(y+j)*w+x]=-0x1000000
        }
        val (angle,shift)=PaperGeometry109.finish(p,w,h,PageTone108(4),true,null){}
        assertEquals(0f,angle,0f)
        assertEquals(0f,shift,0f)
        for(x in 346..586)assertTrue((p[141*w+x] and 255)<50)
    }
}
