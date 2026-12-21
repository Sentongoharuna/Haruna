package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.util.AtomicFile
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Operator-confirmed identity. A visual reference is optional and never treated as barcode proof. */
internal object StockDesk64 {
    private fun file(a:DevelopUgandaCameraActivity)=AtomicFile(File(a.noBackupFilesDir,"tool06-stock-v1.json"))
    private fun read(a:DevelopUgandaCameraActivity):JSONArray=runCatching{
        JSONArray(file(a).readFully().decodeToString())
    }.getOrDefault(JSONArray())
    private fun write(a:DevelopUgandaCameraActivity,items:JSONArray){
        val f=file(a);val stream=f.startWrite()
        try{stream.write(items.toString().toByteArray());f.finishWrite(stream)}
        catch(e:Exception){f.failWrite(stream);throw e}
    }
    private fun field(a:DevelopUgandaCameraActivity,hint:String)=EditText(a).apply{
        this.hint=hint;isSingleLine=true
    }
    private fun panel(a:DevelopUgandaCameraActivity)=LinearLayout(a).apply{
        orientation=LinearLayout.VERTICAL;setPadding(24,12,24,12)
    }
    private fun safe(s:String)=s.trim().replace(Regex("[\\r\\n\\t]")," ").take(90)
    fun open(a:DevelopUgandaCameraActivity){
        val items=read(a)
        val labels=(0 until items.length()).map{ i->items.getJSONObject(i).let{row->
            "${row.optString("name")}  ·  ${row.optString("barcode").ifBlank{"no barcode"}}"
        }}.toTypedArray()
        AlertDialog.Builder(a).setTitle("Tool 06 · Stock catalogue")
            .setMessage("Pair a saved visual reference with a stock name and barcode. Confirm identity before counting stock.")
            .setItems(labels){_,i->edit(a,i)}
            .setPositiveButton("Add stock item"){_,_->edit(a,-1)}
            .setNeutralButton("Scan current frame"){_,_->scan(a)}
            .setNegativeButton("Close",null).show()
    }
    private fun edit(a:DevelopUgandaCameraActivity,index:Int){
        val current=read(a).optJSONObject(index)
        val body=panel(a)
        val name=field(a,"Stock name").apply{setText(current?.optString("name").orEmpty())}
        val barcode=field(a,"Barcode number or text").apply{setText(current?.optString("barcode").orEmpty())}
        val reference=field(a,"Saved visual reference name (optional)").apply{
            setText(current?.optString("reference").orEmpty())
        }
        val known=ObjectReferenceMemory.all(a).filter{it.category!="PERSON"}.map{it.name}.distinct()
        body.addView(name);body.addView(barcode);body.addView(reference)
        body.addView(TextView(a).apply{text="Saved image names: ${known.joinToString().ifBlank{"None yet. Use Scan frame and name in Tool 06."}}"})
        AlertDialog.Builder(a).setTitle(if(index<0)"Add stock" else "Edit stock")
            .setView(ScrollView(a).apply{addView(body)})
            .setPositiveButton("Save"){_,_->
                val n=safe(name.text.toString());val b=safe(barcode.text.toString());val r=safe(reference.text.toString())
                if(n.isBlank()){android.widget.Toast.makeText(a,"Stock name required",android.widget.Toast.LENGTH_LONG).show();return@setPositiveButton}
                if(r.isNotBlank() && r !in known){android.widget.Toast.makeText(a,"Save the visual reference first",android.widget.Toast.LENGTH_LONG).show();return@setPositiveButton}
                val items=read(a);val next=JSONArray()
                for(i in 0 until items.length())if(i!=index)next.put(items.getJSONObject(i))
                next.put(JSONObject().put("name",n).put("barcode",b).put("reference",r))
                write(a,next)
            }.setNeutralButton(if(index<0)"Scan" else "Remove") {_,_->
                if(index<0)scan(a) else {val items=read(a);val next=JSONArray();for(i in 0 until items.length())if(i!=index)next.put(items.getJSONObject(i));write(a,next)}
            }.setNegativeButton("Cancel",null).show()
    }
    fun scan(a:DevelopUgandaCameraActivity){
        val bitmap:Bitmap=a.studioPreview().bitmap ?: run{
            android.widget.Toast.makeText(a,"Wait for the camera preview",android.widget.Toast.LENGTH_LONG).show();return
        }
        val image=InputImage.fromBitmap(bitmap,0)
        val barcode=BarcodeScanning.getClient()
        val ocr=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val barTask=barcode.process(image)
        val textTask=ocr.process(image)
        com.google.android.gms.tasks.Tasks.whenAllComplete(barTask,textTask).addOnCompleteListener{
            val codes=runCatching{barTask.result.mapNotNull{it.rawValue}.distinct()}.getOrDefault(emptyList())
            val printed=runCatching{textTask.result.text}.getOrDefault("").lines().map(::safe).filter{it.isNotBlank()}.take(12)
            barcode.close();ocr.close()
            Thread({
                val visual=runCatching{
                    val saved=ObjectReferenceMemory.all(a)
                    DevelopUgandaTypedDetector(a.applicationContext).use{detector->
                        detector.scanCandidates(bitmap).mapNotNull{subject->
                            if(subject.category=="PERSON")null else runCatching{
                                val signature=ObjectReferenceMemory.signature(bitmap,subject.bounds)
                                ObjectReferenceMemory.match(subject.category,signature,saved)?.name
                            }.getOrNull()
                        }.distinct()
                    }
                }.getOrDefault(emptyList())
                bitmap.recycle()
                a.runOnUiThread{
                    if(a.isFinishing || a.isDestroyed)return@runOnUiThread
                    val items=read(a)
                    val matches=(0 until items.length()).map{items.getJSONObject(it)}.filter{it.optString("barcode") in codes && it.optString("barcode").isNotBlank()}
                    val summary=buildString {
                appendLine("Barcode: ${codes.joinToString().ifBlank{"none readable"}}")
                appendLine("Printed text: ${printed.joinToString(" · ").ifBlank{"none readable"}}")
                appendLine("Catalogue barcode match: ${matches.joinToString{it.optString("name")}.ifBlank{"none"}}")
                appendLine("Saved visual reference: ${visual.joinToString().ifBlank{"no reliable match"}}")
                matches.forEach { row ->
                    val name=row.optString("name");val reference=row.optString("reference")
                    val textAgrees=printed.any{it.contains(name,true)}
                    val imageAgrees=reference.isNotBlank() && reference in visual
                    appendLine("$name: ${if(textAgrees)"printed name agrees" else "printed name unconfirmed"}; ${if(imageAgrees)"visual match agrees" else "visual match unconfirmed"}")
                    if(visual.isNotEmpty() && !imageAgrees)appendLine("DISCREPANCY: barcode and saved visual match disagree")
                }
                if(matches.size>1)appendLine("DISCREPANCY: barcode belongs to multiple catalogue entries")
                if(matches.isEmpty() && codes.isNotEmpty())appendLine("DISCREPANCY: barcode not in catalogue")
                append("Review the item in frame before confirming. OCR and barcode alone do not verify a visual match.")
                    }
                    AlertDialog.Builder(a).setTitle("Stock identity scan").setMessage(summary)
                        .setPositiveButton("Catalogue"){_,_->open(a)}.setNegativeButton("Close",null).show()
                }
            },"tool06-stock-visual").start()
        }
    }
}
