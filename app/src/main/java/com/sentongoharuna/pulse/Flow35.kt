package com.sentongoharuna.pulse

/** No file contents or buffers retained. Count at the EncoderCallback boundary,
 * before Recorder selects its keyframe, trims timestamps and writes the file. */
internal class Flow35 {
    private class Track {
        var delivered=0L
        var written=0L
        var first=Long.MIN_VALUE
        var last=Long.MIN_VALUE
        var widest=0L
        var at=0L
        fun add(t:Long){
            if(delivered++==0L)first=t
            else if(t>last && t-last>widest){widest=t-last;at=last-first}
            last=maxOf(t,last)
        }
        fun line(name:String):String{
            if(delivered==0L)return "$name · no encoder callbacks observed"
            val difference=delivered-written
            val report=when{
                difference>0->"$difference before-write omissions"
                difference==0L->"counts match"
                else->"incomplete observation window"
            }
            return "$name   $delivered → $written   ·   $report\nLongest output interval   ${widest/1000} ms at ${at/1000} ms"
        }
    }
    private var video=Track()
    private var timeline104=Sync104()
    private var audio=Track()
    private var rate=0
    private var frames=0L
    private var resets=0
    private var gapNs=0L
    private var nextNs=0L
    @Synchronized fun input(hz:Int,size:Int,firstNs:Long,jumps:Int){
        if(!active)return
        if(frames>0)gapNs=maxOf(gapNs,firstNs-nextNs)
        nextNs=firstNs+size*1_000_000_000L/hz
        rate=hz
        frames+=size
        resets=jumps
    }
    @Volatile var drain98=""
    private var cached=""
    private var at=0L
    @Synchronized fun stats():String{
        val now=System.nanoTime()
        if(active && cached.isNotEmpty() && now-at in 0..240_000_000L)return cached
        at=now
        fun fps(n:Long)=if(video.delivered<2||video.last<=video.first||n<2)"—"
            else java.lang.String.format(java.util.Locale.US,"%.1f",(n-1)*1e6/(video.last-video.first))
        cached="Encoder  ${fps(video.delivered)}    Writer  ${fps(video.written)} fps"
        return cached
    }
    private var active=false
    private var pressureUntil=0L
    @Synchronized fun lagging()=active && video.last<pressureUntil && pressureUntil!=0L
    @Synchronized fun begin(){
        video=Track();audio=Track();timeline104=Sync104();active=true;pressureUntil=0L;cached="";drain98=""
        rate=0;frames=0;resets=0;gapNs=0;nextNs=0
    }
    @Synchronized fun encoded(isVideo:Boolean,ptsUs:Long){
        if(!active)return
        if(isVideo && video.delivered>0 &&
            (ptsUs-video.last>125000L || (audio.delivered>0 && ptsUs-audio.last>140000L)))
            pressureUntil=ptsUs+2_000_000L
        (if(isVideo)video else audio).add(ptsUs)
    }
    @Synchronized fun write(isVideo:Boolean,time:Long?=null){
        if(active&&time!=null)timeline104.sample(isVideo,time)
        if(active)(if(isVideo)video else audio).written++
    }
    @Synchronized fun finish():String{
        active=false
        return buildString{
            if(video.written>0)appendLine(timeline104.report(audio.delivered>0))
            appendLine("Encoder → writer   ·   samples")
            append(video.line("Video"))
            if(audio.delivered>0||audio.written>0){
                append("\n"+audio.line("Audio"))
                if(video.delivered>0&&audio.delivered>0)
                    append("\nEncoder audio minus video   ${(audio.first-video.first)/1000} ms start   ·   ${(audio.last-video.last)/1000} ms end")
            }
            if(drain98.isNotEmpty())append("\n"+drain98)
            if(frames>0)append("\nMic   $rate Hz   ·   $frames frames   ·   $resets clock resets   ·   longest gap ${gapNs/1000000} ms")
            append("\nStart trimming and limits may omit samples. Check saved track timing separately.")
        }
    }
}
