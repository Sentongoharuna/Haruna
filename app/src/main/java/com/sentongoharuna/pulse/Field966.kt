package com.sentongoharuna.pulse

import org.json.JSONObject
import java.io.File
import java.io.InputStream
import kotlin.math.*

/** A camera exposure period and a file timestamp are independent observations. */
internal object Field966 {
    const val declared="Samsung Log · BT.2020 · declared"

    fun conflict(pixel:String,space:String,primaries:String,transfer:String,range:String):String?=when{
        transfer=="arib-std-b67"->"HLG signal · use the HLG conversion"
        transfer=="smpte2084"->"PQ signal · requires a PQ workflow"
        transfer !in listOf("","unknown","unspecified")->"Declared transfer $transfer · verify the ungraded original"
        pixel !in setOf("yuv420p10le","yuv422p10le","yuv444p10le")->"Expected 10-bit YUV · received $pixel"
        space!="bt2020nc"||primaries!="bt2020"->"BT.2020 matrix and primaries required"
        range !in listOf("pc","tv")->"Missing range · review Input manually"
        else->null
    }

    fun conflict(s:JSONObject)=conflict(s.optString("pix_fmt"),s.optString("color_space"),
        s.optString("color_primaries"),s.optString("color_transfer"),s.optString("color_range"))

    fun importCube(source:InputStream,target:File):Int {
        target.outputStream().use{file->
            val buf=ByteArray(65536)
            var bytes=0
            while(true){
                val n=source.read(buf)
                if(n<0)break
                bytes+=n
                require(bytes<=24_000_000){"File exceeds 24 MB"}
                file.write(buf,0,n)
            }
        }
        return Render943.checkedInput(target,"Samsung Log 2020")
    }

    fun estimate(seconds:Int,short:Int,mbps:Int,rate:Int):Long{
        val base=if(short>=2160)85 else if(short>=1080)35 else 18
        val bits=if(mbps>0)mbps.toDouble() else base*max(1.0,rate/30.0)
        return (bits*125000*seconds*1.20).toLong()+300_000_000L
    }

    fun window(times:List<Long>,seconds:Int):Double {
        if(times.size<2)return 0.0
        val elapsed=times.last()-times.first()
        if(elapsed<(seconds-.65)*1e6)return 0.0
        return times.lastIndex*1e6/elapsed
    }

    /** Endpoints can hide an unstable middle. Measure all overlapping two-second
     * intervals. Samples arrive out of order when the encoder uses B-frames. */
    fun worst(times:List<Long>,target:Double):Double {
        if(!target.isFinite()||target<=0)return -1.0
        val n=(target*2).roundToInt().coerceAtLeast(1)
        if(times.size<=n)return -1.0
        val sorted=times.sorted()
        var maxError=0.0
        for(i in n..sorted.lastIndex){
            val span=sorted[i]-sorted[i-n]
            if(span<=0)return -1.0
            maxError=maxOf(maxError,abs(n*1e6/span-target))
        }
        return maxError
    }

    fun judge(goal:Double,seconds:Int,fileHz:Double,sensorHz:Double,periodHz:Double,
              worst:Double,clean:Boolean,complete:Boolean,hot:Boolean):String=when{
        goal<=0||!goal.isFinite()->"Auto · baseline only"
        !complete->"Incomplete · repeat the full check"
        hot->"Thermal limit · cool before repeating"
        !clean->"Review gaps, rounding or capture changes"
        listOf(fileHz,sensorHz,periodHz).any{!it.isFinite()||it<=0}->"Missing sensor or file evidence"
        listOf(fileHz,sensorHz,periodHz).any{abs(it-goal)>goal*.00045}->"Requested rate differs from measurements"
        worst<0||!worst.isFinite()||worst>goal*.003->"Unstable two-second window"
        abs(fileHz-sensorHz)*seconds>.5->"Camera and file rate drift"
        else->"Rate measured for this take"
    }

    fun assess(j:JSONObject){
        if(!j.optBoolean("test965"))return
        val seconds=j.optInt("limitSeconds")
        val goal=j.optDouble("fractionalFps",j.optInt("fps").toDouble())
        val complete=j.optString("stopReason")=="Duration limit"&&seconds in listOf(30,120)&&
            abs(j.optDouble("durationSec",0.0)-seconds)<=.65&&j.optInt("finalizeError",-1)==0
        val clean=listOf("sensorStatus","cadenceStatus").all{j.optString(it)=="Requested rate measured"}&&
            !j.optBoolean("lensChanged")&&!j.optBoolean("stalled")&&!j.optBoolean("timingWarning")&&
            j.optInt("gaps")==0&&j.optInt("fileGaps")==0&&j.optInt("repeatedTimestamps")==0&&
            j.optString("fileCodec")==j.optString("codec")&&
            (j.optInt("shortEdge")==0||min(j.optInt("fileWidth"),j.optInt("fileHeight"))==j.optInt("shortEdge"))&&
            (j.optString("profile")!="HLG10"||j.optBoolean("verifiedHlg"))
        val w=listOf(j.optDouble("sensorWindow966",-1.0),j.optDouble("fileWindow966",-1.0))
        val worst=if(w.min()<0)-1.0 else w.max()
        j.put("verdict966",judge(goal,seconds,j.optDouble("fullFile966",0.0),j.optDouble("fullCamera966",0.0),
            j.optDouble("periodHz966",0.0),worst,clean,complete,j.optInt("heatPeak")>=3))
    }

    // Explicit allow-list. Exclude the filename, device ID, build number and source URI.
    fun share(j:JSONObject):String {
        val out=JSONObject().put("schema","DU.Camera96.6.Timing")
        for(key in listOf("lens","profile","codec","shortEdge","fps","fractionalFps","limitSeconds","durationSec",
            "heatAtStart","heatAtEnd","heatPeak","batteryStart","batteryEnd","fileWidth","fileHeight","fileCodec",
            "timestamps","sensorSamples","fileFps","sensorFps","fileGaps","gaps","repeatedTimestamps","irregularSteps",
            "sensorStatus","cadenceStatus","fullFile966","fullCamera966","periodHz966","periodSamples966",
            "sensorWindow966","fileWindow966","sync965","fileAudio","lensChanged","stalled","finalizeError",
            "stopReason","verdict966","check965"))if(j.has(key))out.put(key,j.get(key))
        return out.toString(2)
    }
}
