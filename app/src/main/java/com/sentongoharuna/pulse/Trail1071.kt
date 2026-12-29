package com.sentongoharuna.pulse

import android.content.SharedPreferences
import org.json.JSONArray

/** Remember only destinations and offsets. Rebuild all data using current permissions. */
internal object Trail1071 {
    data class Stop(val key:String,val offset:Int=0)
    fun push(trail:List<Stop>,current:Stop?,to:String):List<Stop> = when {
        current==null -> emptyList()
        current==Stop(to) -> trail
        else -> (trail+current).takeLast(16)
    }
    fun read(p:SharedPreferences,id:Int):List<Stop>{
        if(!p.contains("inside$id"))return emptyList()
        if(!p.contains("trail1071.$id"))return listOfNotNull(p.getString("parent125.$id",null)?.let{
            Stop(it,p.getInt("turn125.$id",0))
        })
        return runCatching{
            val a=JSONArray(p.getString("trail1071.$id","[]"))
            List(minOf(16,a.length())){a.getJSONArray(it).let{r->Stop(r.getString(0),r.getInt(1))}}
        }.getOrDefault(emptyList())
    }
    fun clear(e:SharedPreferences.Editor,id:Int){
        e.remove("inside$id").remove("turn$id").remove("parent125.$id").remove("turn125.$id").remove("trail1071.$id")
    }
    fun save(e:SharedPreferences.Editor,id:Int,trail:List<Stop>,dest:Stop?){
        clear(e,id)
        if(dest==null)return
        e.putString("inside$id",dest.key).putInt("turn$id",dest.offset)
        if(trail.isNotEmpty())e.putString("trail1071.$id",JSONArray().apply{
            trail.forEach{put(JSONArray().put(it.key).put(it.offset))}
        }.toString())
    }
    fun navigate(p:SharedPreferences,e:SharedPreferences.Editor,id:Int,op:String,to:String=""){
        val trail=read(p,id)
        when(op){
            "back" -> save(e,id,trail.dropLast(1),trail.lastOrNull())
            "switch1071" -> save(e,id,trail,Stop(to))
            else -> {
                val here=p.getString("inside$id",null)?.let{Stop(it,p.getInt("turn$id",0))}
                save(e,id,push(trail,here,to),Stop(to))
            }
        }
    }
}
