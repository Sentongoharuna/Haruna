package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.DocumentsContract
import android.view.*
import android.widget.*
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import com.arthenica.ffmpegkit.*
import java.io.File
import kotlin.math.*

internal fun Engine20.track20(){
    val flags=IslandOptions(prefs,p)
    flags.choose("enabled",true);flags.choose("follow",true)
    close();pickSubject()
}
internal fun Engine20.watch20(vision:IslandVision,now:Long):String?{
    val assist=Studio41.on(a,p,43)
    val fast=Studio41.on(a,p,41)
    val point=vision.target20()
    if(point==null){
        lastRegion40=null
        if(lostAt==0L)lostAt=now
        return vision.tracking(now)
    }
    if(lostAt!=0L){retryAt=now+if(fast)180 else num("waitAF",650);lostAt=0}
    val sensor=a.exposureEngine()
    if((on(62) || assist) && now>=retryAt && preview is PreviewView && sensor?.otherFocus!=true && sensor?.tracksManually!=true && vision.tracking(now)!="Finding detail"){
        val threshold=max(4,host.width/if(Studio41.on(a,p,46))26 else 42)
        if(lastRegion40?.let{abs(it.x-point.centerX())<threshold && abs(it.y-point.centerY())<threshold}==true &&
            sensor?.fresh?.focus in listOf("AF focused","AF locked"))return vision.tracking(now)
        lastRegion40=Point(point.centerX(),point.centerY())
        retryAt=now+if(fast)520 else num("repeatAF",1500)
        val o=IntArray(2);val q=IntArray(2);host.getLocationInWindow(o);preview.getLocationInWindow(q)
        val px=point.exactCenterX()+o[0]-q[0];val py=point.exactCenterY()+o[1]-q[1]
        if(px in 0f..preview.width.toFloat() && py in 0f..preview.height.toFloat()){
            runCatching{
                val at=(preview as PreviewView).meteringPointFactory.createPoint(px,py)
                val action=FocusMeteringAction.Builder(at,FocusMeteringAction.FLAG_AF).setAutoCancelDuration(num("repeatAF",1500)+num("waitAF",650).toLong(),java.util.concurrent.TimeUnit.MILLISECONDS).build()
                camera()?.let{if(it.cameraInfo.isFocusMeteringSupported(action))it.cameraControl.startFocusAndMetering(action)}
            }
        }
    }
    val pct=vision.ratio20() ?:return "Set sharp reference"
    return (if(pct<num("soft",65))"Soft  " else "Detail  ")+pct+"%"
}
internal object Remote20{
    data class State(var ping:Long=0,var stamp:Long=0,var confirmed:Boolean=false,var recording:Boolean=false,var since:Long=0,var picture:Long=0,var latency:Long=0)
    val slots=java.util.concurrent.ConcurrentHashMap<Int,State>()
    @Synchronized fun ack(slot:Int,value:String?,ping:Long){
        val s=slots.getOrPut(slot){State()};val time=SystemClock.elapsedRealtime()
        s.confirmed=value!=null;s.ping=ping
        if(s.confirmed)s.stamp=time
        val on=value?.contains("RECORDING • ON")==true
        if(on && !s.recording)s.since=time
        s.recording=on
    }
    @Synchronized fun preview(slot:Int,requested:Long){
        val s=slots.getOrPut(slot){State()};s.picture=SystemClock.elapsedRealtime();s.latency=s.picture-requested
    }
    @Synchronized fun line(i:Int):String{
        val s=slots[i] ?:return "Pending";val now=SystemClock.elapsedRealtime()
        val state=when{!s.confirmed || now-s.stamp>6000L->"UNCONFIRMED";s.recording->"REC "+StudioLive19.time(now-s.since);else->"Idle"}
        if(s.stamp==0L)return "Awaiting first confirmation"
        return state+" • status "+(now-s.stamp)/1000+"s ago • "+s.ping+" ms • "+(if(now-s.picture>4500 || s.picture==0L)"stale preview" else "preview "+s.latency+" ms")
    }
}
internal object EngineRelay{
    private val executor=java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var token=0L
    private var owner:Engine20?=null
    fun stop(){token++;owner?.approved=null;owner=null}
    fun finish(e:Engine20){if(owner===e)stop()}
    fun begin(e:Engine20){
        val tree=e.approved ?:return
        e.approved=null
        if(!e.on(71))return
        stop();owner=e
        val ticket=token
        val frames=ArrayList<Bitmap>()
        var busy=false;var last=0L
        val loop=object:Runnable{
            override fun run(){
                if(ticket!=token || !e.host.isAttachedToWindow || !e.feed.recording || !e.on(71)){
                    frames.forEach{it.recycle()};finish(e);return
                }
                val gaps=e.feed.gaps ?:0
                if(!busy && gaps<=last && !e.a.isDestroyed){
                    val b=runCatching{e.previewFrame()}.getOrNull()
                    if(b!=null){
                        val factor=320f/max(b.width,b.height)
                        val small=Bitmap.createScaledBitmap(b,max(2,(b.width*factor).toInt()/2*2),max(2,(b.height*factor).toInt()/2*2),true)
                        if(small!==b)b.recycle()
                        frames.add(small)
                    }
                }
                last=gaps
                if(frames.size==8){
                    busy=true;val batch=frames.toList();frames.clear()
                    executor.execute{
                        val dir=File(e.a.cacheDir,"editor"+System.nanoTime())
                        val state=runCatching{
                            check(dir.mkdir())
                            batch.forEachIndexed{i,f->File(dir,"p"+i+".jpg").outputStream().use{check(f.compress(Bitmap.CompressFormat.JPEG,78,it))}}
                            val dest=File(dir,"preview.mp4")
                            val job=FFmpegKit.executeWithArguments(arrayOf("-loglevel","error","-framerate","2","-i",File(dir,"p%d.jpg").path,"-c:v","mpeg4","-pix_fmt","yuv420p",dest.path))
                            check(ReturnCode.isSuccess(job.returnCode))
                            if(ticket==token){
                                val doc=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree))
                                val resolver=e.a.contentResolver
                                val u=requireNotNull(DocumentsContract.createDocument(resolver,doc,"video/mp4","DU_review_"+System.currentTimeMillis()+".mp4"))
                                requireNotNull(resolver.openOutputStream(u)).use{out->dest.inputStream().use{it.copyTo(out)}}
                            }
                        }
                        batch.forEach{it.recycle()};dir.deleteRecursively()
                        e.a.runOnUiThread{
                            busy=false
                            if(ticket==token){
                                if(state.isFailure){stop();Toast.makeText(e.a,"Editor folder or proxy encoder unavailable",Toast.LENGTH_LONG).show()}
                                else StudioLive19.add(e.a,e.p,e.feed.elapsed(),"Editor preview saved")
                            }
                        }
                    }
                }
                e.host.postDelayed(this,500)
            }
        }
        e.host.postDelayed(loop,500)
    }
}
internal fun Engine20.ghost20(b:Bitmap){
    val overlay=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setImageBitmap(b);alpha=.46f;tag="engine20_reference"}
    host.addView(overlay,FrameLayout.LayoutParams(-1,-1))
    overlay.setOnClickListener{host.removeView(overlay);overlay.setImageDrawable(null);b.recycle()}
}
private fun Engine20.dual(){
    val v=row();val cells=List(2){ImageView(a).also{v.part(it);it.layoutParams.height=dp(105);it.scaleType=ImageView.ScaleType.FIT_CENTER}}
    var focus=0
    cells.forEachIndexed{i,cell->cell.setOnClickListener{focus=i;cell.setBackgroundColor(0x443386ff)}}
    val token=screen
    val loop=object:Runnable{
        override fun run(){
            if(!visible || token!=screen || !host.isAttachedToWindow)return
            val b=runCatching{previewFrame()}.getOrNull()
            if(b!=null){
                val r=max(1,min(b.width,b.height)/num("magnify",8))
                for(i in 0..1){
                    val x=(b.width*num("mx"+i,if(i==0)30 else 70)/100).coerceIn(r,b.width-r)
                    val y=(b.height*num("my"+i,50)/100).coerceIn(r,b.height-r)
                    cells[i].setImageBitmap(Bitmap.createBitmap(b,x-r,y-r,2*r,2*r))
                    (cells[i].layoutParams as LinearLayout.LayoutParams).weight=if(a.resources.configuration.screenWidthDp<600 && i==focus)1.4f else 1f
                }
                b.recycle()
            }
            host.postDelayed(this,if(EngineTrace.relieve(a))1100 else 320)
        }
    }
    host.post(loop)
}
private fun Engine20.matchSite(){
    live{b->
        job{
            val ref=StudioMedia19.photo(a,file(true),1200)
            val w=640;val h=max(80,w*ref.height/ref.width)
            require(abs(b.width.toDouble()/b.height-ref.width.toDouble()/ref.height)<.2){"Match orientation and aspect ratio first"}
            val base=Bitmap.createScaledBitmap(ref,w,h,true);val next=Bitmap.createScaledBitmap(b,w,h,true)
            val positions=listOf(.23f to .27f,.77f to .27f,.5f to .74f)
            val results=positions.mapIndexed{i,q->EngineImage.registration(base,next,num("sx"+i,(q.first*100).toInt())/100f,num("sy"+i,(q.second*100).toInt())/100f,.1f)}
            listOf(ref,b,base,next).distinct().forEach{it.recycle()}
            val x=results.map{it.first}.average();val y=results.map{it.second}.average()
            val err=results.map{hypot(it.first-x,it.second-y)}.average()
            val direction=if(err>9 || results.any{it.third>36})"Inconsistent matches. Check fixed corners." else "Pan "+(if(x>0)"right" else "left")+" "+abs(x.roundToInt())+" px, "+(if(y>0)"down" else "up")+" "+abs(y.roundToInt())+" px"
            direction+" • residual "+fmt20(err)+" px at 640 px wide"
        }
    }
}
internal fun Engine20.direct20(){
    when(n){
        68->{
            note("Pick a sharply focused subject. The Island shows detail relative to its first tracked frame. Lost and soft states are logged with the take.")
            slider("soft","Soft warning below",65,25,95)
            action("Pin subject to Island","track"){track20()}
            action("Show recent focus events"){tell(StudioLive19.events(a,p,null).takeLast(10).joinToString("\n"){StudioLive19.time(it.first)+"  "+it.second}.ifBlank{"No events yet"})}
        }
        69->{
            dual();note("Adjust each point below. Tap a detail to enlarge it on the phone.")
            slider("magnify","Magnification",8,3,16,"")
            for(i in 0..1){slider("mx"+i,('A'+i)+"  X",if(i==0)30 else 70,5,95);slider("my"+i,('A'+i)+"  Y",50,5,95)}
        }
        70->{
            note("Status and preview timings are measured on this device. REC starts at the first confirmed recording response.")
            action("Open linked cameras"){idle{a.startActivity(Intent(a,DevelopUgandaV263MultiCamDirectorActivity::class.java).putExtra("watch20",true))}}
            val summary=label("","ack40",light,14)
            list.addView(summary)
            val token=screen
            summary.post(object:Runnable{
                override fun run(){
                    if(!visible || token!=screen || !summary.isAttachedToWindow)return
                    summary.text=Remote20.slots.keys.sorted().joinToString("\n"){"Camera "+(it+1)+"   "+Remote20.line(it)}
                        .ifBlank{"Waiting for linked camera reports"}
                    summary.postDelayed(this,1000L)
                }
            })
            action("Refresh last acknowledgements"){tell(Remote20.slots.keys.sorted().joinToString("\n"){"Camera "+(it+1)+" • "+Remote20.line(it)}.ifBlank{"Connect a camera in MultiCam first"})}
        }
        71->{
            note("Select an editor’s shared folder. After confirmation the next recording writes low-resolution silent previews in four-second groups at 2 fps. The provider handles sharing. Originals stay local.")
            val target=read("folder")
            action("Choose folder"){idle{chooseFolder()}}
            if(target!=""){
                note(Uri.decode(target))
                action("Approve this folder for the next take"){idle{
                    AlertDialog.Builder(a).setTitle("Share preview segments?").setMessage("Allow silent images from the next recording to be saved to "+Uri.decode(target)+"? People with access to this folder can see them.").setPositiveButton("Approve once"){_,_->approved=Uri.parse(target);tell("Approved for next recording")}.setNegativeButton("Cancel",null).show()
                }}
            }
            action("Stop preview delivery"){approved=null;EngineRelay.stop();tell("Stopped")}
        }
        72->{
            sources(true)
            note("Choose fixed points in the previous photo. Compare with the live preview from the same lens.")
            action("Overlay reference • tap to dismiss"){job{val b=StudioMedia19.photo(a,file(true),1100);a.runOnUiThread{close();ghost20(b)};"Reference opened"}}
            action("Measure three points now"){matchSite()}
            for(i in 0..2){slider("sx"+i,"Point "+(i+1)+" X",listOf(23,77,50)[i],12,88);slider("sy"+i,"Point "+(i+1)+" Y",if(i<2)27 else 74,12,88)}
        }
        73->{
            sources()
            action("Preview both crops"){frameGuides()}
            note("Follow uses the selected point in the first frame. Both exports use the same master. Verify framing after tracking.")
            for(vertical in listOf(false,true)){
                val key=if(vertical)"portrait" else "wide"
                val name=if(vertical)"Vertical 9∶16" else "Wide 16∶9"
                option(if(vertical)"followV" else "followW",name,listOf("Fixed","Follow"))
                slider(key+"X","Centre X",50,0,100);slider(key+"Y","Centre Y",50,0,100)
                action("Export "+name){idle{job{EngineMedia.reframe(this,file(),vertical)}}}
            }
            result()
        }
    }
}

// Show both export windows over the same first frame without covering the record button.
private fun Engine20.frameGuides(){
    job{
        val b=EngineMedia.frame(a,file(),0,880)
        val bitmap=b.copy(Bitmap.Config.ARGB_8888,true);b.recycle()
        val c=Canvas(bitmap);val w=bitmap.width;val h=bitmap.height
        val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=max(w,h)*.005f}
        for(vertical in listOf(false,true)){
            val r=if(vertical)9f/16 else 16f/9
            val cw=min(w.toFloat(),h*r);val ch=min(h.toFloat(),w/r)
            val key=if(vertical)"portrait" else "wide"
            val cx=num(key+"X",50)*w/100f;val cy=num(key+"Y",50)*h/100f
            val x=(cx-cw/2).coerceIn(0f,max(0f,w-cw));val y=(cy-ch/2).coerceIn(0f,max(0f,h-ch))
            line.color=if(vertical)mint else 0xffffbf79.toInt()
            c.drawRect(x,y,x+cw,y+ch,line);c.drawCircle(cx,cy,2*line.strokeWidth,line)
        }
        a.runOnUiThread{
            if(n==73 && visible){
                list.findViewWithTag<View>("guide20")?.let{list.removeView(it)}
                list.addView(ImageView(a).apply{tag="guide20";setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER},0,LinearLayout.LayoutParams(-1,dp(190)))
            }else bitmap.recycle()
        }
        "Mint • vertical    /    Amber • wide"
    }
}
