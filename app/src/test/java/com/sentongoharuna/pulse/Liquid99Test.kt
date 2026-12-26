package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Liquid99Test {
    @Test fun reorderingKeepsAllIdentities(){
        val initial=(0..6).toList()
        assertEquals(initial,DockPlan99.order("2,2,1,0,6,5,4"))
        for(i in initial)for(j in initial){
            val changed=DockPlan99.move(initial,i,j)
            assertEquals(i,changed[j]);assertEquals(initial,changed.sorted())
            assertEquals(changed,DockPlan99.order(changed.joinToString(",")))
        }
    }
    @Test fun followupDoesNotMutateSource(){
        val layer=Colour99.command("Cool down the background and keep the face warm",null)!!
        val half=Colour99.command("half",layer)!!
        assertEquals(-10,half.background);assertEquals(10,half.subject)
        assertEquals(-20,layer.background)
        assertEquals(-65,Colour99.command("Lower exposure 0.65 stops",null)!!.base["Exposure"])
        assertNull(Colour99.command("never brighten",layer))
        assertNull(Colour99.command("3 stops",null))
    }
    @Test fun rejectUnexpectedModelOutput(){
        for(s in listOf("Response","42,3","200,0,0,0,0,0,0","0,0,0,0,0,0,0","0,0,0,0,0,0,4 apply now"))
            assertNull(Colour99.model("Model\n"+s))
        val p=Colour99.model("Model\n10,20,-7,0,0,-15,4")!!
        assertEquals(-7,p.base["Tint"]);assertEquals(-15,p.background);assertEquals(4,p.subject)
    }
    @Test fun classificationUsesLabelsAndFallback(){
        assertEquals(1,Colour99.scene(listOf("Bride","Wedding"),2,6))
        assertEquals(2,Colour99.scene(emptyList(),1,6))
        assertEquals(3,Colour99.scene(listOf("Guitar"),1,5))
        assertEquals(4,Colour99.scene(listOf("Forest"),0,6))
        assertEquals(5,Colour99.scene(emptyList(),0,5))
    }
    @Test fun conversionRiskUsesEvidence(){
        assertFalse(Colour99.likelyDouble(true,"Log","",0))
        assertTrue(Colour99.likelyDouble(true,"SDR","DU Film 1.0",0))
        assertTrue(Colour99.likelyDouble(false,"Printed · PRINT","",1))
        assertTrue(Colour99.likelyDouble(false,"","",2))
    }
    @Test fun temporalWeighting(){
        val pixels=Colour99.composite(List(3){n->IntArray(144*96){n}})
        for(n in 0..2)assertEquals(4608,pixels.count{it==n})
    }
    @Test fun globalLutRespectsChannelOrderAndBlocksMasks(){
        val r=Recipe943()
        val cube=Gpu99.cube(r)
        assertEquals(33,cube.size)
        val red=cube[32][0][0];val blue=cube[0][0][32]
        assertTrue((red shr 16 and 255)>200 && (red and 255)<40)
        assertTrue((blue and 255)>200 && (blue shr 16 and 255)<40)
        r.layers[0]["Shape"]=1
        assertTrue(runCatching{Gpu99.cube(r)}.isFailure)
    }
}
