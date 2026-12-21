package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Review decision tied to the clean recording URI. Automated crossings remain observations. */
internal object StockSession64 {
    private fun file(c:Context,uri:Uri):AtomicFile{
        val id=MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray())
            .joinToString(""){String.format(java.util.Locale.US,"%02x",it)}
        return AtomicFile(File(c.filesDir,"stock-sessions/$id.json").apply{parentFile?.mkdirs()})
    }
    private fun read(c:Context,uri:Uri)=runCatching{JSONObject(file(c,uri).readFully().decodeToString())}.getOrDefault(JSONObject())
    fun summary(c:Context,uri:Uri):String=read(c,uri).let{row->
        if(!row.optBoolean("operatorConfirmed"))"No operator-confirmed stock session"
        else "${row.optString("direction")} · ${row.optString("zone")}\n${row.optString("comparison")}" }
    private fun write(c:Context,uri:Uri,record:JSONObject){
        val f=file(c,uri);val out=f.startWrite()
        try{out.write(record.toString().toByteArray());f.finishWrite(out)}
        catch(e:Exception){f.failWrite(out);throw e}
    }
    fun open(a:DevelopUgandaCameraActivity,uri:Uri,events:List<RecognitionSceneLog.Event>){
        val saved=read(a,uri)
        val lines=events.filter{it.kind=="CROSS"}.groupingBy{it.category}.eachCount().toSortedMap()
        val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(24,12,24,12)}
        fun input(hint:String,value:String)=EditText(a).apply{this.hint=hint;setText(value);body.addView(this)}
        body.addView(TextView(a).apply{text="Observed crossings (approximate): ${lines.entries.joinToString{ "${it.key} ${it.value}" }.ifBlank{"none"}}. Review the footage and enter confirmed counts by stock name."})
        val direction=input("Loading or Unloading",saved.optString("direction"))
        val zone=input("Defined zone and direction, e.g. gate → truck",saved.optString("zone"))
        val confirmed=input("Confirmed counts: Name=quantity, one per line",saved.optString("confirmed"))
        confirmed.isSingleLine=false;confirmed.minLines=3
        val note=input("Delivery note counts: Name=quantity, one per line",saved.optString("delivery"))
        note.isSingleLine=false;note.minLines=3
        val assessment=input("Operator review notes / corrections",saved.optString("review"))
        fun parse(raw:String):Map<String,Int>?{
            val rows=raw.lines().filter{it.isNotBlank()}
            val pairs=rows.map{line->val parts=line.split('=',limit=2);if(parts.size!=2)return null
                val key=parts[0].trim();val count=parts[1].trim().toIntOrNull()
                if(key.isBlank() || count==null || count<0)return null
                key to count}
            if(pairs.map{it.first.lowercase()}.distinct().size!=pairs.size)return null
            return pairs.toMap()
        }
        AlertDialog.Builder(a).setTitle("Tool 06 · Review stock session")
            .setView(android.widget.ScrollView(a).apply{addView(body)})
            .setPositiveButton("Compare and save"){_,_->
                val counted=parse(confirmed.text.toString());val expected=parse(note.text.toString())
                val choice=direction.text.toString().trim()
                if(counted==null || expected==null || choice !in listOf("Loading","Unloading") || zone.text.isBlank()){
                    AlertDialog.Builder(a).setMessage("Use Loading or Unloading, a zone and direction, and Name=quantity lines. Counts cannot be negative.").setPositiveButton("OK",null).show()
                    return@setPositiveButton
                }
                val result=(counted.keys+expected.keys).sorted().joinToString("\n"){name->
                    val actual=counted[name]?:0;val planned=expected[name]?:0
                    "$name: confirmed $actual / delivery note $planned (${actual-planned})"
                }.ifBlank{"No confirmed or delivery counts entered"}
                val record=JSONObject().put("direction",choice).put("zone",zone.text.toString().trim())
                    .put("confirmed",confirmed.text.toString()).put("delivery",note.text.toString())
                    .put("review",assessment.text.toString()).put("comparison",result)
                    .put("operatorConfirmed",true).put("observedEvents",events.size)
                write(a,uri,record)
                AlertDialog.Builder(a).setTitle("Saved $choice session").setMessage(result)
                    .setPositiveButton("Review footage",null).show()
            }.setNegativeButton("Cancel",null).show()
    }
}
