package com.sentongoharuna.pulse

import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import kotlin.math.*

internal object Safety9712 {
    fun reason(call:Boolean,free:Long?,bps:Long=0):String?=when{
        call -> "Call interruption"
        free!=null && free>=0 && free<=Engine971.guard(bps) -> "Storage reserve"
        else -> null
    }
    // Recording takes priority. No power or temperature input on start or periodic checks.
    fun guard(@Suppress("UNUSED_PARAMETER") ctx:Context,free:Long?,bps:Long=0)=
        Stability9711.callConflict()?:reason(false,free,bps)
    fun progressExpired(now:Long,started:Long,last:Long)=now-max(started,last)>10000
    // Resize only the composited SDR view. The CameraX stream and encoder stay attached.
    fun monitor(w:Int,h:Int,reduce:Boolean):Pair<Int,Int>{
        val scale=if(reduce)min(1.0,640.0/max(1,max(w,h))) else 1.0
        return max(1,(w*scale).roundToInt()) to max(1,(h*scale).roundToInt())
    }
    fun interrupted(j:JSONObject)=j.optString("state")!="inspected"||
        j.optInt("finalizeError")!=0&&!j.has("recoveryOf")||
        j.optBoolean("captureInterrupted9712")&&!j.has("recoveryOf")
    fun asCopy(source:JSONObject,name:String,created:Long):JSONObject{
        val copy=JSONObject()
        for(k in listOf("lens","physical","profile","codec","audio","shortEdge","fps","fractionalFps","grade","masterTransform","monitorLut","monitorMix","requestedWidth971","requestedHeight971")){
            if(source.has(k))copy.put(k,source.opt(k))
        }
        return copy.put("created",created).put("recoveryOf",name).put("state","saved")
            .put("test965",false).put("stopReason","Rescued copy · review sound and timing")
    }
    fun eligible(j:JSONObject)=j.optInt("heatPeak")<3&&canContinue(j)
    fun canContinue(j:JSONObject)=!j.has("recoveryOf")&&!j.optBoolean("captureInterrupted9712")&&
        j.optInt("captureFailures9712")==0&&j.optInt("lostBuffers9712")==0&&
        !j.optBoolean("stalled")&&
        (!j.optBoolean("audio")||j.optBoolean("fileAudio"))
}

// Poll independently of recorder callbacks so a stalled recorder cannot mask a stop.
internal class Guard9712(private val ctx:Context,private val free:()->Long,private val stop:(String)->Unit){
    private val main=android.os.Handler(android.os.Looper.getMainLooper())
    private var active=false
    private var last=0L
    private var size=0L
    private var first=0L
    private val poll=object:Runnable{
        override fun run(){
            if(!active)return
            val now=SystemClock.elapsedRealtime()
            val bps=(size*8000/max(1000L,now-first)).coerceAtMost(2_000_000_000L)
            val why=Safety9712.guard(ctx,runCatching{free()}.getOrNull(),bps)
                ?:if(Safety9712.progressExpired(now,first,last))"No recorder progress" else null
            if(why!=null){cancel();stop(why)}else main.postDelayed(this,1000)
        }
    }
    fun start(){
        cancel();active=true;size=0;first=SystemClock.elapsedRealtime();last=first
        main.postDelayed(poll,1000)
    }
    fun update(bytes:Long){if(bytes>size){size=bytes;last=SystemClock.elapsedRealtime()}}
    fun cancel(){active=false;main.removeCallbacks(poll)}
}
