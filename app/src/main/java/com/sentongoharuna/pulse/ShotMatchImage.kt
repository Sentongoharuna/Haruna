package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs
import org.json.JSONObject

internal enum class MatchView(val title:String) {
    PAIR("Pair"), SPLIT("Split"), STACK("Stack"), BLEND("Blend"), DELTA("Delta")
}

internal data class MatchStyle(
    val view:MatchView=MatchView.SPLIT,
    val enabled:Boolean=true, val guide:Boolean=false, val labels:Boolean=true,
    val swap:Boolean=false, val flip:Boolean=false, val auto:Boolean=false,
    val stats:Boolean=true, val mono:Boolean=false, val safe:Boolean=false,
    val cut:Int=50, val opacity:Int=40, val tolerance:Int=16, val gain:Int=2
) {
    fun encode()=JSONObject().apply {
        put("view",view.name)
        put("enabled",enabled)
        put("guide",guide)
        put("labels",labels)
        put("swap",swap)
        put("flip",flip)
        put("auto",auto)
        put("stats",stats)
        put("mono",mono)
        put("safe",safe)
        put("cut",cut)
        put("opacity",opacity)
        put("tolerance",tolerance)
        put("gain",gain)
    }.toString()
    companion object {
        fun decode(raw:String?):MatchStyle? {
            if (raw==null) return null
            return runCatching {
                val j=JSONObject(raw)
                MatchStyle(MatchView.valueOf(j.getString("view")),j.optBoolean("enabled",true),
                    j.optBoolean("guide"),j.optBoolean("labels",true),j.optBoolean("swap"),
                    j.optBoolean("flip"),j.optBoolean("auto"),j.optBoolean("stats",true),
                    j.optBoolean("mono"),j.optBoolean("safe"),j.optInt("cut",50).coerceIn(0,100),
                    j.optInt("opacity",40).coerceIn(0,100),j.optInt("tolerance",16).coerceIn(0,255),
                    j.optInt("gain",2).coerceIn(1,8))
            }.getOrNull()
        }
    }
}

/** A single opt-in still per camera, independent of the older project ghost image.
 * All disk access runs on the same serial queue. The preview never waits for a read. */
internal object MatchStills {
    val worker=Executors.newSingleThreadExecutor()
    private fun file(c:Context,p:DevelopUgandaCameraPage)=AtomicFile(File(c.noBackupFilesDir,"match-${p.name}.png"))
    fun read(c:Context,p:DevelopUgandaCameraPage)=runCatching {
        file(c,p).openRead().use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    fun write(c:Context,p:DevelopUgandaCameraPage,image:Bitmap?):Boolean = runCatching {
        val target=file(c,p)
        if(image==null) {
            target.delete()
            check(!target.baseFile.exists())
        } else {
            val stream=target.startWrite()
            try {
                check(image.compress(Bitmap.CompressFormat.PNG,100,stream))
                target.finishWrite(stream)
            } catch (e:Exception) {
                target.failWrite(stream)
                throw e
            }
        }
        WorkflowSetup.prefs(c).edit().putLong(signal(p),System.nanoTime()).apply()
        true
    }.getOrDefault(false)
    fun signal(p:DevelopUgandaCameraPage)="match.still."+p.name

    // Frames are aligned at the centre without stretching the reference to a different aspect.
    fun fill(c:Canvas,bmp:Bitmap,box:RectF,pen:Paint,flip:Boolean) {
        val scale=maxOf(box.width()/bmp.width,box.height()/bmp.height)
        if(scale<=0f) return
        val halfW=scale*bmp.width/2
        val halfH=scale*bmp.height/2
        val x=box.centerX()
        val y=box.centerY()
        val checkpoint=c.save()
        c.clipRect(box)
        if(flip) c.scale(-1f,1f,x,y)
        c.drawBitmap(bmp,null,RectF(x-halfW,y-halfH,x+halfW,y+halfH),pen)
        c.restoreToCount(checkpoint)
    }

    data class Readings(val delta:Bitmap?,val different:Int,val count:Int,val drift:Double)
    fun measure(a:Bitmap,b:Bitmap,s:MatchStyle,area:FrameSettings):Readings {
        val width=b.width
        val height=b.height
        val full=RectF(0f,0f,width.toFloat(),height.toFloat())
        val bounds=if(s.safe) area.area(full) else full
        val selected=Rect()
        bounds.round(selected)
        val aligned=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        fill(Canvas(aligned),a,full,Paint(Paint.FILTER_BITMAP_FLAG),s.flip)
        val n=width*height
        val ref=IntArray(n)
        val now=IntArray(n)
        aligned.getPixels(ref,0,width,0,0,width,height)
        aligned.recycle()
        b.getPixels(now,0,width,0,0,width,height)
        var changed=0
        var total=0
        var drift=0L
        for(i in 0 until n) {
            val dr=Color.red(now[i])-Color.red(ref[i])
            val dg=Color.green(now[i])-Color.green(ref[i])
            val db=Color.blue(now[i])-Color.blue(ref[i])
            val magnitude=maxOf(abs(dr),abs(dg),abs(db))
            val inside=selected.contains(i%width,i/width)
            if(inside) {
                total++
                if(magnitude>s.tolerance) changed++
                drift+=54*dr+183*dg+19*db
            }
            if(s.view==MatchView.DELTA) {
                now[i]=when {
                    !inside -> Color.rgb(15,29,44)
                    magnitude<=s.tolerance -> Color.BLACK
                    s.mono -> minOf(255,magnitude*s.gain).let { Color.rgb(it,it,it) }
                    else -> Color.rgb(minOf(255,abs(dr)*s.gain),minOf(255,abs(dg)*s.gain),minOf(255,abs(db)*s.gain))
                }
            }
        }
        val delta=if(s.view==MatchView.DELTA) Bitmap.createBitmap(now,width,height,Bitmap.Config.ARGB_8888) else null
        return Readings(delta,changed,total,drift/(maxOf(1,total)*256.0))
    }
}
