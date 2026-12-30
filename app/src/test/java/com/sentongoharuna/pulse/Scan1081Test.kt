package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class Scan1081Test {
    private val w=256
    private fun grey(x:Int)=-0x1000000 or (x*0x10101)
    private fun sample()=IntArray(w*w){grey(224)}
    private fun apply(image:IntArray,recipe:PageTone108):IntArray{
        Paper108.apply(image,w,w,recipe);return image
    }
    @Test fun identityAndProfile(){
        val a=sample()
        assertArrayEquals(a,apply(a.copyOf(),PageTone108()))
        val p=PageTone108(3,15,30,60,10,38,true,88,true,56,48,18,5,27)
        assertEquals(p,PageTone108.decode(p.encode()))
        assertEquals(PageTone108(),PageTone108.decode("9,43"))
        assertEquals(p.copy(blur=80),p.set(5,80))
    }
    @Test fun noMatchOnTinyPage(){
        val tiny=IntArray(48*12){grey(240)}
        assertEquals(0,Paper108.merge(tiny,tiny,48,12) {})
    }
    @Test fun warmPaperBalance(){
        val p=IntArray(w*w){0xffeee4d4.toInt()}
        val colour=apply(p,PageTone108(mode=1))[12]
        assertTrue(kotlin.math.abs((colour shr 16 and 255)-(colour and 255))<6)
    }
    @Test fun finishes(){
        val page=sample()
        page[0]=0xff914129.toInt()
        page[1]=grey(30)
        val color=apply(page.copyOf(),PageTone108(mode=1))
        assertNotEquals(color[0],page[0])
        val gray=apply(page.copyOf(),PageTone108(mode=3))
        assertEquals(gray[0],grey(gray[0] and 255))
        assertEquals(page[1],gray[1])
        val binary=apply(page,PageTone108(mode=2))
        assertEquals(grey(0),binary[1]);assertEquals(grey(255),binary.last())
    }
    @Test fun cleanPreservesInk(){
        val p=sample();p[13]=grey(25);p[88]=grey(204);p[502]=0xffefd8ac.toInt()
        val b=apply(p.copyOf(),PageTone108(white=100))
        assertEquals(grey(255),b[0]);assertEquals(grey(25),b[13])
        assertTrue(apply(p.copyOf(),PageTone108(bleed=90))[88]>p[88])
        assertTrue(apply(p.copyOf(),PageTone108(crease=90))[88]>p[88])
        assertTrue((apply(p.copyOf(),PageTone108(stain=100))[502] and 255)>172)
        assertTrue(apply(p.copyOf(),PageTone108(contrast=45))[88]<p[88])
    }
    @Test fun detailControls(){
        val p=sample();p[655]=grey(208)
        assertTrue(apply(p.copyOf(),PageTone108(noise=80))[655]>p[655])
        assertTrue(apply(p.copyOf(),PageTone108(sharp=80))[655]<p[655])
        assertTrue(apply(p.copyOf(),PageTone108(blur=80))[655]<p[655])
    }
    @Test fun shadowAndSpine(){
        val p=IntArray(w*w){if(it%w in 94..161)grey(123) else grey(239)}
        for(recipe in listOf(PageTone108(shadow=85),PageTone108(binding=85),PageTone108(light=85))){
            val output=apply(p.copyOf(),recipe)
            assertTrue((output[128] and 255)>205)
            assertEquals(p[0],output[0])
        }
    }
    @Test fun marginIsBounded(){
        val p=sample()
        val skin=0xffbe7750.toInt()
        for(i in p.indices)if(i%w<14 || i%w in 90..110)p[i]=skin
        assertTrue(Paper108.inspect(p,w,w).any{it.fault==Paper108.Fault.EDGE})
        apply(p,PageTone108(margin=true))
        assertEquals(grey(224),p[0]);assertEquals(skin,p[100])
    }
    @Test fun clippedPageAndDarkObstruction(){
        val p=IntArray(w*w){grey(255)}
        assertTrue(Paper108.inspect(p,w,w).isEmpty())
        for(i in 0 until w*32)p[i]=grey(20)
        assertEquals(setOf(Paper108.Fault.SHADE),Paper108.inspect(p,w,w).map{it.fault}.toSet())
    }
    @Test fun registerTranslatedPageAndRecoverOnlyHotPixels(){
        val p=sample()
        val q=sample()
        val rng=java.util.Random(14)
        repeat(300){val i=5000+rng.nextInt(50000);p[i]=grey(10);q[i+2]=grey(10)}
        val i=117*w+117
        q[i+2]=grey(0)
        for(y in 112..127)for(x in 112..127)p[y*w+x]=grey(255)
        // Simulate a reflection continuing past a tile edge over the last digit of a price.
        val digit=117*w+132
        for(x in 128..132){p[117*w+x]=grey(255);q[117*w+x+2]=grey(224)}
        q[digit+2]=grey(16)
        p[50*w+50]=grey(255)
        assertTrue(Paper108.inspect(p,w,w).any{it.fault==Paper108.Fault.GLARE})
        val before=p.copyOf()
        assertEquals(0,Paper108.merge(p,sample(),w,w) {})
        assertArrayEquals(before,p)
        assertEquals(261,Paper108.merge(p,q,w,w) {})
        assertEquals(grey(16),p[digit])
        assertEquals(grey(255),p[50*w+50])
        assertEquals(grey(0),p[i])
        for(k in p.indices)if(p[k]!=before[k])assertEquals(grey(255),before[k])
    }
    @Test(expected=IllegalStateException::class) fun cancelInFlight(){
        var ticks=0
        Paper108.apply(sample(),w,w,PageTone108.clean){check(++ticks<4)}
    }
    @Test fun proofSpans(){
        val writer=Reading108.Writer()
        writer.append("Total",.35f,emptyList());writer.text.append(" ")
        writer.append("ab",.96f,listOf("a" to .52f,"b" to .99f))
        writer.append("X",null,emptyList())
        assertEquals(listOf(0..4,6..6),writer.doubt)
        assertEquals(2,writer.scores.size)
        assertTrue(Spell108.suggestions("Rece1pt").contains("Receipt"))
        assertTrue(Spell108.suggestions("Reciept").contains("Receipt"))
        assertTrue(Spell108.suggestions("Kampala").isEmpty())
        assertTrue(Spell108.suggestions("10000").isEmpty())
    }
    @Test fun remoteResponse(){
        val sample=JSONObject("""{"pages":[{"property":{"detectedLanguages":[{"languageCode":"en"},{"languageCode":"fr"}]},"blocks":[{"paragraphs":[{"words":[{"confidence":0.9,"symbols":[{"text":"A","confidence":0.5,"property":{"detectedBreak":{"type":"SPACE"}}}]},{"symbols":[{"text":"B"}]}]}]}]}]}""")
        val doc=ScanRead108.parse(sample)
        assertEquals("A B\n",doc.text)
        assertEquals(listOf("en","fr"),doc.languages)
        assertEquals(listOf(0..0),doc.doubt)
    }
}
