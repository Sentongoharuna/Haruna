package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.util.AtomicFile
import java.io.*
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.*

/** Normalized coordinates are shared by the phone, foldable and PDF renderer. */
internal data class Seal1092(val art:Bitmap,val x:Float=.5f,val y:Float=.74f,val size:Float=.28f,
                             val angle:Float=0f,val opacity:Int=255){
    fun render(c:Canvas,w:Float,h:Float,outline:Boolean=false){
        val a=Math.toRadians(angle.toDouble())
        val co=abs(cos(a)).toFloat();val si=abs(sin(a)).toFloat()
        val ratio=art.height.toFloat()/art.width
        val width=minOf(w*size,w*.99f/(co+si*ratio),h*.99f/(si+co*ratio))
        val height=width*ratio
        val hx=(co*width+si*height)/2;val hy=(si*width+co*height)/2
        val box=RectF(-width/2,-height/2,width/2,height/2)
        val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.save()
        c.translate((x*w).coerceIn(hx,w-hx),(y*h).coerceIn(hy,h-hy))
        c.rotate(angle)
        p.alpha=opacity
        c.drawBitmap(art,null,box,p)
        if(outline){
            p.color=honey108;p.style=Paint.Style.STROKE;p.strokeWidth=max(1f,w/570)
            p.pathEffect=DashPathEffect(floatArrayOf(7f,6f),0f)
            c.drawRect(box,p)
        }
        c.restore()
    }

    companion object{
        fun applyTo(photo:Bitmap,marks:List<Seal1092>):Bitmap{
            scannerReady108()
            val result=photo.copy(Bitmap.Config.ARGB_8888,true)
            val c=Canvas(result)
            for(mark in marks){scannerReady108();mark.render(c,result.width.toFloat(),result.height.toFloat())}
            return result
        }

        // Isolate ink from light paper, preserving stamp colour and existing transparency.
        fun extract(photo:Bitmap,area:RectF):Bitmap{
            val w=photo.width;val h=photo.height
            val from=Rect((area.left*w).toInt(),(area.top*h).toInt(),(area.right*w).toInt(),(area.bottom*h).toInt())
            require(from.intersect(0,0,w,h) && min(from.width(),from.height())>=3)
            val ratio=min(1f,1000f/max(from.width(),from.height()))
            val sw=max(1,(from.width()*ratio).toInt());val sh=max(1,(from.height()*ratio).toInt())
            val temp=Bitmap.createBitmap(sw,sh,Bitmap.Config.ARGB_8888)
            Canvas(temp).drawBitmap(photo,from,Rect(0,0,sw,sh),Paint(Paint.FILTER_BITMAP_FLAG))
            val pixels=IntArray(sw*sh)
            temp.getPixels(pixels,0,sw,0,0,sw,sh)
            val hist=IntArray(256)
            for(v in pixels)if(Color.alpha(v)>128)hist[minOf(Color.red(v),Color.green(v),Color.blue(v))]++
            var paper=255;var n=pixels.size/8
            while(paper>150 && n>=hist[paper])n-=hist[paper--]
            var l=sw;var t=sh;var r=-1;var b=-1;var count=0
            for(i in pixels.indices){
                if(i%16384==0)scannerReady108()
                val v=pixels[i]
                val low=minOf(Color.red(v),Color.green(v),Color.blue(v))
                val alpha=Color.alpha(v)*(paper-14-low).coerceIn(0,75)/75
                if(alpha>35){
                    val x=i%sw;val y=i/sw
                    l=min(l,x);r=max(r,x);t=min(t,y);b=max(b,y);count++
                }
                pixels[i]=(v and 0xffffff) or (alpha shl 24)
            }
            require(count>=8 && r>l && b>t){"No visible ink"}
            temp.setPixels(pixels,0,sw,0,0,sw,sh)
            return Bitmap.createBitmap(temp,l,t,r-l+1,b-t+1)
        }
    }
}

/** Explicitly saved marks only. Their name and PNG are both encrypted and excluded from backup. */
internal class SealLibrary1092(private val c:Context){
    private val dir=File(c.noBackupFilesDir,"scanner-marks").apply{mkdirs()}
    fun list()=dir.listFiles().orEmpty().filter{it.extension=="seal"}.sortedByDescending{it.lastModified()}
    private fun cipher(file:File,iv:ByteArray?=null)=Cipher.getInstance("AES/GCM/NoPadding").apply{
        val k=ScanVault108.key("du.scan1092.marks")
        if(iv==null)init(Cipher.ENCRYPT_MODE,k) else init(Cipher.DECRYPT_MODE,k,GCMParameterSpec(128,iv))
        updateAAD(file.name.toByteArray())
    }
    fun save(name:String,art:Bitmap):File{
        scannerReady108()
        require(list().size<30 && name.isNotBlank())
        val path=File(dir,UUID.randomUUID().toString()+".seal")
        val crypt=cipher(path)
        val data=ByteArrayOutputStream()
        DataOutputStream(data).use{it.writeUTF(name.trim().take(40));check(art.compress(Bitmap.CompressFormat.PNG,100,it))}
        val file=AtomicFile(path)
        val bytes=crypt.doFinal(data.toByteArray())
        scannerReady108()
        val stream=file.startWrite()
        try{stream.write(crypt.iv);stream.write(bytes);file.finishWrite(stream)}
        catch(e:Throwable){file.failWrite(stream);throw e}
        return path
    }
    fun read(path:File,picture:Boolean):Pair<String,Bitmap?>{
        scannerReady108()
        require(path.parentFile==dir && path.length() in 29L..6000000L)
        val blob=AtomicFile(path).readFully()
        val bytes=cipher(path,blob.copyOf(12)).doFinal(blob,12,blob.size-12)
        return DataInputStream(bytes.inputStream()).use{it.readUTF() to if(picture)requireNotNull(BitmapFactory.decodeStream(it)) else null}
    }
}
