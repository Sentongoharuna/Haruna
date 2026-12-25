package com.sentongoharuna.pulse

import kotlin.math.*

/** Local turn state. Keep numeric constraints within the open dialogue only. */
internal class Dialogue33 {
    var fps=0;private set
    private var angle=180
    private var mains=0
    private var seconds=0
    private var mbps=0
    private var prior=""

    private var shooting=""
    var reset=false;private set
    fun understand(input:String,genre:Int,priorTopic:String):String{
        val q=input.lowercase().trim()
        reset=q in listOf("reset","start over","new shoot","clear")
        if(reset){
            fps=0;angle=180;mains=0;seconds=0;mbps=0;prior="";shooting=""
            return "setup"
        }
        fun number(unit:String)=Regex("""(?<![\d.])(\d{1,4})\s*(?:$unit)(?![a-z])""").find(q)?.groupValues?.get(1)?.toIntOrNull()
        fun has(pattern:String)=Regex(pattern).containsMatchIn(q)
        val rate=number("fps|frames per second|p")?:if(priorTopic=="exposure")Regex("""(?:at|to|try|instead)\s+(\d{2,3})\b""").find(q)?.groupValues?.get(1)?.toInt() else null
        val degrees=number("degrees?|°")
        val hz=number("hz|hertz")
        val time=number("minutes?|mins?")?.times(60)?:number("seconds?|secs?")
        val bandwidth=number("mbps|mb/s|megabits?")
        if(rate!=null&&rate in 1..480)fps=rate
        if(degrees!=null&&degrees in 1..360)angle=degrees
        if(hz==50||hz==60)mains=hz
        if(time!=null&&time>0)seconds=time
        if(bandwidth!=null&&bandwidth in 1..1000)mbps=bandwidth
        if(has("outdoor|outside|windy"))shooting="outdoors"
        if(has("indoor|inside|indoors"))shooting="indoors"
        return when{
            has("fail|won.t|stuck|problem|error|trouble|black screen|can.t record|stop(ped|s) recording")->"trouble"
            has("compare|better take|best take|previous one")->"compare"
            has("export|deliver|file size|how much space|share|codec|bitrate")||bandwidth!=null||time!=null&&priorTopic=="delivery"->"delivery"
            has("colour|color|lut|grad|curve|look|saturat|contrast|skin tone")->"grade"
            has("light|exposure|iso|dark|shutter|bright|flicker|motion blur")||rate!=null||degrees!=null||hz!=null->"exposure"
            has("sound|mic|audio|voice|hear|noisy room|wind noise|volume|echo|quiet|louder|clipp")->"sound"
            has("focus|fram|position|headroom|horizon|compos|blurry|eyes")->"frame"
            has("last|take|result|clip|review|how did it go")->"result"
            has("next|stage|plan|shot|what now|where am i|what.s left")->"stage"
            genre>=0||has("setup|set up")->"setup"
            has("why|again|repeat|instead|that|same|another|then|outdoor|indoor|outside|inside|windy|more|also|explain|how about|what if|change|quieter")||q.isBlank()->priorTopic
            else->"clarify"
        }
    }
    fun compose(text:String,topic:String,base:String,liveFps:Int):String{
        if(topic=="clarify")return "Which part should we check? Try “Why is it dark?”, “Compare my takes” or “How much space for 5 minutes at 12 Mbps?”"
        val q=text.lowercase().trim()
        if(q in listOf("repeat","again","say that again")&&prior.isNotBlank())return prior
        val why=q.startsWith("why")||q.startsWith("explain")
        val rate=fps.takeIf{it>0}?:liveFps.takeIf{it>0}
        val reply=when(topic){
            "exposure"->if(rate!=null){
                val denominator=max(1,(rate*360.0/angle).roundToInt())
                val sync=mains*2
                val hint=if(mains>0 && sync%denominator!=0){
                    if(rate<=sync)" Test 1/$sync under $mains Hz lighting and check for bands." else " Test a flicker-free light at this speed."
                }else ""
                "For $rate fps at $angle°, try 1/$denominator s.$hint "+
                    (if(why)"Shutter time is angle divided by 360 and the frame rate. A shorter exposure reduces motion blur and needs more light. " else "")+"\n"+base
            }else base+"\nTell me the capture rate, for example 25 fps at 180°."
            "sound"->base+when{
                shooting=="outdoors"->"\nUse a windscreen. Compare an 80 Hz cut with the dry recording."
                shooting=="indoors"->"\nMove close to the speaker and away from hard walls. Record a quiet room sample."
                why->"\nLeave headroom because louder syllables can exceed the test peak. Check both channels in Sound."
                else->""
            }
            "delivery"->if(seconds>0 && mbps>0){
                val size=ceil(seconds*(mbps+.192)/8).toLong()
                "About $size MB for $seconds seconds at $mbps Mbps including an assumed 192 kbps audio track. Allow extra room for the temporary copy.\n$base"
            }else base+"\nGive me "+(if(seconds==0)"the duration in minutes" else "")+(if(seconds==0&&mbps==0)" and " else "")+(if(mbps==0)"the bitrate in Mbps" else "")+"."
            "frame"->base+if(why)"\nSpacing ahead of the eyes gives the subject room to look or move." else ""
            "grade"->base+if(why)"\nChange one point at a time and compare at equal brightness to avoid mistaking contrast for detail." else ""
            else->base
        }
        if(text.isNotBlank()){prior=reply}
        return reply
    }
}
