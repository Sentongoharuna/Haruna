package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import android.os.Build
import kotlin.math.*

internal fun android.content.Context.decodePhoto(uri:Uri, limit:Int, field:Boolean=false):Bitmap {
    if(Build.VERSION.SDK_INT>=28){
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)){ decoder, info,_ ->
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            val w=info.size.width;val h=info.size.height
            if(field){val n=Integer.highestOneBit(minOf(w,h,512));val x=(w-n)/2;val y=(h-n)/2;decoder.crop=Rect(x,y,x+n,y+n)}
            else {val ratio=min(1.0,limit.toDouble()/max(w,h));decoder.setTargetSize(max(1,(w*ratio).roundToInt()),max(1,(h*ratio).roundToInt()))}
        }
    }
    if(field) return requireNotNull(contentResolver.openInputStream(uri)).use { stream->
        val d=requireNotNull(BitmapRegionDecoder.newInstance(stream,false))
        try { val n=Integer.highestOneBit(minOf(d.width,d.height,512));val x=(d.width-n)/2;val y=(d.height-n)/2
            requireNotNull(d.decodeRegion(Rect(x,y,x+n,y+n),BitmapFactory.Options()))
        } finally {d.recycle()}
    }
    val opt=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opt) }
    require(opt.outWidth>0 && opt.outHeight>0){"Cannot decode picture"}
    var step=1;while(max(opt.outWidth,opt.outHeight)/step>limit) step*=2
    opt.inSampleSize=step;opt.inJustDecodeBounds=false
    val b=requireNotNull(contentResolver.openInputStream(uri)?.use {BitmapFactory.decodeStream(it,null,opt)})
    val orientation=runCatching { contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt("Orientation",1) } }.getOrNull()
    val matrix=Matrix()
    when(orientation){2->matrix.setScale(-1f,1f);3->matrix.setRotate(180f);4->matrix.setScale(1f,-1f)
        5->{matrix.setRotate(90f);matrix.postScale(-1f,1f)};6->matrix.setRotate(90f)
        7->{matrix.setRotate(270f);matrix.postScale(-1f,1f)};8->matrix.setRotate(270f)}
    if(matrix.isIdentity) return b
    return Bitmap.createBitmap(b,0,0,b.width,b.height,matrix,true).also {if(it!==b)b.recycle()}
}
