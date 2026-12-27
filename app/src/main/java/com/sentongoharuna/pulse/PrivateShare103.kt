package com.sentongoharuna.pulse

import android.content.*
import android.database.MatrixCursor
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Only single-file read grants. Process death invalidates all outstanding grants. */
class PrivateShare103:ContentProvider(){
    companion object{
        private data class Entry(val file:File,val expires:Long)
        private val grants=ConcurrentHashMap<Uri,Entry>()
        fun send(c:Context,f:File,seconds:Int):Intent{
            require(f.parentFile==Safe103.dir(c,"out")&&f.extension in listOf("jpg","mp4")&&seconds in 1..300)
            val uri=Uri.parse("content://"+c.packageName+".private103/"+Safe103.id())
            grants[uri]=Entry(f,SystemClock.elapsedRealtime()+seconds*1000)
            Handler(Looper.getMainLooper()).postDelayed({
                grants.remove(uri);f.delete()
                c.applicationContext.revokeUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },seconds*1000L)
            return Intent(Intent.ACTION_SEND).apply{
                type=mime(f);putExtra(Intent.EXTRA_STREAM,uri)
                clipData=ClipData.newRawUri("DU copy",uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        fun mime(f:File)=if(f.extension=="jpg")"image/jpeg" else "video/mp4"
    }
    override fun onCreate():Boolean{
        for(name in listOf("out","display")){
            Safe103.dir(requireNotNull(context),name).listFiles()?.forEach{it.delete()}
        }
        return true
    }
    private fun lookup(uri:Uri)=grants[uri]?.takeIf{it.expires>SystemClock.elapsedRealtime()}?.file
        ?:throw java.io.FileNotFoundException()
    override fun openFile(uri:Uri,mode:String):ParcelFileDescriptor{
        require(mode=="r")
        return ParcelFileDescriptor.open(lookup(uri),ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun query(uri:Uri,projection:Array<out String>?,selection:String?,args:Array<out String>?,sort:String?):MatrixCursor{
        val f=lookup(uri)
        val fields=projection?:arrayOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE)
        return MatrixCursor(fields).apply{addRow(fields.map{
            when(it){OpenableColumns.DISPLAY_NAME->"DU-copy."+f.extension;OpenableColumns.SIZE->f.length();else->null}
        })}
    }
    override fun getType(uri:Uri)=mime(lookup(uri))
    override fun insert(uri:Uri,values:ContentValues?):Uri?=null
    override fun update(uri:Uri,values:ContentValues?,s:String?,args:Array<out String>?)=0
    override fun delete(uri:Uri,s:String?,args:Array<out String>?)=0
}

internal object Clean103{
    fun photo(src:File,max:Int):Bitmap{
        val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeFile(src.path,opt)
        check(opt.outWidth>0&&opt.outHeight>0)
        opt.inJustDecodeBounds=false
        while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>max)opt.inSampleSize=opt.inSampleSize.coerceAtLeast(1)*2
        opt.inMutable=true
        val b=requireNotNull(BitmapFactory.decodeFile(src.path,opt))
        val ex=ExifInterface(src)
        val m=Matrix().apply{if(ex.isFlipped)postScale(-1f,1f);postRotate(ex.rotationDegrees.toFloat())}
        return Bitmap.createBitmap(b,0,0,b.width,b.height,m,true).also{if(it!==b)b.recycle()}
    }
    private fun stamp(b:Bitmap){
        val scale=minOf(b.width/12f,b.height/2f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE;textSize=scale;isFakeBoldText=true}
        Canvas(b).drawRect(0f,b.height-scale*1.9f,scale*8f,b.height.toFloat(),Paint().apply{color=0x99000000.toInt()})
        Canvas(b).drawText("DU PRIVATE",scale*.5f,b.height-scale*.6f,p)
    }
    fun make(src:File,dst:File,mark:Boolean,mono:Boolean=false){
        if(dst.extension=="jpg"){
            val b=photo(src,4096)
            try{
                if(mono){val pixels=IntArray(b.width);for(y in 0 until b.height){b.getPixels(pixels,0,b.width,0,y,b.width,1);for(i in pixels.indices){val v=pixels[i];val l=(54*Color.red(v)+183*Color.green(v)+19*Color.blue(v)) shr 8;pixels[i]=Color.rgb(l,l,l)};b.setPixels(pixels,0,b.width,0,y,b.width,1)}}
                if(mark)stamp(b)
                dst.outputStream().use{check(b.compress(Bitmap.CompressFormat.JPEG,96,it))}
            }finally{b.recycle()}
        }else{
            val png=File(dst.parentFile,dst.name+".png")
            try{
                val args=mutableListOf("-nostdin","-loglevel","error","-y","-protocol_whitelist","file","-f","mov","-i",src.path)
                if(mark){
                    val b=Bitmap.createBitmap(360,68,Bitmap.Config.ARGB_8888)
                    stamp(b);png.outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))};b.recycle()
                    args+=listOf("-i",png.path,"-filter_complex","[0:v:0][1:v]overlay=12:main_h-overlay_h-12[marked]","-map","[marked]","-c:v","mpeg4","-q:v","3","-pix_fmt","yuv420p")
                }else args+=listOf("-map","0:v:0","-c:v","copy")
                args+=listOf("-map","0:a:0?","-c:a","copy","-map_metadata","-1","-map_metadata:s","-1","-map_chapters","-1","-fflags","+bitexact","-movflags","+faststart",dst.path)
                check(ReturnCode.isSuccess(FFmpegKit.executeWithArguments(args.toTypedArray()).returnCode))
            }finally{png.delete()}
        }
        check(dst.length()>0)
    }
}
