package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import org.json.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.*

/** Aggregate observed samples only. No interpolation through tracking loss. */
internal class Summary51{
    private class Range{
        var n=0
        var total=0.0
        var least=Float.POSITIVE_INFINITY
        var most=Float.NEGATIVE_INFINITY
        var quality=0L
        var weak=0
        fun accept(x:Float,q:Int){
            n++;total+=x;least=min(least,x);most=max(most,x);quality+=q
            if(q<50)weak++
        }
    }
    private val tracks=linkedMapOf<Int,MutableMap<Signal27,Range>>()
    private var frames=0
    private var measured=0
    private var low=0
    fun accept(f:Frame27){
        frames++
        if(f.regions47.isEmpty())return
        measured++
        if(f.low50)low++
        for(r in f.regions47){
            val series=tracks.getOrPut(r.id){linkedMapOf()}
            for((s,x) in r.values)series.getOrPut(s){Range()}.accept(x,r.quality[s] ?:0)
        }
    }
    fun finish(doc:JSONObject){
        val events=doc.notes47()
        val ranges=JSONArray()
        val labels=mutableSetOf<String>()
        for((id,series) in tracks)for((s,r) in series){
            labels+=s.name
            ranges.put(JSONObject().put("guest",id).put("key",s.name).put("name",s.title).put("unit",s.unit)
                .put("samples",r.n).put("min",r.least.toDouble()).put("max",r.most.toDouble())
                .put("average",r.total/r.n).put("quality",r.quality/r.n).put("low",r.weak))
        }
        val top=events.maxByOrNull{it.optDouble("ratio")}
        val highlight=if(top==null)"No baseline event" else time47(top.optLong("t"))+"   "+top.optString("region")+"   Δ "+display27(top.optDouble("change").toFloat(),top.optString("unit"))
        doc.put("summary51",JSONObject().put("frames",frames).put("measured",measured).put("lowLight",low)
            .put("coverage",100*measured/max(1,frames)).put("tracks",tracks.size).put("ranges",ranges)
            .put("channels",labels.size).put("highlight",highlight).put("events",events.size))
    }
}
internal fun JSONObject.line51():String{
    val info=optJSONObject("summary51") ?:return ""
    return info.optInt("coverage").toString()+"% tracked frames   ·   "+info.optInt("channels")+" channels   ·   "+info.optInt("events")+" events"
}
internal fun JSONObject.range51():String{
    val unit=optString("unit")
    fun v(key:String)=display27(optDouble(key).toFloat(),unit)
    return "G"+optInt("guest")+"   "+optString("name")+"    "+v("min")+" to "+v("max")+"    mean "+v("average")+"    Q "+optInt("quality")+"/100    ·    "+optInt("low")+" weak / "+optInt("samples")
}

/** Drafts remain private and are excluded from reports and captions. Only
 * tentative question/answer time marks are sent to the review renderer. */
internal class Speech51(app:Context,uri:Uri){
    private val future=CompletableFuture<DevelopUgandaTranscriptEngine.TranscriptResult>()
    init{
        runCatching{DevelopUgandaTranscriptEngine.transcribe(app,uri){future.complete(it)}}
            .onFailure{future.completeExceptionally(it)}
    }
    fun attach(doc:JSONObject){
        val draft=runCatching{future.getNow(null)}.getOrNull()
        doc.put("speechStatus51",draft?.status ?: "Draft unavailable · retry in Speech")
        if(draft!=null && draft.transcript.isNotBlank())index(doc,draft.transcript,draft.wordTimes)
    }
    companion object{
        fun index(doc:JSONObject,text:String,words:List<Pair<Long,String>>){
            val end=doc.optLong("duration")
            val pts=words.filter{it.first in 0 until end && it.second.isNotBlank()}.sortedBy{it.first}
            doc.put("draftText51",text)
            doc.put("words53",JSONArray(pts.map{JSONObject().put("start",it.first).put("text",it.second)}))
            val blocks=pts.chunked(7)
            doc.put("draftLines51",JSONArray(blocks.mapIndexed{i,line->
                val t=line.first().first
                val endAt=min(blocks.getOrNull(i+1)?.first()?.first ?:end,line.last().first+1150)
                JSONObject().put("start",t).put("end",endAt).put("text",line.joinToString(" "){it.second})
            }))
            val turns=Chapters50.suggest(pts,end)
            val events=doc.notes47()
            doc.put("possible51",JSONArray(turns.map{q->
                val observed=events.filter{it.optLong("t") in q.q0 until q.a1}
                q.json().put("movements",observed.size)
            }))
        }
    }
}
