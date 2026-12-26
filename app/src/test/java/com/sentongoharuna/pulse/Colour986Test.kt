package com.sentongoharuna.pulse

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class Colour986Test {
    @Test fun guessesCanBeOverridden(){
        fun scan(vararg rgb:Int)=Colour986.scan(rgb)
        assertEquals(1,scan(0xf8f8f8,0xad7850).scene)
        assertEquals(2,scan(0xb68165,0x888888).scene)
        assertEquals(3,scan(0xfe36e0).scene)
        assertEquals(4,scan(0x479541).scene)
        val low=scan(0x1b1d16)
        assertEquals(5,low.scene)
        assertEquals("First grade · Interview",Colour986.first(low,2).label)
        assertTrue(Colour986.first(low,0)["Exposure"] in 1..95)
        assertTrue(Colour986.first(scan(0xffffff,0x111111),0)["Exposure"]<=0)
    }
    @Test fun commandSeparatesForegroundWithoutGlobalSpill(){
        val p=Colour986.parse("Make the background cooler and keep the face warm.")!!
        assertTrue(runCatching{Colour986.layers(p,null)}.isFailure)
        val mask=Mask984.people(floatArrayOf(.98f,0f),2,1)
        val result=Colour986.layers(p,mask)
        assertEquals(2,result.size)
        assertEquals(result[0].stencil,result[1].stencil)
        assertTrue(result[0]["Warmth"]<0&&result[1]["Warmth"]>0)
        assertEquals(1,result[0]["Invert"]);assertEquals(0,result[1]["Invert"])
    }
    @Test fun instructionsAreBounded(){
        assertNull(Colour986.parse("Move the camera"))
        val l=Colour986.parse("slightly brighter and more contrast, muted")!!.base
        assertEquals(16,l["Exposure"]);assertEquals(8,l["Contrast"]);assertEquals(-8,l["Chroma"])
        assertEquals(4,Colour986.parse("DU Golden Africa")!!.base["t972.du985.Look"])
    }
    @Test fun warningsDescribeTheEvidence(){
        val samples=Colour986.issues(IntArray(30){0xba6840},IntArray(30){if(it==0)0 else 0x00ff19},true,false)
        assertTrue(samples.any{"Log" in it})
        assertTrue(samples.any{"hues" in it})
        assertTrue(samples.any{"spread" in it})
        assertTrue(Colour986.issues(intArrayOf(0),intArrayOf(0),false,false).any{"black" in it})
    }
    @Test fun continuityReportsCastAndExposure(){
        val a=Scopes985.read(intArrayOf(0x878787),250)
        val b=Scopes985.read(intArrayOf(0xc14028),250)
        assertTrue(Colour986.continuity(a,a).startsWith("Within"))
        val report=Colour986.continuity(a,b)
        assertTrue("balance" in report&&"exposure" in report&&"saturation" in report)
    }
    @Test fun learnsOnlyWhitelistedSettings(){
        val a=Layer943("Private",stencil="private").apply{this["Exposure"]=100;this["Shape"]=5;this["Warmth"]=16}
        val b=Colour986.learn(a,Layer943(),1)
        assertEquals(50,b["Exposure"]);assertEquals(8,b["Warmth"]);assertNull(b.stencil)
        assertEquals(Colour986.keys.toSet(),b.p.keys)
    }
    @Test fun rejectsAmbiguousOrLogBatchInputs(){
        fun input(t:String="bt709",p:String="bt709",s:String="bt709",hint:String="",ok:Boolean=false)=Queue986.profile(t,p,s,"tv",hint,ok)
        assertEquals(0,input())
        assertEquals(Profile982.PQ,input("smpte2084","bt2020","bt2020nc"))
        assertEquals(Scopes985.HLG,input("arib-std-b67","bt2020","bt2020nc",ok=true))
        assertTrue(runCatching{input(hint="LogC3")}.isFailure)
        assertTrue(runCatching{input("unknown")}.isFailure)
        assertTrue(runCatching{input("arib-std-b67","bt2020","bt2020nc")}.isFailure)
    }
    @Test fun matchAndOverridesAreIndependent(){
        assertTrue(runCatching{Match982.sample(IntArray(1024){0x705044})}.isFailure)
        val a=Match982.sample(IntArray(1024){0xff705044.toInt()})
        val b=Match982.sample(IntArray(1024){0xffba9978.toInt()})
        val l=Queue986.correction(a,b,2,77,-23)
        assertEquals(-23,l["Exposure"])
        assertEquals(77,l["t972.m98.strength"])
        assertEquals(85,l["t972.m98.skin"])
        assertEquals(0,Queue986.correction(a,b,0,77,400)["t972.m98.version"])
    }
    @Test fun creativeCubeSizesAndSpatialRejection(){
        val f=File.createTempFile("du986",".cube")
        try{
            val r=Recipe943()
            for(n in listOf(17,33,65)){
                Film964.creative(f,r,n)
                assertEquals(n*n*n+2,f.useLines{it.count()})
                assertEquals("LUT_3D_SIZE $n",f.useLines{it.drop(1).first()})
            }
            r.layers.first()["Shape"]=1
            assertTrue(runCatching{Film964.creative(f,r,17)}.isFailure)
        }finally{f.delete()}
    }
}
