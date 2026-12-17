package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import java.io.File

/** Low-rate private contact preview. Never publish this in place of the PTS-checked master. */
internal class LivePass50(c:Context,val id:String) {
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
        if(closed || f.active<0)return
        try{
            if(file.parentFile!!.usableSpace<512L*1024*1024 || f.ms>90000){end(true);return}
            if(enc==null){
                file.parentFile?.listFiles()?.filter{it.name.startsWith("du50-") && it.name.endsWith(".mp4") &&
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
        if(closed){if(!keep)done.delete();return}
        closed=true
        val w=enc
        val ok=w!=null && keep && frames>=2 && runCatching{w.write(null,w.end+160000)}.isSuccess
        board.release();w?.close();enc=null;out?.recycle();out=null
        if(!ok || !file.renameTo(done))file.delete()
    }
    companion object{
        fun draft(c:Context,key:String?):File?=key?.takeIf{it.matches(Regex("[a-f0-9-]{36}"))}
            ?.let{File(c.cacheDir,"du50-$it.mp4")}?.takeIf{it.isFile && it.length()>0}
    }
}
