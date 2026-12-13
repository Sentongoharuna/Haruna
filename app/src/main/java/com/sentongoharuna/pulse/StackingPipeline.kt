package com.sentongoharuna.pulse

import android.app.ActivityManager
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import androidx.exifinterface.media.ExifInterface
import java.io.File

/** The original file is published before entering here. Process strips at sensor JPEG size.
 * One output bitmap and two overlapping input strips, independent of the burst length. */
internal object StackingPipeline {
    private val loaded by lazy { runCatching { System.loadLibrary("du_photo") }.isSuccess }
    private external fun allocate(count:Int):Long
    private external fun release(handle:Long)
    private external fun band(ref:IntArray,frame:IntArray,handle:Long,width:Int,height:Int,
                              start:Int,count:Int,look:Int):Int
    data class Result(val contributors:Int,val coverage:Int,val width:Int,val height:Int)
    fun hot(context:Context)=Build.VERSION.SDK_INT>=29 &&
        (context.getSystemService(PowerManager::class.java)?.currentThermalStatus ?: 0)>=PowerManager.THERMAL_STATUS_SEVERE

    @Suppress("DEPRECATION")
    @Synchronized fun combine(context:Context,base:File,others:List<File>,out:File,look:Int):Result {
        check(Looper.myLooper()!=Looper.getMainLooper())
        check(loaded){"Native photo processor unavailable"}
        val meta=ExifInterface(base)
        val angle=meta.getAttributeInt(ExifInterface.TAG_ORIENTATION,1)
        val inputs=ArrayList<BitmapRegionDecoder>()
        try {
            val ref=requireNotNull(BitmapRegionDecoder.newInstance(base.path,false))
            inputs.add(ref)
            val w=ref.width
            val h=ref.height
            val pixels=w.toLong()*h
            val free=ActivityManager.MemoryInfo()
            context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(free)
            val runtime=Runtime.getRuntime()
            val headroom=runtime.maxMemory()-runtime.totalMemory()+runtime.freeMemory()
            val outputCost=4*pixels
            val liveBudget=minOf(headroom, (free.availMem-free.threshold)/2)
            check(w>=16 && h>=16 && !free.lowMemory && outputCost+32_000_000L<liveBudget) {"Not enough free memory for a full-size copy"}
            check(out.parentFile!!.usableSpace>pixels*3+20_000_000L) {"Low storage"}
            for(file in others) {
                if(runCatching{ExifInterface(file).getAttributeInt(ExifInterface.TAG_ORIENTATION,1)}.getOrNull()!=angle)continue
                val d=runCatching {BitmapRegionDecoder.newInstance(file.path,false)}.getOrNull() ?: continue
                if(d.width==w && d.height==h)inputs.add(d) else d.recycle()
            }
            if(others.isNotEmpty())check(inputs.size>1){"Lens or orientation changed"}
            val block=minOf(960,((liveBudget-outputCost-16_000_000L)/(w*40L)).toInt()-128)/48*48
            check(block>=48) {"Insufficient space for alignment"}
            val size=w*minOf(block+128,h)
            val a=IntArray(size)
            val b=IntArray(size)
            val rgb=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val counts=LongArray(inputs.size)
            try {
                for(y in 0 until h step block) {
                    check(!hot(context)){"Phone is too warm for the merge"}
                    val rows=minOf(block,h-y)
                    val bounds=Rect(0,maxOf(0,y-64),w,minOf(h,y+rows+64))
                    fun decode(index:Int,buf:IntArray){
                        val bitmap=requireNotNull(inputs[index].decodeRegion(bounds,BitmapFactory.Options().apply {
                            inPreferredConfig=Bitmap.Config.ARGB_8888
                        }))
                        try {bitmap.getPixels(buf,0,w,0,0,w,bounds.height())} finally {bitmap.recycle()}
                    }
                    decode(0,a)
                    val handle=allocate(w*rows)
                    check(handle!=0L) {"Insufficient merge memory"}
                    try {
                        for(index in 1 until inputs.size) {
                            decode(index,b)
                            val used=band(a,b,handle,w,bounds.height(),y-bounds.top,rows,-1)
                            check(used>=0) {"Alignment interrupted"}
                            counts[index]+=used.toLong()
                        }
                        check(band(a,b,handle,w,bounds.height(),y-bounds.top,rows,look.coerceIn(0,2))==0)
                        rgb.setPixels(b,0,w,0,y,w,rows)
                    } finally {release(handle)}
                }
                val contributing=counts.count {it>0L}
                if(others.isNotEmpty())check(contributing>0 && counts.sum()>=pixels/4) {"Too much movement or too few matches"}
                out.outputStream().buffered().use {check(rgb.compress(Bitmap.CompressFormat.JPEG,99,it))}
                val dest=ExifInterface(out)
                for(tag in listOf(ExifInterface.TAG_ORIENTATION,ExifInterface.TAG_DATETIME_ORIGINAL,
                    ExifInterface.TAG_EXPOSURE_TIME,ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,ExifInterface.TAG_MAKE,
                    ExifInterface.TAG_MODEL,ExifInterface.TAG_FOCAL_LENGTH,ExifInterface.TAG_F_NUMBER)) {
                    meta.getAttribute(tag)?.let {dest.setAttribute(tag,it)}
                }
                dest.setAttribute(ExifInterface.TAG_SOFTWARE,"Develop Uganda · "+(1+contributing)+" frames · "+PhotoSettings.looks[look])
                dest.saveAttributes()
                return Result(1+contributing,(100*counts.sum()/(pixels*maxOf(1,inputs.size-1))).toInt(),w,h)
            } finally {rgb.recycle()}
        } finally {inputs.forEach {it.recycle()}}
    }
}
