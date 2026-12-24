package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Spectrum18Test {
    @Test fun exactRgbAndPaletteCanCoexist(){
        val slot=Slot17("sample","Sample","Settings")
        for(code in listOf("#000000","#000001","#00000B","#010203","#287EA1","#FFFFFE","#FFFFFF")){
            val rgb=requireNotNull(Rgb18.parse(code.lowercase()))
            assertEquals(code,Rgb18.hex(rgb))
            val p=CardPaint17(tone=rgb,rim=rgb,amount=100)
            assertEquals(p,CardPaint17.decode(p.encode()))
            assertEquals(rgb,p.rgb(slot,true))
            assertEquals(rgb,p.rgb(slot,false))
            val m=GlassMix16(accent=rgb)
            assertEquals(m,GlassMix16().recall(m.look()))
        }
    }
    @Test fun malformedColoursCannotOverwriteAStyle(){
        for(s in listOf("","1","0xC0FFEE","#ff0","12345X","1234567","-23456"))assertNull(Rgb18.parse(s))
        for(n in listOf(12,15,16777215,-16777217,Int.MIN_VALUE)){
            assertNull(CardPaint17.decode(CardPaint17(tone=n).encode()))
            assertNull(CardPaint17.decode(CardPaint17(rim=n).encode()))
        }
    }
    @Test fun edgesAndSinglePixels(){
        assertEquals(0,Rgb18.pixel(-.2f,100))
        assertEquals(1,Rgb18.pixel(.5f,2))
        assertEquals(0,Rgb18.pixel(1f,1))
        assertEquals(639,Rgb18.pixel(1f,640))
    }
    @Test fun ringAndFillAreIndependent(){
        val slot=Slot17("sample","Sample","Home")
        val p=CardPaint17(tone=3,rim=requireNotNull(Rgb18.parse("20a8fe")),amount=0)
        assertEquals("#DF8C16",Rgb18.hex(p.rgb(slot,false)))
        assertEquals("#20A8FE",Rgb18.hex(p.rgb(slot,true)))
        assertEquals(p,CardPaint17.decode(p.encode()))
    }
}
