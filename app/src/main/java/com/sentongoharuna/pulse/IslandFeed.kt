package com.sentongoharuna.pulse

import android.app.Activity
import android.net.Uri
import android.os.SystemClock
import androidx.camera.video.AudioStats
import androidx.camera.video.RecordingStats
import java.util.WeakHashMap
import kotlin.math.log10

/** Main-thread state owned by one viewfinder. Never opens a mic, camera or file. */
internal class IslandFeed private constructor(private val app:android.content.Context) {
    var page=DevelopUgandaCameraPage.MAIN
    var picture31:Detail28?=null
    var format40=""
    var dimensions:String?=null
    var targetBits=0
    var gaps:Long?=null
    var fps:Double?=null
    private var began=0L
    var duration=0L
    var speed=1.0
    val moments=mutableListOf<Long>()
    private val sound=IslandAudio()
    var audioWarning:String?=null
    fun elapsed()=if(duration>0)duration else (SystemClock.elapsedRealtime()-began).coerceAtLeast(0L)
    fun mark():Long? {
        if(!recording || event?.label=="Saving video")return null
        val ms=(elapsed()*speed).toLong()
        if(moments.lastOrNull()?.let{ms-it<350}==true)return null
        Setup45.record(app,page,3)
        moments+=ms
        StudioLive19.add(app,page,ms,"Marked moment")
        return ms
    }
    fun mbps()=if(duration>=1000L && bytes>0)bytes*0.008/duration else null
    fun remaining(free:Long?):String?{
        free ?:return null
        val rate=mbps()?.takeIf{recording} ?: targetBits.takeIf{it>0}?.div(1e6) ?:return null
        val minutes=((free-128_000_000L).coerceAtLeast(0)*8.0/(rate*1e6*60)).toLong()
        return if(minutes==0L)"<1 min left" else "~"+minutes+" min left"
    }
    private fun remember(u:Uri?,photo:Boolean){
        if(u==null || u==Uri.EMPTY)return
        History93.record(if(photo)"Photo saved" else "Recording saved","Gallery")
        Pulse62.saved(app,page,photo,duration)
        val key="is18.last."+page.name
        WorkflowSetup.prefs(app).edit().putString(key,u.toString()).putBoolean(key+".photo",photo).apply()
    }
    data class Event(val label:String,val fraction:Float?,val until:Long,val failed:Boolean=false,val saved:Uri?=null,val photo:Boolean=false)
    var event:Event?=null
        private set
    var peakAt=0L
        private set
    var level:Double?=null
        private set
    val history=FloatArray(15)
    var recording=false
        private set
    var bytes=0L
        private set
    private var sequence=0
    private val roll19=StudioRoll19(app)
    var serial20=0
    var engine20:java.lang.ref.WeakReference<Engine20>?=null
    private var lastAudioValue=-1L
    private var advancedAt=0L
    private var audioSource=""
    private val counter by lazy { AudioStats::class.java.methods.firstOrNull{it.parameterCount==0 && it.name=="getAudioTimestampNanos"}
        ?:AudioStats::class.java.methods.firstOrNull{it.parameterCount==0 && it.name=="getAudioBytesRecorded"} }
    val audioStall54 get()=recording && lastAudioValue>=0 && duration-advancedAt>2000
    fun audioReport54()=when{
        !recording->"Audio timing is checked in the saved MP4."
        lastAudioValue<0->"Audio timestamps unavailable. Check the saved file."
        audioStall54->audioSource+" stalled. Check the saved file."
        else->audioSource+"    "+lastAudioValue
    }
    var pcm33:Meter33?=null
    var mic32="MIC"
    private var routeAt32=-10000L
    var sound32=SoundLog9732()
        private set
    var slate32:org.json.JSONObject?=null
        private set
    fun begin(){
        val store32=FieldStore9732(app,page)
        sound32=SoundLog9732().also{it.risk=store32.read("risk",-2);it.floor=store32.read("floor",-42)}
        routeAt32=-10000L;mic32="MIC"
        slate32=store32.begin().put("camera",listOf(page.name,format40,dimensions.orEmpty()).joinToString(" "))
        lastAudioValue=-1;advancedAt=0
        Setup45.record(app,page,2)
        serial20++
        engine20?.get()?.begin20()
        StudioLive19.begin(page);roll19.start(page)
        began=SystemClock.elapsedRealtime();duration=0;moments.clear();sound.reset();audioWarning=null;fps=null;gaps=null
        sequence++; recording=true; Routes102.start(app,page.name); event=null; bytes=0;peakAt=0L;level=null;history.fill(0f)
    }
    fun sample(stats:RecordingStats){
        if(!recording)return
        Routes102.beat(page.name)
        bytes=stats.numBytesRecorded
        duration=stats.recordedDurationNanos/1_000_000L
        val audio=stats.audioStats
        val value=runCatching{(counter?.invoke(audio) as? Number)?.toLong()}.getOrNull()
        if(value!=null && value>=0 && audio.audioState==AudioStats.AUDIO_STATE_ACTIVE && value!=lastAudioValue){
            audioSource=if(counter?.name?.contains("Bytes")==true)"Audio bytes" else "Audio time (ns)"
            lastAudioValue=value;advancedAt=duration
        }
        val peak=audio.audioAmplitude.takeIf {audio.audioState==AudioStats.AUDIO_STATE_ACTIVE && it.isFinite() && it>=0.0}
        level=peak?.coerceAtMost(1.0)
        peakAt=SystemClock.elapsedRealtime()
        sound32.add(level,duration)
        if(peakAt-routeAt32>2000){
            routeAt32=peakAt
            mic32=if(level==null)"No level" else Review32.route(app)
        }
        audioWarning=sound.sample(level,peakAt)
        System.arraycopy(history,1,history,0,history.size-1)
        history[history.lastIndex]=if(peak==null)0f else ((20*log10(peak.coerceAtLeast(.001))+60)/60).toFloat().coerceIn(0f,1f)
    }
    fun saving(){event=Event("Saving video",null,SystemClock.elapsedRealtime()+30000L)}
    fun finalStats32(stats:RecordingStats){
        bytes=stats.numBytesRecorded
        duration=stats.recordedDurationNanos/1_000_000L
    }
    fun video(uri:Uri?,file32:Uri?=null){
        if(recording)slate32?.let{entry->
            runCatching{FieldStore9732(app,page).commit(entry,file32?:uri,duration,bytes,sound32,moments)}
        }
        slate32=null
        val completed=recording
        if(completed)Routes102.finish(app,page.name,duration,bytes,uri!=null&&uri!=Uri.EMPTY)
        if(completed)engine20?.get()?.end20(uri)
        StudioLive19.finish(app,page,uri,duration);roll19.end(uri)
        recording=false
        event=outcome(uri,false)
        remember(uri,false)
        if(uri!=null && uri!=Uri.EMPTY){
            if(Studio41.on(app,page,94))runCatching{
                val settings=Detail28.prefs(app,page)
                val old=org.json.JSONArray(settings.getString("takes45","[]"))
                val list=org.json.JSONArray()
                val label=android.text.format.DateFormat.format("dd MMM HH:mm:ss",System.currentTimeMillis()).toString()+
                    " · "+page.name+" · "+(duration/1000)+" s"
                list.put(org.json.JSONObject().put("label",label).put("uri",uri.toString()))
                for(i in 0 until minOf(11,old.length()))if(old.getJSONObject(i).optString("uri")!=uri.toString())list.put(old.get(i))
                settings.edit().putString("takes45",list.toString()).apply()
            }
            IslandMarks.add(app,uri,moments)
            val flags=IslandOptions(WorkflowSetup.prefs(app),page)
            if(completed && flags.on("enabled") && flags.on("marks") && flags.on("voice") && flags.on("voiceMarks"))
                IslandMarks.scan(app,page,uri)
        }
    }
    fun photoStart():Int {sequence++;event=null;return sequence}
    fun photoStep(token:Int,title:String,count:Int=0,total:Int=0){
        if(token==sequence)event=Event(title,if(total>0)count.toFloat()/total else null,SystemClock.elapsedRealtime()+65000L,photo=true)
    }
    fun photoDone(token:Int,uri:Uri?) { if(token==sequence){event=outcome(uri,true);remember(uri,true);StudioLive19.add(app,page,0L,if(uri==null)"Photo failed" else "Photo saved")} }
    private fun outcome(uri:Uri?,photo:Boolean):Event{
        val valid=uri?.takeUnless { it==Uri.EMPTY }
        return Event(if(valid==null)"Check save" else if(photo)"Photo saved" else "Video saved",
            if(valid==null)null else 1f,SystemClock.elapsedRealtime()+3600L,valid==null,valid,photo)
    }
    companion object {
        private val owners=WeakHashMap<Activity,IslandFeed>()
        fun forHost(a:Activity)=owners.getOrPut(a){IslandFeed(a.applicationContext)}
    }
}
