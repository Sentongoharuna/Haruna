package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Widgets103Test {
    @Test fun edits(){
        var n=""
        for(k in "+25+6*#")n=DialWidget103.edit(n,k.toString())
        assertEquals("+256*#",n)
        assertEquals("+256*",DialWidget103.edit(n,"delete"))
        assertEquals("",DialWidget103.edit(n,"clear"))
        assertEquals("",DialWidget103.edit("","delete"))
        assertEquals(32,DialWidget103.edit("4".repeat(32),"7").length)
    }
    @Test fun httpsOnly(){
        for(v in listOf("file:///x","intent://news","http://a.co","https://x:a@e.net","https://abc.com:8080"))
            assertEquals("",WorldFeeds103.safe(v))
        assertEquals("",WorldFeeds103.storyBase("https://example.org/api?token=x"))
        assertEquals("https://example.org/api",WorldFeeds103.storyBase("https://example.org/api/"))
    }
    @Test fun coverage(){
        for(k in 0..12)for(r in 0..3){
            val keys=WorldFeeds103.sources(k,r)
            assertTrue(keys.isNotEmpty() && keys.distinct()==keys)
            assertTrue(keys.all{it==WorldFeeds103.WITNESS||it in WorldFeeds103.urls})
        }
    }
    @Test fun feeds(){
        val f=WorldFeeds103
        val q=f.parse(f.QUAKE,"""{"features":[{"properties":{"mag":5.5,"title":"Example"},"geometry":{"coordinates":[30,-1]}}]}""").single()
        assertEquals(2,q.level)
        assertEquals(30.0,q.lon!!,0.001)
        assertEquals(q,News103.from(q.json()))
        assertEquals("Report · Central",f.parse(f.WITNESS,"""{"reports":[{"title":"Report","location_name":"Central"}]}""").single().title)
        assertTrue(f.parse(f.AIR,"""{"states":null}""").isEmpty())
        assertTrue(runCatching{f.parse(f.AIR,"{}")}.isFailure)
        assertEquals(1,f.parse(f.TV,"#EXTM3U\n#EXTINF:-1,Sample\nhttps://example.org").size)
    }
}
