package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.*
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.util.UUID

internal object InterviewFiles121 {
    private fun folder(c:Context)=File(c.noBackupFilesDir,"interview-edits")
    private fun file(c:Context,id:String):AtomicFile{
        require(UUID.fromString(id).toString()==id)
        return AtomicFile(File(folder(c),"$id.json"))
    }
    fun erase(c:Context,id:String){
        val target=file(c,id)
        target.delete()
        check(!target.baseFile.exists())
    }
    fun save(c:Context,b:Book121){
        val entries=JSONArray()
        for(x in b.cuts)entries.put(JSONObject().put("id",x.id).put("in",x.start).put("out",x.end)
            .put("question",x.prompt).put("answer",x.answer).put("speaker",x.speaker).put("tags",x.tags)
            .put("note",x.note).put("lead",x.lead).put("questionMs",x.questionMs).put("wait",x.waitMs).put("marked",x.marked)
            .put("times",JSONArray().apply{
                if(x.timing.joinToString(" "){it.text}==x.answer)
                    for(w in x.timing)put(JSONArray().put(w.start).put(w.end))
            }))
        val data=JSONObject().put("source",b.source).put("duration",b.duration).put("created",b.created)
            .put("cuts",entries).put("reel",JSONArray(b.reel)).toString().toByteArray()
        val target=file(c,b.id)
        val out=target.startWrite()
        try{out.write(data);target.finishWrite(out)}catch(e:Exception){target.failWrite(out);throw e}
    }
    fun load(c:Context,id:String):Book121{
        val doc=JSONObject(file(c,id).readFully().toString(Charsets.UTF_8))
        val list=doc.getJSONArray("cuts").objects47().map{x->
            fun ms(key:String)=x.optLong(key,-1).takeIf{it>=0}
            Cut121(x.getString("id"),x.getLong("in"),x.getLong("out"),x.optString("question"),
                x.optString("answer"),x.optString("speaker"),x.optString("tags"),x.optString("note"),
                ms("lead"),ms("questionMs"),ms("wait"),x.optBoolean("marked"),x.optJSONArray("times")?.let{times->
                    val tokens=x.optString("answer").split(" ")
                    if(tokens.size!=times.length())emptyList() else tokens.mapIndexed{i,word->
                        val pair=times.getJSONArray(i)
                        Word123(pair.getLong(0),pair.getLong(1),word)
                    }
                }.orEmpty())
        }
        val order=doc.getJSONArray("reel")
        return Book121(id,doc.getString("source"),doc.getLong("duration"),doc.getLong("created"),list,
            List(order.length()){order.getString(it)})
    }
    fun library(c:Context)=folder(c).listFiles().orEmpty().filter{it.extension=="json"}
        .sortedByDescending{it.lastModified()}.mapNotNull{runCatching{load(c,it.nameWithoutExtension)}.getOrNull()}

    fun open(c:Context,source:String,cues:List<Cue47>):Book121{
        val reader=MediaMetadataRetriever()
        val length=try{
            reader.setDataSource(c,Uri.parse(source))
            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L
        }finally{reader.release()}
        require(length in 1..Int.MAX_VALUE.toLong())
        return Book121.fromCues(UUID.randomUUID().toString(),source,length,cues)
    }

    fun export(c:Context,rows:List<Cut121>,type:String,words:Boolean,notes:Boolean):File{
        check(rows.isNotEmpty())
        require(type in listOf("pdf","csv","vtt","txt","srt","zip"))
        require(words || type !in listOf("txt","srt")){"Enable interview text to export this format."}
        InterviewSafety122.checkpoint()
        val folder=File(c.cacheDir,"camera-reports/cuts").apply{mkdirs()}
        folder.listFiles()?.filter{System.currentTimeMillis()-it.lastModified()>86400000}?.forEach{it.delete()}
        val dest=File(folder,"Interview-"+UUID.randomUUID().toString().take(12)+"."+type)
        try{
            when(type){
                "pdf"->dest.outputStream().use{pdf(rows,words,notes,it)}
                "csv"->dest.writeText(Report121.csv(rows,words,notes))
                "txt"->dest.writeText(Delivery122.transcript(rows))
                "srt"->dest.writeText(Delivery122.captions(rows))
                "zip"->{
                    val pdf=export(c,rows,"pdf",words,notes)
                    try{Delivery122.bundle(dest,pdf,rows,words,notes,InterviewSafety122::checkpoint)}
                    finally{pdf.delete()}
                }
                else->dest.writeText(Report121.chapters(rows,words))
            }
            return dest
        }catch(e:Exception){dest.delete();throw e}
    }

    private fun pdf(rows:List<Cut121>,words:Boolean,notes:Boolean,out:OutputStream){
        val doc=PdfDocument()
        val ink=TextPaint(Paint.ANTI_ALIAS_FLAG)
        var page:PdfDocument.Page?=null
        var number=0
        var y=0f
        val dark=0xff0d2437.toInt()
        val blue=0xff006d71.toInt()
        fun start(){
            page?.let{doc.finishPage(it)}
            page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,++number).create())
            val c=requireNotNull(page).canvas
            ink.color=dark;ink.textSize=11f;ink.typeface=Typeface.DEFAULT_BOLD
            c.drawText("DU    /    INTERVIEW                                        EDIT DECISIONS",40f,42f,ink)
            ink.color=blue;c.drawRect(40f,54f,555f,56f,ink)
            ink.textSize=9f;c.drawText("SOURCE TIMECODES     •     HH:MM:SS.mmm",40f,810f,ink)
            c.drawText("PAGE   $number",489f,810f,ink)
            y=75f
        }
        fun block(text:String,size:Float,color:Int,bold:Boolean=false){
            if(text.isBlank())return
            fun format(){ink.textSize=size;ink.color=color;ink.typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT}
            format()
            val layout=StaticLayout.Builder.obtain(text,0,text.length,ink,510).build()
            for(i in 0 until layout.lineCount){
                val top=layout.getLineTop(i)
                val height=layout.getLineBottom(i)-top
                if(y+height>788){start();format()}
                val c=requireNotNull(page).canvas
                c.save();c.clipRect(40f,y,555f,y+height);c.translate(40f,y-top);layout.draw(c);c.restore()
                y+=height
            }
            y+=5
        }
        try{
            start()
            block("Interview review",23f,dark,true)
            block(rows.size.toString()+" excerpts    /    "+Report121.stamp(rows.sumOf{it.length})+" total    /    "+
                (if(words)"Includes text" else "Text withheld")+(if(notes)"    /    Includes private notes" else ""),11f,blue)
            y+=12
            for((i,c) in rows.withIndex()){
                if(InterviewMaster116.capturing || Thread.currentThread().isInterrupted)throw InterruptedException()
                if(y>706)start()
                block((i+1).toString().padStart(2,'0')+"     "+Report121.stamp(c.start)+"   —   "+Report121.stamp(c.end),14f,blue,true)
                block("Duration "+seconds119(c.length)+(c.waitMs?.let{"     Marked wait "+seconds119(it)}?:""),10f,dark)
                if(words){
                    block(listOf(c.speaker,c.tags).filter{it.isNotBlank()}.joinToString("    /    "),10f,blue)
                    block(c.prompt,13f,dark,true);block(c.answer,12f,dark)
                }
                if(notes && c.note.isNotBlank())block("Private note   "+c.note,11f,0xff924300.toInt())
                y+=13
            }
            doc.finishPage(requireNotNull(page));page=null
            doc.writeTo(out)
        }finally{page?.let{doc.finishPage(it)};doc.close()}
    }
}
