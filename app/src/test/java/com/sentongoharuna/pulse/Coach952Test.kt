package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Coach952Test{
    @Test fun panelAndFinderAreIndependent(){
        val f=Finder952()
        val m=GlassMix16(shade=85,clear=1)
        assertEquals(0.85f,Finder952.sheet(m,false),.001f)
        assertEquals(0f,Finder952.sheet(m,true),0f)
        assertEquals(0f,Finder952.sheet(m.copy(live=false),false),0f)
        assertEquals(51,f.shadeAlpha)
        assertEquals(0,f.buttonAlpha)
        assertEquals(51,f.copy(fill=100).shadeAlpha)
        assertEquals(255,f.copy(fill=112).buttonAlpha)
        assertEquals(0,f.copy(dim=-23).shadeAlpha)
    }
    @Test fun presetRoundTripCannotEmbedFinder(){
        val mix=GlassMix16().preset(3)
        val draft=Draft20(Look20(mix,false,0,false,false,emptyMap()),"",emptyMap(),emptyMap(),Finder952(0,45))
        assertEquals(draft.finder,draft.copy(look=draft.look.copy(steady=true)).finder)
        assertFalse(draft.look.raw.look().contains("finder"))
    }
    @Test fun compareZones(){
        fun read(fn:(Int)->Int)=Insights952.balance(IntArray(3600){fn(it%60)},60,60)
        assertNull(read{0x888888})
        assertTrue(read{0xf00f04}!!.contains("Too few"))
        assertTrue(read{0xb4a08c}!!.contains("warm"))
        assertTrue(read{if(it<20)0xb4a08c else 0x8ca0b4}!!.contains("mixed"))
    }
    @Test fun detailRejectsTransientChangeAndReframing(){
        val d=Detail952()
        assertFalse(d.measure(18.0,.5f,.5f,3000))
        assertFalse(d.measure(4.0,.5f,.5f,3500))
        assertFalse(d.measure(4.0,.5f,.5f,4000))
        assertTrue(d.measure(4.0,.5f,.5f,4500))
        assertFalse(d.measure(4.0,.2f,.1f,5000))
    }
    @Test fun marginUsesExtraSpace(){
        assertTrue(Insights952.margin(.12f,.3f,true)<Insights952.margin(.12f,.3f,false))
        assertTrue(Insights952.headroom(.01f,3,false)!!.contains("3 faces"))
        assertNull(Insights952.headroom(.34f,1,true))
    }
    @Test fun highlightChannels(){
        val h=Highlights952()
        h.feed(.95,.8,.3)
        assertTrue(h.report().contains("below"))
        h.feed(1.03,.2,.7)
        assertTrue(h.report().contains("Individual"))
        h.feed(1.1,1.0,1.05)
        assertTrue(h.report().contains("all channels"))
    }
    @Test fun shortMicAndRoomReadings(){
        val noise=Noise952()
        assertTrue(noise.summary().contains("Short"))
        noise.feed(ShortArray(12800),12800)
        assertTrue(noise.summary().contains("quiet"))
        val steady=Noise952()
        steady.feed(ShortArray(12800){if(it%2==0)600 else -600},12800)
        assertTrue(steady.summary().contains("Steady"))
    }
    @Test fun receiptsAreDistinctAndOrdered(){
        val trail=Trail952()
        trail.add("alert",14);trail.add("screen",17);trail.add("alert",19);trail.add("wake91",11)
        trail.add("contact",24)
        assertEquals(3,trail.events.size)
        val s=trail.describe{it.toString()}
        assertTrue(s.startsWith("11")&&s.contains("14")&&!s.contains("19"))
        assertFalse(s.contains("Ringtone"))
    }
    @Test fun deliveryConditions(){
        assertTrue(Steps952.exportIssue(false,false,true,false,1)!!.contains("Input"))
        assertTrue(Steps952.exportIssue(true,false,true,true,1)!!.contains("heat"))
        assertNull(Steps952.exportIssue(true,false,true,false,900000000))
    }
    @Test fun sequenceRecognisesOrder(){
        assertNull(Steps952.sequence(listOf("format","lens")))
        assertTrue(Steps952.sequence(listOf("lens","format"))!!.contains("New lens"))
        assertTrue(Steps952.sequence(listOf("input","grade","output"))!!.contains("Delivery"))
    }
    @Test fun contextualAnswersExpire(){
        val dialogue=Conversation952()
        assertTrue(dialogue.answer("Which shutter for 25 fps and dark exposure?",1000)!!.contains("1/50"))
        assertTrue(dialogue.answer("And 60 fps?",1500)!!.contains("1/120"))
        assertNull(dialogue.answer("And 30 fps?",902000))
        assertTrue(dialogue.answer("Why is the finder dim after closing the panel?",903000)!!.contains("independently"))
    }
    @Test fun localSceneSuggestions(){
        assertTrue(Local952.hint(listOf("sky")).contains("horizon"))
        assertTrue(Local952.hint(listOf("person")).contains("eye"))
        assertTrue(Local952.hint(emptyList()).contains("subject"))
    }
}
