package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import java.io.File

/** Low-rate private contact preview. Never publish this in place of the PTS-checked master. */
internal class LivePass50(private val c:Context,val id:String) {
    private val log=File(c.cacheDir,"du50-"+id+".times")
    private var stamps:java.io.BufferedWriter?=null
    private var checkAt=-1L
    private var limited=false
    private var lastDraw=-1L
    val start=SystemClock.elapsedRealtime()
    private val file=File(c.cacheDir,"du50-$id.tmp.mp4")
    private val done=File(c.cacheDir,"du50-$id.mp4")
    private val board=BurnBoard49()
    private var enc:Writer50?=null
    private var out:Bitmap?=null
    private var first=-1L
    @Volatile var frames=0
        private set
    @Volatile var closed=false
        private set
    fun accept(frame:Bitmap,f:Frame27,p:Plan27){
        if(closed)return
        try{
            if(checkAt<0 || f.ms-checkAt>=2000){
                checkAt=f.ms
                val info=android.app.ActivityManager.MemoryInfo()
                c.getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(info)
                limited=info.lowMemory || (android.os.Build.VERSION.SDK_INT>=29 &&
                    (c.getSystemService(android.os.PowerManager::class.java)?.currentThermalStatus ?:0)>=3)
                if(file.parentFile!!.usableSpace<512L*1024*1024){end(true);return}
            }
            val writer53=stamps ?: log.bufferedWriter().also{stamps=it}
            writer53.appendLine(f.ms.toString()+","+f.active+","+f.values.size)
            if(f.active<0 || (limited && lastDraw>=0L && f.ms-lastDraw<1300L))return
            lastDraw=f.ms
            if(enc==null){
                file.parentFile?.listFiles()?.filter{it.name.startsWith("du50-") && (it.name.endsWith(".mp4") || it.name.endsWith(".times")) &&
                    System.currentTimeMillis()-it.lastModified()>86400000L}?.forEach{it.delete()}
                val port=frame.height>=frame.width
                val w=if(port)540 else 960
                val h=if(port)960 else 540
                out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                enc=Writer50(file,w,h,8)
                enc!!.start()
                first=f.ms
            }
            val us=(f.ms-first)*1000
            val writer=enc!!
            if(frames>0 && us-writer.end<125000L)return
            board.draw(Canvas(out!!),f,p,f.ms*1000,frame)
            writer.write(out,us)
            frames++
        }catch(e:Throwable){
            android.util.Log.w("DU50","Use post-recording analysis",e)
            end(false)
        }
    }
    fun end(keep:Boolean){
        if(closed){if(!keep){done.delete();log.delete()};return}
        closed=true
        runCatching{stamps?.close()};stamps=null
        if(!keep)log.delete()
        val w=enc
        val ok=w!=null && keep && frames>=2 && runCatching{w.write(null,w.end+160000)}.isSuccess
        board.release();w?.close();enc=null;out?.recycle();out=null
        if(!ok || !file.renameTo(done))file.delete()
    }
    companion object{
        fun sampleTimes(c:Context,id:String):org.json.JSONArray{
            val times=org.json.JSONArray()
            if(!id.matches(Regex("[a-f0-9-]{36}")))return times
            val source=File(c.cacheDir,"du50-"+id+".times")
            if(source.isFile)runCatching{source.forEachLine{line->
                val v=line.split(",")
                if(v.size==3)times.put(org.json.JSONArray().put(v[0].toLong()).put(v[1].toInt()).put(v[2].toInt()))
            }}
            return times
        }
        fun draft(c:Context,key:String?):File?=key?.takeIf{it.matches(Regex("[a-f0-9-]{36}"))}
            ?.let{File(c.cacheDir,"du50-$it.mp4")}?.takeIf{it.isFile && it.length()>0}
    }
}
