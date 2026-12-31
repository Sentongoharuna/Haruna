package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

class Scan1089Test {
    @Test fun countIgnoresNoiseAndEdge(){
        val a=IntArray(200*200){-1}
        for((x,y) in listOf(0 to 20,20 to 20,80 to 16,80 to 125)){
            repeat(17){j->repeat(12){k->a[(y+j)*200+x+k]=0xff191919.toInt()}}
        }
        a[3010]=0
        assertEquals(3,ScanVision109.components(a,200,200).size)
        assertTrue(runCatching{ScanVision109.components(a,200,200){error("busy")}}.isFailure)
    }
    @Test fun eraseConfinedToSelection(){
        val p=IntArray(80*80){0xfff2f2ee.toInt()}
        p[40*80+40]=0;p[2]=0
        ScanVision109.patch(p,80,80,35,30,46,50)
        assertEquals(p.first(),p[40*80+40])
        assertEquals(0,p[2])
    }
    @Test fun removeColouredInkKeepsBlack(){
        val p=intArrayOf(0xff1549fb.toInt(),0xffa32822.toInt(),0xff121212.toInt(),-1)
        ScanVision109.improve(p,"Remove answers")
        assertArrayEquals(intArrayOf(-1,-1,0xff121212.toInt(),-1),p)
    }
    @Test fun darkBlueprint(){
        val p=IntArray(800){if(it%5==1)-1 else 0xff082266.toInt()}
        ScanVision109.improve(p,"Blueprint")
        assertEquals(-1,p.first());assertEquals(0xff000000.toInt(),p[1])
    }
    @Test fun distinctOverlapOrKeepBoth(){
        val src=IntArray(18000){((it*8363 xor (it/17)) and 255)*65793}
        val a=src.copyOfRange(0,10000);val b=src.copyOfRange(7100,17100)
        assertEquals(29,ScanVision109.overlap(a,b,100,100))
        assertEquals(0,ScanVision109.overlap(IntArray(10000),IntArray(10000),100,100))
    }
    @Test fun xmlPackagesWithPictures(){
        val pic=Raster108(byteArrayOf(4,1,8),360,700)
        val file=File.createTempFile("scan","zip")
        try{
            for(slides in listOf(false,true)){
                if(slides)ScanSlides109.write(file,3){pic}
                else OfficeCopy108.write(file,ScanOutput108.WORD,1,photo=pic){OfficeCopy108.parse("Test & text")}
                val parse=DocumentBuilderFactory.newInstance().apply{isNamespaceAware=true}.newDocumentBuilder()
                ZipFile(file).use{zip->
                    var count=0
                    for(e in zip.entries().asSequence())zip.getInputStream(e).use{
                        if(e.name.endsWith(".jpg")){count++;assertArrayEquals(pic.jpeg,it.readBytes())}
                        else parse.parse(it)
                    }
                    assertEquals(if(slides)3 else 1,count)
                }
            }
        }finally{file.delete()}
    }
}
