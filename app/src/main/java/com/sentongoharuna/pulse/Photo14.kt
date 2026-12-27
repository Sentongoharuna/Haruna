package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.exifinterface.media.ExifInterface
import java.util.concurrent.Executors
import kotlin.math.*

internal class Photo14(private val v:Vision101){
    private val a=v.a
    private val worker=Executors.newSingleThreadExecutor{r->Thread(r,"DU stills").apply{priority=Thread.MIN_PRIORITY}}
    @Volatile private var ticket=0
    private var panel:LinearLayout?=null
    private var token=-1
    private val back=object:OnBackPressedCallback(false){override fun handleOnBackPressed(){cancel()}}
    private val feed get()=IslandFeed.forHost(a)
    var pending=false;private set
    var finalCopy:Uri?=null;private set
    var lastMotion:Uri?=null;private set
    private var preferMs=0L
    var last:Pair<List<Uri>,Still14.Recipe>?=null;private set
    private fun note(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    fun cancel(){
        ticket++
        if(pending){feed.photoStart();pending=false}
        back.remove()
        panel?.let{(it.parent as? ViewGroup)?.removeView(it)}
        panel=null
    }
    fun destroy(){cancel();worker.shutdownNow()}
    private fun start(label:String):Int{
        cancel();pending=true
        token=feed.photoStart();feed.photoStep(token,label,1,4)
        return ticket
    }
    private fun decode(uri:Uri,limit:Int):Bitmap{
        val r=a.contentResolver
        val o=BitmapFactory.Options().apply{inJustDecodeBounds=true;inSampleSize=1}
        r.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,o)}
        require(min(o.outWidth,o.outHeight)>=32)
        while(max(o.outWidth,o.outHeight)/o.inSampleSize>limit*1.45)o.inSampleSize*=2
        o.inJustDecodeBounds=false
        val raw=requireNotNull(r.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,o)})
        val exif=r.openInputStream(uri)!!.use{ExifInterface(it)}
        val z=min(1f,limit.toFloat()/max(raw.width,raw.height))
        val m=Matrix().apply{if(exif.isFlipped)postScale(-1f,1f);postRotate(exif.rotationDegrees.toFloat());postScale(z,z)}
        return Bitmap.createBitmap(raw,0,0,raw.width,raw.height,m,true).also{if(it!==raw)raw.recycle()}
    }
    private fun pixels(b:Bitmap)=IntArray(b.width*b.height).also{b.getPixels(it,0,b.width,0,0,b.width,b.height)}
    private fun score(u:Uri,portrait:Boolean):Pair<Float,Int>{
        val b=decode(u,512)
        try{
            val read=Vision32.read(b)
            val faces=if(portrait)runCatching{Vision32.faces(b)}.getOrNull().orEmpty() else emptyList()
            val eye=faces.mapNotNull{face->listOfNotNull(face.leftEyeOpenProbability,face.rightEyeOpenProbability).minOrNull()}.minOrNull()
            val smile=faces.mapNotNull{it.smilingProbability}.maxOrNull()
            var sum=0;var n=0
            for(face in faces){
                val rect=face.boundingBox
                for(y in rect.top.coerceAtLeast(1) until min(rect.bottom,b.height) step 2)
                    for(x in rect.left.coerceAtLeast(1) until min(rect.right,b.width) step 2){
                        sum+=abs(Still14.l(b.getPixel(x,y))-Still14.l(b.getPixel(x-1,y-1)));n++
                    }
            }
            return (Still14.rank(read.sharp,read.mean,read.clip,eye,smile,sum/n.coerceAtLeast(1))+
                if(faces.isEmpty())0f else 24f) to faces.size
        }finally{b.recycle()}
    }
    fun process(files:List<Uri>,q:Still14.Recipe){
        if(files.isEmpty()||a.studioRecording()||a.isDestroyed)return
        last=files.toList() to q
        val work=start(Still14.programs[q.program])
        worker.execute{
            runCatching{
                val scores=files.map{check(work==ticket);score(it,q.program==5)}
                val index=if(q.program==2)files.size/2 else scores.indices.maxByOrNull{scores[it].first}?:0
                val ref=files[index]
                val runtime=Runtime.getRuntime()
                val headroom=runtime.maxMemory()-runtime.totalMemory()+runtime.freeMemory()
                val side=when{
                    headroom<120000000->1024
                    headroom<240000000||runtime.maxMemory()<300000000->1440
                    else->2048
                }
                val b=decode(ref,side)
                val w=b.width;val h=b.height
                val arrays=mutableListOf(pixels(b))
                val sources=mutableListOf(ref)
                if(q.program in listOf(1,2,3,6))for((i,u) in files.withIndex()){
                    if(i==index)continue
                    check(work==ticket)
                    val other=decode(u,side)
                    if(other.width==w&&other.height==h){arrays.add(pixels(other));sources.add(u)}
                    other.recycle()
                }
                a.runOnUiThread{if(work==ticket)feed.photoStep(token,"Developing",2,4)}
                val shifts=arrays.drop(1).map{check(work==ticket);Still14.align(arrays.first(),it,w)}
                val fused=if(arrays.size>1)Still14.fuse(arrays,w,q.program,shifts){work==ticket} else Still14.Fusion(arrays[0],1,0)
                val portrait=q.style==1||q.light!=0||q.depth>0
                check(work==ticket)
                val matte=if(portrait){
                    val factor=min(1f,512f/max(w,h))
                    val mini=Bitmap.createScaledBitmap(b,(w*factor).roundToInt().coerceAtLeast(1),(h*factor).roundToInt().coerceAtLeast(1),true)
                    val mask=Vision32.mask(mini)
                    val mw=mini.width;val mh=mini.height
                    if(mini!==b)mini.recycle()
                    mask?.let{
                        check(work==ticket)
                        val field=Image16.matte(it,mw,mh,w,h)
                        Portrait33.refine(field,fused.pixels,w)
                        field.takeIf{it.any{p->p>.55f}}
                    }
                }else null
                check(work==ticket)
                val background=if(matte!=null&&q.depth>0)Image16.soften(fused.pixels,w,matte){work==ticket} else null
                val result=Still14.develop(fused.pixels,w,q,matte,background?.render(w,h,0,h){work==ticket}){work==ticket}
                val image=Bitmap.createBitmap(result,w,h,Bitmap.Config.ARGB_8888)
                val line=when{
                    q.program==5->"Recommended ${index+1} of ${files.size}  ·  "+if(scores[index].second>0)"${scores[index].second} faces" else "Sharpness only"
                    files.size>1->"${fused.used} of ${files.size} aligned  ·  ${Still14.programs[q.program]}"
                    else->Still14.looks[q.style]
                }+if(portrait&&matte==null)"  ·  No subject mask" else ""
                a.runOnUiThread{
                    if(ticket!=work||a.studioRecording())return@runOnUiThread
                    pending=false;feed.photoDone(token,ref)
                    show(b,image,line,ref,null,NativePhoto15.Plan(sources,w,h,shifts,q,matte,background))
                }
            }.onFailure{failed(work,"Cannot develop this set. Check the originals in Gallery.")}
        }
    }
    private fun failed(work:Int,s:String)=a.runOnUiThread{
        if(ticket==work){pending=false;panel?.findViewWithTag<TextView>("still14.status")?.text=s;feed.photoStart();note(s)}
    }
    fun motion(uri:Uri,mark:Long){
        lastMotion=uri;preferMs=mark
        openMotion()
    }
    fun openMotion(){
        val uri=lastMotion?:return
        val work=start("Reading motion clip")
        worker.execute{
            runCatching{
                val r=MediaMetadataRetriever()
                val duration=try{
                    r.setDataSource(a,uri)
                    requireNotNull(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull())
                }finally{r.release()}
                val pos=preferMs.coerceIn(0L,max(0,duration-80).toLong()).toInt()
                val b=frame(uri,pos)
                a.runOnUiThread{
                    if(work!=ticket)return@runOnUiThread
                    pending=false;feed.photoStart();show(b,b,"Motion photo   /   Select a moment",uri,duration)
                }
            }.onFailure{failed(work,"Video retained. Open the clip in Gallery.")}
        }
    }
    private fun frame(uri:Uri,ms:Int):Bitmap{
        val r=MediaMetadataRetriever()
        try{
            r.setDataSource(a,uri)
            return requireNotNull(r.getFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST))
        }finally{r.release()}
    }
    private fun publish(bitmap:Bitmap,original:Uri,motion:Boolean,plan:NativePhoto15.Plan?=null,embed:Boolean=false){
        if(pending||panel==null)return
        val work=++ticket
        pending=true
        token=feed.photoStart()
        val label=panel?.findViewWithTag<TextView>("still14.status")
        label?.text=if(plan!=null)"Full size   ·   Preparing" else "Saving a separate copy…"
        feed.photoStep(token,"Saving photo")
        finalCopy=null
        worker.execute{
            val r=a.contentResolver
            var native:Bitmap?=null
            val kind=when{embed->"Motion";motion->"Moment";plan!=null->"Full";else->"Enhanced"}
            runCatching{
                var lastPercent=0
                if(plan!=null)native=NativePhoto15.render(r,plan,{pct->
                    if(pct>=lastPercent+5||pct==100){
                        lastPercent=pct
                        a.runOnUiThread{if(ticket==work){
                            label?.text=if(pct<100)"Full size   ·   $pct%   ·   Close cancels" else "Saving JPEG…"
                            feed.photoStep(token,"Full size",pct,100)
                        }}
                    }
                }){work==ticket}
                val picture=native?:bitmap
                val length=if(embed)r.openAssetFileDescriptor(original,"r")!!.use{it.length} else 0L
                check(work==ticket)
                val values=ContentValues().apply{
                    put("_display_name","DU_"+System.currentTimeMillis()+"_"+(if(embed)"MP" else kind)+".jpg")
                    put("mime_type","image/jpeg")
                    if(Build.VERSION.SDK_INT>=29){put("relative_path","Pictures/DU");put("is_pending",1)}
                }
                val uri=requireNotNull(r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
                try{
                    var expected=0L
                    r.openOutputStream(uri)!!.buffered().use{dst->
                        if(embed){
                            val still=java.io.ByteArrayOutputStream()
                            check(bitmap.compress(Bitmap.CompressFormat.JPEG,97,still))
                            expected=r.openInputStream(original)!!.use{Motion15.write(still.toByteArray(),it,length,dst){work==ticket}}
                        }else check(picture.compress(Bitmap.CompressFormat.JPEG,97,dst))
                    }
                    check(work==ticket)
                    if(embed){
                        val stored=r.openFileDescriptor(uri,"r")!!.use{it.statSize}
                        if(stored>=0L)check(stored==expected)
                    }
                    if(Build.VERSION.SDK_INT>=29)check(r.update(uri,ContentValues().apply{put("is_pending",0)},null,null)>0)
                }catch(e:Throwable){r.delete(uri,null,null);throw e}
                if(!motion)PhotoLab.remember(a,Cam19.MAIN,original,uri,"Main • enhanced copy "+picture.width+" × "+picture.height)
                a.runOnUiThread{if(work==ticket){
                    finalCopy=uri;pending=false;feed.photoDone(token,uri);note("$kind saved to Pictures/DU");cancel()
                }}
            }.onFailure{
                failed(work,when{
                    embed->"Cannot embed this clip. Use Save frame or try a shorter MP4 under 512 MB."
                    plan!=null->"Full size unavailable. Check free space or choose Save copy."
                    else->"Could not save the copy. The original is unchanged."
                })
            }
            native?.recycle()
        }
    }
    private fun show(original:Bitmap,copy:Bitmap,line:String,uri:Uri,duration:Int?,plan:NativePhoto15.Plan?=null){
        if(a.isFinishing||a.isDestroyed||a.studioRecording())return
        val root=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xf208111b.toInt());isClickable=true}
        panel=root;root.tag="still14.review"
        fun text(s:String)=TextView(a).apply{text=s;textSize=15f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(16,20,16,20)}
        val label=text(line).apply{tag="still14.status"};root.addView(label,-1,-2)
        var current=copy
        val photo=ImageView(a).apply{setImageBitmap(copy);scaleType=ImageView.ScaleType.FIT_CENTER}
        root.addView(photo,LinearLayout.LayoutParams(-1,0,1f))
        val row=LinearLayout(a);val save=text(if(duration==null)"Save copy" else "Save frame")
        fun action(t:TextView,tag:String,go:()->Unit){
            t.tag="still14.$tag";t.minHeight=(52*a.resources.displayMetrics.density).toInt()
            t.isFocusable=true;t.setOnClickListener{if(!pending||tag=="close")go()}
            row.addView(t,LinearLayout.LayoutParams(0,-2,1f))
        }
        action(text("Close"),"close"){cancel()}
        val extra=text(if(duration==null)"Full size" else "Save Motion")
        if(duration==null){
            var before=false
            val compare=text("Original")
            action(compare,"compare"){
                before=!before
                photo.setImageBitmap(if(before)original else copy);compare.text=if(before)"Enhanced" else "Original"
                label.text=if(before)"Original  ·  ${original.width} × ${original.height} preview" else line
            }
        }else{
            root.addView(SeekBar(a).apply{
                isEnabled=true;max=(duration-80).coerceAtLeast(1);progress=preferMs.toInt().coerceIn(0,max);contentDescription="Motion frame"
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(bar:SeekBar){}
                    override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){if(!pending)label.text="Frame at $n ms"}
                    override fun onStopTrackingTouch(bar:SeekBar){
                        if(pending){bar.progress=preferMs.toInt();return}
                        val n=bar.progress;val work=++ticket;save.isEnabled=false;extra.isEnabled=false
                        worker.execute{
                            val b=runCatching{frame(uri,n)}.getOrNull()
                            a.runOnUiThread{if(work==ticket){
                                if(b!=null){current=b;photo.setImageBitmap(b);preferMs=n.toLong()}
                                else {bar.progress=preferMs.toInt();label.text="Frame unavailable. Keeping previous selection."}
                                save.isEnabled=true;extra.isEnabled=true
                            }}
                        }
                    }
                })
            },-1,-2)
        }
        save.setTextColor(0xff83ebcc.toInt())
        action(save,"save"){publish(current,uri,duration!=null)}
        extra.setTextColor(0xffffce91.toInt())
        action(extra,"full"){
            if(duration==null){label.text="Rendering full size   ·   Close to cancel";publish(current,uri,false,plan)}
            else android.app.AlertDialog.Builder(a).setTitle("Include the whole clip?")
                .setMessage("Anyone with this image can extract the complete video, including its audio and metadata. Up to 512 MB.")
                .setPositiveButton("Save Motion"){_,_->if(panel===root&&!pending){
                    label.text="Saving Motion Photo   ·   Close to cancel";publish(current,uri,true,embed=true)
                }}.setNegativeButton("Cancel",null).show()
        }
        root.addView(row,-1,-2)
        a.add101(root,-1,-1)
        root.translationZ=a.studioPreview().z+180*a.resources.displayMetrics.density;root.bringToFront()
        back.isEnabled=true;a.onBackPressedDispatcher.addCallback(back)
    }
}
