package com.sentongoharuna.pulse

import org.json.JSONObject

internal object Crew32 {
    val genres=listOf("Documentary","Wedding","Interview","Music video","Short film","Social media")
    val scenes=listOf(
        listOf("Location wide","Follow the action","Reaction detail"),
        listOf("Venue","Vows","Ring close-up","First dance"),
        listOf("Two-shot","Speaker close-up","Listener reverse","Hands"),
        listOf("Wide performance","Moving master","Instrument insert"),
        listOf("Master","Over shoulder","Reverse angle","Insert"),
        listOf("Vertical hook","Demonstration","Closing detail"))
    val advice=listOf("Prioritise coverage and natural sound. Use 25 fps and 1/50 in 50 Hz light.",
        "Lock white balance for the ceremony. Protect detail in light fabric and check both microphones.",
        "Place eyes near the top third. Try 25 fps, 1/50 and monitor speech peaks around −12 dBFS.",
        "Record a sync clap. Use a compatible fixed 50 fps with 1/100 for half speed on a 25 fps timeline.",
        "Start with 24 fps and a 180° shutter. Check for flicker and mark both focus positions.",
        "Frame for 9×16, leave space for captions and check the first second with sound off.")
    val audio=listOf(5,5,1,4,3,0)
    fun topic(q:String)=listOf("document|nature|travel","wedding|bride|ceremony","interview|talk|speech|podcast",
        "music|concert|dance","film\\b|cinema|movie","social|reel|vertical|shorts").indexOfFirst{Regex(it).containsMatchIn(q.lowercase())}
    fun start(s:FieldStore9732,i:Int,name:String){
        val rows=scenes[i].mapIndexed{n,t->
            JSONObject().put("key",java.util.UUID.randomUUID().toString()).put("title",t)
                .put("seconds",if(i==2&&n==1)60 else if(i==5)6 else 15)
                .put("cue",if(n==0)advice[i] else if(n==1)"Match eye line and screen direction" else "Match exposure and action to the master")
                .put("equipment",if(i==2)"Tripod and lavalier" else if(n==0)"Wide lens and support" else "Main lens")
        }
        s.save("shots",rows);s.set("index",0);s.set("number",1)
        s.put("scene","1");s.put("project",name.ifBlank{genres[i]});s.put("type",genres[i])
        s.put("director","");s.put("production","")
    }
}
