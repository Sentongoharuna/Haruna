package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Still14Test {
    private fun gray(x:Int)=-0x1000000 or (x*0x10101)
    @Test fun alignedMotionDoesNotSmear(){
        val a=IntArray(160*96){gray(60+(it%160)/3)}
        val b=a.copyOf()
        for(j in 42..48)for(i in 54..59)b[j*160+i]=gray(244)
        val result=Still14.fuse(listOf(a,b),160,3)
        assertEquals(2,result.used);assertTrue(result.protected>0)
        assertEquals(a[45*160+56],result.pixels[45*160+56])
        assertEquals(gray(244),b[45*160+56])
    }
    @Test fun shift(){
        val a=IntArray(256*144){i->gray(50+((i%256/12)*17+(i/256/8)*27)%156)}
        val b=IntArray(a.size){i->a[(i-3).coerceAtLeast(0)]}
        val offset=Still14.align(a,b,256)
        assertEquals(3,offset.dx);assertEquals(0,offset.dy)
    }
    @Test fun timing(){
        assertNull(Still14.freeze(25000000,200,34,80,6000))
        assertNull(Still14.freeze(16000000,100,180,3,1200))
        assertEquals(2000000L to 400,Still14.freeze(8000000,100,142,44,800))
        assertTrue(Still14.rank(28,124,0,.94f,.3f,15)>Still14.rank(28,124,0,.02f,.9f,15))
    }
    @Test fun portrait(){
        val p=IntArray(4096){0xffa1613a.toInt()};val mask=FloatArray(4096){if(it<2048)1f else 0f}
        val before=p.copyOf();val plain=Still14.Recipe(0,0,0,0,0)
        assertArrayEquals(p,Still14.develop(p,64,plain,null,null))
        val soft=Still14.develop(p,64,plain.copy(light=1,power=100),mask,null)
        assertTrue(Still14.l(soft[512])>Still14.l(p[512]));assertEquals(p[3050],soft[3050])
        assertArrayEquals(before,p)
        val gray=Still14.develop(p,64,plain.copy(style=10),null,null)[0]
        assertEquals(gray and 255,gray shr 16 and 255)
    }
}
