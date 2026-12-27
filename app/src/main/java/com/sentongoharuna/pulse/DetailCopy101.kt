package com.sentongoharuna.pulse

import android.graphics.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** Three source rows keep local texture statistics independent of processing order. */
internal object DetailCopy101 {
    fun apply(b:Bitmap,strength:Int,noise:Int,relief:Boolean=false,keep:()->Boolean){
        val w=b.width;val h=b.height
        var up=IntArray(w);var mid=IntArray(w);var down=IntArray(w);val out=IntArray(w)
        fun read(row:IntArray,y:Int)=b.getPixels(row,0,w,0,y,w,1)
        read(up,0);read(mid,1)
        for(y in 1 until h-1){
            if(y%32==1)check(keep()){"Copy stopped. Original retained."}
            read(down,y+1)
            for(x in 1 until w-1)out[x]=Optics101.pixel(mid[x],up[x],down[x],mid[x+1],mid[x-1],strength,noise)
            if(relief)for(x in 1 until w-1)out[x]=Range12.lift(out[x])
            b.setPixels(out,1,w,1,y,w-2,1)
            val old=up;up=mid;mid=down;down=old
        }
    }
    fun save(c:Context,uri:Uri,strength:Int,noise:Int,relief:Boolean=false,keep:()->Boolean){
        require(Build.VERSION.SDK_INT>=29){"Photo copies require Android 10 or later."}
        val r=c.contentResolver
        val b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(r,uri)){d,info,_->
            val vm=Runtime.getRuntime()
            val room=vm.maxMemory()-vm.totalMemory()+vm.freeMemory()
            require(info.size.width.toLong()*info.size.height*8<room){"Low memory for this full-size photo. Original retained."}
            d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE;d.isMutableRequired=true
            d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
        try{
            apply(b,strength,noise,relief,keep)
            val values=ContentValues().apply{
                put("_display_name","DU_Detail_${System.currentTimeMillis()}.jpg");put("mime_type","image/jpeg")
                put("relative_path","Pictures/DU");put("is_pending",1)
            }
            val saved=requireNotNull(r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
            try{
                requireNotNull(r.openOutputStream(saved)).use{check(b.compress(Bitmap.CompressFormat.JPEG,98,it))}
                check(keep()&&r.update(saved,ContentValues().apply{put("is_pending",0)},null,null)==1)
            }catch(e:Throwable){r.delete(saved,null,null);throw e}
        }finally{b.recycle()}
    }
}
