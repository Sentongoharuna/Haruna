package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.File
import java.util.Locale
import kotlin.math.abs

internal object Tool06Report65 {
    fun automatic(events:List<RecognitionSceneLog.Event>)=events.filter{it.kind=="CROSS"}
        .groupingBy{it.category}.eachCount().toSortedMap()
    fun accuracy(context:Context,uri:Uri,events:List<RecognitionSceneLog.Event>):String{
        val (scene,raw)=Tool06Review64.sample(context,uri)
        if(scene.isBlank() || raw.isBlank())return "No operator-labelled sample for this recording. Accuracy not evaluated."
        val expected=raw.lines().filter{it.contains('=')}.mapNotNull{line->
            val p=line.split('=',limit=2);p[1].trim().toIntOrNull()?.takeIf{it>=0}?.let{p[0].trim() to it}
        }.toMap()
        if(expected.isEmpty())return "No valid category counts entered. Accuracy not evaluated."
        val actual=automatic(events)
        return buildString{
            appendLine("Scene: $scene · operator-labelled sample")
            for(category in (expected.keys+actual.keys).sorted()){
                val truth=expected[category] ?: 0;val seen=actual[category] ?: 0
                val agreement=(100f*(1f-abs(seen-truth).toFloat()/maxOf(1,truth))).coerceIn(0f,100f)
                appendLine("$category: labelled $truth, observed $seen, absolute error ${abs(seen-truth)}, count agreement ${String.format(Locale.US,"%.0f",agreement)}%")
            }
            append("Count agreement measures quantity only; it does not measure identity precision or action recognition.")
        }
    }
    fun pdf(context:Context,uri:Uri,events:List<RecognitionSceneLog.Event>):File{
        val out=File(context.cacheDir,"camera-reports/Tool-06-session-${System.currentTimeMillis()}.pdf")
        out.parentFile?.mkdirs()
        val doc=PdfDocument()
        val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=10f}
        val title=Paint(ink).apply{textSize=17f;isFakeBoldText=true}
        var page:PdfDocument.Page?=null;var y=0f;var number=0
        fun next(){page?.let{doc.finishPage(it)};number++
            page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,number).create())
            y=42f;page!!.canvas.drawText("DU Camera · Tool 06 session",36f,y,title);y+=27f
        }
        fun line(text:String){
            for(part in text.chunked(94)){
                if(page==null || y>795f)next()
                page!!.canvas.drawText(part,36f,y,ink);y+=15f
            }
        }
        try{
            line("Clean original: $uri")
            line("This report records observations and operator decisions; the original clip is retained.")
            line(StockSession64.summary(context,uri))
            line("Analysis: ${TakeReplayArchive.read(context,uri)?.recognition?.joinToString{it.mode+" @ "+it.startUs/1000+" ms"}.orEmpty()}")
            line("Automatic crossings: ${automatic(events).entries.joinToString{it.key+"="+it.value}.ifBlank{"none"}}")
            line(accuracy(context,uri,events))
            line("Events · video timestamps (open the linked recording in Take Replay to seek):")
            events.take(300).forEachIndexed{index,event->
                val time=String.format(Locale.US,"%02d:%02d.%03d",event.atMs/60000,(event.atMs/1000)%60,event.atMs%1000)
                val review=Tool06Review64.decision(context,uri,index)
                val correction=Tool06Review64.correctedCount(context,uri,index)
                line("$time · ${event.category} · ${event.kind} · ${event.description} · ${review.first}"+
                    (correction?.let{" · corrected count $it"} ?: ""))
            }
            page?.let{doc.finishPage(it)}
            out.outputStream().use{doc.writeTo(it)}
            return out
        }finally{doc.close()}
    }
}
