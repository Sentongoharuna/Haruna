package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** Reads the Bayer plane, never the embedded thumbnail. Android DngCreator writes TIFF strips.
 * Restrict memory to the selected central sensor region. Refuse packed, tiled and compressed layouts. */
internal object Raw20{
    fun read(c:Context,u:Uri):Bitmap{
        val tmp=File.createTempFile("bayer",".dng",c.cacheDir)
        try{
            requireNotNull(c.contentResolver.openInputStream(u)).use{src->tmp.outputStream().use{out->
                val buf=ByteArray(65536)
                while(true){val n=src.read(buf);if(n<0)break;require(out.channel.position()+n<=256L*1024*1024){"DNG exceeds 256 MiB"};out.write(buf,0,n)}
            }}
            return RandomAccessFile(tmp,"r").use{decode(it)}
        }finally{tmp.delete()}
    }
    private fun decode(f:RandomAccessFile):Bitmap{
        val order=when(f.readUnsignedShort()){0x4949->ByteOrder.LITTLE_ENDIAN;0x4d4d->ByteOrder.BIG_ENDIAN;else->error("Choose three uncompressed Bayer DNG files")}
        fun read(offset:Long,n:Int):ByteBuffer{
            require(offset>=0 && n in 1..4000000 && offset+n<=f.length()){"Invalid DNG layout"}
            val bytes=ByteArray(n);f.seek(offset);f.readFully(bytes);return ByteBuffer.wrap(bytes).order(order)
        }
        val header=read(2,6);require(header.short.toInt()==42){"TIFF/DNG required"}
        val queue=mutableListOf(header.int.toLong())
        val metadata=mutableMapOf<Int,DoubleArray>()
        for(index in 0..7){
            if(index>=queue.size)break
            val pos=queue[index];val count=read(pos,2).short.toInt() and 65535
            val row=mutableMapOf<Int,DoubleArray>()
            require(count<=1024)
            for(i in 0 until count){
                val off=pos+2+12L*i;val t=read(off,12)
                val key=t.short.toInt() and 65535;val type=t.short.toInt();val n=t.int
                if(key !in setOf(256,257,258,259,262,273,274,277,278,330,33422,50714,50717,50728) || n !in 1..65536)continue
                val size=when(type){1,7->1;3->2;4,13->4;5->8;else->continue}
                val v=read(if(n*size<=4)off+8 else t.int.toLong(),n*size)
                row[key]=DoubleArray(n){when(size){
                    1->(v.get().toInt() and 255).toDouble()
                    2->(v.short.toInt() and 65535).toDouble()
                    4->(v.int.toLong() and 0xffffffffL).toDouble()
                    else->(v.int.toLong() and 0xffffffffL).toDouble()/(v.int.toLong() and 0xffffffffL).coerceAtLeast(1)
                }}
            }
            metadata.putAll(row)
            if(row[262]?.firstOrNull()==32803.0)break
            row[330]?.take(7)?.forEach{queue.add(it.toLong())}
        }
        fun tag(k:Int,d:Int=0)=metadata[k]?.firstOrNull()?.toInt() ?: d
        require(tag(262)==32803 && tag(258)==16 && tag(259,1)==1 && tag(277,1)==1){"Only uncompressed 16-bit Bayer DNG strips are supported"}
        val w=tag(256);val h=tag(257);val strip=tag(278,h)
        val offsets=requireNotNull(metadata[273]){"No RAW strip offsets"}
        val mosaic=requireNotNull(metadata[33422]){"Missing Bayer pattern"}
        require(w in 96..32000 && h in 96..32000 && strip>0 && mosaic.size==4 && mosaic.all{it in 0.0..2.0})
        val black=metadata[50714] ?:doubleArrayOf(0.0);val white=tag(50717,65535)
        val neutral=metadata[50728] ?:doubleArrayOf(1.0,1.0,1.0)
        val width=min(w,1600);val height=min(h,1200)
        val x0=(w-width)/2 and -2;val y0=(h-height)/2 and -2
        val values=FloatArray(width*height)
        for(y in 0 until height){
            val row=y+y0;val data=read(offsets[row/strip].toLong()+2L*((row%strip)*w+x0),width*2)
            for(x in 0 until width){
                val index=x%2+2*(y%2);val floor=black[index%black.size]
                val channel=mosaic[index].toInt()
                values[y*width+x]=(((data.short.toInt() and 65535)-floor)/(white-floor).coerceAtLeast(1.0)/
                    (neutral.getOrNull(channel) ?:1.0).coerceAtLeast(.05)).toFloat()
            }
        }
        val out=IntArray((width-2)*(height-2))
        for(y in 1 until height-1)for(x in 1 until width-1){
            var rgb=Color.BLACK
            for(ch in 0..2){
                var sum=0.0;var weight=0
                for(dy in -1..1)for(dx in -1..1){
                    if(mosaic[(x+dx)%2+2*((y+dy)%2)].toInt()!=ch)continue
                    val wt=if(dx==0 && dy==0)10 else 1
                    sum+=wt*values[(y+dy)*width+x+dx];weight+=wt
                }
                val v=(255*(sum/max(1,weight)).coerceIn(0.0,1.0).pow(1/2.2)).roundToInt()
                rgb=rgb or (v shl (16-8*ch))
            }
            out[(y-1)*(width-2)+x-1]=rgb
        }
        val b=Bitmap.createBitmap(out,width-2,height-2,Bitmap.Config.ARGB_8888)
        val angle=when(tag(274)){6->90f;3->180f;8->270f;else->0f}
        if(angle==0f)return b
        return Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(angle)},true).also{b.recycle()}
    }

    /** Half-pixel alignment with robust weighting on a 2x output lattice. */
    fun reconstruct(frames:List<Bitmap>):Bitmap{
        val ref=frames[1];val w=ref.width;val h=ref.height
        val expanded=frames.map{Bitmap.createScaledBitmap(it,w*2,h*2,true)}
        return try{
            val shifts=expanded.map{if(it===expanded[1])Triple(0,0,0.0) else EngineImage.registration(expanded[1],it)}
            require(shifts.any{it.third<48 && (it.first%2!=0 || it.second%2!=0)}){"No reliable sub-pixel offset. Retake handheld or use the original DNG."}
            val source=frames.map{b->IntArray(w*h).also{b.getPixels(it,0,w,0,0,w,h)}}
            val out=expanded[1].copy(Bitmap.Config.ARGB_8888,true)
            val row=IntArray(2*w)
            for(y in 0 until 2*h){
                out.getPixels(row,0,w*2,0,y,w*2,1)
                for(x in 0 until w*2){
                    var r=0.0;var g=0.0;var b=0.0;var total=0.0
                    val target=EngineImage.luma(row[x])
                    for(j in 0..2){
                        val m=shifts[j];if(m.third>48)continue
                        val u=x+m.first;val v=y+m.second
                        if(u !in 0 until 2*w || v !in 0 until 2*h)continue
                        val px=source[j][(v/2)*w+u/2]
                        val d=abs(EngineImage.luma(px)-target)
                        val wt=if(j!=1 && d>32)0.0 else (if(u%2==0 && v%2==0)1.0 else .25)/(1+d*.04)
                        r+=Color.red(px)*wt;g+=Color.green(px)*wt;b+=Color.blue(px)*wt;total+=wt
                    }
                    if(total>0)row[x]=Color.rgb((r/total).roundToInt(),(g/total).roundToInt(),(b/total).roundToInt())
                }
                out.setPixels(row,0,w*2,0,y,w*2,1)
            }
            out
        }finally{expanded.forEach{it.recycle()}}
    }
}
