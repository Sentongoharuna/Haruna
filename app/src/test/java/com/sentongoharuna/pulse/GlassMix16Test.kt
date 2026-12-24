package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class GlassMix16Test{
    @Test fun transparencyIncreasesWithoutChangingOtherLayers(){
        val m=GlassMix16(blur=35)
        for(i in 1..99){
            val a=m.copy(clear=i)
            val b=m.copy(clear=i+1)
            assertTrue(a.fill()>b.fill())
            assertEquals(a.shadeAlpha(),b.shadeAlpha())
            assertEquals(a.blurRadius(3f),b.blurRadius(3f),0f)
        }
        assertEquals(0,m.copy(clear=100).fill())
        assertEquals(252,m.copy(clear=1).fill())
    }
    @Test fun transparentOverlayIsTheDefault(){
        val m=GlassMix16()
        assertTrue(m.live && m.cinema)
        assertEquals(100,m.clear)
        assertEquals(0,m.fill())
        assertEquals(0,m.blur)
        assertEquals(20,m.shade)
        assertEquals(51,m.shadeAlpha())
    }
    @Test fun looksKeepButtonsClearAndPreserveCameraChoice(){
        val m=GlassMix16(camera=2,cinema=false,shape=1,accent=2,weight=2)
        for(i in 0..3){
            val look=m.preset(i)
            assertEquals(0,look.fill())
            assertEquals(2,look.camera)
            assertFalse(look.cinema)
            assertEquals(2,look.accent)
        }
        assertEquals(0,m.preset(0).shadeAlpha())
        assertTrue(m.preset(2).shadeAlpha()>m.shadeAlpha())
        assertTrue(m.preset(3).blur>0)
    }
    @Test fun recallOnlyChangesTheAppearance(){
        val m=GlassMix16(camera=1,cinema=false)
        val look=GlassMix16(clear=83,blur=55,shade=47,shape=2,accent=3,weight=0,edge=90)
        assertEquals(look.copy(camera=1,cinema=false),m.recall(look.look()))
        assertEquals(m,m.recall("broken"))
        assertEquals(m,m.recall("100,0,40,0,0,-1,0"))
    }
    @Test fun cardStylesRoundTripAndRejectBadSettings(){
        for(i in CardPaint17.colours.indices){
            val p=CardPaint17(tone=i,amount=27,rim=1,strength=92,weight=2,corners=0)
            assertEquals(p,CardPaint17.decode(p.encode()))
        }
        assertNull(CardPaint17.decode("1,120,0,72,1,1"))
        assertNull(CardPaint17.decode("12,24,1,72,1,1"))
        assertNull(CardPaint17.decode("0,0,0"))
    }
    @Test fun defaultCardsAndButtonsStaySeparate(){
        val mix=GlassMix16()
        val card=Slot17("aaa","Tip","Prepare")
        val button=Slot17("bbb","Choose","Prepare",true)
        assertEquals(0,Cards17.stock(card,mix).amount)
        assertEquals(24,Cards17.stock(card,mix.copy(steady=false)).amount)
        assertEquals(0,Cards17.stock(button,mix).amount)
        assertNotEquals(card.colour,card.copy(group="Shoot").colour)
    }
    @Test fun effectBounds(){
        assertEquals(0f,GlassMix16().blurRadius(3f),0f)
        assertEquals(72f,GlassMix16(blur=105).blurRadius(3f),.001f)
        assertEquals(0,GlassMix16(shade=-1).shadeAlpha())
        assertEquals(216,GlassMix16(shade=101).shadeAlpha())
    }
}
