package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Theme112Test {
    private val photo="0123456789abcdef0123456789abcdef"
    @Test fun roundTripsEveryDesign(){
        for(t in Theme112.samples)assertEquals(t,Theme112.read(t.encode()))
        assertEquals(12,Theme112.samples.distinct().size)
    }
    @Test fun photoStaysLocal(){
        val theme=Theme112(photo=photo)
        assertEquals(theme,Theme112.read(theme.encode()))
        assertNull(Theme112.read(theme.encode(),false))
        assertFalse(theme.encode(false).contains(photo))
        assertEquals(Theme112(),Theme112.read(theme.encode(false),false))
    }
    @Test fun noPathImports(){
        assertNull(Theme112.read(Theme112().encode()+",../other"))
        assertNull(Theme112.read(Theme112().encode()+",file:///test"))
    }
    @Test fun rejectTruncatedAndForeign(){
        assertNull(Theme112.read("DU1055,12"))
        assertNull(Theme112.read(Theme112().encode().replace("DU1055","DU1054")))
        assertNull(Theme112.read("0".repeat(500)))
    }
    @Test fun rejectInvalidRanges(){
        val t=Theme112()
        for(bad in listOf(t.copy(angle=361),t.copy(scale=0),t.copy(opacity=101),t.copy(edge=-1),
                t.copy(width=36),t.copy(pattern=8),t.copy(lamp=9),t.copy(photoMix=-1),t.copy(radius=92)))
            assertNull(Theme112.read(bad.encode()))
    }
    @Test fun copyEditsAreIndependent(){
        val old=Theme112()
        val n=old.palette(0,0).palette(1,1).palette(2,2).palette(3,3)
        assertEquals(Theme112(0,1,2,3),n)
        assertEquals(Theme112(),old)
    }
    @Test fun transparentEdgeAndMaxText(){
        val t=Theme112(opacity=0,width=35,scale=120,angle=360)
        assertEquals(t,Theme112.read(t.encode(),false))
    }
    @Test fun smallSlotsAndSolid(){
        val t=Theme112(width=0,opacity=100,inset=0,scale=80,pattern=0)
        assertEquals(t,Theme112.read(t.encode()))
    }
}
