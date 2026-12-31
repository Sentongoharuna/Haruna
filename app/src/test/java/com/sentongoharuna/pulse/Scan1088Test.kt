package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Scan1088Test{
    private val w=480
    private val h=640
    private fun grey(v:Int)=-0x1000000 or (v*65793)
    private fun page():IntArray{
        val p=IntArray(w*h){
            val x=it%w
            grey(222-x*40/w-42*max(0,26-abs(x-186))/26)
        }
        for(y in 101..510 step 37)for(x in 65..405){
            if(x%13<5)continue
            for(dy in 0..4)p[(y+dy)*w+x]=grey(46)
        }
        for(y in 46..60)for(x in 85..127)p[y*w+x]=0xff0a52dc.toInt()
        return p
    }
    private fun apply(mode:Int)=page().also{Paper108.apply(it,w,h,PaperFinish108.preset(mode))}
    @Test fun magicAndPaperRetainInk(){
        val magic=apply(4);val paper=apply(5)
        assertTrue((magic[50*w+186] and 255)>246)
        assertTrue((magic[102*w+72] and 255)<28)
        assertTrue((paper[102*w+72] and 255)<85)
        val cream=paper[80*w+106]
        assertTrue((cream shr 16 and 255)>(cream and 255))
        assertTrue((paper[80*w+106] and 255)>238)
    }
    @Test fun colouredMarkIsPreserved(){
        for(mode in listOf(4,5,6)){
            val p=apply(mode)[54*w+95]
            assertTrue((p and 255)-(p shr 16 and 255)>100)
        }
        val light=apply(7)[102*w+72]
        assertTrue((light and 255) in 55..117)
        assertEquals(grey(light and 255),light)
    }
    @Test fun differentFinishesAndProfiles(){
        val seen=mutableSetOf<Int>()
        for(mode in PaperFinish108.order){
            val tone=PaperFinish108.preset(mode)
            assertEquals(tone,PageTone108.decode(tone.encode()))
            assertTrue(seen.add(apply(mode).contentHashCode()))
        }
        assertEquals(PageTone108.modes.size,seen.size)
    }
    @Test fun moireAndGuard(){
        val p=IntArray(w*h){grey(if((it%w+it/w)%2==0)180 else 224)}
        Paper108.apply(p,w,h,PageTone108(8))
        assertTrue(abs((p[50*w+121] and 255)-(p[50*w+120] and 255))<=5)
        for(i in 4..8){
            var checks=0
            assertTrue(runCatching{Paper108.apply(page(),w,h,PageTone108(i)){check(++checks<3)}}.isFailure)
            assertEquals(3,checks)
        }
    }
}
