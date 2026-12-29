package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.net.URL
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.roundToLong

/** Recognition reads only the selected recording. No audio, file names or text leave the phone. */
internal object InterviewSpeech123{
    data class Pack(val name:String,val slug:String,val sha:String){
        fun folder(c:Context)=File(c.noBackupFilesDir,"interview-asr-"+slug)
    }
    val packs=listOf(
        Pack("US English","en-us-0.15","30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"),
        Pack("Indian English","en-in-0.4","20663dcac4d5cb783a579c54d98339344a688e4ec6e1b4a4b059fd1235454cc7"),
        Pack("Français","fr-0.22","cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad"),
        Pack("Español","es-0.42","09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f"))
    private val voices=Pack("Voice matching","spk-0.4","a74d8f51144484813e16af689bb0f916b7a111e2347f467c4933c1166097b5a7")
    private fun checkpoint()=InterviewSafety122.checkpoint()
    private fun prepare(c:Context,p:Pack,progress:(String)->Unit):File{
        val dir=p.folder(c)
        if(dir.isDirectory)return dir
        check(c.noBackupFilesDir.usableSpace>200_000_000){"Free 200 MB for the speech model."}
        val zip=File(c.cacheDir,"asr-"+UUID.randomUUID()+".zip")
        val tmp=File(c.noBackupFilesDir,"asr-"+UUID.randomUUID())
        try{
            val input=if(p==voices)c.assets.open("interview-speaker124.zip") else if(p==packs.first()){
                progress("Preparing offline English…")
                c.assets.open("interview-en123.zip")
            }else{
                progress("Downloading language model…")
                URL("https://alphacephei.com/vosk/models/vosk-model-small-"+p.slug+".zip")
                    .openConnection().apply{connectTimeout=15000;readTimeout=25000}.getInputStream()
            }
            val buffer=ByteArray(65536)
            input.use{data->zip.outputStream().use{out->
                var count=0
                while(true){
                    checkpoint()
                    val n=data.read(buffer)
                    if(n<0)break
                    count+=n;check(count<=50_000_000)
                    out.write(buffer,0,n)
                }
            }}
            check(zip.inputStream().use{Delivery122.digest(it,::checkpoint)}==p.sha){"Speech model checksum failed. Retry setup."}
            check(tmp.mkdirs())
            ZipInputStream(zip.inputStream().buffered()).use{data->
                while(true){
                    val entry=data.nextEntry?:break
                    if(entry.isDirectory)continue
                    val file=File(tmp,entry.name.substringAfter('/'))
                    check(file.canonicalPath.startsWith(tmp.canonicalPath+"/"))
                    file.parentFile?.mkdirs()
                    file.outputStream().use{out->
                        while(true){
                            checkpoint()
                            val n=data.read(buffer)
                            if(n<0)break
                            out.write(buffer,0,n)
                        }
                    }
                }
            }
            check(File(tmp,if(p==voices)"final.ext.raw" else "am/final.mdl").isFile && tmp.renameTo(dir))
            return dir
        }finally{zip.delete();tmp.deleteRecursively()}
    }
    fun recognize(c:Context,book:Book121,pack:Pack,identify:Boolean,progress:(String)->Unit):Script123{
        checkpoint()
        val dir=prepare(c,pack,progress)
        val speakerDir=if(identify)prepare(c,voices,progress) else null
        val groups=InterviewVoice124()
        progress("Loading "+pack.name+"…")
        val model=Model(dir.absolutePath)
        val words=ArrayList<Word123>()
        try{
            checkpoint()
            val speaker=speakerDir?.let{org.vosk.SpeakerModel(it.absolutePath)}
            try{
            val decoder=if(speaker==null)Recognizer(model,16000f) else Recognizer(model,16000f,speaker)
            try{
                decoder.setWords(true)
                var mono:Mono123?=null
                var rate=0
                var channels=0
                var samples=0L
                // Vosk times count PCM samples. Retain source PTS across gaps and late audio starts.
                val anchors=mutableListOf<Pair<Long,Long>>()
                fun source(ms:Long):Long{
                    val index=anchors.binarySearchBy(ms){it.first}
                    val anchor=anchors[if(index<0)maxOf(0,-index-2) else index]
                    return (ms-anchor.first+anchor.second).coerceIn(0,book.duration)
                }
                fun read(json:String){
                    val segment=JSONObject(json)
                    val list=segment.optJSONArray("result")?:return
                    val vector=segment.optJSONArray("spk")
                    val label=if(vector==null)"" else groups.label(
                        DoubleArray(vector.length()){vector.optDouble(it)},segment.optInt("spk_frames"))
                    for(i in 0 until list.length()){
                        val w=list.getJSONObject(i)
                        val text=w.optString("word").trim()
                        val start=maxOf(words.lastOrNull()?.end?:0,source((w.getDouble("start")*1000).roundToLong()))
                        val end=source((w.getDouble("end")*1000).roundToLong())
                        if(text.isNotEmpty() && end>start)words.add(Word123(start,end,text,w.optDouble("conf",0.0)<.75,label))
                    }
                }
                val result=AudioProof56.inspect(c,Uri.parse(book.source),{pc->
                    checkpoint();progress("Transcribing   ·   $pc%   /   "+words.size+" words")
                }){data,bytes,pts,hz,n->
                    checkpoint()
                    if(mono==null){rate=hz;channels=n;mono=Mono123(hz,n)}
                    check(rate==hz && channels==n){"Audio format changed during this take."}
                    val at=samples/16
                    val prev=anchors.lastOrNull()
                    if(prev==null || kotlin.math.abs(pts/1000-(at-prev.first+prev.second))>80)anchors.add(at to pts/1000)
                    val pcm=requireNotNull(mono).convert(data,bytes)
                    samples+=pcm.size/2
                    if(pcm.isNotEmpty() && decoder.acceptWaveForm(pcm,pcm.size))read(decoder.result)
                }
                check(result!=null && samples>0){"No decodable audio track."}
                checkpoint()
                read(decoder.finalResult)
            }finally{decoder.close()}
            }finally{speaker?.close()}
        }finally{model.close()}
        check(words.isNotEmpty()){"No speech recognized. Check language and audio."}
        return Script123(words)
    }
}
