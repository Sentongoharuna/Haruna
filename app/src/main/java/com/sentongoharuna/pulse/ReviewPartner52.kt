package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaCodecList
import android.net.Uri
import android.os.*
import org.json.JSONObject
import java.io.File
import java.util.concurrent.FutureTask

/** Start only after the measurement producer has finished. A private staging file
 * cannot become a Gallery movie until its corresponding analysis master passed. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class ReviewPartner52(c:Context,u:Uri,doc:JSONObject,times:LongArray,duration:Long,
                              cancelled:()->Boolean,progress:(Int)->Unit){
    companion object{
        fun safe(c:Context,engine:String,w:Int,h:Int,bytes:Long):Boolean=runCatching{
            if(Build.VERSION.SDK_INT<29 || minOf(w,h)!=1080 || maxOf(w,h)>1920 ||
                c.cacheDir.usableSpace<bytes*5+800_000_000L || Runtime.getRuntime().availableProcessors()<6)return false
            val am=c.getSystemService(android.app.ActivityManager::class.java)!!
            val memory=android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(memory)
            if(am.isLowRamDevice || memory.lowMemory || memory.availMem<2_000_000_000L ||
                c.getSystemService(PowerManager::class.java)!!.currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE)return false
            val devices=MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            engine.split(" / ").all{name->devices.any{it.name==name && it.isHardwareAccelerated}}
        }.getOrDefault(false)
    }
    @Volatile var report=false
    @Volatile private var stopped=false
    private val file=File.createTempFile("review52-",".mp4",c.cacheDir)
    private val runner=FutureTask<File>{
        val layer=ReviewBurn47(c,u,doc)
        var overlay:Bitmap?=null
        var surface:Canvas?=null
        val paint=Paint(Paint.FILTER_BITMAP_FLAG)
        var ok=false
        try{
            val path=Stream50.render(c,u,file,times,duration,progress,{stopped||cancelled()}){raw,canvas,us->
                if(overlay==null){
                    overlay=Bitmap.createBitmap(canvas.width,canvas.height,Bitmap.Config.ARGB_8888)
                    surface=Canvas(overlay!!)
                }
                canvas.drawBitmap(raw,null,Rect(0,0,canvas.width,canvas.height),paint)
                layer.onDraw(surface!!,us)
                canvas.drawBitmap(overlay!!,0f,0f,paint)
            }
            android.util.Log.i("DU52","Overlapped review encode with analysis finalisation · $path")
            ok=true
            file
        }finally{
            overlay?.recycle();layer.release()
            if(stopped||!ok)file.delete()
        }
    }
    init{Thread(runner,"du-review52").start()}
    fun await()=runner.get()
    fun dispose(){stopped=true;if(runner.isDone)file.delete()}
}
