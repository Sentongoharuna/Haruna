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
    private val executor=Executors.newSingleThreadExecutor()
    private var detector:Motion27?=null
    private val pen=Graphics27()
    private var epoch=0
    private var busy=false
    private var permanent=false
    private var livePick:Pick27?=null
    private val events=mutableListOf<Pick27>()
    private var take:Plan27?=null
    val turns47=Turns47()
    fun turn47():String{
        if(rolling && enabled)turns47.tap(duration())
        return turns47.hint()
    }
    private var current=plan()
    private var last:Frame27?=null
    private var lastFrame=0L
    private var until=0L
    private var failure:String?=null
    var sheet:InterviewDesk27?=null
    val rolling get()=take!=null
    val rendering get()=enabled && current.on("Live preview") && sample()?.active?.let{it>=0}==true
    @Volatile var allowed=false
        private set
    val enabled get()=allowed && prefs.getBoolean("readings",true)
    fun plan():Plan27{
        val off=prefs.getStringSet("off",setOf("Include brand panel"))?.toSet().orEmpty()
        val tint=prefs.getInt("colour",0)
        return Plan27(style=prefs.getInt("style",0),tint=Plan27.palette.getOrNull(tint)?.takeIf{it!=0}?:CameraPreviewStyle.accent(host),
            opacity=prefs.getInt("opacity",94),size=prefs.getInt("size",100),sensitivity=prefs.getInt("sensitivity",50),
            pace=prefs.getInt("pace",100),density=prefs.getInt("density",3),thickness47=prefs.getInt("thickness47",100),baseMs=prefs.getInt("base",1200),
            off=off,requireTap=twoShot(),sweep45=Studio41.on(host,Cam19.INTERVIEW,90),grid45=Studio41.on(host,Cam19.INTERVIEW,91))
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
        if(!on){livePick=null;events.clear();take=null}
        update(true)
    }
    fun update(reset:Boolean=false){
        current=plan()
        if(reset){
            epoch++;last=null;failure=null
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
        update(true)
    }
    fun finish(title:String,marks:List<Long>):Plan27{
        val frozen=take?:Plan27(off=setOf("Burn into video","Local report","Auto bookmarks","Live preview"))
        take=null
        return frozen.copy(picks=events.toList(),speaker=title,marks=marks,cues47=if(enabled)turns47.finish(duration()) else emptyList())
    }
    fun abort(){take=null;events.clear();turns47.reset("")}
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
        permanent=true;epoch++;removeCallbacks(this)
        sheet?.close()
        executor.execute{detector?.close();detector=null};executor.shutdown()
    }
    override fun run(){
        if(permanent || !isAttachedToWindow)return
        host.status49()
        val now=SystemClock.elapsedRealtime()
        if(!enabled || !ready() || !isShown || !current.on("Live preview") && sheet==null){
            if(last!=null){last=null;invalidate()}
            postDelayed(this,260);return
        }
        if(last!=null && now-lastFrame>900){last=null;invalidate()}
        if(!busy && now>until && (!rolling || now>=nextRead)){
            // Bound PreviewView readbacks during recording. Offline export reads its own frames.
            nextRead=if(rolling && spacePreview)now+120L else 0L
            val image=runCatching{preview.bitmap}.getOrNull()
            if(image!=null){
                val id=epoch
                val selected=livePick
                val tint=if(prefs.getInt("colour",0)==0)CameraPreviewStyle.accent(host) else current.tint
                val options=current.copy(tint=tint,picks=listOfNotNull(selected))
                current=options
                busy=true
                executor.execute{
                    val result=runCatching{
                        val scale=min(1f,820f/max(image.width,image.height))
                        val frame=Bitmap.createScaledBitmap(image,max(1,(image.width*scale).roundToInt()),max(1,(image.height*scale).roundToInt()),true)
                        val engine=detector?:Motion27(host.applicationContext).also{detector=it}
                        try{engine.read(frame,now,options)}finally{if(frame!==image)frame.recycle()}
                    }
                    image.recycle()
                    host.runOnUiThread{
                        busy=false
                        if(id==epoch && !permanent){
                            last=result.getOrNull();lastFrame=SystemClock.elapsedRealtime()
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
        val frame=sample()?:return
        if(!enabled || !current.on("Live preview") || !ready())return
        pen.draw(canvas,frame,current,frame.ms,true)
    }
}
