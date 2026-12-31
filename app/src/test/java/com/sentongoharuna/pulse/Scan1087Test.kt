package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Scan1087Test {
    @Test fun steeperPhotographs(){
        val w=720
        val h=1000
        for(tilt in listOf(-.18,.18,.12,-.12)){
            val p=IntArray(w*h){-1}
            for(x in 55 until w-55){
                if(x%17<6)continue
                for(y in 185..825 step 54){
                    val top=y+((x-w/2)*tilt).roundToInt()
                    for(j in 0..7)p[(top+j)*w+x]=0xff141414.toInt()
                }
            }
            val delta=ClearPage108.offsets(p,w,h){}
            assertEquals(tilt*500,(delta[610]-delta[110]).toDouble(),5.0)
            ClearPage108.align(p,w,h){}
            val ink=(55 until w-55).filter{it%17>=6}
            assertTrue(ink.count{p[405*w+it] and 255<100}>ink.size*.92)
        }
    }
    @Test fun guardOnAlignment(){
        var stops=0
        assertTrue(runCatching{ClearPage108.offsets(IntArray(600*800),600,800){check(++stops<4)}}.isFailure)
        assertEquals(4,stops)
    }
}
