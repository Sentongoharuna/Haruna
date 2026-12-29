package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

internal object Review119{
    val executor=Executors.newSingleThreadExecutor()
    private fun file(c:Context)=File(c.noBackupFilesDir,"latest-interview-cues.json")
    fun remember(c:Context,id:String,cues:List<Cue47>){
        executor.execute{
            runCatching{
                val target=file(c)
                target.delete()
                if(cues.isNotEmpty()){
                    val list=JSONArray()
                    cues.forEach{list.put(it.json())}
                    target.writeText(JSONObject().put("id",id).put("turns",list).toString())
                }
            }
        }
    }
    fun load(c:Context,id:String):List<Cue47> = runCatching{
        val doc=JSONObject(file(c).readText())
        if(doc.optString("id")==id)doc.turns47() else emptyList()
    }.getOrDefault(emptyList())
    fun analyze(c:Context,uri:Uri,progress:(Int)->Unit):Sound119{
        var track:Sound119?=null
        AudioProof56.inspect(c,uri,progress){data,bytes,pts,rate,channels->
            if(Thread.currentThread().isInterrupted || InterviewMaster116.capturing)throw InterruptedException()
            val output=track?:Sound119(rate,channels).also{track=it}
            check(output.rate==rate && output.channels==channels)
            output.read(data,bytes,pts)
        }?:throw IllegalArgumentException("No audio track")
        return requireNotNull(track).finish()
    }
}
