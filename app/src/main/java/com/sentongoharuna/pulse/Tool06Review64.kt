package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/** Decisions and speech stay separate from detector observations and the clean recording. */
internal object Tool06Review64 {
    private fun file(c:Context,uri:Uri):AtomicFile{
        val hash=MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray())
            .joinToString(""){String.format(Locale.US,"%02x",it)}
        return AtomicFile(File(c.filesDir,"tool06-reviews/$hash.json").apply{parentFile?.mkdirs()})
    }
    private fun read(c:Context,uri:Uri)=runCatching{JSONObject(file(c,uri).readFully().decodeToString())}
        .getOrDefault(JSONObject())
    private fun save(c:Context,uri:Uri,data:JSONObject){
        val f=file(c,uri);val stream=f.startWrite()
        try{stream.write(data.toString().toByteArray());f.finishWrite(stream)}
        catch(e:Exception){f.failWrite(stream);throw e}
    }
    fun decision(c:Context,uri:Uri,index:Int):Pair<String,String>{
        val row=read(c,uri).optJSONObject("events")?.optJSONObject(index.toString())
        return (row?.optString("decision") ?: "UNREVIEWED") to (row?.optString("note") ?: "")
    }
    fun correctedCount(c:Context,uri:Uri,index:Int):Int?=read(c,uri).optJSONObject("events")
        ?.optJSONObject(index.toString())?.takeIf{it.has("count") && !it.isNull("count")}?.optInt("count")
    fun decide(c:Context,uri:Uri,index:Int,state:String,note:String,count:Int?=null){
        require(state in setOf("CONFIRMED","REJECTED","UNREVIEWED"))
        require(count==null || count>=0)
        val data=read(c,uri);val events=data.optJSONObject("events") ?: JSONObject().also{data.put("events",it)}
        events.put(index.toString(),JSONObject().put("decision",state).put("note",note.trim().take(500))
            .put("count",count ?: JSONObject.NULL))
        save(c,uri,data)
    }
    fun transcript(c:Context,uri:Uri):String=read(c,uri).optString("transcript")
    fun transcript(c:Context,uri:Uri,text:String,words:List<Pair<Long,String>>){
        val data=read(c,uri);data.put("transcript",text.take(100_000))
        data.put("wordTimes",JSONArray().apply{words.take(10_000).forEach{(ms,word)->
            put(JSONObject().put("ms",ms).put("text",word.take(100)))
        }})
        save(c,uri,data)
    }
    fun words(c:Context,uri:Uri):List<Pair<Long,String>>{
        val array=read(c,uri).optJSONArray("wordTimes") ?: return emptyList()
        return (0 until array.length()).mapNotNull{array.optJSONObject(it)?.let{row->
            row.optLong("ms") to row.optString("text")
        }}
    }
    fun sample(c:Context,uri:Uri):Pair<String,String>{
        val row=read(c,uri).optJSONObject("sample")
        return (row?.optString("scene") ?: "") to (row?.optString("labels") ?: "")
    }
    fun sample(c:Context,uri:Uri,scene:String,labels:String){
        val data=read(c,uri)
        data.put("sample",JSONObject().put("scene",scene.trim().take(80)).put("labels",labels.take(4000)))
        save(c,uri,data)
    }
}
