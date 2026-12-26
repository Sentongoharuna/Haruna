package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/** Local, mode-scoped production state. Only successful saves can advance a shot. */
internal class FieldStore9732(private val c:Context, val page:Cam19){
    val prefs=c.duSharedPreferences("du.field32."+page.name,0)
    fun read(key:String,fallback:Int=0)=prefs.getInt(key,fallback)
    fun set(key:String,value:Int){prefs.edit().putInt(key,value).apply()}
    fun on(key:String)=read(key)==1
    fun text(key:String)=prefs.getString(key,"").orEmpty()
    fun put(key:String,v:String){prefs.edit().putString(key,v).apply()}
    fun list(key:String):MutableList<JSONObject>{
        val a=runCatching{JSONArray(text(key))}.getOrElse{JSONArray()}
        return (0 until a.length()).mapNotNull{a.optJSONObject(it)}.toMutableList()
    }
    fun save(key:String,rows:List<JSONObject>)=put(key,JSONArray(rows).toString())
    fun active()=list("shots").getOrNull(read("index"))
    fun clearFrame(){
        val editor=prefs.edit()
        for(key in prefs.all.keys)if(key.startsWith("frame."))editor.remove(key)
        editor.apply()
    }
    fun begin():JSONObject{
        val s=active()
        return JSONObject().put("id",java.util.UUID.randomUUID().toString())
            .put("title",s?.optString("title").orEmpty()).put("project",text("project"))
            .put("scene",text("scene")).put("shot",s?.optString("key").orEmpty())
            .put("director",text("director")).put("production",text("production")).put("equipment",s?.optString("equipment").orEmpty())
            .put("goal",s?.optInt("seconds")?:0).put("number",read("number",1))
            .put("at",System.currentTimeMillis()).put("cue",s?.optString("cue").orEmpty())
    }
    fun commit(take:JSONObject,uri:Uri?,duration:Long,bytes:Long,sound:SoundLog9732,marks:List<Long>){
        if(uri==null || uri==Uri.EMPTY || duration<=0 || bytes<=0)return
        val rows=list("takes")
        if(rows.any{it.optString("id")==take.optString("id") || it.optString("uri")==uri.toString()})return
        take.put("uri",uri.toString()).put("duration",duration).put("bytes",bytes)
            .put("levels",JSONObject(sound.seconds.mapKeys{it.key.toString()}))
            .put("peak",sound.ceiling).put("samples",sound.samples).put("high",sound.loud)
            .put("quiet",sound.quiet).put("longest",sound.longest).put("riskTime",sound.firstRisk)
            .put("floor",sound.floor).put("risk",sound.risk).put("marks",JSONArray(marks))
        if(!take.optString("camera").startsWith("Cinematic"))Coach32.remember(c,take.optString("camera").substringBefore("   ISO"))
        rows.add(0,take)
        val editor=prefs.edit().putString("takes",JSONArray(rows.take(40)).toString())
        val index=read("index")
        val shots=list("shots")
        if(take.optString("shot")==shots.getOrNull(index)?.optString("key").orEmpty()){
            val next=if(on("advance") && shots.isNotEmpty())FieldMath9732.next(shots.size,index) else index
            editor.putInt("number",if(next!=index)1 else take.optInt("number",1)+1)
            editor.putInt("index",next)
        }
        editor.apply()
    }
    fun update(row:JSONObject){
        val rows=list("takes")
        val i=rows.indexOfFirst{it.optString("id")==row.optString("id")}
        if(i>=0){rows[i]=row;save("takes",rows)}
    }
    fun summary(t:JSONObject):String {
        val sec=t.optLong("duration")
        val measured=t.optInt("samples")
        val goal=t.optInt("goal")
        return buildString{
            appendLine(listOf(t.optString("project"),t.optString("scene"),t.optString("title").ifBlank{page.name},"Take "+t.optInt("number")).filter{it.isNotBlank()}.joinToString("  /  "))
            appendLine("${FieldMath9732.clock(sec)}    ·    ${t.optLong("bytes")/100000/10.0} MB    ·    ${t.optInt("rating")}/5")
            for(key in listOf("issues33","pcm33","flow35"))if(t.optString(key).isNotBlank())appendLine(t.optString(key))
            if(t.optInt("written34")>0)appendLine("Video samples written   "+t.optInt("written34"))
            if(t.has("captureGaps"))appendLine("Capture timing gaps    "+t.optInt("captureGaps")+"   ·   estimated")
            val labels=listOf("director","production","equipment","camera","settings").map{t.optString(it)}.filter{it.isNotBlank()}
            if(labels.isNotEmpty())appendLine(labels.joinToString("   ·   "))
            if(goal>0)appendLine("Target ${goal}s    ·    ${(sec-goal*1000)/1000.0}s from target")
            if(measured>0){
                appendLine("Peak ${FieldMath9732.db(t.optInt("peak"))}    ·    ${t.optInt("high")} at or above ${t.optInt("risk")} dBFS")
                appendLine("Quiet ${t.optInt("quiet")*100/measured}%    ·    longest ${t.optLong("longest")/1000.0}s")
            }else appendLine("No measured microphone levels")
            if(t.optString("cue").isNotEmpty())appendLine("Cue    "+t.optString("cue"))
            append(t.optString("note"))
        }.trim()
    }
}

internal class Access9732(private val store:FieldStore9732) {
    var flags=store.read("dock",0)
    fun has(bit:Int)=flags and (1 shl bit)!=0
    fun set(value:Int){flags=value;store.set("dock",value)}
    fun flip(bit:Int)=set(flags xor (1 shl bit))
    companion object{
        val labels=listOf("Always show captions","Bold, larger captions","High contrast symbols","Frame the active mode",
            "Reduce dock motion","Silence dock vibration","Confirm camera switches","Wide mode picker",
            "Tap current mode for Field desk","Announce recording changes")
    }
}
