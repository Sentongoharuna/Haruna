package com.sentongoharuna.pulse

import java.util.Locale

/** Transparent prompts from the operator's script, never inferred answers. */
internal object Prompts119 {
    val sets=linkedMapOf(
        "Profile" to listOf("What first drew you to this work?","When did the direction change?","Who helped you along the way?","What comes next?"),
        "Accountability" to listOf("What was promised?","How much has been spent so far?","Who signed off on the decision?","What evidence can we inspect?","When will you report back?"),
        "Eyewitness" to listOf("Where were you at the time?","What did you notice first?","What happened immediately afterward?","Which details did you see yourself?"),
        "Documentary" to listOf("Take me back to the beginning.","What did an ordinary day look like?","What changed for you?","What would you like people to remember?"))
    fun parse(s:String)=s.lineSequence().map{it.trim()}.filter{it.isNotEmpty()}.toList()
    fun coach(q:String):String{
        val text=q.lowercase(Locale.ROOT)
        return when{
            q.isBlank()->"Add one clear opening question."
            q.count{it=='?'}>1->"Split this into separate questions."
            Regex("^(isn't|don't|wouldn't|surely|obviously)\\b").containsMatchIn(text)->"Try a neutral opening. What did you observe?"
            q.length>140->"Shorten this prompt for the camera strip."
            Regex("^(did|is|are|can|do|does|was|were|will|have) ").containsMatchIn(text)->"Yes/no opening. Ask for an example afterward."
            else->"Invite a specific example, then leave room for a pause."
        }
    }
    fun probes(q:String,short:Boolean=false):List<String>{
        val words=Regex("[a-z]+").findAll(q.lowercase(Locale.ROOT)).map{it.value}.toSet()
        fun has(vararg list:String)=list.any{it in words}
        val next=when{
            has("cost","price","budget","spent","money","much","many","total")->"Which records support that figure?"
            has("who","team","person","people")->"What part did each person play?"
            has("time","when","date","first","before","after")->"What happened immediately after that?"
            has("why","because","decision","reason")->"What other options were considered?"
            has("where","place","location")->"What could you see from that position?"
            else->"What is one concrete example?"
        }
        return listOf(if(short)"Could you walk me through that in more detail?" else next,
            if(short)next else "What could someone check independently?","What have I missed?")
    }
}
