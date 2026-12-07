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

/** Normalized coordinates in the displayed (EXIF-oriented) photo. */
internal fun android.content.Context.compareCrop(uri: Uri, zoom: Float, cx: Float, cy: Float): Bitmap {
    if (zoom <= 1f) return decodePhoto(uri,1600)
    val half = .5f/zoom
    val x=cx.coerceIn(half,1f-half); val y=cy.coerceIn(half,1f-half)
    fun region(w:Int,h:Int,px:Float,py:Float):Rect {
        val rw=(w/zoom).roundToInt().coerceIn(1,w); val rh=(h/zoom).roundToInt().coerceIn(1,h)
        val l=(px*w-rw/2f).roundToInt().coerceIn(0,w-rw); val t=(py*h-rh/2f).roundToInt().coerceIn(0,h-rh)
        return Rect(l,t,l+rw,t+rh)
    }
    if (Build.VERSION.SDK_INT>=28) return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)) { decoder, info, _ ->
        decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        val factor=minOf(1f,1600f*zoom/max(info.size.width,info.size.height))
        val w=max(1,(info.size.width*factor).roundToInt()); val h=max(1,(info.size.height*factor).roundToInt())
        decoder.setTargetSize(w,h); decoder.crop=region(w,h,x,y)
    }
    val orientation=runCatching { contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt("Orientation",1) } }.getOrNull() ?: 1
    val point=when(orientation) {
        2 -> 1f-x to y; 3 -> 1f-x to 1f-y; 4 -> x to 1f-y; 5 -> y to x
        6 -> y to 1f-x; 7 -> 1f-y to 1f-x; 8 -> 1f-y to x; else -> x to y
    }
    val bitmap=requireNotNull(contentResolver.openInputStream(uri)).use {
        val decoder=requireNotNull(BitmapRegionDecoder.newInstance(it,false))
        try {
            val r=region(decoder.width,decoder.height,point.first,point.second)
            val opts=BitmapFactory.Options().apply { inSampleSize=Integer.highestOneBit(max(r.width(),r.height())/1600).coerceAtLeast(1) }
            requireNotNull(decoder.decodeRegion(r,opts))
        } finally { decoder.recycle() }
    }
    val m=Matrix()
    when(orientation){2->m.setScale(-1f,1f);3->m.setRotate(180f);4->m.setScale(1f,-1f)
        5->{m.setRotate(90f);m.postScale(-1f,1f)};6->m.setRotate(90f)
        7->{m.setRotate(270f);m.postScale(-1f,1f)};8->m.setRotate(270f)}
    if(m.isIdentity) return bitmap
    return Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,m,true).also { if(it!==bitmap) bitmap.recycle() }
}
