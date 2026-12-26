package androidx.camera.video

/** Timestamps here are monotonic microseconds, as passed to Encoder.stop.
 * Allow an already queued microphone stream to catch up before the codec's
 * one-second stop timeout starts. Never move the requested stop timestamp.
 */
internal class AudioDrain98(private val timing:DuMicInput.Timing):DuMicInput.Timing by timing{
    @Volatile var cutoff=Long.MAX_VALUE;private set
    private var held=0L
    private var left=0L
    private var expired=false
    @Synchronized fun summary()=if(held==0L)"" else
        "Audio at Stop   ${held/1000} ms behind   ·   ${left/1000} ms at handoff"+if(expired)"   ·   drain timeout" else ""
    private var last=Long.MIN_VALUE
    private var paused=false
    private var pending:(()->Unit)?=null
    private var generation=0L
    @Synchronized fun reset(){
        generation++
        held=0L;left=0L;expired=false
        pending=null;last=Long.MIN_VALUE;paused=false;cutoff=Long.MAX_VALUE
    }
    @Synchronized fun pause(){paused=true}
    @Synchronized fun request(at:Long,stop:()->Unit):Long?{
        if(at<=0||paused||last<=0||at-last<180_000L)return null
        held=at-last
        cutoff=at
        pending=stop
        return ++generation
    }
    @Synchronized fun allow(pts:Long):Boolean{
        last=pts
        if(pending!=null && pts>=cutoff-80_000L)release(generation)
        return pts<=cutoff
    }
    @Synchronized fun release(token:Long){
        if(token!=generation)return
        val f=pending?:return
        left=maxOf(0,cutoff-last);expired=left>80000
        pending=null
        f.invoke()
    }
}
