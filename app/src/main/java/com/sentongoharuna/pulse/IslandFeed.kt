package com.sentongoharuna.pulse

import android.app.Activity
import android.net.Uri
import android.os.SystemClock
import androidx.camera.video.AudioStats
import androidx.camera.video.RecordingStats
import java.util.WeakHashMap
import kotlin.math.log10

/** Main-thread state owned by one viewfinder. Never opens a mic, camera or file. */
internal class IslandFeed {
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
    fun begin(){
        sequence++; recording=true; event=null; bytes=0;peakAt=0L;level=null;history.fill(0f)
    }
    fun sample(stats:RecordingStats){
        if(!recording)return
        bytes=stats.numBytesRecorded
        val audio=stats.audioStats
        val peak=audio.audioAmplitude.takeIf {audio.audioState==AudioStats.AUDIO_STATE_ACTIVE && it.isFinite() && it>=0.0}
        level=peak?.coerceAtMost(1.0)
        peakAt=SystemClock.elapsedRealtime()
        System.arraycopy(history,1,history,0,history.size-1)
        history[history.lastIndex]=if(peak==null)0f else ((20*log10(peak.coerceAtLeast(.001))+60)/60).toFloat().coerceIn(0f,1f)
    }
    fun saving(){event=Event("Saving video",null,SystemClock.elapsedRealtime()+30000L)}
    fun video(uri:Uri?){
        recording=false
        event=outcome(uri,false)
    }
    fun photoStart():Int {sequence++;event=null;return sequence}
    fun photoStep(token:Int,title:String,count:Int=0,total:Int=0){
        if(token==sequence)event=Event(title,if(total>0)count.toFloat()/total else null,SystemClock.elapsedRealtime()+65000L,photo=true)
    }
    fun photoDone(token:Int,uri:Uri?) { if(token==sequence)event=outcome(uri,true) }
    private fun outcome(uri:Uri?,photo:Boolean):Event{
        val valid=uri?.takeUnless { it==Uri.EMPTY }
        return Event(if(valid==null)"Check save" else if(photo)"Photo saved" else "Video saved",
            if(valid==null)null else 1f,SystemClock.elapsedRealtime()+3600L,valid==null,valid,photo)
    }
    companion object {
        private val owners=WeakHashMap<Activity,IslandFeed>()
        fun forHost(a:Activity)=owners.getOrPut(a){IslandFeed()}
    }
}
