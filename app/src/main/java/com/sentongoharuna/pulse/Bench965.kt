package com.sentongoharuna.pulse

import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.*

/** Decisions shared between field checks, imported takes and the studio. */
internal object Bench965 {
    fun tagged(matrix:String,primaries:String,curve:String,range:String,verifiedHlg:Boolean):String? {
        if(range !in setOf("pc","tv"))return null
        if(verifiedHlg && matrix=="bt2020nc" && primaries=="bt2020" && curve=="arib-std-b67")
            return "HLG · BT.2020"
        if(matrix=="bt709"&&primaries=="bt709"&&curve=="bt709")return "SDR · BT.709"
        val index=Optics963.incoming(matrix,primaries,curve)
        return if(index>0)Optics963.targets[index].name else null
    }

    fun thermal(level:Int)=listOf("Normal","Light","Warm","Severe","Critical","Emergency","Shutdown")
        .getOrNull(level)?:"Unknown"
    fun economy(auto:Boolean,level:Int,battery:Int)=auto&&(level>=2||battery in 0..20)

    /** Inter-frame spacing in presentation order, independent of nominal file metadata. */
    fun cadence(pts:List<Long>,rate:Double,limited:Boolean):String {
        if(pts.size<3||!rate.isFinite()||rate<=0)return "Choose fixed capture for a timing test"
        val sorted=pts.sorted()
        val period=1e6/rate
        val steps=sorted.zipWithNext{a,b->(b-a).toDouble()}.sorted()
        val p99=steps.map{abs(it-period)}.sorted()[ceil(steps.size*.99).toInt()-1]
        val repeats=steps.count{it==0.0}
        val lost=steps.sumOf{max(0L,(it/period).roundToLong()-1)}
        val span=(sorted.last()-sorted.first())/1e6
        fun ms(value:Double)=CineMath94.text(value/1000,3)
        return "Target "+ms(period)+" ms   ·   P99 error "+ms(p99)+" ms\n"+
            "Longest "+ms(steps.last())+" ms   ·   ~$lost missing   ·   $repeats repeats\n"+
            CineMath94.text(span,2)+" s sampled"+if(limited)" · partial" else ""
    }

    fun verdict(seconds:Double,file:String,sensor:String,fileHz:Double,sensorHz:Double,
                gaps:Int,stalls:Boolean,sync:String,interrupted:Boolean):String {
        if(interrupted||stalls||gaps>0)return "Check interruptions and timing gaps"
        if(file.isBlank())return "Auto fps · choose a fixed capture rate to test"
        if(seconds<29.5)return "Short take · use the 30 s check"
        if(file!="Requested rate measured")return "File · $file"
        if(sensor!="Requested rate measured")return "Camera · "+sensor.ifBlank{"timing unavailable"}
        if(!fileHz.isFinite()||!sensorHz.isFinite()||min(fileHz,sensorHz)<=0)return "Missing timing measurements"
        val drift=abs(fileHz-sensorHz)*seconds
        if(drift>.5)return "Check camera and file rate difference"
        return "Both rates measured · "+CineMath94.text(drift,2)+" frame estimated difference\n"+
            when{
                sync=="Silent"->"Silent · repeat with sound for sync"
                sync.contains("check sync")->"Check audio timing"
                !sync.startsWith("Audio start")->"Audio timing unknown"
                else->"Inspect lip sync during playback"
            }
    }

    fun fingerprint(input:InputStream):ByteArray {
        val hash=MessageDigest.getInstance("SHA-256")
        val buf=ByteArray(128*1024)
        while(true){
            val n=input.read(buf)
            if(n<0)break
            hash.update(buf,0,n)
        }
        return hash.digest()
    }

    fun delta(a:IntArray,b:IntArray):String {
        require(a.size==b.size&&a.isNotEmpty())
        val means=listOf(16,8,0).map{shift->
            a.indices.map{i->abs(((a[i] ushr shift) and 255)-((b[i] ushr shift) and 255))}.average()
        }
        return "Mean absolute difference   /   8-bit RGB\n"+means.mapIndexed{i,v->
            "RGB"[i]+" "+CineMath94.text(v,2)
        }.joinToString("    ")
    }
}
