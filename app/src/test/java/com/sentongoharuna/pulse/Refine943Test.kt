package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.*

class Refine943Test {
    @Test fun oldCurveWithoutPointsIsNeutral(){
        val l=Layer943()
        for(i in 0..7){
            val f=Refine943.Curve(l,i)
            for(j in 0..360)assertEquals(0.0,f.at(j.toDouble()),0.0)
        }
    }
    @Test fun curveHitsAnchorsAndDoesNotOvershoot(){
        val l=Layer943()
        l["curve.2.10"]=15;l["curve.2.50"]=-20;l["curve.2.80"]=10
        val f=Refine943.Curve(l,2)
        assertEquals(15.0,f.at(10.0),.0001)
        assertEquals(-20.0,f.at(50.0),.0001)
        assertEquals(10.0,f.at(80.0),.0001)
        assertTrue((0..1000).all{f.at(it/10.0) in -20.0..15.0})
        val v=doubleArrayOf(.5,.5,.5);Paint943.Table(l).map(v)
        assertArrayEquals(doubleArrayOf(.5,.4,.5),v,.0001)
    }
    @Test fun hueCurveIsPeriodic(){
        val l=Layer943()
        l["curve.4.350"]=15;l["curve.4.10"]=-15
        val f=Refine943.Curve(l,4)
        assertEquals(f.at(0.0),f.at(360.0),.00001)
        assertEquals(0.0,f.at(0.0),.00001)
        assertEquals(15.0,f.at(350.0),.00001)
    }
    @Test fun rejectDegenerateTraceAndKeepConcavity(){
        val l=Layer943()
        assertFalse(Refine943.trace(l,listOf(10 to 5,11 to 5,12 to 5)))
        assertTrue(Refine943.trace(l,listOf(0 to 0,400 to 0,400 to 100,100 to 100,100 to 400,0 to 400,0 to 0)))
        assertEquals(6,Refine943.polygon(l).size)
        l["Animate"]=1;l["mix.250"]=50
        assertTrue(l.expression(1.0,null).contains("mod("))
        assertFalse(l.expression(1.0,250).contains("T/"))
        assertEquals(l,l.cloneLayer())
    }
    @Test fun averageNeutralUsesLinearLight(){
        val v=doubleArrayOf(.55,.46,.43)
        val gains=Refine943.balance(v)!!
        val l=Layer943()
        repeat(3){l["gain$it"]=gains[it]}
        Paint943.Table(l).map(v)
        assertTrue(v.max()-v.min()<.001)
        assertNull(Refine943.balance(doubleArrayOf(.98,.98,.98)))
        assertNull(Refine943.balance(doubleArrayOf(.87,.08,.14)))
    }
    @Test fun chartRecoversCrossChannelError(){
        val random=java.util.Random(7)
        val a=List(24){DoubleArray(3){.12+.71*random.nextDouble()}}
        val b=a.map{src->
            DoubleArray(3){i->Prism942.signal(.89*Prism942.linear(src[i])+.11*Prism942.linear(src[(i+1)%3]))}
        }
        val c=Refine943.calibrate(a,b)!!
        assertEquals(6,c.n)
        assertTrue(c.after<c.before*.01)
        val l=Layer943();l["Matrix"]=1
        c.matrix.forEachIndexed{i,v->l["M$i"]=v}
        val t=Paint943.Table(l)
        for(i in a.indices){val v=a[i].clone();t.map(v);assertArrayEquals(b[i],v,.001)}
        assertNull(Refine943.calibrate(a,b.reversed()))
        assertNull(Refine943.calibrate(List(24){a.first()},b))
    }
    @Test fun darkBranchesStayUnchangedUnderBrightWindow(){
        val l=Layer943();l["Highlights only"]=60;l["Exposure"]=-90
        val t=Paint943.Table(l)
        val shade=DoubleArray(3){.25};val sky=DoubleArray(3){.9}
        t.map(shade);t.map(sky)
        assertEquals(.25,shade[0],.0001)
        assertTrue(sky[0]<.8)
    }
    @Test fun strengthKeysAreOrderedAndBypassable(){
        val l=Layer943();l["Animate"]=1;l["mix.850"]=2;l["mix.120"]=92
        assertEquals(listOf(120,850),Refine943.keys(l))
        assertTrue(l.expression(4.0,null).contains("T/4.0"))
        l["Animate"]=0
        assertEquals("1.0",l.expression(4.0,null))
    }
    @Test fun rejectMismatchedLutAndInvalidHeaders(){
        val f=File.createTempFile("du15",".cube")
        try{
            val body="LUT_3D_SIZE 2\n"+"0.5 0.5 0.5\n".repeat(8)
            f.writeText("TITLE \"Samsung Log to Rec709\"\n"+body)
            assertEquals(2,Render943.checkedInput(f,"Samsung Log 2020"))
            assertTrue(runCatching{Render943.checkedInput(f,"Log 709")}.isFailure)
            for(bad in listOf("# DU 94.3 / 1\n","TITLE \"Apple Log\"\n","DOMAIN_MIN 0 0 0\n".repeat(2))){
                f.writeText(bad+body)
                assertTrue(runCatching{Render943.checkedInput(f,"Samsung Log 2020")}.isFailure)
            }
        }finally{f.delete()}
    }
    @Test fun sampledComplexionsProtectedAcrossAllNewLooks(){
        for(id in 13..16)for(v in listOf(doubleArrayOf(.35,.2,.15),doubleArrayOf(.70,.46,.33),doubleArrayOf(.87,.71,.64))){
            val l=Layer943();l["Look"]=id;l["Protect"]=100
            l["Hue"]=Paint943.hue(v[0],v[1],v[2]).roundToInt()
            l["Hue width"]=12;l["Softness"]=28;l["Range"]=28
            l["Sat centre"]=(Paint943.sat(v[0],v[1],v[2])*100).roundToInt()
            l["Luma"]=((v.max()+v.min())*50).roundToInt()
            val original=v.clone();Paint943.Table(l).map(v)
            assertArrayEquals(original,v,.00001)
        }
    }
    @Test fun newLooksStayBoundedAlongNeutralAndChromaticRamps(){
        for(id in 13..16){
            val table=Paint943.Table(Layer943().apply{this["Look"]=id})
            var last=-1.0
            for(i in 0..512){
                val x=i/512.0
                val v=DoubleArray(3){x};table.map(v)
                val y=.2126*v[0]+.7152*v[1]+.0722*v[2]
                assertTrue(y>=last-.001);last=y
                val c=doubleArrayOf(1-x,x,.42);table.map(c)
                assertTrue((v+c).all{it.isFinite()&&it in 0.0..1.0})
            }
        }
    }
}
