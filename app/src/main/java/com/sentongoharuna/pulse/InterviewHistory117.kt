package com.sentongoharuna.pulse

import android.content.Context
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

/** Per-track aggregates. Neither raw poses, face templates nor pictures go into this file. */
internal class History117 {
    class Bin(val from:Long){
        var to=from
        var frames=0
        var limited=0
        var blinks=0
        var touches=0
        private val totals=DoubleArray(8)
        private val counts=IntArray(8)
        fun add(time:Long,p:Measure117){
            frames++;to=time
            if(p.warning.isNotBlank())limited++
            if(p.blink!=null)blinks++
            if(p.entry)touches++
            val data=listOf(p.slope,p.lean,p.size,p.heat[2],p.heat[3],p.heat[4],p.heat[5],p.lips)
            data.forEachIndexed{i,value->if(value!=null && value.isFinite()){totals[i]+=value;counts[i]++}}
        }
        fun average(i:Int)=if(counts[i]>0)totals[i]/counts[i] else null
        fun text():String{
            fun fmt(i:Int)=average(i)?.let{String.format(Locale.US,"%.1f",it)}?:"—"
            return "Shoulders ${fmt(0)}°    Torso ${fmt(1)}°    Scale ${fmt(2)}%\n"+
                "Head ${fmt(3)}   Shoulders ${fmt(4)}   Arms ${fmt(5)}   Hands ${fmt(6)}\n"+
                "Lip gap ${fmt(7)}%    Blinks $blinks    Near face $touches\n"+
                "$frames samples   ·   $limited flagged"
        }
        fun json(label:String)=JSONObject().put("time",from).put("end",to).put("name",label).put("readout",text())
    }
    class Lane{
        val segments=linkedMapOf<Long,Bin>()
        val questions=linkedMapOf<String,Bin>()
        val events=ArrayList<String>()
    }
    val lanes=linkedMapOf<Int,Lane>()
    private var bins=0
    private var capped=false
    fun add(time:Long,p:Measure117,phase:String?){
        if(bins>=3200 || lanes.size>=128 && p.id !in lanes){capped=true;return}
        val lane=lanes.getOrPut(p.id){Lane()}
        lane.segments.getOrPut(time/15000L){bins++;Bin(time)}.add(time,p)
        if(phase!=null)lane.questions.getOrPut(phase){bins++;Bin(time)}.add(time,p)
        if(lane.events.size<240){
            if(p.entry)lane.events.add(time47(time)+"   Hand near face")
            p.blink?.let{lane.events.add(time47(time)+"   Blink ~"+it.duration+" ms"+(it.interval?.let{v->"   ·   interval $v ms"}?:""))}
        }
    }
    fun json():JSONObject{
        val list=JSONArray()
        for((id,lane) in lanes){
            val windows=JSONArray();val phases=JSONArray()
            lane.segments.forEach{(_,b)->windows.put(b.json("Posture"))}
            lane.questions.forEach{(key,b)->phases.put(b.json(key))}
            list.put(JSONObject().put("track",id).put("windows",windows).put("phases",phases).put("events",JSONArray(lane.events)))
        }
        return JSONObject().put("limited",capped).put("lanes",list)
    }
    fun save(c:Context){
        if(lanes.isEmpty())return
        val app=c.applicationContext
        val stamp=System.currentTimeMillis()
        io.execute{
            val tmp=File(dir(app),"$stamp.part")
            try{
                dir(app).mkdirs()
                tmp.writeText(json().toString())
                check(tmp.renameTo(File(dir(app),"$stamp.json")))
            }catch(_:Exception){
                tmp.delete()
                android.util.Log.w("Review117","Unable to store movement summary")
            }
        }
    }
    companion object{
        val io=Executors.newSingleThreadExecutor()
        fun dir(c:Context)=File(c.noBackupFilesDir,"interview-movement")
        fun list(c:Context)=dir(c).listFiles()?.filter{it.extension=="json"}?.sortedByDescending{it.name}.orEmpty()
    }
}
