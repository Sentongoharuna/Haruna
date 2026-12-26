package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Crystal992Test{
    @Test fun freshDefaults(){
        val t=Crystal992()
        assertEquals(listOf(85,80,95,10,8,35,100),listOf("buttons","cards","panels","shade","blur","light","intensity").map{t[it]})
        assertEquals(0,t["preset"])
        assertFalse(t.on("override"))
    }
    @Test fun allThemesRoundTrip(){
        assertEquals(10,Crystal992.names.size)
        for(i in Crystal992.names.indices){
            val t=Crystal992.preset(i)
            val s=t.encode()
            assertEquals(s,Crystal992.decode(s)?.encode())
            assertEquals(Crystal992.names[i],t.label())
        }
    }
    @Test fun badImportsLeaveNoPartialResult(){
        val s=Crystal992().encode()
        for(bad in listOf(s+"\nunknown=999",s.replace("blur=8","blur=-1"),s.replace("base=","ink="),
            s.replace("preset=0","preset=11"),s.replace("DU992","DU993"),s.replace("edge=","edge=7777777777"),"x".repeat(5000))){
            assertNull(Crystal992.decode(bad))
        }
    }
    @Test fun changesAreIndependent(){
        val t=Crystal992()
        for(k in listOf("buttons","cards","panels","menus","notices")){
            val clear=t.edit(k,100)
            assertEquals(0,clear.opacity(k));assertEquals(255,clear.edit(k,0).opacity(k))
            for(other in Crystal992.defaults.keys-k)assertEquals(t[other],clear[other])
        }
    }
    @Test fun paletteIgnoresTransparentPixels(){
        val p=Crystal992.palette(intArrayOf(0xff112233.toInt(),0x00ffffff,0xff132435.toInt(),0xff11ed11.toInt()))
        assertEquals(listOf(0x122334,0x11ed11),p)
    }
    @Test fun limits(){
        for(k in Crystal992.defaults.keys){
            val range=Crystal992.range(k)
            for(n in listOf(range.first,range.last))assertEquals(n,Crystal992.decode(Crystal992().edit(k,n).encode())?.get(k))
            assertTrue(runCatching{Crystal992().edit(k,range.last+1)}.isFailure)
        }
    }
}
