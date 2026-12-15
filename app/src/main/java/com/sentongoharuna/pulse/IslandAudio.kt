package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.speech.*
import java.util.Locale
import kotlin.math.*

/** A sustained high floor is a warning, not a classification of the sound source. */
internal class IslandAudio {
    private var peakStart=-1L
    private var quietStart=-1L
    private var highStart=-1L
    private var last=-1L
    fun reset(){peakStart=-1;quietStart=-1;highStart=-1;last=-1}
    fun sample(amp:Double?,now:Long):String?{
        if(amp==null){reset();return null}
        if(now-last>1500 || now<last)reset()
        last=now
        fun since(condition:Boolean,was:Long)=if(!condition)-1L else if(was<0)now else was
        peakStart=since(amp>=.985,peakStart)
        quietStart=since(amp<=.0032,quietStart)
        highStart=since(amp>.35,highStart)
        return when{
            peakStart>=0 && now-peakStart>=180 -> "Clipping risk"
            quietStart>=0 && now-quietStart>=3500 -> "Check silence"
            highStart>=0 && now-highStart>=2500 -> "Loud background?"
            else -> null
        }
    }
}

internal object IslandMarks {
    private fun prefs(c:Context)=c.duSharedPreferences("island_moments",Context.MODE_PRIVATE)
    fun read(c:Context,u:Uri)=prefs(c).getString(u.toString(),null).orEmpty().split(',').mapNotNull{it.toLongOrNull()}
    @Synchronized fun add(c:Context,u:Uri,times:List<Long>){
        if(times.isEmpty())return
        val all=(read(c,u)+times).filter{it>=0L}.distinct().sorted()
        prefs(c).edit().putString(u.toString(),all.joinToString(",")).apply()
    }
    fun jump(a:Activity,u:Uri,time:Long){
        a.startActivity(Intent(a,DevelopUgandaStoryPlayerActivity::class.java)
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,u.toString())
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,"Marked take")
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_START_MS,time))
    }
    fun spoken(words:List<Pair<Long,String>>):List<Long>{
        val flat=words.sortedBy{it.first}.flatMap{(t,w)->w.lowercase(Locale.ROOT).split(Regex("[^a-z]+")).filter{it.isNotEmpty()}.map{t to it}}
        return flat.zipWithNext().mapNotNull{(a,b)->
            if(a.second=="mark" && b.second=="moment" && b.first-a.first<=1500L)a.first else null
        }.distinct()
    }
    fun scan(c:Context,p:DevelopUgandaCameraPage,uri:Uri){
        val app=c.applicationContext
        val job=IslandActivityCentre.begin("Finding voice marks",p)
        if(Build.VERSION.SDK_INT<34 || !runCatching{SpeechRecognizer.isOnDeviceRecognitionAvailable(app)}.getOrDefault(false)){
            IslandActivityCentre.end(job,"Word timing unavailable")
            return
        }
        DevelopUgandaTranscriptEngine.transcribe(app,uri){result->
            val found=spoken(result.wordTimes)
            add(app,uri,found)
            IslandActivityCentre.end(job,when{
                result.wordTimes.isEmpty()->"No voice timing"
                found.isEmpty()->"No spoken marks"
                else->"Voice marks  "+found.size
            })
        }
    }
}

/** One explicit listening session. Stop before capture so the camera keeps its own audio source. */
internal class IslandVoice(private val host:Activity,private val say:(String)->Unit,private val action:(String)->Unit) {
    private var active:SpeechRecognizer?=null
    val listening get()=active!=null
    private val handler=Handler(Looper.getMainLooper())
    private val timeout=Runnable{stop();say("Voice timed out")}
    fun stop(){
        handler.removeCallbacks(timeout)
        val r=active;active=null
        runCatching{r?.cancel();r?.destroy()}
    }
    fun start(){
        if(active!=null){stop();say("Voice off");return}
        if(host.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            say("Allow microphone access");return
        }
        if(Build.VERSION.SDK_INT<31 || !runCatching{SpeechRecognizer.isOnDeviceRecognitionAvailable(host)}.getOrDefault(false)){
            say("No offline speech");return
        }
        try{
            val r=SpeechRecognizer.createOnDeviceSpeechRecognizer(host)
            active=r
            r.setRecognitionListener(object:RecognitionListener{
                override fun onReadyForSpeech(params:Bundle?){if(active===r)say("Listening…")}
                override fun onError(error:Int){if(active===r){stop();say("Voice unavailable · "+error)}}
                override fun onResults(results:Bundle?){
                    if(active!==r)return
                    val cmd=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        ?.lowercase(Locale.ROOT)?.trim()?.trimEnd('.','!','?')
                    stop()
                    if(host.hasWindowFocus())when(cmd){
                        "start recording","record video" -> action("Start video")
                        "take photo","take a photo" -> action("Take photo")
                        "switch lens","flip camera" -> action("Switch lens")
                        "review" -> action("Review")
                        else -> say("Command not recognised")
                    }
                }
                override fun onBeginningOfSpeech(){}
                override fun onRmsChanged(rmsdB:Float){}
                override fun onBufferReceived(buffer:ByteArray?){}
                override fun onEndOfSpeech(){}
                override fun onPartialResults(partialResults:Bundle?){}
                override fun onEvent(eventType:Int,params:Bundle?){}
            })
            handler.postDelayed(timeout,12000L)
            say("Starting voice…")
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true))
        }catch(_:Exception){stop();say("Voice unavailable")}
    }
}
