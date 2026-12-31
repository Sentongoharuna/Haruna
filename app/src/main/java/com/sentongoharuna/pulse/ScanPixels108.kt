package com.sentongoharuna.pulse

import android.graphics.*
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.sentongoharuna.pulse.Sheet108.Pt
import com.sentongoharuna.pulse.Sheet108.Paper
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal data class Correction108(
    val page:Paper, val angle:Int=0, val skew:Float=0f, val bend:Float=page.curvature,
    val fold:Float=0f, val lens:Float=0f, val ratio:Float=0f,
    val mesh:List<Pt> = List(5){Pt(0f,0f)}, val kind:String="Document"
){
    fun aspect(b:Bitmap)=if(ratio>0)ratio else page.ratio(b.width,b.height)
    fun map():Matrix{
        val dest=FloatArray(8){if(it%2==0)page.q[it/2].x else page.q[it/2].y}
        return Matrix().apply{check(setPolyToPoly(floatArrayOf(0f,0f,1f,0f,1f,1f,0f,1f),0,dest,0,4))}
    }
    // Projective page first. The five user handles deform its edges and centre.
    fun offset(u:Float,v:Float):Pt{
        val x=2*u-1;val y=2*v-1;val a=1-abs(x);val b=1-abs(y)
        val radius=(x*x+y*y)*lens
        val f=fold*max(0f,1-abs(x)*4)
        return Pt(x*radius,y*radius+(1-x*x)*bend-y*f)+
            mesh[0]*(a*max(0f,-y))+mesh[1]*(b*max(0f,x))+mesh[2]*(a*max(0f,y))+
            mesh[3]*(b*max(0f,-x))+mesh[4]*(a*b)
    }
    fun project(x:Float,y:Float,m:Matrix):Pt{
        val p=floatArrayOf(x,y);m.mapPoints(p)
        return Pt(p[0],p[1])+offset(x,y)
    }
    fun drag(i:Int,p:Pt):Correction108{
        if(i<4){
            val q=page.q.toMutableList().apply{set(i,p.bounded())}
            return if(Sheet108.valid(q))copy(page=page.copy(q=q)) else this
        }
        val h=handles[i-4]
        val diff=p-project(h.x,h.y,map())
        val patch=mesh.toMutableList()
        val d=patch[i-4]+diff
        patch[i-4]=Pt(d.x.coerceIn(-.15f,.15f),d.y.coerceIn(-.15f,.15f))
        return copy(mesh=patch)
    }
    companion object{val handles=listOf(Pt(.5f,0f),Pt(1f,.5f),Pt(.5f,1f),Pt(0f,.5f),Pt(.5f,.5f))}
}

internal object ScanPixels108{
    fun busy()=Monitor125.busy()
    private fun checkWork(){check(!busy() && !Thread.currentThread().isInterrupted){"Scanner paused for recording"}}
    fun preview(proxy:ImageProxy):Sheet108.Frame{
        val plane=proxy.planes.first()
        val b=plane.buffer
        val sw=proxy.width;val sh=proxy.height
        val step=max(1,max(sw,sh)/300)
        val rot=proxy.imageInfo.rotationDegrees
        val w=(if(rot%180==0)sw else sh)/step
        val h=(if(rot%180==0)sh else sw)/step
        val data=IntArray(w*h){
            val x=it%w*step;val y=it/w*step
            val sx=when(rot){90->y;180->sw-1-x;270->sw-1-y;else->x}
            val sy=when(rot){90->sh-1-x;180->sh-1-y;270->x;else->y}
            b.get(sy*plane.rowStride+sx*plane.pixelStride).toInt() and 255
        }
        return Sheet108.inspect(data,w,h)
    }
    fun inspect(src:Bitmap):Sheet108.Frame{
        val scale=min(1f,800f/max(src.width,src.height))
        val w=(src.width*scale).toInt();val h=(src.height*scale).toInt()
        require(w>=12 && h>=12){"Image too small"}
        val small=Bitmap.createScaledBitmap(src,w,h,true)
        val y=IntArray(w*h)
        small.getPixels(y,0,w,0,0,w,h)
        if(small!==src)small.recycle()
        for(i in y.indices){
            val p=y[i]
            y[i]=((p shr 16 and 255)*77+(p shr 8 and 255)*150+(p and 255)*29) shr 8
        }
        return PaperGeometry109.inspect(y,w,h,::checkWork)
    }
    fun decode(file:File,edgeLimit:Int=3200):Bitmap{
        checkWork()
        val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true;inSampleSize=1}
        BitmapFactory.decodeFile(file.path,opt)
        if(opt.outWidth<=0 || opt.outHeight<=0){
            val header=file.inputStream().use{input->ByteArray(4).also{require(input.read(it)==4)}}
            require(header.contentEquals(byteArrayOf(73,73,42,0)) || header.contentEquals(byteArrayOf(77,77,0,42)))
            val dest=File.createTempFile("desk108-tiff-",".png",file.parentFile)
            try{
                val session=com.arthenica.ffmpegkit.FFmpegKit.executeWithArgumentsAsync(arrayOf("-nostdin","-y","-loglevel","error","-protocol_whitelist","file","-f","image2pipe","-c:v","tiff","-max_pixels","24000000","-threads","1","-i",file.path,"-frames:v","1","-vf","scale=3000:3000:force_original_aspect_ratio=decrease","-threads","1",dest.path),{})
                try{
                    val end=android.os.SystemClock.elapsedRealtime()+30000
                    while(session.returnCode==null && session.failStackTrace==null){
                        checkWork();check(android.os.SystemClock.elapsedRealtime()<end);Thread.sleep(50)
                    }
                    require(com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.returnCode))
                }finally{if(session.returnCode==null)session.cancel()}
                return decode(dest)
            }finally{dest.delete()}
        }
        while(max(opt.outWidth,opt.outHeight)/opt.inSampleSize>edgeLimit ||
            opt.outWidth.toLong()*opt.outHeight/(opt.inSampleSize.toLong()*opt.inSampleSize)>5400000){
            opt.inSampleSize=opt.inSampleSize*2
        }
        opt.inJustDecodeBounds=false
        val b=requireNotNull(BitmapFactory.decodeFile(file.path,opt))
        val exif=runCatching{ExifInterface(file)}.getOrNull()?:return b
        val m=Matrix()
        if(exif.isFlipped)m.setScale(-1f,1f)
        m.postRotate(exif.rotationDegrees.toFloat())
        return if(m.isIdentity)b else Bitmap.createBitmap(b,0,0,b.width,b.height,m,true).also{if(it!==b)b.recycle()}
    }
    private fun blend(a:Int,b:Int,t:Int):Int{
        val mask=0xff00ff
        return ((((a and mask)*(256-t)+(b and mask)*t) ushr 8) and mask) or
            ((((a and 65280)*(256-t)+(b and 65280)*t) ushr 8) and 65280) or Color.BLACK
    }
    // Inverse sampling keeps text sharp without allocating objects per pixel.
    fun correct(src:Bitmap,edit:Correction108,limit:Int=2600):Bitmap{
        checkWork()
        val w=src.width;val h=src.height
        val ratio=edit.aspect(src)
        val q=edit.page.q
        val size=min(limit.toFloat(),q.indices.maxOf{i->
            val d=q[i]-q[(i+1)%4];hypot(d.x*w,d.y*h)
        }).roundToInt().coerceAtLeast(48)
        val width=if(ratio>=1)size else (size*ratio).roundToInt()
        val height=if(ratio<=1)size else (size/ratio).roundToInt()
        val pixels=IntArray(w*h)
        src.getPixels(pixels,0,w,0,0,w,h)
        val out=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        val row=IntArray(width)
        val m=edit.map()
        for(y in 0 until height){
            if(y%32==0)checkWork()
            val v=y/(height-1f)
            var start=edit.project(0f,v,m)
            var x=0
            while(x<width){
                val edge=min(width-1,x+12)
                val end=edit.project(edge/(width-1f),v,m)
                val length=max(1,edge-x)
                val origin=x
                while(x<edge || (edge==width-1 && x==edge)){
                    val t=(x-origin).toFloat()/length
                    val a=((start.x+(end.x-start.x)*t)*(w-1)).coerceIn(0f,w-1f)
                    val b=((start.y+(end.y-start.y)*t)*(h-1)).coerceIn(0f,h-1f)
                    val xx=min(w-2,a.toInt());val yy=min(h-2,b.toInt())
                    val k=xx+yy*w;val f=((a-xx)*256).toInt()
                    row[x++]=blend(blend(pixels[k],pixels[k+1],f),blend(pixels[k+w],pixels[k+w+1],f),((b-yy)*256).toInt())
                }
                start=end
            }
            out.setPixels(row,0,width,0,y,width,1)
        }
        if(edit.angle==0 && abs(edit.skew)<.05f)return out
        val transform=Matrix().apply{setRotate(edit.angle+edit.skew)}
        val rect=RectF(0f,0f,width.toFloat(),height.toFloat())
        transform.mapRect(rect)
        transform.postTranslate(-rect.left,-rect.top)
        val rotated=Bitmap.createBitmap(ceil(rect.width()).toInt(),ceil(rect.height()).toInt(),Bitmap.Config.ARGB_8888)
        Canvas(rotated).apply{drawColor(Color.WHITE);drawBitmap(out,transform,Paint(Paint.FILTER_BITMAP_FLAG))}
        out.recycle()
        return rotated
    }
    /** Repeated short, right-aligned price fields separated from the item description.
     * Use this layout hint if OCR returns no class on a low-resolution page. */
    fun receiptLayout(page:Bitmap):Boolean{
        val w=page.width;val h=page.height
        if(w>h || w<180)return false
        val pixels=IntArray(w)
        val bands=mutableListOf<Int>()
        var streak=0;var end=0
        fun closeBand(){
            if(streak in max(2,h/220)..max(6,h/20))bands+=end
            streak=0;end=0
        }
        for(y in h/4 until h*4/5){
            page.getPixels(pixels,0,w,0,y,w,1)
            var left=0;var space=0;var right=0;var last=0
            for(x in w/20 until w*97/100){
                val rgb=pixels[x]
                if((rgb shr 8 and 255)>138)continue
                when{
                    x<w*55/100->left++
                    x in w*68/100 until w*75/100->space++
                    x>=w*75/100->{right++;last=x}
                }
            }
            if(left>w/80 && right>=w/120 && space<=1 && last>=w*83/100){
                streak++;end=max(end,last)
            }else closeBand()
        }
        closeBand()
        return bands.any{x->bands.count{abs(it-x)<w/35}>=3}
    }

    // Recognition is local and temporary. Only the suggested type and angles survive.
    fun identify(src:Bitmap,initial:Correction108):Correction108{
        val small=correct(src,initial,950)
        val layout=if(receiptLayout(small))"Receipt" else Sheet108.kind("",initial.aspect(src))
        var best=initial.copy(kind=layout)
        val client=runCatching{TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)}.getOrElse{
            small.recycle();return best
        }
        var score=0
        try{
            for(angle in listOf(0,180,90,270)){
                checkWork()
                val result=runCatching{Tasks.await(client.process(InputImage.fromBitmap(small,angle)),4,TimeUnit.SECONDS)}.getOrNull()?:continue
                val lines=result.textBlocks.flatMap{it.lines}
                val words=result.text.split(Regex("[^A-Za-z0-9]+")).filter{it.length>=3}
                val quality=words.sumOf{it.length}+words.count{it.lowercase() in setOf("the","date","total","name","and","of","for","receipt","amount","invoice","payment")}*12
                if(quality<=score)continue
                val slopes=lines.mapNotNull{line->
                    val p=line.cornerPoints?:return@mapNotNull null
                    if(p.size<2 || p[1].x-p[0].x<40)null else Math.toDegrees(atan2((p[1].y-p[0].y).toDouble(),(p[1].x-p[0].x).toDouble())).toFloat()
                }.filter{abs(it)<10}.sorted()
                val ratio=if(angle%180==0)initial.aspect(src) else 1/initial.aspect(src)
                val columns=if(result.textBlocks.count{it.lines.size>4 && (it.boundingBox?.width()?:1000)<small.width*.5}>=2)2 else 1
                score=quality
                val kind=Sheet108.kind(result.text,ratio,columns)
                val label=if(layout=="Receipt" && kind in listOf("Document","Book"))layout else kind
                best=initial.copy(kind=label,angle=angle,skew=if(slopes.size in 1..2)-(slopes.last()) else 0f)
            }
        }catch(_:Exception){
            // Keep the best completed pass if recognition is unavailable.
        }finally{runCatching{client.close()};small.recycle()}
        return best
    }
}
