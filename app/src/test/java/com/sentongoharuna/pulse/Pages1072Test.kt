package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Pages1072Test {
    private val sample=linkedMapOf(
        "weather" to Page108.Section("Weather","26°C","Wind 8 km/h","Refresh",null),
        "article" to Page108.Section("Report","Headline","Complete story".repeat(45),"",null),
        "agenda" to Page108.Section("Calendar","No events","No events","",null)
    )
    @Test fun indexIsCompactAndStable(){
        val rows=Pages1072.rows(sample,-1)
        assertEquals(sample.keys.toList(),rows.map{it.key})
        assertEquals("Headline",rows[1].text)
        assertTrue(rows.none{it.text.contains("Complete story")})
    }
    @Test fun detailIncludesCompleteTextAndKeepsEveryDestination(){
        for(i in sample.keys.indices){
            val rows=Pages1072.rows(sample,i)
            assertEquals(sample.keys,rows.map{it.key}.toSet())
            assertEquals(sample.size,rows.size)
            assertEquals(sample.keys.elementAt(i),rows.first().key)
        }
        assertEquals("Headline\n"+"Complete story".repeat(45),Pages1072.rows(sample,1).first().text)
        assertEquals("No events",Pages1072.rows(sample,2).first().text)
    }
    @Test fun backAfterChangingSiblingsReturnsToDirectory(){
        val trail=Trail1071.push(emptyList(),Trail1071.Stop(Pages1072.INDEX),"article")
        assertEquals(Pages1072.INDEX,trail.single().key)
        assertEquals(trail,Trail1071.push(trail,Trail1071.Stop("weather"),"weather"))
    }
    @Test fun toolLinksAlwaysStayWithinThisDirectory(){
        val keys=listOf("report","sources","advanced","layout","add112","agenda1071",Pages1072.STATUS)
        assertEquals("sources",Pages1072.related("report",keys))
        assertEquals("layout",Pages1072.related("advanced",keys))
        assertEquals("agenda1071",Pages1072.related("add112",keys))
        assertEquals(Pages1072.STATUS,Pages1072.related("unknown",keys.takeLast(1)))
        for(key in keys.dropLast(1))assertTrue(Pages1072.related(key,keys) in keys-key)
    }
}

class Actions1074Test {
    @Test fun localToolsAreScopedToTheCurrentWidget(){
        val keys=listOf("layout","colour","digits","heading","network",Pages1072.STATUS)
        assertEquals("layout",Actions1074.choices("studio112",keys).first())
        assertEquals(Pages1072.STATUS,Actions1074.choices("permissions107",keys).first())
        for(k in keys){
            val result=Actions1074.choices(k,keys)
            assertEquals(result.distinct(),result)
            assertTrue(result.all{it in keys && it!=k})
        }
    }
    @Test fun toolsCanAlwaysReturnToTheOriginalReading(){
        val first=Trail1071.Stop("map")
        val trail=Trail1071.push(listOf(Trail1071.Stop(Pages1072.INDEX)),first,Actions1074.PREFIX+"map")
        assertEquals(first,trail.last())
        assertEquals("region",Actions1074.choices("report",listOf("region","map")).first())
        assertEquals("desk1073",Actions1074.choices("entry23",listOf("desk1073","layout")).first())
    }
}
