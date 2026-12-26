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
    private var audio=Track()
    private var active=false
    @Synchronized fun begin(){
        video=Track();audio=Track();active=true
    }
    @Synchronized fun encoded(isVideo:Boolean,ptsUs:Long){
        if(active)(if(isVideo)video else audio).add(ptsUs)
    }
    @Synchronized fun write(isVideo:Boolean){
        if(active)(if(isVideo)video else audio).written++
    }
    @Synchronized fun finish():String{
        active=false
        return buildString{
            appendLine("Encoder → writer   ·   samples")
            append(video.line("Video"))
            if(audio.delivered>0||audio.written>0){
                append("\n"+audio.line("Audio"))
                if(video.delivered>0&&audio.delivered>0)
                    append("\nEncoder audio minus video   ${(audio.first-video.first)/1000} ms start   ·   ${(audio.last-video.last)/1000} ms end")
            }
            append("\nStart trimming and limits may omit samples. Check saved track timing separately.")
        }
    }
}
