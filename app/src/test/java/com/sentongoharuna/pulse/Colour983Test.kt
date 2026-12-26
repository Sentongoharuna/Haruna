package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Colour983Test{
    private fun params(vararg pairs:Pair<String,Int>)=Tone972.base().apply{
        pairs.forEach{Colour983.put(this,it.first,it.second)}
    }
    private fun edit(src:DoubleArray,vararg pairs:Pair<String,Int>)=
        src.clone().also{Tone972.Engine(params(*pairs)).map(it)}
    private fun neutral(n:Double)=DoubleArray(3){n}
    private fun y(a:DoubleArray)=.2126*a[0]+.7152*a[1]+.0722*a[2]
    private fun c(a:DoubleArray)=a.max()-a.min()
    private val red=doubleArrayOf(.62,.33,.33)
    private val green=doubleArrayOf(.25,.6,.25)
    @Test fun migrateSixIcons(){
        val old=IconLook973.preset(4).encode().substringBeforeLast('|')
        val new=IconLook973.decode(old)
        assertEquals(old,new.encode().substringBeforeLast('|'))
        assertArrayEquals(IconLook973().slots.last(),new.slots[6])
        assertEquals(7,IconLook973.names.size)
    }
    @Test fun allWheelsHaveIndependentAxesAndMaster(){
        for(i in 0..6){
            val sample=neutral(when(i){4->.18;6->.8;else->.45})
            val warm=edit(sample,"W$i.X" to 45)
            assertTrue(warm[0]>warm[2])
            assertTrue(edit(sample,"W$i.Level" to 20)[0]>sample[0])
            assertTrue(c(edit(sample,"W$i.Y" to -38))>.01)
        }
    }
    @Test fun logBoundariesLimitAdjustments(){
        val mid=neutral(.4)
        assertArrayEquals(mid,edit(mid,"W4.Level" to 60),1e-10)
        assertTrue(edit(mid,"W4.Level" to 60,"Shadow end" to 49)[0]>.5)
        assertArrayEquals(neg(),edit(neg(),"W6.Level" to 40),1e-10)
    }
    private fun neg()=neutral(.2)
    @Test fun temperatureTintAndExposure(){
        val x=neutral(.28)
        val t=edit(x,"Temperature" to 30)
        assertTrue(t[0]>t[2])
        assertTrue(edit(x,"Tint" to 40)[1]<x[1])
        val result=edit(x,"Exposure" to 100)
        assertEquals(2*Prism942.linear(x[0]),Prism942.linear(result[0]),1e-9)
    }
    @Test fun pivotLevelsShoulder(){
        val mid=neutral(.35)
        assertArrayEquals(mid,edit(mid,"Pivot" to 35,"Contrast" to 40),1e-12)
        assertEquals(0.0,edit(neg(),"Black point" to 20)[0],1e-10)
        assertEquals(1.0,edit(neutral(.85),"White point" to 80)[0],1e-10)
        assertTrue(edit(neutral(.97),"Roll-off" to 65)[0]<.91)
    }
    @Test fun smartAndVibranceLimitSaturatedColours(){
        val muted=doubleArrayOf(.38,.52,.38)
        val rich=doubleArrayOf(.01,.52,.01)
        for(k in listOf("Smart sat","Vibrance")){
            assertTrue(c(edit(muted,k to 100))-c(muted)>c(edit(rich,k to 100))-c(rich))
        }
    }
    @Test fun twelveSlotsAndBounds(){
        val p=params()
        for(i in 0..11){
            Colour983.put(p,"S$i.Enabled",1)
            Colour983.put(p,"S$i.Rotate",i+1)
        }
        val layer=Layer943()
        Tone972.put(layer,p)
        assertEquals(p,Tone972.from(layer))
        for(i in 0..11)assertEquals(i+1,Colour983.get(p,"S$i.Rotate"))
        assertFalse(Colour983.valid("c983.S12.Rotate",25))
        assertFalse(Colour983.valid("c983.White point",0))
        assertFalse(Colour983.valid("c983.S0.Width",181))
    }
    @Test fun hueChangeWrapAndPreserveNeighbours(){
        val p=arrayOf("S0.Enabled" to 1,"S0.Hue" to 359,"S0.Rotate" to 120)
        val moved=edit(red,*p)
        assertEquals(120.0,Paint943.hue(moved[0],moved[1],moved[2]),1e-6)
        assertEquals(y(red),y(moved),1e-9)
        assertArrayEquals(green,edit(green,*p),1e-9)
        assertTrue(c(edit(red,"S0.Enabled" to 1,"S0.Saturation" to -100))<1e-6)
        assertTrue(y(edit(red,"S0.Enabled" to 1,"S0.Lightness" to 30))>y(red))
    }
    @Test fun featherIsContinuous(){
        fun at(h:Int)=c(edit(red,"S0.Enabled" to 1,"S0.Hue" to h,"S0.Width" to 40,
            "S0.Softness" to 100,"S0.Saturation" to -100))
        assertTrue(at(10)<at(20)&&at(20)<at(30))
        assertEquals(c(red),at(40),1e-9)
    }
    @Test fun isolationPreviewDoesNotPersist(){
        val p=params("S0.Enabled" to 1)
        val mask=Tone972.Engine(p,0)
        val a=green.clone();mask.map(a);assertEquals(0.0,c(a),1e-9)
        val b=red.clone();mask.map(b);assertArrayEquals(red,b,1e-9)
        val normal=green.clone();Tone972.Engine(p).map(normal)
        assertArrayEquals(green,normal,1e-9)
    }
    @Test fun saturationCurves(){
        val muted=doubleArrayOf(.28,.32,.28)
        assertTrue(c(edit(muted,"Muted sat" to 60))>c(muted))
        assertTrue(c(edit(red,"Mid sat" to -80))<c(red))
        assertTrue(c(edit(green,"Normal sat" to -80))<c(green))
    }
    @Test fun hdrKneeChangesBothInputs(){
        fun pq(k:Int)=neutral(.62).also{Profile982.normalize(it,Profile982.PQ,k)}[0]
        fun hlg(k:Int)=neutral(.74).also{Prism942.map(it,0,inputHlg=true,kneePercent=k)}[0]
        assertTrue(pq(20)<pq(85));assertTrue(hlg(20)<hlg(85))
    }
    @Test fun priorGradeAndMixSurvive(){
        val p=Tone972.preset(1)
        val orig=green.clone();Tone972.Engine(p).map(orig)
        Colour983.put(p,"S3.Enabled",1)
        val edited=green.clone();Tone972.Engine(p).map(edited)
        assertArrayEquals(orig,edited,1e-9)
        p["Amount"]=0
        Colour983.put(p,"Temperature",50)
        val off=green.clone();Tone972.Engine(p).map(off)
        assertArrayEquals(green,off,0.0)
    }
}
