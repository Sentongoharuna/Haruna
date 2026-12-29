package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.os.*
import android.view.*
import androidx.camera.view.PreviewView
import java.util.concurrent.Executors
import kotlin.math.*

internal class InterviewLive27(
    val host:DevelopUgandaCameraActivity,private val preview:PreviewView,
    private val ready:()->Boolean, private val front:()->Boolean,
    val legacy:DevelopUgandaInterviewHudView, private val analysis:(Boolean)->Unit,
    private val duration:()->Long, private val twoShot:()->Boolean
):View(host),Runnable {
    val prefs=host.duSharedPreferences("interview27",Context.MODE_PRIVATE)
    val director=InterviewDirector116(prefs)
    private val movementHud=MovementHud117(prefs)
    private var history117:History117?=null
    val movementOn get()=enabled && prefs.getBoolean("m117on",false)
    val layer117 get()=movementOn && prefs.getBoolean("m117layer",true)
    private var background116=Background116()
    private var nextTicker=0L
    private var lag116=0L
    private var interval116=0L
    override fun onTouchEvent(e:MotionEvent):Boolean =
        enabled && current.on("Live preview") && director.on && !layer117 && ready() && sample()!=null &&
        !WorkflowSetup.prefs(host).getBoolean("quiet54",false) && director.touch(e){invalidate()}
    private val executor=Executors.newSingleThreadExecutor()
    private var detector:Motion27?=null
    private val pen=Graphics27()
    private var epoch=0
    private var busy=false
    private var permanent=false
    private var livePick:Pick27?=null
    private val events=mutableListOf<Pick27>()
    private var take:Plan27?=null
    private var pass50:LivePass50?=null
    val encoded50 get()=pass50?.frames?:0
    private var free50=0L
    private var spaceAt50=0L
    private val badge50=Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.create("sans-serif-medium",0)}
    private fun close50(keep:Boolean){
        val pass=pass50?:return
        pass50=null
        executor.execute{pass.end(keep)}
    }
    val turns47=Turns47()
    val strip119=InterviewStrip119(prefs,turns47)
    fun status119(ms:Long,value:Double?){
        if(enabled && rolling)strip119.feed(ms,value,this,interval116>=240)
    }
    fun cues119(ms:Long)=if(enabled && rolling && strip119.keep)turns47.review119(ms) else emptyList()
    fun probe119(){
        if(!rolling || !enabled)return
        val t=turns47
        val previous=t.last119?.takeIf{t.stage119==0}
        val prompt=previous?.question?:t.current119
        val short=previous?.let{it.a1-it.a0 in 0..4500}==true
        val choices=Prompts119.probes(prompt,short)
        val items=choices+listOf(if(t.starred119)"Remove star from current question" else "Star current question","Defer unstarted question")
        android.app.AlertDialog.Builder(host).setTitle("Follow up   /   Q"+(t.index119+1))
            .setAdapter(InterviewOptions119(host,items)){_,i->
                if(rolling && enabled){
                    when(i){
                        3->t.star119()
                        4->if(!t.defer119())android.widget.Toast.makeText(host,"Defer before asking when another question follows",0).show()
                        else->t.insert119(choices[i])
                    }
                    invalidate()
                }
            }.setNegativeButton("Back to take",null).show()
    }
    fun turn47():String{
        if(rolling && enabled)turns47.tap(duration())
        return turns47.hint()
    }
    var speech51=false
    private var current=plan()
    private var last:Frame27?=null
    private var lastFrame=0L
    private var until=0L
    private var failure:String?=null
    var sheet:InterviewDesk27?=null
    val rolling get()=take!=null
    // The audio review and timed prompts use the same continuous take clock as annotated video.
    val continuous50 get()=take?.let{it.on("Burn into video") || strip119.audio || strip119.guide || strip119.keep}==true
    val recordedMs50 get()=if(rolling)duration() else 0L
    val rendering get()=enabled && current.on("Live preview") && sample()?.active?.let{it>=0}==true
    @Volatile var allowed=false
        private set
    val enabled get()=allowed && prefs.getBoolean("readings",true)
    fun plan():Plan27{
        val off=prefs.getStringSet("off",setOf("Include brand panel"))?.toSet().orEmpty()
        val tint=prefs.getInt("colour",0)
        return Plan27(style=prefs.getInt("style",5),tint=Plan27.palette.getOrNull(tint)?.takeIf{it!=0}?:CameraPreviewStyle.accent(host),
            opacity=prefs.getInt("opacity",94),size=prefs.getInt("size",100),sensitivity=prefs.getInt("sensitivity",50),
            pace=prefs.getInt("pace",100),density=prefs.getInt("density",3),thickness47=prefs.getInt("thickness47",100),baseMs=prefs.getInt("base",1200),
            speech51=speech51,off=off,requireTap=twoShot(),sweep45=Studio41.on(host,Cam19.INTERVIEW,90),grid45=Studio41.on(host,Cam19.INTERVIEW,91))
    }
    fun cleanFile48(name:String):java.io.File? {
        val p=plan()
        if(!enabled || !p.on("Burn into video") || p.on("Clean copy in Gallery"))return null
        val folder=java.io.File(host.filesDir,"interview-originals")
        if(!folder.isDirectory && !folder.mkdirs())return null
        return java.io.File(folder,"$name.mp4")
    }
    fun permit(on:Boolean){
        allowed=on
        prefs.edit().putBoolean("readings",on).apply()
        analysis(on)
        if(!on){speech51=false;close50(false);livePick=null;events.clear();take=null}
        update(true)
    }
    fun update(reset:Boolean=false){
        current=plan()
        if(reset){
            epoch++;last=null;failure=null;director.clear();lag116=0
            if(!permanent)executor.execute{
                if(!allowed){detector?.close();detector=null} else detector?.reset()
            }
        }
        legacy.visibility=if(enabled && current.on("Live preview"))INVISIBLE else VISIBLE
        invalidate()
    }
    fun pick(x:Float,y:Float):Boolean{
        if(!enabled)return false
        val focus=sample()?.boxes?.singleOrNull{it.contains(x,y)}?:return false
        livePick=Pick27(0,focus.centerX(),focus.centerY(),1f,false,true)
        if(rolling)events+=exportPick(requireNotNull(livePick),duration())
        update(true);return true
    }
    private fun exportPick(p:Pick27,t:Long):Pick27=p.copy(ms=t,aspect=preview.width.toFloat()/max(1,preview.height),
        mirror=front(),fill=preview.scaleType.name.startsWith("FILL"))
    fun reset(){
        if(!rolling)livePick=null
        update(true)
    }
    private var spacePreview=false
    private var nextRead=0L
    fun start(){
        InterviewMaster116.capturing=true
        strip119.begin(enabled)
        history117=if(movementOn && prefs.getBoolean("m117keep",false))History117() else null
        turns47.reset(prefs.getString("questions47","").orEmpty())
        spacePreview=Detail28.regular(host,DevelopUgandaCameraPage.INTERVIEW)?.cadence==true
        nextRead=0L
        events.clear()
        livePick?.let{p->
            val anchor=sample()?.let{f->f.boxes.getOrNull(f.active)}
            val atStart=if(anchor!=null)p.copy(x=anchor.centerX(),y=anchor.centerY()) else p
            events+=exportPick(atStart,0)
            livePick=atStart
        }
        take=if(enabled)plan() else Plan27(off=setOf("Burn into video","Local report","Auto bookmarks","Live preview"))
        close50(false)
        if(enabled && take?.on("Burn into video")==true && take?.on("Live encoding")==true && take?.on("Full interview board")==true){
            val id=java.util.UUID.randomUUID().toString()
            take=take?.copy(draft50=id)
            pass50=LivePass50(host.applicationContext,id)
        }
        update(true)
    }
    fun finish(title:String,marks:List<Long>):Plan27{
        val frozen=take?:Plan27(off=setOf("Burn into video","Local report","Auto bookmarks","Live preview"))
        close50(true)
        history117?.save(host.applicationContext)
        history117=null
        take=null
        return frozen.copy(picks=events.toList(),speaker=title,marks=marks,cues47=if(enabled)turns47.finish(duration()) else emptyList())
    }
    fun abort(){history117=null;InterviewMaster116.capturing=false;close50(false);take=null;events.clear();turns47.reset("")}
    fun show(){if(sheet==null)InterviewDesk27(this).also{sheet=it;it.open()}}
    fun sample()=last?.takeIf{SystemClock.elapsedRealtime()-lastFrame<900}
    fun summary():String{
        if(!enabled)return "Readings off"
        val s=sample()?:return failure?:"Finding landmarks…"
        if(s.active<0)return s.status
        return s.status+"   ·   "+s.values.entries.take(3).joinToString("   "){(k,v)->k.title+" "+display27(v,k.unit)}
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow();update();post(this)
    }
    override fun onDetachedFromWindow(){
        removeCallbacks(this);super.onDetachedFromWindow()
    }
    fun release(){
        director.clear();close50(false);permanent=true;epoch++;removeCallbacks(this)
        sheet?.close()
        executor.execute{detector?.close();detector=null};executor.shutdown()
    }
    override fun run(){
        if(permanent || !isAttachedToWindow)return
        host.status49()
        val now=SystemClock.elapsedRealtime()
        if(!enabled || !ready() || (!rolling && (!isShown || !current.on("Live preview") && sheet==null))){
            if(last!=null){last=null;director.clear();invalidate()}
            postDelayed(this,260);return
        }
        if(last!=null && now-lastFrame>900){last=null;director.clear();invalidate()}
        val heat=host.interviewHeat116()
        interval116=Presets116.budget(heat,if(director.flag("adaptive"))lag116 else 0,rolling)
        val reduced=interval116>=240
        if(rolling && (heat>=2 || lag116>450 && director.flag("adaptive")) && pass50!=null)close50(true)
        val directing=director.on && !layer117 && current.on("Live preview")
        if(directing && !reduced && director.flag("motion") && last!=null && now>=nextTicker){
            nextTicker=now+if(rolling)120L else 76L
            postInvalidateOnAnimation()
        }
        if(!busy && now>until && now>=nextRead){
            // Bound PreviewView readbacks during recording. Offline export reads its own frames.
            nextRead=now+max(if(rolling && spacePreview)120L else 0L,interval116)
            val image=runCatching{preview.bitmap}.getOrNull()
            if(image!=null){
                val id=epoch
                val selected=livePick
                val tint=if(prefs.getInt("colour",0)==0)CameraPreviewStyle.accent(host) else current.tint
                val options=current.copy(tint=tint,picks=listOfNotNull(selected))
                current=options
                busy=true
                val lab=if(movementOn)Options117(prefs.getBoolean("m117body",true),prefs.getBoolean("m117hands",true),
                    current.on("Multi-person") && prefs.getBoolean("m117multi",true),reduced,rolling) else null
                val saved117=history117
                val at117=recordedMs50
                val phase117=turns47.phase117()
                val pass=pass50
                val monitor=directing && !reduced && director.flag("monitor")
                val scan=directing && !reduced && director.flag("background")
                executor.execute{
                    var bg=""
                    var inset:Bitmap?=null
                    val result=runCatching{
                        val scale=min(1f,(if(reduced)540f else 820f)/max(image.width,image.height))
                        val frame=Bitmap.createScaledBitmap(image,max(1,(image.width*scale).roundToInt()),max(1,(image.height*scale).roundToInt()),true)
                        val engine=detector?:Motion27(host.applicationContext).also{detector=it}
                        try{engine.read(frame,if(pass==null)now else max(0L,now-pass.start),options,lab=lab).also{
                            pass?.accept(frame,it,options)
                            if(scan)bg=background116.check(frame,it.boxes,now)
                            if(monitor){
                                val ratio=min(1f,430f/max(frame.width,frame.height))
                                val small=Bitmap.createScaledBitmap(frame,max(1,(frame.width*ratio).toInt()),max(1,(frame.height*ratio).toInt()),true)
                                inset=if(small===frame)small.copy(Bitmap.Config.ARGB_8888,false) else small
                            }
                        }}finally{if(frame!==image)frame.recycle()}
                    }
                    image.recycle()
                    host.runOnUiThread{
                        busy=false
                        if(id==epoch && !permanent){
                            last=result.getOrNull();lastFrame=SystemClock.elapsedRealtime()
                            if(saved117!=null && saved117===history117 && rolling){
                                last?.movement?.people?.forEach{saved117.add(at117,it,phase117)}
                            }
                            lag116=(lag116*2+lastFrame-now)/3
                            if(directing && director.on)last?.let{
                                director.accept(it,inset,bg,host.interviewMic116(),host.v242ZoomSnapshot(),reduced,lastFrame)
                            }
                            if(result.isFailure){
                                failure="Tracking unavailable";until=lastFrame+2000
                                android.util.Log.w("DU27","Tracking stopped",result.exceptionOrNull())
                            }
                            invalidate()
                        }
                    }
                }
            }
        }
        postDelayed(this,if(busy)36 else 65)
    }
    override fun onDraw(canvas:Canvas){
        drawPrimary119(canvas)
        if(enabled && rolling && (strip119.audio || strip119.guide) && current.on("Live preview") &&
            !WorkflowSetup.prefs(host).getBoolean("quiet54",false))strip119.draw(canvas,recordedMs50,resources.displayMetrics.density)
    }
    private fun drawPrimary119(canvas:Canvas){
        val frame=sample()?:return
        if(!enabled || !current.on("Live preview") || !ready())return
        if(WorkflowSetup.prefs(host).getBoolean("quiet54",false)){
            FaceMarks53.draw(canvas,RectF(0f,0f,width.toFloat(),height.toFloat()),frame,current)
            return
        }
        if(layer117){
            movementHud.draw(canvas,frame.movement,if(frame.active<0)frame.status else "Tracking unavailable",resources.displayMetrics.density)
            return
        }
        if(director.on){
            val script=prefs.getString("questions47","").orEmpty()
            director.draw(canvas,SystemClock.elapsedRealtime(),rolling,recordedMs50,turns47.prompt116(script,rolling),resources.displayMetrics.density)
            return
        }
        pen.draw(canvas,frame,current,frame.ms,true)
        if(!current.on("Ready indicator"))return
        val now=SystemClock.elapsedRealtime()
        if(now-spaceAt50>5000){spaceAt50=now;free50=host.filesDir.usableSpace}
        val locked=frame.active>=0
        val lead=when{
            !locked->"FINDING FACE"
            rolling && encoded50>0->"PREVIEW   "+encoded50+" frames"
            rolling->"RECORDING"
            else->"READY TO RECORD"
        }
        val quality=frame.regions47.firstOrNull()?.quality?.values?.takeIf{it.isNotEmpty()}?.average()?.roundToInt()
        val text=lead+(if(frame.low50)"   ·   LOW LIGHT" else "")+(quality?.let{"   ·   Q $it/100"}?:"")+"   ·   "+(free50/1073741824L)+" GB"
        val d=resources.displayMetrics.density
        val paint=badge50
        paint.textSize=11f*d
        paint.textSize*=min(1f,(width*.87f)/max(1f,paint.measureText(text)))
        val x=(width-paint.measureText(text))/2
        val y=height*.225f
        paint.color=0xd4091b2c.toInt()
        canvas.drawRoundRect(x-11*d,y-15*d,width-x+11*d,y+7*d,11*d,11*d,paint)
        paint.color=if(locked && free50>512L*1024*1024)0xff84f8db.toInt() else 0xffffce70.toInt()
        canvas.drawText(text,x,y,paint)
    }
}
