package com.sentongoharuna.pulse
import org.junit.Assert.*
import org.junit.Test

class Coach994Test {
    @Test fun oncePerInstall(){
        assertTrue(PicturePolicy994.shouldReset(100,0,true))
        assertFalse(PicturePolicy994.shouldReset(100,100,true))
        assertTrue(PicturePolicy994.shouldReset(120,100,true))
        assertFalse(PicturePolicy994.shouldReset(120,100,false))
    }
    @Test fun manualCaptureFields(){
        for(k in listOf("resolution.MAIN.0.size","resolution.LIVE.1.VIDEO.fps","mode4.MAIN.PHOTO.0.focus","photo.STATUS.high","master3.INTERVIEW","steady6.MAIN.PHOTO.0.gain"))
            assertTrue(k,PicturePolicy994.active(k))
        for(k in listOf("resolution.MAIN.tag.size","resolution.LIVE.remember","mode4.MAIN.PHOTO.0.grid","capture.MAIN.PHOTO.0.iso","glass.theme","media.last","contacts","scene.focus"))
            assertFalse(k,PicturePolicy994.active(k))
    }
    @Test fun leaveAudioAndLayout(){
        assertEquals("1,2,0,0,0,0,8,1,0,1,0,2,0",PicturePolicy994.plan("1,0,3,1,1,1,8,1,0,1,0,2,2"))
    }
    @Test fun preferDetailAndCompatibleCodec(){
        assertTrue(PicturePolicy994.rank(2160,false)>PicturePolicy994.rank(1440,true))
        assertTrue(PicturePolicy994.rank(1080,true)>PicturePolicy994.rank(1080,false))
    }
    @Test fun resetResolutionLimitsOnEveryCamera(){
        for(page in DevelopUgandaCameraPage.entries){
            assertTrue(PicturePolicy994.active("finder.$page.lines"))
            assertTrue(PicturePolicy994.active("studio19.$page.0.on56"))
            assertFalse(PicturePolicy994.active("finder.$page.full"))
            assertFalse(PicturePolicy994.active("studio19.$page.0.on55"))
        }
        assertTrue(PicturePolicy994.active("engine.default.56"))
        assertTrue(PicturePolicy994.report("quality_index"))
        assertFalse(PicturePolicy994.report("audio_source"))
        assertEquals(1440,PicturePolicy994.finderLines)
        assertEquals(2,PicturePolicy994.liveIndex)
    }
    @Test fun resetCinematicLimitsWithoutRemovingPersonalTools(){
        for(key in listOf("previewWidth","power971","mode","manualFormat996","detail995.edge.0","detail995.nr.1"))
            assertTrue(key,PicturePolicy994.cinematic(key))
        for(key in listOf("layout","audio","grade","previewGrid","detail995.notes","stock","mode.preset"))
            assertFalse(key,PicturePolicy994.cinematic(key))
    }
    @Test fun preserveDisabledPlanAndIgnoreUnknownFormats(){
        assertEquals("0,1,0,0,0,0,8,1,0,1,0,2",PicturePolicy994.plan("0,0,3,1,1,1,8,1,0,1,0,2"))
        assertNull(PicturePolicy994.plan("new,format"))
    }
    @Test fun lessons(){
        for(v in listOf("ISO","EV","Time","WB","Focus","Zoom","Lift","Gamma","Stock","Record","Microphone","Bitrate","Wipe","Scopes","Tint")){
            val l=checkNotNull(Lesson994.find("float993.rings.$v",v)){v}
            assertTrue(l.purpose.isNotBlank()&&l.steps.isNotBlank()&&l.result.isNotBlank())
        }
        assertNull(Lesson994.find("","Preview"))
        assertTrue(Lesson994.find("cine94.precision993","ISO 100")!!.steps.contains("Double-tap"))
    }
}
