package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.util.Base64
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

internal object ScanRead108{
    private fun languages(lines:List<String>):List<String>{
        val id=LanguageIdentification.getClient()
        val result=linkedSetOf<String>()
        try{
            val samples=listOf(lines.joinToString(" ").take(600))+lines.filter{s->s.count{it.isLetter()}>=16}.distinct().take(24)
            for(s in samples){
                scannerReady108()
                val tag=runCatching{Tasks.await(id.identifyLanguage(s),2,TimeUnit.SECONDS)}.getOrNull()
                if(tag!=null && tag!="und")result+=tag
            }
        }finally{id.close()}
        return result.toList()
    }
    val scripts=listOf("Latin","Chinese","Devanagari","Japanese","Korean")
    fun local(image:Bitmap,positions:MutableList<Ink108>?=null,script:Int=0):Reading108{
        scannerReady108()
        val client=when(script){
            1->TextRecognition.getClient(com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions.Builder().build())
            2->TextRecognition.getClient(com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions.Builder().build())
            3->TextRecognition.getClient(com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions.Builder().build())
            4->TextRecognition.getClient(com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions.Builder().build())
            else->TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }
        val out=Reading108.Writer()
        try{
            val read=Tasks.await(client.process(InputImage.fromBitmap(image,0)),35,TimeUnit.SECONDS)
            for(block in read.textBlocks){
                for(line in block.lines){
                    scannerReady108()
                    if(out.text.isNotEmpty())out.text.append('\n')
                    var from=0
                    for(word in line.elements){
                        word.boundingBox?.let{box->
                            val w=image.width.toFloat();val h=image.height.toFloat()
                            positions?.add(Ink108(word.text,box.left/w,box.top/h,box.right/w,box.bottom/h))
                        }
                        val at=line.text.indexOf(word.text,from)
                        if(at<0)continue
                        out.text.append(line.text.substring(from,at))
                        out.append(word.text,word.confidence,word.symbols.map{it.text to it.confidence})
                        from=at+word.text.length
                    }
                    out.text.append(line.text.substring(from))
                }
            }
        }finally{client.close()}
        val tags=if(out.text.isBlank())emptyList() else runCatching{languages(out.text.lines())}.getOrDefault(emptyList())
        scannerReady108()
        return out.result(tags)
    }
    // Only called from the explicit single-page consent button. Never store the key or response.
    val hints="af ar bg bn ca cs da de el en es et fi fil fr he hi hr hu id it ja ko lt lv ms nl no pl pt ro ru sk sl sv sw ta th tr uk vi zh".split(" ")
    fun remote(image:Bitmap,key:String,hint:String?=null):Reading108{
        scannerReady108()
        require(key.matches(Regex("[A-Za-z0-9_-]{12,160}")))
        val bytes=ByteArrayOutputStream()
        check(image.compress(Bitmap.CompressFormat.JPEG,92,bytes))
        require(hint==null || hint in hints)
        val context=if(hint==null)"" else ""","imageContext":{"languageHints":["$hint"]}"""
        val body=("{\"requests\":[{\"image\":{\"content\":\""+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP)+
            "\"},\"features\":[{\"type\":\"DOCUMENT_TEXT_DETECTION\"}]$context}]}").toByteArray()
        val connection=URL("https://vision.googleapis.com/v1/images:annotate").openConnection() as HttpsURLConnection
        try{
            connection.apply{
                requestMethod="POST";doOutput=true;instanceFollowRedirects=false;useCaches=false
                connectTimeout=10000;readTimeout=25000
                setRequestProperty("Content-Type","application/json")
                setRequestProperty("X-Goog-Api-Key",key)
                setFixedLengthStreamingMode(body.size)
            }
            scannerReady108()
            connection.outputStream.use{stream->
                for(i in body.indices step 32768){
                    scannerReady108()
                    stream.write(body,i,minOf(32768,body.size-i))
                }
            }
            check(connection.responseCode==200)
            val response=connection.inputStream.bufferedReader().use{reader->
                val data=StringBuilder()
                val buffer=CharArray(8192)
                while(true){
                    scannerReady108()
                    val n=reader.read(buffer);if(n<0)break
                    require(data.length+n<=6000000)
                    data.append(buffer,0,n)
                }
                JSONObject(data.toString()).getJSONArray("responses").getJSONObject(0)
            }
            check(!response.has("error"))
            return parse(response.optJSONObject("fullTextAnnotation")?:JSONObject())
        }finally{connection.disconnect()}
    }
    private fun JSONObject.children(key:String):List<JSONObject>{
        val array=optJSONArray(key)?:return emptyList()
        return List(array.length()){array.getJSONObject(it)}
    }
    private fun JSONObject.confidence()=optDouble("confidence",Double.NaN).toFloat().takeIf{it.isFinite()}
    fun parse(doc:JSONObject):Reading108{
        val out=Reading108.Writer()
        val tags=linkedSetOf<String>()
        fun languagesAt(o:JSONObject){
            o.optJSONObject("property")?.children("detectedLanguages")?.forEach{
                val code=it.optString("languageCode")
                if(code.isNotBlank() && code!="und")tags+=code
            }
        }
        for(page in doc.children("pages")){
            languagesAt(page)
            for(block in page.children("blocks"))for(para in block.children("paragraphs")){
                languagesAt(para)
                for(word in para.children("words")){
                    languagesAt(word)
                    val symbols=word.children("symbols")
                    val value=symbols.map{it.optString("text") to it.confidence()}
                    out.append(value.joinToString(""){it.first},word.confidence(),value)
                    when(symbols.lastOrNull()?.optJSONObject("property")?.optJSONObject("detectedBreak")?.optString("type")){
                        "LINE_BREAK","EOL_SURE_SPACE"->out.text.append('\n')
                        "SPACE","SURE_SPACE"->out.text.append(' ')
                        "HYPHEN"->out.text.append("-\n")
                    }
                }
                if(out.text.lastOrNull()!='\n')out.text.append('\n')
            }
        }
        if(out.text.isBlank())out.text.append(doc.optString("text"))
        return out.result(tags.toList())
    }
}
