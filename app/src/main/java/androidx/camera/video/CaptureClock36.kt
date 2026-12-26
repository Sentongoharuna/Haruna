package androidx.camera.video

import androidx.camera.video.internal.audio.AudioSettings
import androidx.camera.video.internal.audio.AudioStream
import java.nio.ByteBuffer

/**
 * PCM timestamps mark the first sample, not the time read() returned.
 * Stay on the sample clock through scheduler jitter. After a real interruption,
 * keep the hole in the timeline instead of putting new speech in the past.
 */
internal class CaptureClock36(private val rate:Int) {
    private var next=Long.MIN_VALUE
    private var remainder=0L
    private var staleSince=0L
    private var stale=0
    // No HAL position on some external devices. A two-second lower
    // envelope rejects read jitter while measuring sustained clock error.
    private var minimum=Long.MAX_VALUE
    private var period=0L
    private var slew=0L
    var jumps=0
        private set
    fun reset(){
        next=Long.MIN_VALUE
        remainder=0L
        stale=0
        jumps=0;minimum=Long.MAX_VALUE;period=0;slew=0
    }
    fun packet(frames:Int,sourceNs:Long,nowNs:Long):Long{
        require(frames>0)
        val ticks=frames*1_000_000_000L+remainder
        val duration=ticks/rate
        remainder=ticks%rate
        val latest=nowNs-duration
        // Reject future timestamps and expired HAL frame positions. CameraX
        // can fall back to read-completion time when the HAL clock is absent.
        val valid=sourceNs>0 && sourceNs in (latest-150_000_000L)..nowNs
        val candidate=if(valid)minOf(sourceNs,latest) else latest
        if(next==Long.MIN_VALUE)next=candidate
        val behind=latest-next
        // Buffered packets can arrive back-to-back after a single slow read.
        // Require elapsed capture time as well as multiple late packets.
        if(stale==0)staleSince=nowNs
        stale=if(behind>180_000_000L)stale+1 else 0
        if(stale>=3 && nowNs-staleSince>=duration*2 && candidate-next>120_000_000L){
            next=candidate
            stale=0
            jumps++;minimum=Long.MAX_VALUE;period=0;slew=0
        } else if(valid && sourceNs<latest && kotlin.math.abs(candidate-next)<60_000_000L){
            // Track small hardware oscillator differences, capped at 0.1%.
            val bound=duration/1000
            next+=((candidate-next)/32).coerceIn(-bound,bound)
        }
        if(!valid || sourceNs>=latest){
            minimum=minOf(minimum,behind)
            period+=duration
            if(period>=2_000_000_000L){
                slew=if(kotlin.math.abs(minimum)<60_000_000L)minimum.coerceIn(-1_000_000L,1_000_000L) else 0L
                minimum=Long.MAX_VALUE;period=0
            }
            next+=duration*slew/2_000_000_000L
        }else{minimum=Long.MAX_VALUE;period=0;slew=0}
        val first=next
        next+=duration
        return first
    }
}

/** One clock per source. CameraX still owns read scheduling, pause, mute and stop. */
@Suppress("RestrictedApi")
internal class TimedStream36(
    private val input:AudioStream,
    settings:AudioSettings,
    private val observe:DuMicInput.Timing
):AudioStream by input {
    private val rate=settings.captureSampleRate
    private val stride=settings.bytesPerFrame
    private val clock=CaptureClock36(rate)
    private val drain=observe as? AudioDrain98
    private var halted=false
    override fun stop(){if(!halted)input.stop()}
    private val limit=minOf(1024,rate/25)*stride
    override fun start(){
        if(drain!=null && drain.cutoff!=Long.MAX_VALUE)drain.reset()
        clock.reset();halted=false
        input.start()
    }
    override fun read(byteBuffer:ByteBuffer):AudioStream.PacketInfo{
        // AudioRecord reads up to buffer capacity even with a shorter limit.
        val target=byteBuffer.slice()
        target.limit(minOf(target.remaining(),limit))
        val cut=drain?.cutoff?:Long.MAX_VALUE
        if(cut!=Long.MAX_VALUE){
            // Already captured audio is in CameraX's BufferedAudioStream. Stop
            // the microphone on its own reader thread. Out-of-range silence
            // signals the time boundary to the codec. The callback also rejects
            // every packet beyond the operator's stop point.
            if(!halted){input.stop();halted=true}
            val size=target.remaining()/stride*stride
            val duration=size.toLong()/stride*1_000_000_000L/rate
            java.util.concurrent.locks.LockSupport.parkNanos(duration)
            repeat(size){target.put(0.toByte())}
            byteBuffer.limit(byteBuffer.position()+size)
            return AudioStream.PacketInfo.of(size,maxOf((cut+1)*1000L,System.nanoTime()-duration))
        }
        val packet=input.read(target.slice())
        val now=System.nanoTime()
        val bytes=packet.sizeInBytes
        byteBuffer.limit(byteBuffer.position()+maxOf(0,bytes))
        if(bytes<=0)return packet
        val frames=bytes/stride
        val stamp=clock.packet(frames,packet.timestampNs,now)
        observe.read(rate,frames,stamp,clock.jumps)
        return AudioStream.PacketInfo.of(bytes,stamp)
    }
}
