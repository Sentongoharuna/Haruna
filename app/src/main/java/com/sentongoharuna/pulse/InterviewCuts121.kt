package com.sentongoharuna.pulse

import java.util.Locale
import java.util.UUID

/** A local edit decision. Source positions always refer to the original, in milliseconds. */
internal data class Cut121(
    val id:String=UUID.randomUUID().toString(),val start:Long,val end:Long,
    val prompt:String="",val answer:String="",val speaker:String="",val tags:String="",val note:String="",
    val lead:Long?=null,val questionMs:Long?=null,val waitMs:Long?=null,val marked:Boolean=false,val timing:List<Word123> = emptyList()
){
    val length get()=end-start
    fun matches(query:String):Boolean{
        if(query.isBlank())return true
        val text=listOf(prompt,answer,speaker,tags,note).joinToString(" ").lowercase(Locale.ROOT)
        return query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).all{it in text}
    }
    fun caption()=prompt.ifBlank{answer.ifBlank{"Excerpt"}}
}
internal data class Book121(val id:String,val source:String,val duration:Long,val created:Long,
                            val cuts:List<Cut121>,val reel:List<String> = emptyList()){
    init{
        require(duration>0 && cuts.all{it.start>=0 && it.start<it.end && it.end<=duration})
        val ids=cuts.map{it.id}.toSet()
        require(ids.size==cuts.size && reel.all{it in ids} && reel.distinct().size==reel.size)
    }
    fun ordered():List<Cut121>{
        val byId=cuts.associateBy{it.id}
        return reel.map{byId.getValue(it)}
    }
    fun update(c:Cut121)=copy(cuts=(cuts.filterNot{it.id==c.id}+c).sortedBy{it.start})
    fun remove(id:String)=copy(cuts=cuts.filterNot{it.id==id},reel=reel-id)
    fun toggle(id:String)=copy(reel=if(id in reel)reel-id else reel+id)
    fun move(id:String,delta:Int):Book121{
        val i=reel.indexOf(id)
        if(i<0 || i+delta !in reel.indices)return this
        return copy(reel=reel.toMutableList().apply{add(i+delta,removeAt(i))})
    }
    companion object{
        fun fromCues(id:String,source:String,duration:Long,cues:List<Cue47>):Book121{
            val rows=cues.mapNotNull{q->
                val hasAnswer=q.a0 in 0 until duration && q.a1>q.a0
                val start=if(hasAnswer)q.a0 else q.q0
                val end=minOf(duration,if(hasAnswer)q.a1 else q.q1)
                if(start<0 || end<=start)return@mapNotNull null
                Cut121(start=start,end=end,prompt=q.question,answer=q.answer,marked=q.flag,
                    lead=q.q0.takeIf{it in 0..start},questionMs=(q.q1-q.q0).takeIf{q.q0>=0 && it>0},
                    waitMs=(q.a0-q.q1).takeIf{hasAnswer && q.q1>=0 && it>=0})
            }.sortedBy{it.start}
            return Book121(id,source,duration,System.currentTimeMillis(),rows,rows.filter{it.marked}.map{it.id})
        }
    }
}

internal object Report121{
    fun stamp(t:Long)=String.format(Locale.US,"%02d:%02d:%02d.%03d",t/3600000,t/60000%60,t/1000%60,t%1000)
    private fun csvCell(text:String):String{
        val cleaned=text.replace(Regex("[\\u0000-\\u001f]")," ")
        val prefix=if(cleaned.trimStart().firstOrNull() in listOf('=','+','-','@'))"'" else ""
        return "\""+prefix+cleaned.replace("\"","\"\"")+"\""
    }
    fun csv(rows:List<Cut121>,words:Boolean,notes:Boolean)=buildString{
        append("Order,Source in,Source out,Duration ms,Wait ms,Reel in,Reel out")
        if(words)append(",Speaker,Question,Answer,Tags")
        if(notes)append(",Private note")
        append("\r\n")
        var offset=0L
        rows.forEachIndexed{i,c->
            append(listOf(i+1,stamp(c.start),stamp(c.end),c.length,c.waitMs?:"",stamp(offset),stamp(offset+c.length)).joinToString(","))
            if(words)for(text in listOf(c.speaker,c.prompt,c.answer,c.tags))append(","+csvCell(text))
            if(notes)append(","+csvCell(c.note))
            append("\r\n");offset+=c.length
        }
    }
    // Chapters are on the original clock. Keep intervals sorted and non-overlapping.
    fun chapters(rows:List<Cut121>,words:Boolean):String=buildString{
        append("WEBVTT\n\n")
        val sorted=rows.sortedBy{it.start}
        var end=0L
        sorted.forEachIndexed{i,c->
            require(c.start>=end){"Overlapping ranges. Trim clips or choose CSV instead."}
            val label=if(words)c.caption().replace(Regex("\\s+")," ").take(140)
                .replace("&","&amp;").replace("<","&lt;").replace(">","&gt;") else "Chapter "+(i+1)
            append(stamp(c.start)+" --> "+stamp(c.end)+"\n"+label+"\n\n")
            end=c.end
        }
    }
}
