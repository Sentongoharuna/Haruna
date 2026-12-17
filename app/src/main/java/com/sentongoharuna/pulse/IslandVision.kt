package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.hardware.*
import android.os.*
import android.view.*
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import kotlin.math.*

/** Estimates texture and clipping on a reduced preview. Never changes exposure or writes frames. */
internal object IslandAnalysis {
    data class Scene(val detail:Int, val lowContrast:Boolean, val covered:Boolean, val clipped:String?,val middle:Int=0,val bright:Int=0)
    fun read(b:Bitmap, area:Rect?=null):Scene {
        val r=Rect(0,0,b.width,b.height)
        if(area!=null)r.intersect(area)
        val w=r.width();val h=r.height()
        if(w<3 || h<3)return Scene(0,false,false,null)
        val pixels=IntArray(w*h)
        b.getPixels(pixels,0,w,r.left,r.top,w,h)
        var centre=0L;var total=0
        var sum=0L;var square=0L;var high=0;var low=0
        for(i in pixels.indices){
            val v=pixels[i]
            val l=((v shr 16 and 255)*77+(v shr 8 and 255)*150+(v and 255)*29) shr 8
            pixels[i]=l;sum+=l;square+=l*l
            if(i%w in w/4..w*3/4 && i/w in h/4..h*3/4){centre+=l;total++}
            if(l<=9)low++
            if(l>=246)high++
        }
        var energy=0L
        for(y in 1 until h-1)for(x in 1 until w-1){
            val j=y*w+x
            val lap=4*pixels[j]-pixels[j+1]-pixels[j-1]-pixels[j+w]-pixels[j-w]
            energy+=lap*lap
        }
        val n=w.toDouble()*h
        val avg=sum/n
        val sigma=sqrt(max(0.0,square/n-avg*avg))
        val rms=sqrt(energy.toDouble()/((w-2)*(h-2)))
        val score=(100*rms/(rms+12)).roundToInt().coerceIn(0,100)
        return Scene(score,sigma<17 && score<24 && avg in 30.0..224.0,low/n>.94,when{
            high/n>.22 -> "Bright highlights"
            low/n>.42 -> "Deep shadows"
            else -> null
        },(100*centre/(255L*total.coerceAtLeast(1))).toInt(),(100*high/n).roundToInt())
    }
}

/** Only one copy and one worker pass can be in flight, even if the UI is reattached. */
internal class IslandVision(private val layer:View,private val preview:View,private val flags:IslandOptions,private val page:Cam19):SensorEventListener {
    companion object { private val worker=Executors.newSingleThreadExecutor() }
    private val main=Handler(Looper.getMainLooper())
    private val gyro=layer.context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private var listening=false
    private var jitter=0f
    private var previous:FloatArray?=null
    private var shakeUntil=0L
    private var next=0L
    private var faceAt=0L
    private var captured=0L
    private var busy=false
    private var epoch=0
    private var generation=0
    private var dx43=0f;private var dy43=0f
    private var lost43=0
    private var speed43=0f
    private var options43=emptySet<Int>()
    fun motion43():String?{
        if(!hasTarget() || subject==null)return null
        val focus=if(58 in options43 && baseline>0)"Texture "+(100*lastDetail/baseline).coerceIn(0,150)+"%" else ""
        val advice=if(48 !in options43)"" else when{
            speed43>.63f->"Try 1/500 s"
            speed43>.19f->"Try 1/250 s"
            else->"Try 1/100 s"}
        return listOf(focus,advice).filter{it.isNotEmpty()}.joinToString(" · ").ifEmpty{null}
    }
    private var focusPoint:PointF?=null
    private val tracker=PreviewDetailTracker()
    private var detector:FaceDetector?=null
    private var faces=listOf<Rect>()
    private var subject:Rect?=null
    private var scene:IslandAnalysis.Scene?=null
    private var baseline=0
    private var dim=0
    private var veil=0
    private var clipping:String?=null
    private var streak=0
    private var lastDetail=0
    private fun fresh(now:Long)=captured>0 && now-captured<2200
    fun obstacles(now:Long):List<Rect>{
        if(!fresh(now) || !flags.on("magnet"))return emptyList()
        return (if(now-faceAt<2500)faces else emptyList())+listOfNotNull(subject)
    }
    fun lighting40(now:Long)=scene?.takeIf{fresh(now) && flags.on("light")}?.let{
        "Centre "+it.middle+"%  ·  Whites "+it.bright+"%"
    }
    fun reading(now:Long)=scene?.takeIf{fresh(now) && flags.on("clarity")}?.let{"Detail  "+it.detail+"/100"}
    fun tracking(now:Long):String? {
        if(focusPoint==null || !flags.on("follow"))return null
        return when{
            !fresh(now) -> "Finding detail"
            subject==null && 45 in options43 && lost43<=3 -> "Finding detail"
            subject==null -> "Subject lost"
            lastDetail<max(18,baseline*6/10) -> "Subject soft"
            else -> "Subject sharp"
        }
    }
    fun ratio20()=if(subject==null || baseline<2)null else lastDetail*100/baseline
    fun target20():Rect?{
        val s=subject ?:return null
        if(42 !in options43)return s
        val lead=if(44 in options43).17f else .09f
        return Rect(s).also{it.offset((dx43*lead).toInt(),(dy43*lead).toInt())}
    }
    fun warning(now:Long):String?=when{
        flags.on("shake") && now<shakeUntil -> "Steady camera"
        !fresh(now)->null
        flags.on("lens") && dim>=3 -> "Lens covered?"
        flags.on("lens") && veil>=5 -> "Check for haze"
        flags.on("light") && streak>=2 -> clipping
        else -> null
    }
    fun target(x:Float,y:Float) {
        options43=Studio41.options(layer.context,page)
        tracker.fast43=44 in options43;tracker.recover43=45 in options43
        dx43=0f;dy43=0f;lost43=0;speed43=0f
        generation++;focusPoint=PointF(x,y);baseline=0;subject=null;captured=0;next=0
    }
    fun hasTarget()=focusPoint!=null
    fun clear(){generation++;subject=null;focusPoint=null;baseline=0}
    override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
    override fun onSensorChanged(e:SensorEvent){
        val old=previous
        if(old!=null){
            val change=abs(e.values[0]-old[0])+abs(e.values[1]-old[1])+abs(e.values[2]-old[2])
            jitter=jitter*.72f+change*.28f
            if(jitter>.34f)shakeUntil=SystemClock.elapsedRealtime()+900
        }
        previous=e.values.clone()
    }
    fun pause(){
        if(listening)gyro?.unregisterListener(this)
        listening=false;previous=null;jitter=0f;shakeUntil=0
        if(captured>0 || busy){epoch++;captured=0}
        faces=emptyList();subject=null;faceAt=0;streak=0;dim=0;veil=0
    }
    fun release(){pause();detector?.close();detector=null;clear()}
    fun step(now:Long,hot:Boolean,scope:ClarityScope22?=null){
        if(!preview.isShown || !layer.hasWindowFocus()){pause();return}
        if(!flags.on("follow") && hasTarget())clear()
        if(!listening && flags.on("shake")){
            gyro?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let{
                listening=gyro.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)
            }
        }else if(listening && !flags.on("shake")){
            gyro?.unregisterListener(this);listening=false;previous=null;jitter=0f
        }
        if(busy || now<next)return
        next=now+if(hot || (layer.context as? android.app.Activity)?.let{EngineTrace.relieve(it)}==true)1400 else if(hasTarget() && 41 in options43)135 else if(hasTarget())220 else 620
        if(!flags.on("clarity") && !flags.on("light") && !flags.on("lens") && !flags.on("magnet") && !hasTarget() && scope?.wants()!=true)return
        if(preview is PreviewView && preview.previewStreamState.value!=PreviewView.StreamState.STREAMING)return
        val src=if(preview is PreviewView)(0 until preview.childCount).map{preview.getChildAt(it)}
            .firstOrNull{it is TextureView || it is SurfaceView} ?:return else preview
        if(src.width<8 || src.height<8)return
        val w=if(src.width>src.height)320 else max(96,320*src.width/src.height)
        val h=if(src.height>src.width)320 else max(96,320*src.height/src.width)
        val frame=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val token=epoch
        busy=true
        fun done(ok:Boolean){
            if(!ok || token!=epoch || !layer.isAttachedToWindow || !layer.hasWindowFocus() || src.width==0 || src.height==0){
                busy=false;frame.recycle();return
            }
            val origin=IntArray(2);val offset=IntArray(2)
            layer.getLocationInWindow(origin);src.getLocationInWindow(offset)
            val matrix=Matrix(src.matrix)
            val local=floatArrayOf(0f,0f);matrix.mapPoints(local)
            matrix.postTranslate(offset[0]-origin[0]-local[0],offset[1]-origin[1]-local[1])
            matrix.preScale(src.width.toFloat()/w,src.height.toFloat()/h)
            // TextureView.getBitmap already applies the texture transform.
            val pt=focusPoint?.let{p->
                val inverse=Matrix();val point=floatArrayOf(p.x,p.y)
                if(matrix.invert(inverse)){inverse.mapPoints(point);PointF(point[0]/w,point[1]/h)}else null
            }
            val id=generation
            val angle=floatArrayOf(1f,0f);matrix.mapVectors(angle)
            val degrees=((atan2(angle[1],angle[0])*2/Math.PI).roundToInt()+4)%4*90
            val facePass=flags.on("magnet") && !hot && now-faceAt>=1100
            fun mapped(r:Rect):Rect {
                val box=RectF(r);matrix.mapRect(box)
                return Rect().also{box.roundOut(it);it.inset(-layer.context.px15(8),-layer.context.px15(8))}
            }
            worker.execute {
                val scan=runCatching{
                    StudioLive19.frame(page,StudioLive19.analyse(frame))
                    val detail=pt?.let{tracker.update(frame,id,it.x,it.y,emptyList())?.bounds}
                    Triple(IslandAnalysis.read(frame),detail,detail?.let{IslandAnalysis.read(frame,it).detail} ?:0)
                }.getOrNull()
                main.post {
                    if(scan==null || token!=epoch || !layer.isAttachedToWindow){busy=false;frame.recycle();return@post}
                    if(scope?.wants()==true)scope.accept(frame,matrix)
                    val s=scan.first
                    val dt43=(now-captured).coerceIn(60,1200)/1000f
                    captured=now;scene=s
                    dim=if(s.covered)dim+1 else 0
                    veil=if(s.lowContrast)veil+1 else 0
                    val prompt=if(flags.on("guide40"))when{
                        s.middle<25 && s.bright>=3 -> "Backlit subject"
                        s.bright>=10 -> "Check sky detail"
                        s.middle<16 -> "Dark centre"
                        else ->s.clipped
                    } else s.clipped
                    streak=if(prompt==clipping)streak+1 else 1;clipping=prompt
                    if(id==generation){
                        val old=subject
                        val actual=scan.second?.let{mapped(it)}
                        if(old!=null && actual!=null && lost43==0){
                            dx43=dx43*.45f+.55f*(actual.centerX()-old.centerX())/dt43
                            dy43=dy43*.45f+.55f*(actual.centerY()-old.centerY())/dt43
                            speed43=hypot(dx43,dy43)/layer.width.coerceAtLeast(1)
                        }else {dx43=0f;dy43=0f;speed43=0f}
                        lost43=if(actual==null)lost43+1 else 0
                        subject=actual
                        lastDetail=scan.third
                        if(subject!=null && baseline==0)baseline=lastDetail
                    }
                    if(!facePass){busy=false;frame.recycle();return@post}
                    faceAt=now
                    try{
                        val client=detector ?: FaceDetection.getClient(FaceDetectorOptions.Builder()
                            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build()).also{detector=it}
                        client.process(InputImage.fromBitmap(frame,degrees)).addOnCompleteListener {task->
                            if(epoch==token){
                                val back=Matrix().apply{setRotate(-degrees.toFloat())}
                                val bounds=RectF(0f,0f,w.toFloat(),h.toFloat())
                                Matrix().apply{setRotate(degrees.toFloat())}.mapRect(bounds)
                                faces=if(task.isSuccessful)task.result.orEmpty().map{face->
                                    val box=RectF(face.boundingBox);box.offset(bounds.left,bounds.top);back.mapRect(box)
                                    mapped(Rect().also{box.roundOut(it)})
                                }else emptyList()
                            }
                            busy=false;frame.recycle()
                        }
                    }catch(_:Exception){faces=emptyList();busy=false;frame.recycle()}
                }
            }
        }
        try{
            when(src){
                is TextureView -> done(src.isAvailable && src.getBitmap(frame)!=null)
                is SurfaceView -> if(src.holder.surface.isValid)PixelCopy.request(src,frame,{done(it==PixelCopy.SUCCESS)},main) else done(false)
                else -> done(false)
            }
        }catch(_:Exception){busy=false;frame.recycle()}
    }
}
