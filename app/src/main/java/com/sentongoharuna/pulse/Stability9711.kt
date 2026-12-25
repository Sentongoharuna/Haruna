package com.sentongoharuna.pulse

import android.content.Context
import android.os.*
import java.util.PriorityQueue
import kotlin.math.*
import org.json.JSONObject

/** Read PTS in presentation order. Never silently certify a truncated or
 * excessively reordered stream. Bound memory independently of take duration. */
internal class Timeline9711(val hz:Double){
    private val queue=PriorityQueue<Long>()
    private val window=LongArray((hz*2).roundToInt().coerceIn(2,480))
    private var first=0L
    private var last=0L
    var count=0; private set
    var omitted=0L; private set
    var gaps=0; private set
    var repeats=0; private set
    var uneven=0; private set
    var worst=0.0; private set
    var drift=0.0; private set
    var sorted=true; private set
    val elapsed get()=(last-first)/1e6
    val measured get()=if(elapsed>0)(count-1)/elapsed else 0.0
    fun add(pts:Long){
        queue.add(pts)
        if(queue.size>32)consume(queue.remove())
    }
    fun finish(){while(queue.isNotEmpty())consume(queue.remove())}
    private fun consume(t:Long){
        if(count==0)first=t else{
            if(last>t)sorted=false
            if(t==last)repeats++
            if(hz>0){
                val frames=(t-last)*hz/1e6
                if(frames>1.5){gaps++;omitted+=max(0L,frames.roundToLong()-1)}
                if(abs(frames-1)>.12)uneven++
                drift=max(drift,abs((t-first)*hz/1e6-count))
                if(count>=window.size){
                    val d=t-window[count%window.size]
                    worst=max(worst,if(d>0)abs(window.size*1e6/d-hz) else hz)
                }
            }
        }
        window[count%window.size]=t
        last=t;count++
    }
    fun clean(seconds:Int)=hz>0&&sorted&&abs(elapsed-seconds)<=.65&&repeats==0&&uneven==0&&
        abs(measured-hz)<=hz*.00045&&worst<=hz*.003&&drift<=max(1.0,count*.00045)
}

/** Common preflight for the normal, cinematic and direct paths. */
internal object Stability9711{
    fun callConflict()=if(IslandAppCallState.current84()?.active()==true)"Finish the call first" else null
    fun blocked(ctx:Context):String?=when{
        Build.VERSION.SDK_INT>=29&&ctx.getSystemService(PowerManager::class.java).currentThermalStatus>=3->
            "Let the phone cool before recording"
        else->callConflict()
    }
    fun planned(seconds:Int,mbps:Int)=Engine971.guard(mbps*1000000L)+(seconds*mbps.toLong()*150000L)
    fun rate(bps:Long,recent:Long)=max(bps,(recent*1.15).toLong())
    fun trend(start:Float,end:Float,seconds:Long):Int?{
        if(!start.isFinite()||!end.isFinite()||seconds<20||end-start<.04f||end>=1f)return null
        return ((1-end)*seconds/(end-start)).roundToInt().takeIf{it in 1..600}
    }
    fun grade(seconds:Int)=when{
        seconds>=3600->"60 min"
        seconds>=1800->"30 min"
        seconds>=120->"2 min"
        else->"30 s screen"
    }
    fun match(j:JSONObject)=j.optString("build971")==Build.FINGERPRINT&&j.optBoolean("test965")&&
        j.optInt("fps")>0&&j.optString("verdict966")=="Rate measured for this take"&&
        j.optString("result")=="File inspected"&&Engine971.matches(j)&&
        j.optString("stopReason")=="Duration limit"&&j.optInt("finalizeError",-1)==0&&
        (!j.optBoolean("audio")||j.optString("sync965").let{it.startsWith("Audio start")&&!it.contains("check sync")})&&
        (!j.has("lensLock")||j.optString("lensLock")==j.optString("physical"))&&
        !j.optBoolean("lensChanged")&&!j.optBoolean("lensUnknown9711")
    fun record(ctx:Context,j:JSONObject){
        if(j.has("recoveryOf")||!j.optBoolean("test965")||j.optString("build971")!=Build.FINGERPRINT)return
        val key=listOf("created","lens","physical","lensLock","fileWidth","fileHeight","profile","codec","fps","fractionalFps",
            "fileFps","fileMbps","heatAtStart","heatPeak","pressureAt9711","power971","batteryStart","batteryEnd","audio",
            "limitSeconds","durationSec","bitrateMbps","fileGaps","grade","lag9711","previewWidth","stabilization","mode9711")
        val row=JSONObject()
        for(k in key)if(j.has(k))row.put(k,j.get(k))
        row.put("passed",match(j))
        val db=store(ctx)
        val id=j.optLong("created").toString()
        val keys=(db.all.keys+id).sortedByDescending{it.toLongOrNull()?:0L}
        val edit=db.edit().putString(id,row.toString())
        for(k in keys.drop(120))edit.remove(k)
        edit.apply()
    }
    fun store(ctx:Context)=ctx.duSharedPreferences("du.timings."+Build.FINGERPRINT.hashCode(),0)
    fun history(ctx:Context)=store(ctx).all.toSortedMap(reverseOrder()).values.mapNotNull{
        runCatching{JSONObject(it as String)}.getOrNull()
    }
    fun matchKey(j:JSONObject)=listOf("mode9711","physical","lensLock","fps","fractionalFps","power971","grade","audio",
        "stabilization","bitrateMbps","previewWidth").joinToString("|"){j.optString(it)}
    fun best(rows:List<JSONObject>)=rows.filter{it.optInt("limitSeconds")>=120&&it.optString("mode9711").isNotEmpty()}
        .distinctBy{matchKey(it)}.filter{it.optBoolean("passed")}.sortedWith(
            compareByDescending<JSONObject>{it.optInt("fileWidth").toLong()*it.optInt("fileHeight")}
                .thenByDescending{it.optInt("limitSeconds")}.thenBy{it.optInt("heatPeak")}.thenBy{it.optInt("lag9711")})
    fun timeToPressure(rows:List<JSONObject>):Int?{
        val times=rows.map{it.optInt("pressureAt9711")}.filter{it>0}.sorted()
        return if(times.size<2)null else times[(times.size-1)/2]
    }
    fun rollingTest(seconds:Int)=seconds in listOf(30,120,1800,3600)
    fun enduranceVerdict(j:JSONObject):String{
        val seconds=j.optInt("limitSeconds")
        val target=j.optDouble("fractionalFps",j.optInt("fps").toDouble())
        return when{
            target<=0->"Auto · baseline only"
            j.optString("stopReason")!="Duration limit"||j.optInt("finalizeError",-1)!=0||
                abs(j.optDouble("durationSec",0.0)-seconds)>.65->"Incomplete · repeat when ready"
            j.optInt("heatPeak")>=3||j.optBoolean("stalled")||j.optBoolean("lensChanged")->"Review heat, stalls or lens changes"
            !j.optBoolean("sensorClean9711")||!j.optBoolean("fileClean9711")->"Timing gaps or incomplete evidence"
            abs(j.optDouble("sensorAll9711",0.0)-j.optDouble("fileFps",0.0))*seconds>.5->"Camera and file rate drift"
            j.optString("result")!="File inspected"->"Check saved format"
            else->"Rate measured for this take"
        }
    }
}

/** Output progress is a recorder pipeline lag estimate. It includes callback
 * scheduling, encoding and muxing. No device-specific GPU counters needed. */
internal class Load9711{
    private var cpuAt=0L
    private var at=0L
    private var bytes=0L
    private var wall=0L
    private var baseLag=0L
    private var peakLag=0L
    private var maxInterval=0L
    private var lastWrite=0L
    private var lastBytes=0L
    private var pressureAt=0
    private var lastSample=-12000L
    private val graph=StringBuilder()
    var recent=0L; private set
    var peak=0L; private set
    var cpu=0; private set
    fun observe(time:Long,size:Long,status:Int,temp:Float?,battery:Int){
        val now=SystemClock.elapsedRealtime()
        if(wall==0L){
            wall=now;at=now;cpuAt=Process.getElapsedCpuTime();baseLag=now-time
        }
        if(size>lastBytes&&lastWrite!=now){
            lastBytes=size
            if(lastWrite!=0L)maxInterval=max(maxInterval,now-lastWrite)
            lastWrite=now
        }
        if(time>=1500)peakLag=max(peakLag,now-time-baseLag)
        if(now-at>=2000){
            val current=Process.getElapsedCpuTime()
            cpu=((current-cpuAt)*100/(now-at)).toInt().coerceAtLeast(0)
            recent=max(0L,size-bytes)*8000/(now-at)
            peak=max(peak,recent)
            bytes=size;at=now;cpuAt=current
        }
        if(status>=2&&pressureAt==0)pressureAt=max(1,(time/1000).toInt())
        if(time-lastSample>=11000&&graph.length<40000){
            lastSample=time
            graph.append(time/1000).append(',').append(status).append(',').append(temp?:"-").append(',')
                .append(battery).append(',').append(cpu).append(',').append(recent/1000000).append('|')
        }
    }
    fun write(j:JSONObject){
        j.put("lag9711",peakLag).put("ioGap9711",maxInterval).put("peakBits9711",peak)
            .put("pressureAt9711",pressureAt).put("trace9711",graph.toString())
    }
}
