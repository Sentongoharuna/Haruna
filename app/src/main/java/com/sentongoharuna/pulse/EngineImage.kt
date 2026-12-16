package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.camera.core.ImageCapture
import kotlin.math.*

internal fun Engine20.sequenceDone(i:Int,frames:List<Uri>){
    if(!on(i)||frames.size!=3 || working)return
    frames.forEachIndexed{j,u->put(slotKey(true,j),u.toString())}
    show(i)
    job{EngineImage.fusion(this,i)}
}
internal fun Engine20.photo20(){
    val i=n
    if(i==56){
        val supported=camera()?.cameraInfo?.isZslSupported==true
        note(if(supported)"This lens reports buffered capture support. Use single JPEG photos, flash off, without extensions or video." else "Buffered capture unavailable or the camera is still starting.")
        action("Open single-photo capture"){idle{
            if(mode().still){main?.engineSequence(0)?.let{tell(it)} ?:close()}
            else a.startActivity(ModeManager.intent(a,p,ShootMode.PHOTO))
        }}
        return
    }
    if(i in listOf(53,54,55,58)){
        note(when(i){
            53->"Capture three RAW photos. Combines aligned Bayer detail in a centre crop from uncompressed 16-bit DNGs. Originals stay in Gallery."
            54->"Use a dark, normal and bright exposure. Moving patches retain the middle frame. Exposure changes only for the bracket."
            55->"Set distinct focus A and B marks in Main. The sharper local areas of three views form one image."
            else->"Use three matching exposures. Moving areas take detail from the sharpest view."
        })
        if(p==Cam19.MAIN && mode().still)action("Arm three shots and merge   /   then press shutter","arm"){
            val reason=main?.engineSequence(i)
            if(reason!=null)tell(reason) else close()
        }else action("Open Main Photo for capture"){idle{EngineIndex.open(a,Cam19.MAIN,i)}}
        action("Return to single JPEG"){idle{main?.engineSequence(0)?.let{tell(it)} ?:close()}}
        sources(true,3)
        action("Merge photos A + B + C"){job{EngineImage.fusion(this,i)}}
    }else{
        sources(true,if(i==79)2 else 1)
        when(i){
            57->{slider("moire","Colour smoothing",65,5,100);action("Reduce false colour"){job{EngineImage.colourClean(this)}}}
            77->{
                slider("perspective","Top inset",0,-24,24);slider("crop","Crop per side",0,0,24)
                option("turn","Turn clockwise",listOf("0","90","180","270"))
                note("Requires Android 14 or later and an Ultra HDR source with a recoverable gain map.")
                action("Correct geometry and preserve HDR"){job{EngineImage.ultra(this)}}
            }
            79->{
                slider("change","Change threshold",26,8,80," / 255")
                note("Use two aligned dates. Red marks candidate changes after compensating for average light. Confirm shadows, people and parallax yourself.")
                action("Register and mark differences"){job{EngineImage.changes(this)}}
                action("Compare dates with divider"){compare20(true)}
            }
        }
    }
    result(true)
}
internal object EngineImage {
    fun luma(c:Int)=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
    fun ch(c:Int,s:Int)=c shr s and 255
    fun at(b:Bitmap,x:Int,y:Int)=b.getPixel(x.coerceIn(0,b.width-1),y.coerceIn(0,b.height-1))
    fun centre(b:Bitmap)=IslandAnalysis.read(b,Rect(b.width*3/8,b.height*3/8,b.width*5/8,b.height*5/8)).detail
    fun zones(b:Bitmap):String{
        val w=b.width/4;val h=b.height/4
        val points=listOf("Centre" to (3 to 3),"Top left" to (0 to 0),"Top right" to (6 to 0),"Bottom left" to (0 to 6),"Bottom right" to (6 to 6))
        return points.joinToString("\n"){(label,q)->
            val x=q.first*w/2;val y=q.second*h/2
            label+"    "+IslandAnalysis.read(b,Rect(x,y,x+w,y+h)).detail+" / 100"
        }
    }
    fun contrast(b:Bitmap):Double{
        var total=0.0;var square=0.0;var n=0
        for(y in 0 until b.height step 8)for(x in 0 until b.width step 8){
            val l=luma(b.getPixel(x,y));total+=l;square+=l*l;n++
        }
        return sqrt(max(0.0,square/n-(total/n).pow(2)))
    }
    // Coarse-to-fine gradient registration. Opposite edges reduce sensitivity to the brightness of a bracket.
    fun registration(a:Bitmap,b:Bitmap,fx:Float=.5f,fy:Float=.5f,span:Float=.31f):Triple<Int,Int,Double>{
        require(a.width==b.width && a.height==b.height && min(a.width,a.height)>=32){"Use matching image dimensions"}
        val w=a.width;val h=a.height
        val scale=max(1,min(w,h)/32)
        var dx=0;var dy=0;var best=1e9;var step=Integer.highestOneBit(scale)
        val left=((fx-span)*w).toInt().coerceAtLeast(2);val top=((fy-span)*h).toInt().coerceAtLeast(2)
        val right=((fx+span)*w).toInt().coerceAtMost(w-2);val bottom=((fy+span)*h).toInt().coerceAtMost(h-2)
        while(step>=1){
            val cx=dx;val cy=dy;best=Double.MAX_VALUE
            for(i in -2..2)for(j in -2..2){
                val mx=cx+i*step;val my=cy+j*step
                var sum=0L;var count=0
                val d=max(1,step/2)
                for(y in top until bottom step max(1,(bottom-top)/22))for(x in left until right step max(1,(right-left)/24)){
                    val xx=x+mx;val yy=y+my
                    if(min(x,xx)<d || max(x,xx)>=w-d || min(y,yy)<d || max(y,yy)>=h-d)continue
                    val l=luma(a.getPixel(x+d,y))-luma(a.getPixel(x-d,y))-luma(b.getPixel(xx+d,yy))+luma(b.getPixel(xx-d,yy))
                    val v=luma(a.getPixel(x,y+d))-luma(a.getPixel(x,y-d))-luma(b.getPixel(xx,yy+d))+luma(b.getPixel(xx,yy-d))
                    sum+=min(100,abs(l)+abs(v));count++
                }
                val score=if(count<12)1e8 else sum.toDouble()/count+.001*(abs(mx)+abs(my))
                if(score<best){best=score;dx=mx;dy=my}
            }
            step/=2
        }
        return Triple(dx,dy,best)
    }
    fun motion(a:Bitmap,b:Bitmap,x:Float,y:Float):Double{val m=registration(a,b,x,y,.15f);return hypot(m.first.toDouble(),m.second.toDouble())}
    private fun save(e:Engine20,b:Bitmap):String{
        val u=StudioMedia19.savePhoto(e.a,b);e.put("imageOut",u.toString())
        return "Saved separately • "+b.width+" × "+b.height
    }
    fun calibrate(e:Engine20,k:String):String{
        fun patches(i:Int):List<Int>{
            val b=StudioMedia19.photo(e.a,e.file(true,i),900)
            return try{List(24){j->
                val x=(2*(j%6)+1)*b.width/12;val y=(2*(j/6)+1)*b.height/8
                var r=0;var g=0;var blue=0
                for(t in -3..3)for(v in -3..3){val c=at(b,x+t,y+v);r+=ch(c,16);g+=ch(c,8);blue+=ch(c,0)}
                Color.rgb(r/49,g/49,blue/49)
            }}finally{b.recycle()}
        }
        val a=patches(0);val b=patches(1)
        val gains=listOf(16,8,0).map{s->
            val values=a.indices.filter{ch(a[it],s) in 18..238 && ch(b[it],s) in 18..238}.map{ch(a[it],s).toDouble()/ch(b[it],s)}.sorted()
            require(values.size>=6){"Need more unclipped colour patches"}
            values[values.size/2].coerceIn(.55,1.85)
        }
        val v=gains.joinToString(","){fmt20(it)};e.put(k,v);return "Saved RGB gains • "+v
    }
    fun correct(e:Engine20,k:String):String{
        val g=e.read(k).split(",").mapNotNull{it.toFloatOrNull()};require(g.size==3){"Calibrate this lens first"}
        val b=StudioMedia19.photo(e.a,e.file(true),3500)
        val t=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888)
        Canvas(t).drawBitmap(b,0f,0f,Paint().apply{colorFilter=ColorMatrixColorFilter(ColorMatrix().apply{setScale(g[0],g[1],g[2],1f)})})
        b.recycle();return try{save(e,t)}finally{t.recycle()}
    }
    private fun pixels(b:Bitmap)=IntArray(b.width*b.height).also{b.getPixels(it,0,b.width,0,0,b.width,b.height)}
    private fun texture(q:IntArray,j:Int,w:Int)=abs(luma(q[j-w])-luma(q[j+w]))+abs(luma(q[j-1])-luma(q[j+1]))
    fun colourClean(e:Engine20):String{
        val b=StudioMedia19.photo(e.a,e.file(true),3300)
        val w=b.width;val h=b.height;val x=pixels(b);b.recycle()
        val result=x.clone();val strength=e.num("moire",65)/100.0
        for(y in 2 until h-2)for(t in 2 until w-2){
            val k=y*w+t;val c=x[k];val lum=luma(c)
            val phase=abs(luma(x[k+1])+luma(x[k-1])-2*lum)+abs(luma(x[k+w])+luma(x[k-w])-2*lum)
            if(phase<16)continue
            val amount=strength*min(1.0,phase/96.0)
            var out=Color.BLACK
            for(s in 0..16 step 8){
                var sum=0
                for(v in -2..2)for(u in -2..2){val z=x[k+u+v*w];sum+=ch(z,s)-luma(z)}
                out=out or (((1-amount)*ch(c,s)+amount*(lum+sum/25.0)).roundToInt().coerceIn(0,255) shl s)
            }
            result[k]=out
        }
        val out=Bitmap.createBitmap(result,w,h,Bitmap.Config.ARGB_8888)
        return try{save(e,out)}finally{out.recycle()}
    }
    fun fusion(e:Engine20,mode:Int):String{
        val uris=List(3){e.file(true,it)}
        require(uris.distinct().size==3){"Choose three different frames"}
        val frames=mutableListOf<Bitmap>()
        try{
            uris.forEachIndexed{i,u->
                e.tell("Reading frame "+(i+1)+" of 3")
                frames+=if(mode==53)Raw20.read(e.a,u) else StudioMedia19.photo(e.a,u,2400)
            }
            if(mode==58)java.util.Collections.swap(frames,1,frames.indices.maxBy{centre(frames[it])})
            e.tell("Aligning detail…")
            val b=if(mode==53)Raw20.reconstruct(frames) else merge(frames,mode)
            return try{save(e,b)}finally{b.recycle()}
        }finally{frames.forEach{it.recycle()}}
    }
    fun merge(images:List<Bitmap>,mode:Int):Bitmap{
        val ref=images[1];val w=ref.width;val h=ref.height
        val shifts=images.map{if(it===ref)Triple(0,0,0.0) else registration(ref,it)}
        val usable=shifts.indices.filter{shifts[it].third<55}
        require(usable.size>1){"Could not align frames. Keep the original and try again."}
        val a=images.map{pixels(it)}
        val offsets=shifts.map{it.first+it.second*w}
        val borderX=shifts.maxOf{abs(it.first)}+3;val borderY=shifts.maxOf{abs(it.second)}+3
        val averages=a.map{q->(0 until q.size step 97).map{luma(q[it])}.average().coerceAtLeast(2.0)}
        val scale=averages.map{averages[1]/it}
        val result=a[1].clone()
        val weights=DoubleArray(3)
        for(y in borderY until h-borderY)for(x in borderX until w-borderX){
            val k=y*w+x
            val base=luma(a[1][k])
            var sum=0.0
            for(j in usable){
                val q=a[j];val pos=k+offsets[j];val lum=luma(q[pos])
                val delta=abs(lum*scale[j]-base)
                val score=when(mode){
                    55->{
                        val d=texture(q,pos,w)+texture(q,pos-w,w)+texture(q,pos+w,w)+texture(q,pos-1,w)+texture(q,pos+1,w)
                        (d+6.0).pow(3)
                    }
                    54->if(j!=1 && delta>28 && base in 16..235)0.0 else .01+(127-abs(127-lum)).coerceAtLeast(0)/127.0
                    else->if(j==1)1.0 else (1.0-delta/26).coerceAtLeast(0.0).pow(2)
                }
                weights[j]=score;sum+=score
            }
            if(sum<=0)continue
            var colour=Color.BLACK
            for(s in 0..16 step 8){
                var v=0.0
                for(j in usable)v+=ch(a[j][k+offsets[j]],s)*weights[j]*(if(mode==54)1.0 else scale[j])
                colour=colour or ((v/sum).roundToInt().coerceIn(0,255) shl s)
            }
            result[k]=colour
        }
        return Bitmap.createBitmap(result,w,h,Bitmap.Config.ARGB_8888)
    }
    fun changes(e:Engine20):String{
        val a=StudioMedia19.photo(e.a,e.file(true),2000);val b=StudioMedia19.photo(e.a,e.file(true,1),2000)
        try{
            val (dx,dy,r)=registration(a,b)
            require(r<52){"Alignment uncertain. Match framing and retry."}
            val x=pixels(a);val y=pixels(b);val w=a.width;val h=a.height
            val cut=e.num("change",26)
            val shift=(0 until x.size step 79).map{luma(y[it])-luma(x[it])}.average()
            var count=0
            for(j in 0 until h)for(i in 0 until w){
                if(i+dx !in 0 until w || j+dy !in 0 until h)continue
                val t=j*w+i;val dest=t+dy*w+dx
                if(abs(luma(y[dest])-luma(x[t])-shift)>cut){
                    count++;y[dest]=Color.rgb(246,ch(y[dest],8)/3,ch(y[dest],0)/3)
                }
            }
            val out=Bitmap.createBitmap(y,w,h,Bitmap.Config.ARGB_8888)
            return try{save(e,out)+" • "+fmt20(100.0*count/x.size)+"% candidate pixels • alignment "+dx+", "+dy}finally{out.recycle()}
        }finally{a.recycle();b.recycle()}
    }
    fun ultra(e:Engine20):String{
        require(Build.VERSION.SDK_INT>=34){"Requires Android 14"}
        val src=ImageDecoder.createSource(e.a.contentResolver,e.file(true))
        val b=ImageDecoder.decodeBitmap(src){d,_,_->d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE}
        val gm=requireNotNull(b.gainmap){"No Ultra HDR gain map. Original preserved."}
        fun transform(input:Bitmap):Bitmap{
            val w=input.width.toFloat();val h=input.height.toFloat();val crop=e.num("crop",0)*.01f
            val lean=e.num("perspective",0)*.01f
            val top=(max(0f,lean)+crop)*w;val bottom=(max(0f,-lean)+crop)*w
            val from=floatArrayOf(top,crop*h,w-top,crop*h,w-bottom,(1-crop)*h,bottom,(1-crop)*h)
            val m=Matrix();check(m.setPolyToPoly(from,0,floatArrayOf(0f,0f,w,0f,w,h,0f,h),0,4))
            val out=Bitmap.createBitmap(input.width,input.height,input.config ?: Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(input,m,Paint(Paint.FILTER_BITMAP_FLAG))
            val angle=e.num("turn",0)
            return if(angle==0)out else Bitmap.createBitmap(out,0,0,out.width,out.height,Matrix().apply{postRotate(angle.toFloat())},true).also{if(it!==out)out.recycle()}
        }
        val image=transform(b);val gain=transform(gm.gainmapContents)
        gm.gainmapContents=gain;image.gainmap=gm
        val tmp=java.io.File.createTempFile("hdr20",".jpg",e.a.cacheDir)
        try{
            tmp.outputStream().use{check(image.compress(Bitmap.CompressFormat.JPEG,98,it))}
            val checkMap=BitmapFactory.decodeFile(tmp.path,BitmapFactory.Options().apply{inSampleSize=4})
            val valid=checkMap?.hasGainmap()==true;checkMap?.recycle()
            require(valid){"HDR verification failed. The original is unchanged."}
            val u=StudioMedia19.savePhoto(e.a,null,tmp);e.put("imageOut",u.toString())
            return "HDR copy saved • gain map verified"
        }finally{tmp.delete();image.recycle();b.recycle();gain.recycle()}
    }
}
