package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Media92Test {
    @Test fun opusOnly(){
        val raw="v=0\r\nm=audio 9 UDP 111\r\na=rtpmap:111 opus/48000/2\r\na=fmtp:111 minptime=10;useinbandfec=0\r\nm=video 9 UDP 99\r\na=fmtp:99 x=1\r\n"
        val tuned=Media92.opus(raw)
        assertEquals(raw.replace("fec=0","fec=1"),tuned)
        assertEquals(tuned,Media92.opus(tuned))
        assertEquals("m=audio 9 UDP 0\n",Media92.opus("m=audio 9 UDP 0\n"))
    }
    @Test fun opusMissingLine(){
        val raw="m=audio 9 UDP 111\na=rtpmap:111 OPUS/48000/2\n"
        assertTrue(Media92.opus(raw).contains("a=fmtp:111 minptime=10;useinbandfec=1\n"))
    }
    @Test fun preferHardware(){
        assertTrue(Media92.score("VP9",setOf("VP9"))<Media92.score("h264",setOf("VP9")))
        assertTrue(Media92.score("rtx",emptySet())>Media92.score("vp8",emptySet()))
    }
    @Test fun shadowMotion(){
        assertEquals(31,Media92.blend(30,34))
        assertEquals(15,Media92.blend(15,60))
        assertEquals(222,Media92.blend(222,225))
    }
}
