package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

import android.media.MediaMetadataRetriever
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaCodec
import org.json.JSONObject

internal fun Finder54.interview(id:String){
    val host=e.main
    val live=live
    if(id=="Exports"){
        val job=jobs.getString("latest",null)
        if(job==null)info("No interview in this installation. Start a consented take in Interview Cam.")
        else{
            val bar=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal)
            body.addView(bar,-1,dp(14))
            watch{
                val n=jobs.getInt(job+"percent",0)
                bar.progress=max(0,n)
                jobs.getString(job+"status","Waiting").orEmpty()+"  "+if(n<0)" · Check failed" else "$n%    "+jobs.getString(job+"eta","").orEmpty()
            }
            val urls=listOf("source","two","three")
            for((i,title)in listOf("01   Clean master","02   Facial analysis","03   Interview review").withIndex()){
                val t=info(title,Color.WHITE,16)
                updaters+={
                    val done=jobs.getString(job+urls[i],null)!=null && (i==0 || jobs.getInt(job+"percent",0)==100)
                    t.text=title+if(done)"   ✓" else if(i==2 && !jobs.getBoolean(job+"review",true))"   OFF" else "   ·"
                    t.setTextColor(if(done)mint else Color.WHITE)
                }
            }
            key(row(),"Open linked playback"){
                val two=jobs.getString(job+"two",null)
                if(host!=null && two!=null && jobs.getInt(job+"percent",0)==100)launch{
                    InterviewPlayback49.show(host,Uri.parse(two),jobs.getString(job+"three",null)?.let{Uri.parse(it)},"",job)
                }else tip("Open Interview Cam when the masters are ready")
            }
            watch{jobs.getString(job+"audit53","Saved video and audio checks pending").orEmpty()}
        }
        if(p==Cam19.INTERVIEW)key(row(),"Search private interview history"){history54()}
        key(row(),"Inspect last camera take"){launch{VideoReport.show(a,p)}}
        return
    }
    if(live==null || host==null){info("Open Interview Cam for consent, tracking and private playback.");return}
    if(id=="Guest"){
        watch{
            val f=live.sample()
            (if(live.enabled)"Analysis enabled" else "Analysis off    /    Review consent")+"    ·    "+(e.main?.studioReadings()?.get("Movie audio")?:"Check mic")+"\n"+
                (if(e.camera()!=null)"Camera ready" else "Binding camera")+"    ·    "+space+"\n"+(f?.status?:"No current reading")
        }
        val r=row()
        key(r,"Consent and settings","access"){route("Interview settings")}
        key(r,"Microphone"){show("Mic")}
        if(shooting){
            val markers=row()
            key(markers,"Question / answer"){tip(live.turn47())}
            key(markers,"Bookmark"){route("Mark")}
        }
        if(live.enabled){
            watch{live.sample()?.regions47?.joinToString("\n"){r->
                "Guest "+r.id+"    "+(if(r.ready)"Calibrated" else "Calibrating")+"    "+(r.peak()?.title?:"Waiting for change")
            }?.ifBlank{"Looking for a face"}?:"Looking for a face"}
            for((i,g)in live.sample()?.guests.orEmpty().withIndex())key(row(),"Follow guest "+g){
                val f=live.sample()
                val rect=f?.boxes?.getOrNull(f.guests.indexOf(g))
                if(rect==null || !live.pick(rect.centerX(),rect.centerY()))tip("Guest no longer visible")else{feedback("Lock");dismiss()}
            }
            val tools=row()
            key(tools,"Readings"){show("Readings")};key(tools,"Details"){show("Details")};key(tools,"Exports"){show("Exports")}
            if(!shooting){
                fun options(k:String,v:Boolean){
                    val off=live.plan().off.toMutableSet()
                    if(v)off.add(k)else off.remove(k)
                    live.prefs.edit().putStringSet("off",off).apply();live.update()
                }
                val settings=live.plan()
                for(k in listOf("Larger picture","Sparse points","Fine points","Bold points")){
                    toggle(k,k,!settings.on(k)){
                        if(it && k=="Fine points")options("Bold points",false)
                        if(it && k=="Bold points")options("Fine points",false)
                        options(k,it)
                    }
                }
                key(row(),"Preview Video 2 layout"){preview54(live)}
            }
        }
        if(!shooting){
            key(row(),"Use a private saved interview"){route("Import interview")}
            key(row(),"Session history and speaker turns"){history54()}
            key(row(),"Three videos and verification"){show("Exports")}
        }
    }else if(id=="Readings"){
        info("Quality estimates visibility and tracking stability. A dash means unavailable. Zero is a measured value.")
        for(s in Signal27.entries){
            watch{
                val g=live.sample()?.regions47?.firstOrNull()
                val note=when{
                    g==null->"Tracking paused"
                    g.values[s]!=null->"Q "+(g.quality[s]?.toString()?:"—")+" / 100"
                    !g.ready->"Calibrating"
                    !live.plan().on(s.name)->"Disabled"
                    else->"No reliable sample"
                }
                s.title+"   "+display27(g?.values?.get(s),s.unit)+"   ·   "+note
            }
        }
    }else details54(live)
}
private fun Finder54.history54(){
    val host=e.main?:return
    launch{
        val list=a.duSharedPreferences("interview27.takes",Context.MODE_PRIVATE).all.filterKeys{it!="last"}.values.mapNotNull{
            runCatching{JSONObject(it.toString())}.getOrNull()
        }.sortedByDescending{it.optLong("time")}
        if(list.isEmpty()){tip("Record a consented interview to create a private session");return@launch}
        History53.open(host,list){entry,position->
            val doc=Store47.read(host,entry)
            if(doc==null)tip("This take has no saved report")
            else Desk47(host,entry,doc,{host.studioRecording()}){}.show(position)
        }
    }
}
private fun Finder54.preview54(live:InterviewLive27){
    val sample=live.sample()
    if(sample==null || sample.active<0){tip("Wait for a visible guest");return}
    val b=(e.preview as? PreviewView)?.bitmap?:return tip("Preview unavailable")
    val image=Bitmap.createBitmap(if(b.width>b.height)1280 else 720,if(b.width>b.height)720 else 1280,Bitmap.Config.ARGB_8888)
    val board=BurnBoard49()
    try{board.draw(Canvas(image),sample,live.plan(),sample.ms*1000,b)}finally{board.release();b.recycle()}
    val dialog=android.app.Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen)
    val v=ImageView(a).apply{setImageBitmap(image);contentDescription="Preview layout. Tap to close";setOnClickListener{dialog.dismiss()}}
    dialog.setContentView(v);dialog.setOnDismissListener{v.setImageDrawable(null);image.recycle()};dialog.show()
}
private fun Finder54.details54(live:InterviewLive27){
    val names=listOf("Eyes","Eye A","Eye B","Brows","Nose","Lips","Corner A","Corner B","Jaw","Face","Cheeks","Strongest","Nostril A","Nostril B","Brow A","Brow B","Cheek A","Cheek B")
    val points=listOf(168,468,473,9,1,13,61,291,17,1,1,13,98,327,105,334,50,280)
    val spans=listOf(.98f,.33f,.33f,1.05f,.46f,.6f,.28f,.28f,.83f,1.25f,1.1f,.36f,.29f,.29f,.39f,.39f,.44f,.44f)
    val track=HorizontalScrollView(a);val line=LinearLayout(a);track.addView(line);body.addView(track,-1,dp(54))
    val caption=info("Select a region")
    var current=0
    for((i,k)in names.withIndex()){
        line.addView(paintKey(k,"detail"+i){current=i},dp(96),dp(52))
    }
    val tile=ImageView(a);body.addView(tile,-1,dp(138));tile.setOnClickListener{tile.layoutParams=LinearLayout.LayoutParams(-1,dp(if(tile.height>dp(150))138 else 270))}
    val image=Bitmap.createBitmap(400,280,Bitmap.Config.ARGB_8888)
    val c=Canvas(image);val area=RectF(0f,0f,400f,280f);val crops=CloseUp51()
    var last=-1L
    updaters+=update@{
        val frame=live.sample()
        val face=frame?.boxes?.getOrNull(frame.active)
        if(face==null || frame.dots.size<478 || frame.regions47.isEmpty()){tile.setImageDrawable(null);caption.text="Tracking paused";return@update}
        if(frame.ms==last)return@update
        last=frame.ms
        val peak=frame.regions47.firstOrNull()?.peak()
        val n=if(current==11)peak?.point?:-1 else points[current]
        val point=frame.dots.getOrNull(n)
        val b=(e.preview as? PreviewView)?.bitmap
        if(b==null || point==null){b?.recycle();tile.setImageDrawable(null);caption.text="No reliable sample";return@update}
        val wider=try{crops.draw(c,b,area,frame,live.plan(),current,n,point,spans[current],face.width()*b.width)}finally{b.recycle()}
        tile.setImageBitmap(image);tile.invalidate()
        caption.text=(if(current==11)peak?.title else names[current]).orEmpty()+"    "+time47(frame.ms)+if(!wider)"   ·   Tap to enlarge" else "   ·   Wider view"
    }
    releases+={tile.setImageDrawable(null);crops.release();image.recycle()}
}
internal fun Finder54.review54(){
    if(shooting){info("Finish the take before starting playback");return}
    val last=VideoReport.lastUri(a,p)
    if(p==Cam19.INTERVIEW){
        val r=row();key(r,"Sessions and answers"){history54()};key(r,"Three videos"){show("Exports")}
    }
    if(skin==Instrument30.BRASS)Contact54.show(this)
    val photo=PhotoLab.last(a,p)
    if(photo!=null)key(row(),"Inspect latest photo and exposure"){launch{PhotoLab.inspect(a,photo,null,PhotoLab.info(a,p).orEmpty())}}
    if(last!=null){
        key(row(),"Play latest take"){launch{ReviewSource.play(a,last,"Latest take")}}
        if(skin==Instrument30.SIGNAL)key(row(),"Inspect technical details"){launch{VideoReport.show(a,p)}}
        if(skin==Instrument30.MATRIX)key(row(),"Production console    /    Scenes and takes"){route("Console")}
        if(skin==Instrument30.VALVE || skin==Instrument30.RELAY){
            for((t,label)in StudioLive19.events(a,p,last))key(row(),time47(t)+"    "+label){launch{IslandMarks.jump(a,last,t)}}
            for(t in IslandMarks.read(a,last))key(row(),"Marker    "+time47(t)){launch{IslandMarks.jump(a,last,t)}}
        }
        contact54(last)
    }else info("No video saved in this camera yet")
    key(row(),"All saved takes"){launch{ReviewSource.open(a,p)}}
}
private fun Finder54.contact54(uri:Uri){
    val report=info("Reading saved frames…")
    val scroll=HorizontalScrollView(a)
    val list=LinearLayout(a);scroll.addView(list);body.addView(scroll,-1,dp(102))
    val large=ImageView(a)
    body.addView(large,-1,dp(135))
    large.setOnClickListener{large.layoutParams=LinearLayout.LayoutParams(-1,dp(if(large.height>dp(150))135 else 256))}
    val open=java.util.concurrent.atomic.AtomicBoolean(true)
    releases+={open.set(false)}
    val waveform=ImageView(a)
    if(skin==Instrument30.VALVE)body.addView(waveform,-1,dp(90))
    Thread{
        val reader=MediaMetadataRetriever()
        try{
            reader.setDataSource(a,uri)
            val ms=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:return@Thread
            val stats=TakeCheck28.inspect(a,uri)
            val title=stats.display()+"    "+time47(ms)
            post{if(open.get())report.text=title}
            for(i in 0..9){
                if(!open.get())break
                val t=ms*i/10
                val b=reader.readRecognitionFrame(t*1000,440)?:continue
                val reading=FrameStudy53.read(t,b,null)
                post{
                    if(open.get()){
                        val img=ImageView(a).apply{
                            setImageBitmap(b);contentDescription=time47(t);scaleType=ImageView.ScaleType.CENTER_CROP
                            setOnClickListener{
                                report.text=reading.summary()
                                large.setImageBitmap(if(skin==Instrument30.SIGNAL)FrameStudy53.scopes(b)else b)
                                large.setOnLongClickListener{launch{IslandMarks.jump(a,uri,t)};true}
                            }
                        }
                        list.addView(img,dp(98),dp(98));if(i==0)large.setImageBitmap(b)
                    }
                }
            }
            if(waveform.parent!=null && open.get()){
                val image=wave54(a,uri,ms){open.get()}
                post{
                    if(open.get() && image!=null){
                        waveform.setImageBitmap(image)
                        waveform.setOnTouchListener{v,event->
                            if(event.actionMasked==MotionEvent.ACTION_UP)launch{IslandMarks.jump(a,uri,(ms*(event.x/v.width).coerceIn(0f,1f)).toLong())}
                            true
                        }
                    }
                }
            }
        }catch(_:Exception){post{report.text="Cannot inspect this file"}}finally{reader.release()}
    }.start()
}
private fun wave54(a:Activity,u:Uri,ms:Long,active:()->Boolean):Bitmap?{
    val ex=MediaExtractor();var codec:MediaCodec?=null
    try{
        ex.setDataSource(a,u,null)
        val k=(0 until ex.trackCount).firstOrNull{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true}?:return null
        val format=ex.getTrackFormat(k)
        val dec=MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        codec=dec;dec.configure(format,null,null,0);dec.start();ex.selectTrack(k)
        val peaks=IntArray(600)
        var eof=false;val buf=MediaCodec.BufferInfo()
        while(active()){
            if(!eof){
                val i=dec.dequeueInputBuffer(5000)
                if(i>=0){
                    val n=ex.readSampleData(requireNotNull(dec.getInputBuffer(i)),0)
                    eof=n<0;dec.queueInputBuffer(i,0,max(0,n),max(0L,ex.sampleTime),if(eof)MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                    if(!eof)ex.advance()
                }
            }
            val i=dec.dequeueOutputBuffer(buf,5000)
            if(i>=0){
                val col=(buf.presentationTimeUs*600/max(1L,1000*ms)).toInt().coerceIn(0,599)
                val data=dec.getOutputBuffer(i)?.order(java.nio.ByteOrder.nativeOrder())
                if(data!=null)while(data.remaining()>=2)peaks[col]=max(peaks[col],abs(data.short.toInt()))
                dec.releaseOutputBuffer(i,false)
                if(buf.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0)break
            }
        }
        val image=Bitmap.createBitmap(600,128,Bitmap.Config.ARGB_8888)
        val c=Canvas(image);val pen=Paint().apply{color=0xffffb571.toInt()}
        for((i,peak)in peaks.withIndex()){val y=peak/512f;c.drawLine(i.toFloat(),64-y,i.toFloat(),64+y,pen)}
        return image
    }finally{codec?.release();ex.release()}
}

