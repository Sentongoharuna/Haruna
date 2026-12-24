package com.sentongoharuna.pulse

import kotlin.math.*

/** Deterministic coaching decisions. Only measurements and fixed labels enter the report. */
internal object Rules951 {
    val jobs=listOf("General","Interview","Film","Live","Call","Delivery")
    val extra=listOf(
        listOf("Confirm the camera and subject","Check framing","Mark a reference","Play a sample","Verify a copy","Save your setup"),
        listOf("Fit the guest microphone and check consent","Lock eye focus and verify dialogue","Match the guest eyeline to the reverse shot","Listen for room tone under speech","Check speech sync and captions","Verify separate inputs if available"),
        listOf("Confirm the source transfer and frame rate","Protect bright detail and slate the scene","Log shot size and lens for the next angle","Review the parade and timing gaps","Check a graded sample in the target gamut","Verify the input transform"),
        listOf("Check upload speed and backup power","Run a private stream test","Confirm the next live source","Check the return feed","Confirm the archive plays","Check encoder load"),
        listOf("Check incoming permissions and audio route","Verify the outgoing camera","Agree a voice fallback","Review delay and packet loss","Confirm the recipient before sharing","Run a locked-screen test"),
        listOf("Verify storage for both master and export","Confirm the source orientation","Agree a delivery format","Play the exported file","Verify receipt before deleting anything","Compare file details"))
    fun runtime(storage:Long?,battery:Int?):String{
        if(storage==null || battery==null)return "Combined time pending a measured bitrate and battery trend"
        val mins=min(storage,battery.toLong())
        return "Plan for ~$mins min • "+if(storage<=battery)"storage limited" else "battery limited"
    }
    fun load(short:Int,fps:Int,hdr:Boolean,look:Boolean,blur:Int):String{
        val reasons=listOfNotNull(if(short>=2160)"4K capture" else null,if(fps>30)"high frame rate" else null,
            if(hdr)"10-bit HDR" else null,if(look)"preview grade" else null,if(blur>0)"blur" else null)
        return if(reasons.isEmpty())"No major optional load detected in reported settings"
        else "Likely power load • "+reasons.joinToString()+". Pause optional effects or reduce capture load between takes."
    }
    fun heat(now:Int?,before:Int?,elapsed:Long,status:Int?):String?{
        if(now==null||before==null||elapsed !in 60000..600000||status==null||status>=3)return null
        val rise=(now-before)*6000.0/elapsed
        if(now<350||rise<.35)return null
        return "Battery rising ~"+String.format(java.util.Locale.ROOT,"%.1f",rise)+" °C/min. Heat risk may increase. Pause effects before a long take."
    }
    fun cast(r:Double,g:Double,b:Double):String?{
        if(minOf(r,g,b)<22||maxOf(r,g,b)>238||maxOf(r,g,b)-minOf(r,g,b)<17)return null
        val correction=when{
            g-(r+b)*.5>12->"green • shift tint toward magenta"
            (r+b)*.5-g>12->"magenta • shift tint toward green"
            r>b->"warm • lower Kelvin slightly"
            else->"cool • raise Kelvin slightly"
        }
        return "Centre appears $correction if the subject should be neutral. Check with a grey card to exclude coloured objects."
    }
    fun head(top:Float):String?=when{
        top<.05f->"Face box starts near the top. Tilt up slightly to add headroom."
        top>.31f->"Large space above the face. Tilt down slightly if it is unintended."
        else->null
    }
    fun grade(grey:Double,clip:Double,spread:Double,contrast:Double,near:Double,portrait:Boolean):String{
        val look=when{grey<22->"Night";portrait->"Portrait";clip>1||spread>60->"Natural";contrast<42->"Cinema";else->"Documentary"}
        val light=when{
            clip>1->"Channel clipping risk. Reduce exposure or highlights and check the original for texture."
            near>2->"Bright tones below clipping may retain detail. Pull highlights down and check the parade."
            grey<22->"Lift shadows slightly and check noise."
            else->"Check midtones against a neutral reference."
        }
        val c=if(contrast<42)"Try +5 contrast" else if(contrast>78)"Try −5 contrast" else "Keep contrast neutral"
        val s=if(spread>60)"try −5 saturation" else if(spread<10)"check for an intentional neutral look before adding saturation" else "keep saturation neutral"
        return "Preview $look at 25% on an SDR image. $light $c and $s. Compare with bypass."
    }
    fun export(dest:Int,short:Int,hdr:Boolean,fast:Boolean):String{
        val high=short>=2160&&dest==2
        val keep=hdr&&dest==2
        val res=when{short in 1..719->"Source size";short in 720..1079->"720p";high->"2160p";else->"1080p"}
        val rate=when{high->if(fast)"55–80" else "35–50";short in 1..1079->"3–5";dest==0->"5–8";fast->"15–20";else->"8–12"}
        val output=if(keep)"HEVC Main10 • BT.2020 HLG" else "AVC • Rec.709 SDR"
        return "$res • $output • $rate Mbps. Match source fps. "+if(hdr&&!keep)"Tone-map HDR to SDR once and verify the output." else "Avoid upscaling. Test playback on the receiving device."
    }
    fun sound(n:Int,peaks:Int,quiet:Int,background:Int):String{
        if(n<4)return "Insufficient audio readings"
        return buildList{
            if(peaks>0)add("$peaks near-full-scale readings • check distortion")
            if(quiet*5>=n*4)add("Mostly very quiet • check input")
            if(n>=12&&background*5>=n*4)add("Persistent low-level sound • check room noise in a silent passage")
        }.ifEmpty{listOf("No sustained level warning in $n samples")}.joinToString(" / ")
    }
    fun transfer(error:Throwable):String=when(error){
        is java.net.UnknownHostException->"Host lookup failed. Check DNS and internet access."
        is java.net.SocketTimeoutException->"Transfer timed out. Move to a stronger connection and resume."
        is java.net.ConnectException->"Server connection failed. Check service availability before retrying."
        is java.io.FileNotFoundException,is SecurityException->"File unavailable. Re-select the original and check access."
        is java.io.IOException->if(error.message.orEmpty().contains("ENOSPC"))"Free storage before resuming." else "I/O interrupted. Check storage and connection, then resume."
        else->"Transfer interrupted. Check sign-in and file availability."
    }
    fun taskKey(job:Int,stage:Int,index:Int)=if(job==0)"check/$stage/$index" else "job/$job/$stage/$index"
    fun explain(step:String,depth:Int,subject:String):String{
        if(depth==0){
            val glossary=linkedMapOf("ISO" to "camera sensitivity","HLG" to "an HDR video transfer","fps" to "frames per second",
                "LUT" to "a colour lookup table","jitter" to "variation in packet arrival time","latency" to "delay",
                "clipping" to "lost detail or distorted audio at the limit","shutter" to "the exposure time of each frame",
                "exposure" to "how much light the camera records","white balance" to "how the camera renders neutral colours")
            val definition=glossary.entries.firstOrNull{step.contains(it.key,true)}
            return step.replace(". ",".\n")+(definition?.let{"\n"+it.key+" means "+it.value+"."}?:"")
        }
        if(depth!=2)return step
        return step+"\n"+when{
            Regex("frame|shutter|motion",RegexOption.IGNORE_CASE).containsMatchIn(subject)->"For a 180° shutter use 1/(2 × fps). Verify actual timestamps and mains flicker."
            Regex("call|packet|network",RegexOption.IGNORE_CASE).containsMatchIn(subject)->"Compare RTT, jitter and packet loss over several samples before switching paths."
            Regex("audio|sound|microphone",RegexOption.IGNORE_CASE).containsMatchIn(subject)->"Leave peak headroom below 0 dBFS. Compare quiet and speech RMS at a fixed gain."
            Regex("grade|colour|light|shade|exposure",RegexOption.IGNORE_CASE).containsMatchIn(subject)->"Check the transfer, gamut, channel parade and clipping before and after the transform."
            else->"Verify the result against a saved reference before applying it to the full production."
        }
    }
}

internal class Levels951 {
    private var n=0;private var peaks=0;private var quiet=0;private var floor=0
    fun feed(value:Double){
        if(!value.isFinite()||value !in 0.0..1.0)return
        n++;if(value>.94)peaks++;if(value<.008)quiet++;if(value in 0.016..0.09)floor++
    }
    fun summary()=Rules951.sound(n,peaks,quiet,floor)
}
