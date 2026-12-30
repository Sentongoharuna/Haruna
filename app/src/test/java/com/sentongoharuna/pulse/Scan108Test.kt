package com.sentongoharuna.pulse

import org.junit.Test
import org.junit.Assert.*
import com.sentongoharuna.pulse.Sheet108.Pt

class Scan108Test{
    private fun page(left:Int=22,dual:Boolean=false):Sheet108.Frame{
        val pixels=IntArray(200*160){i->
            val x=i%200;val y=i/200
            val a=x in left..88 && y in 15..145
            val b=dual && x in 110..184 && y in 12..149
            when{
                a && y%9==2 && x in 32..76->20
                a || b -> 233
                else -> 40
            }
        }
        return Sheet108.inspect(pixels,200,160)
    }
    @Test fun multiplePages(){
        val pages=page(22,true).papers
        assertEquals(2,pages.size)
        assertTrue(pages.all{Sheet108.valid(it.q) && !it.clipped})
        assertTrue(pages[0].area>pages[1].area)
        assertEquals(.11f,pages[1].q[0].x,.01f)
    }
    @Test fun clippedAndBlank(){
        assertTrue(page(0).main!!.clipped)
        assertNull(Sheet108.inspect(IntArray(200*160){220},200,160).main)
    }
    @Test fun stableCapture(){
        val latch=Sheet108.Steady()
        val first=page()
        assertFalse(latch.accept(first,500))
        assertFalse(latch.accept(first,600))
        assertTrue(latch.accept(first,1500))
        latch.hold(first)
        assertFalse(latch.accept(first,3500))
        assertFalse(latch.accept(page(0),5100))
        val empty=Sheet108.inspect(IntArray(32000),200,160)
        repeat(3){latch.accept(empty,6000L+it*200)}
        assertFalse(latch.waiting)
    }
    @Test fun paperHints(){
        assertEquals("A-series",Sheet108.format(210f/297))
        assertEquals("Letter",Sheet108.format(8.5f/11))
        assertEquals("Receipt",Sheet108.kind("Subtotal",.8f))
        assertEquals("Letter",Sheet108.kind("Dear Sir,",.7f))
        assertEquals("Form",Sheet108.kind("APPLICATION FORM",.7f))
        assertEquals("ID",Sheet108.kind("National ID",1.58f))
        assertEquals("Book",Sheet108.kind("Chapter 3",.72f))
    }
    @Test fun meshAndCrop(){
        val a=Correction108(Sheet108.Paper(Sheet108.full,1f,195))
        assertEquals(a,a.drag(0,Pt(1f,1f)))
        assertEquals(.1f,a.drag(0,Pt(.1f,.15f)).page.q[0].x,0f)
        assertEquals(.06f,a.copy(bend=.06f).offset(.5f,.5f).y,.001f)
        assertTrue(a.copy(fold=.08f).offset(.5f,0f).y>0)
        assertTrue(a.copy(lens=-.015f).offset(1f,1f).x<0)
    }
}
