package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Responsive108Test {
    @Test fun compactGrid(){
        assertTrue(Frame108(50,50).mini)
        assertTrue(Frame108(320,56).strip)
        assertTrue(Frame108(134,134).small(2))
        assertFalse(Frame108(280,212).small(2))
        assertTrue(Frame108(500,404).wide)
        assertTrue(Frame108(500,404).dashboard)
        assertFalse(Frame108(0,0).known)
    }
    @Test fun density(){
        val large=Frame108(500,480)
        for(level in 0..4)assertEquals(level<2,large.small(level))
        assertTrue(Frame108(108,64).small(4))
    }
    @Test fun typography(){
        val selected=Format108(4,3,2,2,1,2,3,6)
        assertEquals(selected,Format108.decode(selected.encode()))
        for(bad in listOf(null,"1,2","9,0,0,0,0,0,0,0","1,1,1,1,1,1,1,-1"))assertEquals(Format108(),Format108.decode(bad))
    }
    @Test fun allKeyLayouts(){
        for(i in 0..2)assertEquals("#*0123456789",Phone108.order(i).toList().sorted().joinToString(""))
    }
    @Test fun separatePages(){
        val keys=Phone108.groups.indices.flatMap{page->(1..9).map{Phone108.slot(page,it)}}
        assertEquals(45,keys.distinct().size)
        assertEquals("speed104.1",keys.first())
    }
    @Test fun directionSymbols(){
        assertEquals(5,listOf(1,2,3,5,6).map{Phone108.glyph(it)}.distinct().size)
    }
    @Test fun reportedPanelsStayPaired(){
        val cover=Frame108(218,320)
        val inner=Frame108(500,360)
        val sizes=listOf(cover,inner)
        assertEquals(cover,Frame108.nearest(Frame108(218,360),sizes))
        assertEquals(inner,Frame108.nearest(Frame108(500,320),sizes))
        assertEquals(cover,Frame108.nearest(Frame108(0,0),sizes))
        assertEquals(inner,Frame108.nearest(inner,listOf(Frame108(0,0))))
    }
    @Test fun horizontalActionsNeedRoom(){
        assertTrue(Frame108(350,58).rail)
        assertTrue(Frame108(242,100).rail)
        assertFalse(Frame108(124,58).rail)
        assertFalse(Frame108(290,168).rail)
    }
    @Test fun malformedAppearanceDoesNotShiftFields(){
        assertEquals(Format108(),Format108.decode("4,x,1,1,1,1,1,1,1"))
    }
}
