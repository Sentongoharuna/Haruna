package com.sentongoharuna.pulse

import org.json.*

internal object Chapters50{
    fun prepare(doc:JSONObject,p:Plan27){
        if(!p.on("Auto chapters"))return
        val end=doc.optLong("duration")
        val marks=sortedMapOf(0L to "Opening")
        p.marks.filter{it in 0 until end}.forEachIndexed{i,t->marks[t]="Marker "+(i+1)}
        doc.turns47().forEachIndexed{i,q->
            marks[q.q0]="Question "+(i+1)
            if(q.a0>=0)marks[q.a0]="Answer "+(i+1)
        }
        for(e in doc.notes47().sortedBy{it.optLong("t")}){
            val t=e.optLong("t")
            if(t in 0 until end && marks.keys.none{k->k in t-2500..t+2500})marks[t]=e.optString("region")+" · G"+e.optInt("track")
        }
        doc.put("chapters50",JSONArray(marks.entries.map{JSONObject().put("t",it.key).put("label",it.value)}))
    }
    /** Punctuation and word timestamps are optional. Never infer a speaker or invent a word. */
    fun suggest(words:List<Pair<Long,String>>,end:Long):List<Cue47>{
        val out=mutableListOf<Cue47>()
        val w=words.filter{it.first in 0 until end}.sortedBy{it.first}
        val questions=w.indices.filter{w[it].second.trimEnd().endsWith('?')}
        fun from(i:Int):Int{
            var k=i
            while(k>0 && w[k].first-w[k-1].first<1100L && w[k-1].second.trimEnd().lastOrNull() !in listOf('.','?','!'))k--
            return k
        }
        for((j,i) in questions.withIndex()){
            val start=from(i)
            val until=questions.getOrNull(j+1)?.let{from(it)}?:w.size
            if(i+1>=until)continue
            val a=w[i+1].first
            val b=minOf(w.getOrNull(until)?.first?:end,w[until-1].first+950)
            if(a<=w[i].first || b<=a)continue
            out+=Cue47(w[start].first,minOf(w[i].first+400,a),a,b,
                w.subList(start,i+1).joinToString(" "){it.second},w.subList(i+1,until).joinToString(" "){it.second})
        }
        return out
    }
}
