package androidx.camera.video

/** Timestamps here are monotonic microseconds, as passed to Encoder.stop.
 * Allow an already queued microphone stream to catch up before the codec's
 * one-second stop timeout starts. Never move the requested stop timestamp.
 */
internal class AudioDrain98(private val timing:DuMicInput.Timing):DuMicInput.Timing by timing{
    @Volatile var cutoff=Long.MAX_VALUE;private set
    private var last=Long.MIN_VALUE
    private var paused=false
    private var pending:(()->Unit)?=null
    private var generation=0L
    @Synchronized fun reset(){
        generation++
        pending=null;last=Long.MIN_VALUE;paused=false;cutoff=Long.MAX_VALUE
    }
    @Synchronized fun pause(){paused=true}
    @Synchronized fun request(at:Long,stop:()->Unit):Long?{
        if(at<=0||paused||last<=0||at-last !in 180_000L..4_000_000L)return null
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
        val f=pending
        pending=null
        f?.invoke()
    }
}
