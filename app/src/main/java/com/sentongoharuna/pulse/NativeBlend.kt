package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlin.math.*

/** Work in encoded pixel coordinates. Never resize a capture to get a composite.
 * Only the new, separate JPEG is re-encoded. */
internal object NativeBlend {
    data class Candidate(val file:File,val dx:Int,val dy:Int,val step:Int)
    data class Offset(val dx:Int,val dy:Int,val error:Double)
    private fun y(c:Int)=(Color.red(c)*77+Color.green(c)*150+Color.blue(c)*29) ushr 8
    private fun plane(b:Bitmap,r:Int,x:Int,y:Int):IntArray {
        val a=IntArray(r*r)
        b.getPixels(a,0,r,x-r/2,y-r/2,r,r)
        for(i in a.indices)a[i]=y(a[i])
        return a
    }
    /** Use nine separate patches for a full-resolution correction after coarse alignment. */
    private fun refine(a:Bitmap,b:Bitmap,c:Candidate):Offset? {
        val side=min(100,min(a.width,a.height)/6)
        val rad=min(18,c.step+1)
        if(side<rad*2+12)return null
        val sums=DoubleArray((rad*2+1)*(rad*2+1))
        var n=0
        for(iy in 1..3)for(ix in 1..3) {
            val x=ix*a.width/4;val y=iy*a.height/4
            if(x+c.dx<side/2||y+c.dy<side/2||x+c.dx+side>=a.width||y+c.dy+side>=a.height)continue
            val p=plane(a,side,x,y);val q=plane(b,side,x+c.dx,y+c.dy)
            if(p.max()-p.min()<18)continue
            var k=0
            for(dy in -rad..rad)for(dx in -rad..rad) {
                var e=0
                for(row in rad until side-rad step 2)for(col in rad until side-rad step 2) {
                    val i=row*side+col
                    e+=min(40,abs(p[i]-q[i+dy*side+dx]))
                }
                sums[k++]+=e.toDouble()
            }
            n+=((side-2*rad+1)/2).let { it*it }
        }
        if(n==0)return null
        val index=sums.indices.minBy { sums[it] }
        val dx=index%(2*rad+1)-rad;val dy=index/(2*rad+1)-rad
        val error=sums[index]/n
        return if(error<=16 && abs(dx)<rad && abs(dy)<rad)Offset(c.dx+dx,c.dy+dy,error) else null
    }
    private fun avg(a:Int,b:Int,amount:Int)=a+((b-a)*amount+128 shr 8)
    /** Reject moving patches, then individual channel outliers and high contrast edges. */
    fun mix(a:Bitmap,b:Bitmap,d:Offset,used:Int):Boolean {
        val x0=max(0,-d.dx);val y0=max(0,-d.dy)
        val w=min(a.width,b.width-d.dx)-x0
        val h=min(a.height,b.height-d.dy)-y0
        if(w<=0||h<=0)return false
        val p=IntArray(w*12);val q=IntArray(p.size)
        var approved=0
        for(row in 0 until h step 12) {
            val rows=min(12,h-row)
            a.getPixels(p,0,w,x0,y0+row,w,rows)
            b.getPixels(q,0,w,x0+d.dx,y0+row+d.dy,w,rows)
            for(col in 0 until w step 12) {
                val end=min(col+12,w)
                var error=0;var peak=0
                for(j in 0 until rows)for(x in col until end) {
                    val i=j*w+x
                    val diff=abs(y(p[i])-y(q[i]))
                    error+=diff;peak=max(peak,diff)
                }
                if(error>17*rows*(end-col) || peak>65)continue
                for(j in 0 until rows)for(x in col until end) {
                    val i=j*w+x
                    val a0=p[i];val b0=q[i]
                    val diff=maxOf(abs(Color.red(a0)-Color.red(b0)),abs(Color.green(a0)-Color.green(b0)),abs(Color.blue(a0)-Color.blue(b0)))
                    if(diff>=38)continue
                    val weight=(256/(used+1))*min(16,38-diff)/16
                    p[i]=Color.rgb(avg(Color.red(a0),Color.red(b0),weight),avg(Color.green(a0),Color.green(b0),weight),avg(Color.blue(a0),Color.blue(b0),weight))
                    approved++
                }
            }
            a.setPixels(p,0,w,x0,y0+row,w,rows)
        }
        return approved>0
    }
    fun allowed(w:Int,h:Int,available:Long):Boolean {
        val area=w.toLong()*h
        return w>0 && h>0 && area<=24_000_000L && area*10+32L*1024*1024<available
    }
    fun blend(base:File,others:List<Candidate>,to:File):Int {
        if(others.isEmpty())return 1
        val opt=BitmapFactory.Options().apply {inJustDecodeBounds=true}
        BitmapFactory.decodeFile(base.path,opt)
        val rt=Runtime.getRuntime()
        if(!allowed(opt.outWidth,opt.outHeight,rt.maxMemory()-rt.totalMemory()+rt.freeMemory()))return 1
        val exif=ExifInterface(base)
        val out=BitmapFactory.decodeFile(base.path,BitmapFactory.Options().apply { isMutable=true }) ?: return 1
        try {
            var used=1
            for(c in others) {
                if(ExifInterface(c.file).getAttribute(ExifInterface.TAG_ORIENTATION)!=exif.getAttribute(ExifInterface.TAG_ORIENTATION))continue
                BitmapFactory.decodeFile(c.file.path,opt)
                if(opt.outWidth!=out.width||opt.outHeight!=out.height)continue
                val b=BitmapFactory.decodeFile(c.file.path) ?: continue
                try {
                    val fine=refine(out,b,c) ?: continue
                    if(mix(out,b,fine,used))used++
                } finally { b.recycle() }
            }
            if(used<2)return 1
            to.outputStream().buffered().use {check(out.compress(Bitmap.CompressFormat.JPEG,99,it))}
            val meta=ExifInterface(to)
            for(tag in listOf(ExifInterface.TAG_ORIENTATION,ExifInterface.TAG_DATETIME_ORIGINAL,
                    ExifInterface.TAG_EXPOSURE_TIME,ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                    ExifInterface.TAG_F_NUMBER,ExifInterface.TAG_FOCAL_LENGTH)) {
                exif.getAttribute(tag)?.let {meta.setAttribute(tag,it)}
            }
            meta.setAttribute(ExifInterface.TAG_SOFTWARE,"Develop Uganda - $used frame blend")
            meta.saveAttributes()
            return used
        } finally {out.recycle()}
    }
}
