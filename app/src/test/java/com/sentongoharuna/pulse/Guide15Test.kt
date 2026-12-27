package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.*

class Guide15Test{
    private val lens=Lens101("0","Main",160,null,null,false,"JPEG","Photo")
    private val scene=Scene101(75,82,106,62,0,false,"Sharp",lens)
    private val light=Range12.Light(55,157,0,3,0,0,false,0,true,12)
    private val auto=Guide15.Topic.Auto
    @Test fun backlitFace(){
        val tip=Guide15.advice(auto,scene,light,null)
        assertEquals("Backlit face",tip.title)
        assertEquals(.67f,tip.delta,.001f)
        assertEquals(2,Guide15.target(0,.333f,tip.delta,-4..4))
        assertNull(Guide15.target(4,.333f,tip.delta,-4..4))
        assertNull(Guide15.target(0,0f,tip.delta,-4..4))
        assertTrue(Guide15.advice(auto,scene,light.copy(bright=12),null).delta<=0f)
    }
    @Test fun noEvidence(){
        assertEquals(-1,Guide15.advice(auto,null,light,null).style)
        assertTrue(Guide15.advice(Guide15.Topic.Frame,scene,null,null).why.contains("No reliable"))
        assertTrue(Guide15.advice(Guide15.Topic.Frame,scene,null,Point101(.4f,.04f)).how.contains("Tilt up"))
    }
    @Test fun movementAndLighting(){
        val moving=scene.copy(movement=45)
        assertEquals(5,Guide15.advice(auto,moving,null,null).style)
        assertNotEquals(4,Guide15.advice(auto,moving.copy(light=23),null,null).style)
        assertEquals(4,Guide15.advice(auto,scene.copy(light=23),null,null).style)
        assertTrue(Guide15.advice(auto,scene.copy(haze=true),null,null).title.contains("contrast"))
    }
    @Test fun recovery(){
        val b=Budget15()
        b.observe(77,50);assertFalse(b.reduced(60))
        b.observe(472,80);assertTrue(b.reduced(90))
        assertFalse(b.reduced(5000));b.reset();assertEquals(0,b.count)
    }
    @Test fun sync(){
        assertTrue(Guide15.sync(187,183,2000).contains("startup"))
        assertTrue(Guide15.sync(-80,80,70000).contains("160 ms"))
        assertTrue(Guide15.sync(0,10,850).contains("short"))
        assertTrue(Guide15.sync(12,19,10000).contains("100 ms"))
    }
    @Test fun motion(){
        val jpg=byteArrayOf(-1,-40,1,2,-1,-39)
        val movie=byteArrayOf(0,0,0,12)+"ftypmp42".toByteArray()+ByteArray(78000){it.toByte()}
        val b=ByteArrayOutputStream()
        Motion15.write(jpg,movie.inputStream(),movie.size.toLong(),b){true}
        val file=b.toByteArray()
        val offset=file.size-movie.size
        assertTrue(String(file,0,offset).contains("Item:Length=\"78012\""))
        assertArrayEquals(movie,file.copyOfRange(offset,file.size))
        val skip=((file[4].toInt() and 255)*256+(file[5].toInt() and 255))
        assertArrayEquals(jpg.copyOfRange(2,jpg.size),file.copyOfRange(4+skip,offset))
        for(n in listOf(0L,movie.size+1L,movie.size-1L))
            assertTrue(runCatching{Motion15.write(jpg,movie.inputStream(),n,b){true}}.isFailure)
        assertTrue(runCatching{Motion15.write(jpg,movie.inputStream(),movie.size.toLong(),b){false}}.isFailure)
    }
    @Test fun stripesMatch(){
        val w=70;val h=109
        val p=IntArray(w*h){0xff000000.toInt() or it*967}
        val recipe=Still14.Recipe(3,1,3,56,0)
        val full=Still14.develop(p,w,recipe,FloatArray(p.size){.65f},null)
        val part=p.copyOfRange(40*w,80*w)
        val stripe=Still14.develop(part,w,recipe,FloatArray(part.size){.65f},null,40,h)
        assertArrayEquals(full.copyOfRange(41*w,79*w),stripe.copyOfRange(w,39*w))
    }
}
