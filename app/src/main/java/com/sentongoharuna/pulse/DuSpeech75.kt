package com.sentongoharuna.pulse

import android.media.AudioFormat
import android.os.Handler
import android.os.Looper
import com.google.mlkit.nl.translate.*
import com.google.mlkit.common.model.*
import com.sentongoharuna.du.Device75
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.webrtc.audio.JavaAudioDeviceModule
import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipFile

/** Each endpoint recognises only its own outgoing app track. No ambient recorder or SIM audio. */
internal class DuSpeech75(private val a:IslandLanCallActivity,private val line:(String,String)->Unit,
    private val abort:()->Unit){
    private val main=Handler(Looper.getMainLooper())
    private val work=Executors.newSingleThreadExecutor()
    private val backlog=AtomicInteger()
    private val prefs=WorkflowSetup.prefs(a)
    private data class Pack(val name:String,val file:String,val code:String,val digest:String)
    private val packs=listOf(
        Pack("English · US","en-us-0.15","en","30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"),
        Pack("English · India","en-in-0.4","en","20663dcac4d5cb783a579c54d98339344a688e4ec6e1b4a4b059fd1235454cc7"),
        Pack("Français","fr-0.22","fr","cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad"),
        Pack("Español","es-0.42","es","09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f"))
    @Volatile private var pack=packs.find{it.file==prefs.getString("du92.speech","")}?:packs.first()
    val selected92 get()=pack.name
    private fun location(p:Pack)=File(a.noBackupFilesDir,if(p==packs.first())"du-speech-en15" else "du-speech-"+p.file)
    private val root get()=location(pack)
    fun choose92(){
        if(preparing||a.active()||current.isNotEmpty())return
        a.pick76("Spoken language · Wi-Fi download",packs.map{it.name+if(location(it).exists())" · installed" else " · up to 43 MB"}){i->
            if(!preparing && !a.active() && current.isEmpty()){
                stop();ready=false
                work.execute{model?.close();model=null}
                pack=packs[i]
                prefs.edit().putString("du92.speech",pack.file).apply()
                prepare(true)
            }
        }
    }
    private var model:Model?=null
    private var decoder:Recognizer?=null
    private var translator:Translator?=null
    private var preparing=false
    private var revision=0
    @Volatile private var destroyed=false
    @Volatile var ready=false
        private set
    @Volatile private var current=""
    @Volatile private var sending=false
    @Volatile private var generation=0
    private var epoch=-1
    var language=prefs.getString("du75.lang","").orEmpty()
        private set
    var translating=false
        private set
    private fun ui(fn:()->Unit){main.post{if(!destroyed && !a.isFinishing)fn()}}
    fun restore(){
        if(root.isDirectory)prepare(false)
        if(language.isNotEmpty())configure(language,false)
    }
    private fun download(){
        val zip=File(a.cacheDir,"du75-en-"+newDuId()+".zip")
        val dest=File(root.parentFile,"du75-build-"+newDuId())
        try{
            val digest=MessageDigest.getInstance("SHA-256")
            val conn=URL("https://alphacephei.com/vosk/models/vosk-model-small-${pack.file}.zip").openConnection()
            conn.connectTimeout=15000;conn.readTimeout=35000
            conn.getInputStream().buffered().use{input->zip.outputStream().use{out->
                val buf=ByteArray(65536);var total=0
                while(true){
                    val n=input.read(buf);if(n<0)break
                    total+=n;check(total<=50000000 && !destroyed)
                    digest.update(buf,0,n);out.write(buf,0,n)
                }
            }}
            check(Device75.hex(digest.digest())==pack.digest)
            dest.mkdirs()
            ZipFile(zip).use{archive->
                val entries=archive.entries()
                while(entries.hasMoreElements()){
                    val entry=entries.nextElement()
                    if(entry.isDirectory)continue
                    val path=File(dest,entry.name.substringAfter('/'))
                    check(path.canonicalPath.startsWith(dest.canonicalPath+"/"))
                    path.parentFile?.mkdirs()
                    archive.getInputStream(entry).use{input->path.outputStream().use{input.copyTo(it)}}
                }
            }
            check(File(dest,"am/final.mdl").isFile)
            check(dest.renameTo(root))
        }finally{zip.delete();dest.deleteRecursively()}
    }
    fun prepare(fetch:Boolean){
        if(preparing || ready || destroyed)return
        preparing=true
        if(fetch)a.show("Preparing ${pack.name} captions · up to 43 MB")
        work.execute{
            val ok=runCatching{
                if(!root.isDirectory && fetch)download()
                val m=Model(root.absolutePath)
                try{val test=Recognizer(m,16000f);test.setWords(true);test.close();model=m}
                catch(t:Throwable){m.close();throw t}
            }.isSuccess
            ready=ok
            ui{preparing=false;a.show(if(ok)"${pack.name} speech model checked" else "Speech unavailable · check Wi-Fi and model storage");a.routeChanged()}
        }
    }
    fun start(token:String){stop();current=token}
    fun transmit(on:Boolean){if(sending!=on){sending=on;generation++}}
    fun stop(){
        current="";generation++;sending=false
        if(!destroyed)work.execute{decoder?.close();decoder=null}
    }
    fun samples(sample:JavaAudioDeviceModule.AudioSamples){
        if(!destroyed && IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE && !IslandAppCallState.muted &&
            sample.audioFormat==AudioFormat.ENCODING_PCM_16BIT){
            val b=sample.data
            var high=0
            for(i in 1 until b.size step 8)high=maxOf(high,kotlin.math.abs(b[i].toInt()))
            Call76.level=(Call76.level*.68f+high.coerceAtMost(36)/36f*.32f)
        }
        val token=current;val gen=generation
        if(token.isEmpty() || !sending || !ready || destroyed || backlog.get()>50)return
        if(sample.audioFormat!=AudioFormat.ENCODING_PCM_16BIT || sample.channelCount!=1){
            ui{if(token==current)abort()};return
        }
        val data=sample.data.copyOf()
        val rate=sample.sampleRate
        backlog.incrementAndGet()
        try{work.execute{
            try{
                if(token!=current || gen!=generation || !sending || destroyed)return@execute
                if(epoch!=gen || decoder==null){
                    decoder?.close();decoder=null
                    decoder=Recognizer(requireNotNull(model),rate.toFloat()).apply{setWords(true)}
                    epoch=gen
                }
                val r=requireNotNull(decoder)
                if(r.acceptWaveForm(data,data.size)){
                    val result=JSONObject(r.result)
                    val words=result.optJSONArray("result")
                    val text=if(words!=null)(0 until words.length()).joinToString(" "){
                        val w=words.getJSONObject(it)
                        duSpoken75(w.optString("word"),w.optDouble("conf",0.0))
                    }else result.optString("text").takeIf{it.isNotBlank()}?.let{"[$it?]"}.orEmpty()
                    if(text.isNotBlank())ui{if(token==current && gen==generation && sending)line(token,((if(pack.code=="en")"" else "[${pack.code}] ")+text).take(1200))}
                }
            }catch(t:Throwable){ui{if(token==current)abort()}}
            finally{data.fill(0);backlog.decrementAndGet()}
        }}catch(e:java.util.concurrent.RejectedExecutionException){data.fill(0);backlog.decrementAndGet()}
    }
    fun languages(){
        val codes=TranslateLanguage.getAllLanguages().filter{it!="en"}.sortedBy{java.util.Locale.forLanguageTag(it).displayLanguage}
        val names=codes.map{java.util.Locale.forLanguageTag(it).displayLanguage}
        android.app.AlertDialog.Builder(a).setTitle("English captions · download over Wi-Fi")
            .setItems((listOf("Original only")+names).toTypedArray()){_,i->
                if(a.active())return@setItems
                configure(if(i==0)"" else codes[i-1],true)
            }.show()
    }
    private fun configure(code:String,fetch:Boolean){
        val rev=++revision
        translator?.close();translator=null;translating=false
        language=code;prefs.edit().putString("du75.lang",code).apply()
        if(code.isBlank()){a.show("Original English captions only");return}
        val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage("en").setTargetLanguage(code).build())
        translator=client
        fun unavailable(){
            if(rev==revision && !destroyed){
                translating=false;a.show("Offline translation unavailable · download before calling")
            }
        }
        fun verify(){
            if(rev!=revision || destroyed)return
            client.translate("Ready").addOnSuccessListener{
                if(rev==revision && !destroyed){translating=true;a.show("Translation tested · $code · check original wording")}
            }.addOnFailureListener{unavailable()}
        }
        if(fetch){
            a.show("Waiting for Wi-Fi · downloading $code")
            client.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build())
                .addOnSuccessListener{verify()}.addOnFailureListener{unavailable()}
        }else RemoteModelManager.getInstance().isModelDownloaded(TranslateRemoteModel.Builder(code).build())
            .addOnSuccessListener{if(it)verify() else unavailable()}.addOnFailureListener{unavailable()}
    }
    fun translate(token:String,text:String,receive:(String)->Unit){
        if(language.isEmpty() || token!=current || text.startsWith("[es] ") || text.startsWith("[fr] "))return
        if(!translating){receive("Translation unavailable offline");return}
        translator?.translate(text)?.addOnSuccessListener{if(token==current)receive(it)}
            ?.addOnFailureListener{if(token==current)receive("Translation unavailable offline")}
    }
    fun remove(){
        stop();ready=false
        work.execute{model?.close();model=null;packs.forEach{location(it).deleteRecursively()};ready=false}
        if(language.isNotEmpty())RemoteModelManager.getInstance().deleteDownloadedModel(TranslateRemoteModel.Builder(language).build())
        configure("",false)
    }
    fun close(){
        stop();destroyed=true;revision++;translator?.close()
        work.execute{model?.close();model=null};work.shutdown()
    }
}
