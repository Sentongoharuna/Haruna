package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import org.json.*
import java.io.File
import java.util.Locale
import kotlin.math.*

internal object Reports47{
    fun render(c:Context,doc:JSONObject,ext:String):File{
        doc.remove("previewTimes53");doc.remove("notes53");doc.remove("session53");doc.remove("words53");doc.remove("draftText51");doc.remove("draftLines51");doc.remove("possible51")
        val id=doc.getString("id")
        val src=Store47.file(c,id,".samples")
        val out=File(File(c.cacheDir,"camera-reports").apply{mkdirs()},id+"."+ext)
        val turns=doc.turns47()
        val list=doc.notes47()
        for(e in list){
            val ms=e.getLong("t")
            val q=turns.lastOrNull{it.phase(ms).isNotBlank()}
            e.put("question",q?.question.orEmpty()).put("phase",q?.phase(ms).orEmpty())
                .put("replayMs",ms).put("answer",q?.answer.orEmpty())
        }
        val pairs=JSONArray()
        for((i,t)in turns.withIndex()){
            doc.getJSONArray("turns").getJSONObject(i).apply{if(t.a0>=0)put("responseDelayMs",t.a0-t.q1)}
            for(j in 0 until i){
                val other=turns[j]
                if(t.question.isNotBlank() && other.question.equals(t.question,true))
                    pairs.put(JSONObject().put("from",j+1).put("to",i+1).put("review",Store47.compare(other.answer,t.answer)))
            }
        }
        doc.put("statementComparisons",pairs)
        val attachments=doc.getJSONArray("attachments").objects47()
        for(e in attachments)e.remove("uri")
        when(ext){
            "json"->out.bufferedWriter().use{w->
                w.write(doc.toString().dropLast(1)+",\"samples\":[")
                if(src.exists())src.bufferedReader().use{r->
                    val cols=r.readLine()?.split(",").orEmpty()
                    var first=true
                    r.forEachLine{line->
                        val o=JSONObject()
                        for((i,v) in line.split(",").withIndex()){
                            if(v.isNotBlank())o.put(cols[i],v.toDoubleOrNull() ?:v)
                        }
                        if(!first)w.write(",")
                        first=false;w.write(o.toString())
                    }
                }
                w.write("]}")
            }
            "csv"->out.bufferedWriter().use{w->
                fun quote(s:String):String{
                    val safe=if(s.trimStart().firstOrNull()?.let{it in listOf('=','+','-','@')}==true && s.toDoubleOrNull()==null)"'"+s else s
                    return "\""+safe.replace("\"","\"\"")+"\""
                }
                val keys=listOf("previous","direction","durationMs","observedMs","recoveryMs","phase","question","answer","selected","replayMs")
                w.appendLine("time_ms,guest,primary,region,reading,unit,reference,normalised_change,tracking_quality_100,x_fraction,y_fraction,kind,"+keys.joinToString(","))
                for(e in list){
                    val core=listOf("t","track","","key","current","unit","baseline","ratio","quality","x","y")
                    w.appendLine(core.joinToString(","){quote(e.optString(it))}+",event,"+keys.joinToString(","){quote(e.optString(it))})
                }
                if(src.exists())src.bufferedReader().use{r->r.readLine();r.forEachLine{w.appendLine(it+",sample"+",".repeat(keys.size))}}
            }
            "pdf"->{
                val pdf=PdfDocument()
                try{
                var page:PdfDocument.Page?=null
                var num=0;var y=840f
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                fun next(){
                    page?.let{pdf.finishPage(it)}
                    page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,++num).create())
                    val canvas=page!!.canvas
                    p.color=0xff11293b.toInt();canvas.drawRect(0f,0f,595f,58f,p)
                    p.color=Color.WHITE;p.typeface=Typeface.DEFAULT_BOLD;p.textSize=15f
                    canvas.drawText("DU     /     INTERVIEW    51                                     "+time47(doc.optLong("duration")),32f,36f,p)
                    p.color=Color.DKGRAY;p.textSize=9f
                    canvas.drawText("Local review    /    "+id+"                                            "+num,32f,820f,p)
                    y=84f
                }
                fun line(raw:String,title:Boolean=false){
                    var s=raw.replace('\n',' ')
                    if(title)y+=6
                    while(s.isNotBlank()){
                        if(y>788 || title && y>750)next()
                        p.color=if(title)0xff00615d.toInt() else 0xff263c4d.toInt()
                        p.typeface=if(title)Typeface.DEFAULT_BOLD else Typeface.DEFAULT;p.textSize=if(title)12f else 10.5f
                        var n=max(1,p.breakText(s,true,525f,null))
                        if(n<s.length)s.lastIndexOf(' ',n).takeIf{it>n/2}?.let{n=it}
                        page!!.canvas.drawText(s.take(n),32f,y,p)
                        y+=if(title)19 else 15;s=s.drop(n).trimStart()
                    }
                }
                line("Interview record     /     "+turns.size+" questions     /     "+list.size+" movement events",true)
                line(doc.optString("note")+" No truth, intention or emotion is inferred. All times are relative to the clean recording. Quality is an estimate out of 100.")
                line(doc.line51(),true)
                doc.optJSONObject("summary51")?.let{summary->
                    line("Largest relative change   "+summary.optString("highlight"))
                    line("Observed range, average and quality by track",true)
                    for(item in summary.optJSONArray("ranges")?.objects47().orEmpty())line(item.range51())
                }
                line("Transcript and operator flags",true)
                for((i,t)in turns.withIndex()){
                    line("Q"+(i+1)+"   "+time47(t.q0)+" - "+time47(t.q1)+"    "+t.question+if(t.flag)"   [FLAGGED FOR REVIEW]" else "",true)
                    if(t.a0>=0)line("A   "+time47(t.a0)+" - "+time47(t.a1)+"    Delay "+(t.a0-t.q1)+" ms    "+t.answer)
                }
                for(e in doc.optJSONArray("captions")?.objects47().orEmpty())line(time47(e.optLong("start"))+"   "+e.optString("text"))
                if(doc.optString("transcript").isNotBlank())line(doc.optString("transcript"))
                line("Statement comparisons for human review",true)
                for(e in pairs.objects47())line("Q"+e.getInt("from")+" / Q"+e.getInt("to")+"   "+e.getString("review"))
                line("Supporting material and external checks",true)
                for(e in attachments)line(e.optString("name")+"    "+e.optString("status")+"    "+e.optString("source"))
                if(attachments.isEmpty())line("No supporting material attached.")
                line("Observed physical movement     /     "+doc.optInt("sampleRows")+" readings",true)
                for(e in list){
                    line(time47(e.getLong("t"))+"   "+e.description47(),true)
                    line(e.measure47()+"     "+e.optString("phase")+"    "+e.optString("question"))
                }
                page?.let{pdf.finishPage(it)};out.outputStream().use{pdf.writeTo(it)}
                }finally{pdf.close()}
            }
            else->error("Unsupported format")
        }
        return out
    }
}

