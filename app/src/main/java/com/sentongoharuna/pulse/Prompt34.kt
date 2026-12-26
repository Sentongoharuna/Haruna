package com.sentongoharuna.pulse

/** Only explicit user turns and local model replies. Keep private notes and media out. */
internal class Prompt34 {
    private val turns=ArrayDeque<String>()
    fun clear()=turns.clear()
    fun add(q:String,answer:String){
        if(turns.size==3)turns.removeFirst()
        turns.addLast("Operator  "+q.take(230)+"\nCoach  "+answer.take(310))
    }
    fun build(query:String,mode:String,shoot:String?,iso:Int,fps:Int,requested:Int,
              planned:Int,takeMs:Long,measured:Int,peak:Int,written:Int):String=buildString{
        appendLine("You are the on-device DU production coach. Answer in the user's language. Give a short practical answer and a way to check it. Ask one clarifying question when necessary. No access to camera controls or pictures. Never claim actions, invent a measurement or recommend bypassing device protection.")
        appendLine("Page $mode. Production ${shoot?:"unspecified"}. Planned shots $planned.")
        if(iso>0)appendLine("ISO $iso")
        if(fps>0)appendLine("Current measured rate approximately $fps fps.")
        if(requested>0)appendLine("Operator asked about $requested fps. This may differ from the camera.")
        if(takeMs>0)appendLine("Recent journal take $takeMs ms.")
        if(measured>0)appendLine("Peak $peak dBFS across $measured readings.")
        if(written>0)appendLine("Video samples written $written. This alone cannot establish frame loss.")
        turns.forEach{appendLine(it)}
        append("Operator  "+query.take(500))
    }
}
