package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.*

class Print962Test{
    private val skin=doubleArrayOf(.73,.48,.29)
    private fun result(l:Layer943,src:DoubleArray=skin)=src.copyOf().also{Paint943.Table(l).map(it)}
    private fun distance(a:DoubleArray,b:DoubleArray)=a.indices.sumOf{abs(a[it]-b[it])}
    @Test fun allControlsDrivePixels(){
        val base=Layer943()
        for(k in listOf("Drive","Heat","Cast","Push","Separation","Skin hue","Skin light",
            "Print density","Film contrast","Film colour","Compression","Toe","Shoulder","Stock tone",
            "Split","Printer R","Printer G","Printer B","Printer link")){
            val l=Layer943().apply{this[k]=if(k=="Stock tone")2 else 15}
            assertTrue(k,distance(result(base),result(l))>.00001)
        }
        for(k in listOf("Shade hue","Light hue","Balance point","Swap")){
            val l=Layer943().apply{this["Split"]=75}
            val orig=result(l);l[k]=if(k=="Swap")1 else 75
            assertTrue(k,distance(orig,result(l))>.00001)
        }
    }
    @Test fun sampledSkinAndHueIsolation(){
        val l=Layer943().apply{this["Look"]=45}
        val grey=result(l)
        assertFalse(Print962.pick(l,.6,.6,.6))
        assertTrue(Print962.pick(l,skin[0],skin[1],skin[2]))
        l["Skin strength"]=100
        assertArrayEquals(skin,result(l),1e-6)
        l["Skin strength"]=50
        assertEquals(distance(skin,grey)*.5,distance(result(l),grey),1e-6)
        l["Skin target"]=210
        assertArrayEquals(grey,result(l),1e-6)
        l["Skin target"]=57;l["Skin width"]=90
        assertTrue(distance(grey,result(l))>.01)
    }
    @Test fun shadowAndHighlightSwapping(){
        val l=Layer943().apply{this["Split"]=75}
        val shadow=doubleArrayOf(.18,.18,.18)
        val high=doubleArrayOf(.86,.86,.86)
        val lower=result(l,shadow);val upper=result(l,high)
        assertTrue(lower[0]<lower[2]&&upper[0]>upper[2])
        l["Swap"]=1
        assertTrue(result(l,shadow)[0]>result(l,shadow)[2])
        val sky=doubleArrayOf(.25,.7,.92)
        l["Sky guard"]=100
        assertTrue(distance(sky,result(l,sky))<.0001)
    }
    @Test fun neutralAndBypass(){
        for(i in Prism942.names.indices){
            val l=Layer943().apply{this["Look"]=i}
            val v=result(l)
            l["Film contrast"]=46;l["Grey"]=33
            assertTrue(distance(v,result(l))>.00001)
            l["Tonal bypass"]=1
            assertArrayEquals(v,result(l),1e-6)
            l["Printer B"]=19;l["Lab bypass"]=1
            assertArrayEquals(v,result(l),0.0)
            l["Lab bypass"]=0;Print962.groups.indices.forEach{Print962.clear(l,it)}
            assertArrayEquals(v,result(l),0.0)
        }
    }
    @Test fun exposureAndProfiles(){
        val l=Layer943()
        l["Printer link"]=12
        val rgb=doubleArrayOf(.13,.35,.52)
        val out=result(l,rgb)
        for(i in rgb.indices)assertEquals(2*Prism942.linear(rgb[i]),Prism942.linear(out[i]),1e-6)
        l["Printer link"]=0
        l["Stock tone"]=3
        val full=result(l)
        l["Tone mix"]=50
        assertEquals(distance(full,skin)/2,distance(result(l),skin),1e-6)
        l["Tone mix"]=0
        assertArrayEquals(skin,result(l),1e-6)
    }
    @Test fun allStocksBounded(){
        for(i in 17..46)for(sign in listOf(1,-1)){
            val l=Layer943().apply{
                this["Look"]=i;this["Drive"]=300*sign;this["Heat"]=100*sign;this["Cast"]=100
                this["Compression"]=100;this["Separation"]=100;this["Sky guard"]=100;this["Push"]=200*sign
                this["Printer R"]=24;this["Printer B"]=-24;this["Split"]=100;this["Skin hue"]=45;this["Skin light"]=80
            }
            val table=Paint943.Table(l)
            for(j in 0..128){
                val v=doubleArrayOf(j/128.0,(j*5%128)/128.0,1-j/128.0)
                table.map(v);assertTrue(v.all{it in 0.0..1.0})
            }
        }
    }
    @Test fun cadenceEvidence(){
        for(n in listOf(24,30,60)){
            fun pts(f:Boolean)=List(n*14){(it*1e6/Film961.rate(n,f)).roundToLong()}
            val source=pts(true)
            assertEquals("Requested rate measured",Cadence962.inspect(source.reversed(),n,true,false).state)
            assertTrue(Cadence962.inspect(pts(false),n,true,false).state.startsWith("Rounded"))
            assertTrue(Cadence962.inspect(source.drop(5).take(n*3),n,true,false).state.startsWith("Short"))
            assertTrue(Cadence962.inspect(source.filterIndexed{i,_->i!=n},n,true,false).state.startsWith("Uneven"))
            assertTrue(Cadence962.inspect(source,n,true,true).state.startsWith("Sample limit"))
        }
    }
    @Test fun noBlindLogAutomation(){
        fun match(label:String="Samsung Log · BT.2020 · declared · 1920×1080",transfer:String="unknown",space:String="bt2020nc",pixel:String="yuv420p10le",range:String="tv")=
            Log962.matches(label,transfer,space,"bt2020",pixel,range)
        assertTrue(match())
        assertFalse(match(label="Unknown"));assertFalse(match(label="Other Log"));assertFalse(match(space="bt709"))
        assertFalse(match(transfer="smpte2084"));assertFalse(match(transfer="arib-std-b67"));assertFalse(match(pixel="yuv420p"));assertFalse(match(range="unknown"))
    }
    @Test fun lutIntegrity(){
        val source=File.createTempFile("log962",".cube")
        val dest=File.createTempFile("log962copy",".cube")
        try{
            source.writeText("LUT_3D_SIZE 2\n"+(0..7).joinToString("\n"){"${it%2} ${it/2%2} ${it/4}"})
            val pin=Log962.digest(source)
            Log962.copyVerified(source,dest,pin)
            source.appendText("\n# modified")
            assertTrue(runCatching{Log962.copyVerified(source,dest,pin)}.isFailure)
        }finally{source.delete();dest.delete()}
    }
}
