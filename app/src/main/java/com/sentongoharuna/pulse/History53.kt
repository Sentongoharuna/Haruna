package com.sentongoharuna.pulse

import android.widget.*
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject

/** Ephemeral search over the private reports. No second copy or external index. */
internal object History53 {
    data class Match(val label:String,val meta:JSONObject,val ms:Long)
    fun matches(words:List<JSONObject>,line:JSONObject,term:String):List<JSONObject>{
        val tokens=words.filter{it.optLong("start") in line.optLong("start") until line.optLong("end")}
        val key=term.trim().trim{!it.isLetterOrDigit()}
        val exact=tokens.filter{it.optString("text").trim{c->!c.isLetterOrDigit()}.equals(key,true)}
        return exact.ifEmpty{tokens.filter{it.optString("text").contains(term,true)}}
    }
    fun search(date:String,meta:JSONObject,doc:JSONObject,term:String):List<Match>{
        val matched=mutableListOf<Match>()
        val session=date+"   "+doc.optString("session53")
        fun add(t:Long,s:String){
            if(s.isNotBlank() && s.contains(term,true))matched.add(Match(session+"\n"+time47(t)+"   "+s.take(110),meta,t))
        }
        if(term.isBlank() || session.contains(term,true))matched.add(Match(session,meta,0))
        if(term.isBlank())return matched
        for(note in doc.optJSONArray("notes53")?.objects47().orEmpty())add(note.optLong("t"),note.optString("text"))
        for(event in doc.notes47())add(event.optLong("t"),event.optString("text")+" "+event.optString("region"))
        for(turn in doc.turns47()){
            add(turn.q0,turn.question)
            if(turn.a0>=0)add(turn.a0,turn.answer)
        }
        val words=doc.optJSONArray("words53")?.objects47().orEmpty()
        for(item in doc.optJSONArray("draftLines51")?.objects47().orEmpty()){
            val moments=matches(words,item,term)
            if(moments.isEmpty())add(item.optLong("start"),item.optString("text"))
            else for(word in moments)add(word.optLong("start"),item.optString("text"))
        }
        if(doc.optString("transcript").contains(term,true) && !doc.optString("draftText51").contains(term,true))
            matched.add(Match(session+"  ·  reviewed transcript, no exact word time",meta,0))
        return matched.sortedBy{it.ms}
    }
    fun open(a:DevelopUgandaCameraActivity,records:List<JSONObject>,open:(JSONObject,Long)->Unit){
        val root=WorkflowSetup.column(a)
        val field=WorkflowSetup.input(a,"Date, session, note, speech or movement")
        val results=WorkflowSetup.column(a)
        root.addView(field)
        val status=WorkflowSetup.title(a,"Search on this device")
        root.addView(status)
        var epoch=0
        val dialog=WorkflowSetup.sheet(a,"Private interview history",root)
        fun find(){
            val text=field.text.toString().trim()
            val ticket=++epoch
            results.removeAllViews();status.text="Searching…"
            Thread{
                val fmt=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.UK)
                val all=records.flatMap{meta->
                    val doc=Store47.read(a,meta)
                    if(doc==null)emptyList() else search(fmt.format(Date(meta.optLong("time"))),meta,doc,text)
                }
                a.runOnUiThread{
                    if(dialog.isShowing && epoch==ticket){
                        status.text=all.size.toString()+" results"
                        fun page(start:Int){
                            val stop=minOf(start+24,all.size)
                            for(i in start until stop){
                                val hit=all[i]
                                results.addView(WorkflowSetup.button(a,hit.label,"hit53_"+i){
                                    dialog.dismiss();open(hit.meta,hit.ms)
                                })
                            }
                            if(stop<all.size)results.addView(WorkflowSetup.button(a,"More","more53"){
                                results.removeViewAt(results.childCount-1);page(stop)
                            })
                        }
                        page(0)
                    }
                }
            }.start()
        }
        root.addView(WorkflowSetup.button(a,"Search","search53"){find()})
        root.addView(results)
        find()
    }
}
