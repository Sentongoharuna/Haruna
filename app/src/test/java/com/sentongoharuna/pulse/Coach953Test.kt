package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test

class Coach953Test{
    @Test fun operationMustFinishInSameSession(){
        val t=Progress953.Ticket(Progress953.Event.Lens,1,10)
        assertTrue(Progress953.eligible(t,1,10,true,true))
        assertFalse(Progress953.eligible(t,1,10,true,false))
        assertFalse(Progress953.eligible(t,2,10,true,true))
        assertFalse(Progress953.eligible(t,1,11,true,true))
        assertFalse(Progress953.eligible(t,1,10,false,true))
        assertEquals(5,Progress953.Event.entries.map{it.stage to it.step}.distinct().size)
    }
    @Test fun intentUsesOnlyAllowedActions(){
        Progress953.clear()
        Progress953.record("record",1);Progress953.record("phone number",2);Progress953.record("input",3)
        assertTrue(Progress953.hint(4)!!.contains("colour"))
        assertNull(Progress953.hint(610000))
    }
    @Test fun monitorTracksSmallMotionAndResets(){
        val tracker=Patch953()
        val point=.5f to .5f
        fun tick(x:Int,t:Long)=tracker.track(100,100,point,t){i,j->if(i in x-4..x+4 && j in 46..54)220 else 24}
        tick(50,10)
        assertEquals(.58f,tick(58,410)!!.first,.02f)
        tick(97,830);tick(97,1240)
        assertTrue(tracker.message!!.contains("uncertain"))
        tracker.track(100,100,null,1750){_,_->0}
        assertNull(tracker.message)
    }
    @Test fun weakFromStart(){
        val tr=Patch953();val p=.5f to .5f
        repeat(3){tr.track(100,100,p,it*400L){_,_->125}}
        assertTrue(tr.message!!.contains("edge"))
    }
    @Test fun highlightsLocateSourceDetail(){
        val data=FloatArray(81);data[0]=1f;data[80]=.94f
        val frame=Frame942(IntArray(81),9,9,"source",data)
        val s=Highlights953.zones(frame)
        assertTrue(s.contains("upper left")&&s.contains("lower right"))
        assertEquals(0xffff4145.toInt(),Highlights953.compare(frame,true).pixels[0])
        assertEquals(0,frame.pixels[0])
    }
    @Test fun compareMeasuredLevels(){
        assertTrue(Room953.change(-42.0,-37f).contains("lower"))
        assertTrue(Room953.change(-38.0,-44f).contains("louder"))
        assertTrue(Room953.change(-42.0,null).contains("First"))
        assertTrue(Room953.pattern(20,20,16,1,.05,3.2).contains("wind"))
        assertTrue(Room953.pattern(20,20,0,1,.4,1.0).contains("hiss"))
        assertTrue(Room953.pattern(20,9,0,4,.3,4.0).contains("Speech"))
    }
    @Test fun languagesAndExpiry(){
        val d=Dialogue953()
        val s=d.reply("shutter at 25 fps in low light","en-US",1)!!
        assertTrue(s.contains("1/50")&&s.contains("ISO"))
        assertTrue(d.reply("And 60?","en-US",2)!!.contains("1/120"))
        assertTrue(d.reply("kasi 25 fps","sw-KE",3)!!.contains("mwanga"))
        assertTrue(d.reply("ate 30","lg-UG",4)!!.contains("1/60"))
        assertEquals("",d.summary(610000))
    }
    @Test fun safetyAndHotConditions(){
        assertTrue(Dialogue953().reply("phone too hot","en-US",6)!!.contains("cool"))
        assertTrue(Dialogue953().reply("phone too hot","en-US",6)!!.contains("keeps recording"))
        assertNull(Dialogue953().reply("unknown subject","en-US",6))
    }
}
