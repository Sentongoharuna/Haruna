package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Reviewable observations associated with the clean original, never overwritten video pixels. */
internal object RecognitionEventArchive {
    private fun file(context:Context,clean:Uri):AtomicFile {
        val hash=MessageDigest.getInstance("SHA-256").digest(clean.toString().toByteArray())
            .joinToString(""){String.format(java.util.Locale.US,"%02x",it)}
        return AtomicFile(File(context.filesDir,"recognition-events/$hash.json").apply{parentFile?.mkdirs()})
    }
    fun save(context:Context,clean:Uri,events:List<RecognitionSceneLog.Event>){
        val archive=file(context,clean)
        val body=JSONArray(events.map{JSONObject().put("ms",it.atMs).put("category",it.category)
            .put("text",it.description).put("kind",it.kind).put("score",it.confidence.toDouble())})
        val output=archive.startWrite()
        try{output.write(body.toString().toByteArray());archive.finishWrite(output)}
        catch(error:Exception){archive.failWrite(output);throw error}
    }
    fun read(context:Context,clean:Uri):List<RecognitionSceneLog.Event> = runCatching{
        val array=JSONArray(file(context,clean).readFully().decodeToString())
        List(array.length()) { i -> array.getJSONObject(i).let{r->
            RecognitionSceneLog.Event(r.getLong("ms"),r.getString("category"),
                r.getString("text"),r.getString("kind"),r.getDouble("score").toFloat())
        } }
    }.getOrDefault(emptyList())
    fun csv(context:Context,clean:Uri):File {
        val events=read(context,clean)
        require(events.isNotEmpty()){ "No recognition events saved for this take" }
        fun quote(s:String)="\""+s.replace("\"","\"\"")+"\""
        val out=File(context.cacheDir,"camera-reports/Tool-06-events-${System.currentTimeMillis()}.csv")
        out.parentFile?.mkdirs()
        out.writeText(buildString {
            appendLine("elapsed_ms,video_timestamp,category,event_type,observation,confidence,automatic_count,corrected_count,review_status,operator_note")
            events.forEachIndexed{index,it->
                val review=Tool06Review64.decision(context,clean,index)
                val correction=Tool06Review64.correctedCount(context,clean,index)
                append(it.atMs).append(',').append(quote(String.format(java.util.Locale.US,"%02d:%02d",it.atMs/60000,(it.atMs/1000)%60))).append(',')
                    .append(quote(it.category)).append(',')
                .append(quote(it.kind)).append(',').append(quote(it.description)).append(',')
                .append(String.format(java.util.Locale.US,"%.2f",it.confidence)).append(',')
                .append(if(it.kind=="CROSS")"1" else "").append(',')
                .append(correction?.toString().orEmpty()).append(',')
                .append(quote(review.first)).append(',').appendLine(quote(review.second))}
        })
        return out
    }
}
