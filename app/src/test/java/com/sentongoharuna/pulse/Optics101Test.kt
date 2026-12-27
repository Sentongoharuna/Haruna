package com.sentongoharuna.pulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class Optics101Test {
    private val lens=Lens101("0","Main",100,null,4,false,"SDR","1920x1080")
    private val center=Point101(.5f,.5f)
    private fun gray(x:Int)=-16777216+x*65793
    @Test fun preservesNeutralAndLimitsHalos(){
        for(n in 0..255){
            val p=gray(n)
            assertEquals(p,Optics101.pixel(p,p,p,p,p,100,100))
            val e=Optics101.pixel(p,gray(30),gray(40),gray(70),gray(90),100,100) and 255
            assertTrue(e in maxOf(0,n-9)..minOf(n+9,255))
            assertTrue(e<=maxOf(n,90)+2 && e>=minOf(n,30)-2)
        }
    }
    @Test fun moreNoiseControlInShadows(){
        fun delta(n:Int)=n-(Optics101.pixel(gray(n),gray(n-4),gray(n-4),gray(n-4),gray(n-4),60,100) and 255)
        assertTrue(delta(40)>delta(120)&&delta(120)>delta(213))
    }
    @Test fun lensAndLightAffectRecipe(){
        val scene=Scene101(56,70,123,24,0,false,"",lens)
        assertEquals(70,Optics101.strength(scene,70))
        assertTrue(Optics101.strength(scene.copy(lens=lens.copy(iso=1600,digital=true,distance=6f)),70)<40)
        assertNotEquals(Optics101.defaults("Wide"),Optics101.defaults("Front"))
    }
    @Test fun hazeNeedsPersistenceAndResetsOnLensChange(){
        val calc=Inspection101()
        val frame=IntArray(10000){if(it<300)228 else 150}
        fun read(l:Lens101=lens)=calc.read(frame,100,100,center,l,60)
        repeat(4){assertFalse(read().haze)}
        assertTrue(read().haze)
        assertFalse(read(lens.copy(id="5")).haze)
    }
    @Test fun distinguishLowLightFromMotion(){
        val calc=Inspection101()
        fun read(n:Int)=calc.read(IntArray(65536){n},256,256,center,lens,50)
        assertTrue("Low light" in read(20).reason)
        assertTrue("Motion" in read(180).reason)
    }
    @Test fun holdsOcclusionThenReacquires(){
        val follower=Follow101()
        follower.select(center)
        val source=IntArray(132*132){(it*37+it/132*49)%256}
        val moved=IntArray(source.size){if(it<6)0 else source[it-6]}
        assertEquals(center,follower.follow(source,132,132,100))
        assertNull(follower.follow(IntArray(source.size),132,132,300))
        val p=follower.follow(moved,132,132,600)!!
        assertTrue(p.x>center.x)
        assertNull(follower.follow(source,132,132,3100))
        assertNull(follower.point)
    }
    @Test fun predictsShortMotionHoldsSuddenJump(){
        val aim=Aim101()
        assertEquals(center,aim.next(center,500,4))
        assertTrue(aim.next(Point101(.56f,.5f),950,4)!!.x>.56f)
        assertNull(aim.next(Point101(.92f,.5f),1420,4))
        assertNotNull(aim.next(Point101(.92f,.5f),1900,4))
    }
    @Test fun lockedDoesNotDrift(){
        val aim=Aim101()
        assertEquals(center,aim.next(center,100,0))
        assertNull(aim.next(Point101(.55f,.52f),5500,0))
    }
    @Test fun queueConsumesOnce(){
        val q=RecordIntent101()
        q.press(100)
        assertFalse(q.consume(200,true,false))
        assertTrue(q.consume(450,true,true))
        assertFalse(q.consume(460,true,true))
    }
    @Test fun cancellationTimeoutAndLeaving(){
        val q=RecordIntent101()
        q.press(100);q.press(200)
        assertFalse(q.consume(250,true,true))
        q.press(400);assertFalse(q.consume(8400,true,true))
        q.press(8900);assertFalse(q.consume(9000,false,true))
        assertFalse(q.consume(9200,true,true))
    }
}
