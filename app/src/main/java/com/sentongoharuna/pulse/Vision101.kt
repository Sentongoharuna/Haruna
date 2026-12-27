package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.*
import android.widget.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal class Vision101(val a:DevelopUgandaCameraActivity){
    val prefs=a.duSharedPreferences("main.vision101",0)
    val field=Field15(this)
    val quality=Lens1021(this)
    val desk=Optical12(this)
    val engine=Main13(this)
    val photos=Photo14(this)
    val quick=Quick14(this)
    private var width12:Float?=null
    val modes=listOf("Automatic","Face priority","Near eye","Object","Group","Sports","Product","Manual","Cinema","Locked")
    val speeds=listOf("Locked","Slow","Natural","Fast","Sports")
    fun on(k:String,default:Boolean=true)=prefs.getBoolean(k,default)
    val mode get()=prefs.getInt("mode",0).coerceIn(modes.indices)
    val speed get()=prefs.getInt("speed",2).coerceIn(speeds.indices)
    val active get()=on("analyse")
    val watching get()=active&&mode in 1..6 || active&&mode>=8
    private val worker=Executors.newSingleThreadExecutor{r->Thread(r,"DU focus").apply{priority=Thread.MIN_PRIORITY}}
    private var faces:FaceDetector?=null
    private var eyes:FaceDetector?=null
    private var aim=Aim101()
    private var anchor:Point101?=null
    private var follow=Follow101()
    private var inspect=Inspection101()
    private var epoch=0
    private var lensId=""
    private var lastFrame=0L
    private var busy=false
    var scene:Scene101?=null;private set
    var detail="Waiting for preview";private set
    var target:Point101?=null;private set
    var photoScene:Scene101?=null;var videoScene:Scene101?=null
    var lastPhoto:Uri?=null
    var lastClip:Uri?=null
    var dialog:VisionPanel101?=null
    var crop:Bitmap?=null
    var glass:ImageView?=null
    private var badge:TextView?=null
    private var marker:View?=null
    private var avg=0L;private var samples=0
    fun amount(l:Lens101)=prefs.getInt("amount."+l.id,Optics101.defaults(l.role))
    fun noise(l:Lens101)=prefs.getInt("noise."+l.id,if(l.role=="Front")60 else 47)
    fun rate(l:Lens101):Int=prefs.getInt("cal."+l.id,60)
    fun trackingReset(){
        epoch++;anchor=null;aim=Aim101();follow=Follow101();target=null
        marker?.visibility=View.GONE;detail="Tap a target"
    }
    fun resetFrame(){
        quality.reset();field.clear();trackingReset();inspect=Inspection101();scene=null;crop=null;avg=0L;samples=0
        badge?.visibility=View.GONE;glass?.visibility=View.GONE
    }
    fun close(){quick.pause();photos.destroy();engine.pause();resetFrame();worker.execute{faces?.close();eyes?.close()};worker.shutdown()}
    fun select(x:Float,y:Float){
        trackingReset()
        desk.retarget()
        anchor=Point101(x,y).valid()
        follow.select(anchor)
    }
    fun started(){quality.stop();samples=0;avg=0}
    fun saved(uri:Uri,video:Boolean){
        quality.receipt(uri,video)
        if(video){lastClip=uri;videoScene=scene}else{lastPhoto=uri;photoScene=scene}
        val r=scene?:return
        if(!on("learn")||!active||r.lens.id.isBlank())return
        val id=r.lens.id
        val count=prefs.getInt("count.$id",0)
        val next=if(video&&samples>0)(avg/samples).toInt() else r.sharp
        val weight=min(8,count)
        prefs.edit().putInt("count.$id",count+1)
            .putInt("cal.$id",((rate(r.lens)*weight+next)/(weight+1)).coerceIn(38,96))
            .putString("last.$id",r.lens.frame+" · "+r.lens.format+" · Detail $next/100").apply()
    }
    fun videoRecipe(base:Detail28):Detail28{
        if(active&&quality.video&&quality.mode!=3)return quality.video(base)
        val s=scene?:return base
        if(!active||!on("autoVideo",false))return base
        val amount=Optics101.strength(s,amount(s.lens))
        return base.copy(fine=amount,structure=amount/2,smooth31=noise(s.lens))
    }
    fun show(){VisionPanel101(this).also{dialog=it;it.show()}}
    private fun people(b:Bitmap,m:Int,p:Point101?):Pair<Point101?,String>{
        val detector=(if(m==2)eyes else faces)?:FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(if(m==2)FaceDetectorOptions.CONTOUR_MODE_ALL else FaceDetectorOptions.CONTOUR_MODE_NONE)
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build()).also{if(m==2)eyes=it else faces=it}
        val all=Tasks.await(detector.process(InputImage.fromBitmap(b,0)),1500,TimeUnit.MILLISECONDS)
        if(all.isEmpty())return null to "Waiting for a visible face"
        fun center(f:Face)=Point101(f.boundingBox.exactCenterX()/b.width,f.boundingBox.exactCenterY()/b.height)
        val ordered=all.sortedBy{it.boundingBox.width()}
        val face=when{
            m==4->ordered[ordered.size/2]
            p!=null->all.minBy{center(it).distance(p)}
            else->ordered.last()
        }
        width12=face.boundingBox.width().toFloat()/b.width
        val c=center(face)
        if(m==4){
            val spread=ordered.last().boundingBox.width()>ordered.first().boundingBox.width()*1.45f
            return c to if(all.size==1)"Group · waiting for more faces" else
                "${all.size} faces · focus at middle apparent depth"+if(spread)" · align the group" else ""
        }
        if(m!=2)return c to "Face · ${all.size} visible"
        fun eye(which:Int):Pair<Point101,Float>?{
            val points=face.getContour(which)?.points?:return null
            if(points.size<4)return null
            val x=points.minOf{it.x};val y=points.minOf{it.y}
            val w=points.maxOf{it.x}-x;val h=points.maxOf{it.y}-y
            return Point101((x+w/2)/b.width,(y+h/2)/b.height) to w
        }
        val near=listOfNotNull(eye(FaceContour.LEFT_EYE),eye(FaceContour.RIGHT_EYE)).maxByOrNull{it.second}
        if(near!=null)return near.first to "Near eye · estimated by visible width"
        val eyes=listOfNotNull(face.getLandmark(FaceLandmark.LEFT_EYE),face.getLandmark(FaceLandmark.RIGHT_EYE))
        if(eyes.isEmpty())return c to "Eye hidden · face fallback"
        val eye=eyes.minBy{abs(it.position.x-face.boundingBox.centerX())}.position
        return Point101(eye.x/b.width,eye.y/b.height) to "Eye · depth unconfirmed"
    }
    // Only the single analysis worker can own the RGB scratch array. Temporal
    // tracking retains luma history, so that buffer is never recycled here.
    private var rgb102:IntArray?=null
    fun trim102(){
        crop=null
        glass?.let{it.setImageDrawable(null);it.visibility=View.GONE}
        if(!worker.isShutdown)worker.execute{rgb102=null}
    }
    fun due102(pressure:Boolean,record:Boolean)=active&&!busy&&!worker.isShutdown&&
        SystemClock.elapsedRealtime()-lastFrame>=when{pressure->1500L;field.reduced->950L;record->550L;else->180L}
    fun offer(src:Bitmap,lens:Lens101,pressure:Boolean,record:Boolean){
        if(!active||busy||worker.isShutdown||src.width<40||src.height<40)return
        if(lens.id!=lensId){resetFrame();lensId=lens.id}
        val now=SystemClock.elapsedRealtime()
        val reduced=field.reduced
        if(now-lastFrame<(if(pressure)1500 else if(reduced)950 else if(record)550 else 180))return
        lastFrame=now
        val m=mode;val point=anchor;val search=follow;val calc=inspect;val generation=epoch
        val edge=if(pressure)192 else if(reduced)240 else if(record)312 else 480
        val scale=min(1f,edge.toFloat()/max(src.width,src.height))
        val bmp=Bitmap.createScaledBitmap(src,max(40,(src.width*scale).toInt()),max(40,(src.height*scale).toInt()),true)
            .let{if(it===src||it.config==Bitmap.Config.HARDWARE)it.copy(Bitmap.Config.ARGB_8888,false) else it}
        val baseline=if(on("learn"))rate(lens) else 60
        if(dialog!=null||glass?.isShown==true)updateCrop(src,target?:point)
        val need=desk.enabled||field.wantsLight
        val faceAssist=desk.needsFace||field.wantsFace
        val z=if(need)a.v273ZoomRatio() else 1f
        if(!record&&!pressure&&!reduced)quick.sample103(bmp) else quick.clear103()
        val analyse102=!record&&(!pressure||quality.benchmarking)
        busy=true
        worker.execute{
            val result=runCatching{
                val w=bmp.width;val h=bmp.height
                val pixels=IntArray(w*h);bmp.getPixels(pixels,0,w,0,0,w,h)
                width12=null
                val rgb=if(need){
                    val buffer=rgb102?.takeIf{it.size==pixels.size}?:IntArray(pixels.size).also{rgb102=it}
                    pixels.copyInto(buffer)
                }else null
                for(i in pixels.indices)pixels[i]=Optics101.luma(pixels[i])
                val (xy,label)=when{
                    m==1||m==2||m==4->if(pressure)null to "Face analysis resting" else people(bmp,m,point)
                    m==9->point to "Locked point · tap to change"
                    m in listOf(3,5,6,8)->{
                        val q=search.follow(pixels,w,h,now)
                        q to when{q!=null->"Tracking texture";search.point!=null->"Obstruction · holding";else->"Tap a textured target"}
                    }
                    else->point to if(m==7)"Manual · inspect detail" else "Camera autofocus"
                }
                val r=calc.read(pixels,w,h,xy?:point?:Point101(.5f,.5f),lens,baseline)
                val face=when{
                    width12!=null->xy
                    faceAssist&&!pressure&&m !in listOf(1,2,4)->runCatching{people(bmp,1,point).first}.getOrNull()
                    else->null
                }
                val reading=rgb?.let{Range12.measure(it,w,h,face?:xy?:point?:Point101(.5f,.5f),width12)}
                val wide=if(need&&desk.wantsWide&&z<=1.05f&&!record&&!pressure)
                    Bitmap.createScaledBitmap(bmp,120,max(1,h*120/w),true).let{if(it===bmp)bmp.copy(Bitmap.Config.ARGB_8888,false) else it} else null
                Triple(Triple(r,xy,label),Reading12(reading,face,width12,z,now,wide),if(analyse102)Quality102.read(pixels,w) else null)
            }
            if(!bmp.isRecycled)bmp.recycle()
            a.runOnUiThread{
                busy=false
                if(generation!=epoch||a.isFinishing||a.isDestroyed)return@runOnUiThread
                val (base12,reading,metrics102)=result.getOrNull()?:run{detail="Analysis unavailable";return@runOnUiThread}
                val (r,p,label)=base12
                // Never act on an old focus decision after a mode change,
                // a slow detector pass or the start/end of a recording.
                if(!active||m!=mode||record!=a.studioRecording()||SystemClock.elapsedRealtime()-now>1600){
                    field.budget.observe(SystemClock.elapsedRealtime()-now,SystemClock.elapsedRealtime())
                    return@runOnUiThread
                }
                scene=r;target=p;detail=label
                metrics102?.let{quality.sample(it,r,now)}
                if(need&&active)runCatching{desk.sample(reading)}
                field.sample(now)
                if(record){avg+=r.sharp;samples++}
                if(watching&&p!=null&&SystemClock.elapsedRealtime()-now<1150){
                    val next=aim.next(p,now,if(m==9)0 else speed)
                    if(next!=null)detail+=" · "+a.request101(next)
                }
                updateHud()
                dialog?.refresh()
            }
        }
    }
    private fun updateCrop(b:Bitmap,p:Point101?){
        val side=min(340,min(b.width,b.height)/3)
        val x=((p?.x?:.5f)*b.width-side/2).toInt().coerceIn(0,b.width-side)
        val y=((p?.y?:.5f)*b.height-side/2).toInt().coerceIn(0,b.height-side)
        crop=Bitmap.createBitmap(b,x,y,side,side)
        glass?.setImageBitmap(crop)
    }
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
    fun magnify(x:Float,y:Float){
        if(glass?.isShown==true){glass?.visibility=View.GONE;return}
        select(x,y)
        val preview=a.studioPreview()
        val b=preview.bitmap?:return
        updateCrop(b,anchor)
        val g=glass?:ImageView(a).apply{
            tag="main101.glass";contentDescription="Magnified focus. Drag to move, tap to close."
            scaleType=ImageView.ScaleType.CENTER_CROP
            background=android.graphics.drawable.GradientDrawable().apply{setStroke(dp(2),0xff65e8cd.toInt());cornerRadius=dp(16).toFloat()}
            setPadding(dp(2),dp(2),dp(2),dp(2))
            setOnClickListener{visibility=View.GONE}
            var dx=0f;var dy=0f;var moved=false
            setOnTouchListener{v,e->
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{dx=e.rawX-v.x;dy=e.rawY-v.y;moved=false}
                    MotionEvent.ACTION_MOVE->{
                        val root=v.parent as View
                        if(abs(e.rawX-dx-v.x)+abs(e.rawY-dy-v.y)>dp(4))moved=true
                        if(moved){v.x=(e.rawX-dx).coerceIn(0f,max(0,root.width-v.width).toFloat())
                            v.y=(e.rawY-dy).coerceIn(0f,max(0,root.height-v.height-dp(120)).toFloat())}
                    }
                    MotionEvent.ACTION_UP->if(!moved)v.performClick()
                };true
            }
            a.add101(this,dp(154),dp(154));this.x=dp(14).toFloat();this.y=dp(106).toFloat()
        }.also{glass=it}
        g.setImageBitmap(crop);g.visibility=View.VISIBLE
    }
    fun updateHud(){
        val s=scene
        if(!active||s==null||!a.visible101()||(!on("hud",false)&&!watching)){
            badge?.visibility=View.GONE;marker?.visibility=View.GONE;return
        }
        val b=badge?:TextView(a).apply{
            tag="main101.badge";setTextColor(0xff96ffe6.toInt());textSize=12f
            setPadding(dp(10),dp(6),dp(10),dp(6))
            background=android.graphics.drawable.GradientDrawable().apply{setColor(0xad07161e.toInt());cornerRadius=dp(15).toFloat()}
            a.add101(this,-2,-2);x=dp(11).toFloat();y=dp(84).toFloat()
        }.also{badge=it}
        b.visibility=View.VISIBLE;b.text="${modes[mode]}   ·   ${s.confidence}%    "+af(s.lens.af)
        val p=target
        if(p==null){marker?.visibility=View.GONE;return}
        val ring=marker?:View(a).apply{
            background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setStroke(dp(2),0xff64e7ce.toInt())}
            a.add101(this,dp(42),dp(42))
        }.also{marker=it}
        val preview=a.studioPreview()
        val from=IntArray(2);val to=IntArray(2)
        preview.getLocationInWindow(from);(ring.parent as View).getLocationInWindow(to)
        ring.x=from[0]-to[0]+p.x*preview.width-dp(21)
        ring.y=from[1]-to[1]+p.y*preview.height-dp(21)
        ring.visibility=View.VISIBLE
    }
    fun af(i:Int?)=when(i){2,4->"AF confirmed";1,3->"Searching";5,6->"Unconfirmed";else->"AF unknown"}
}
