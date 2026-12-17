package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import android.hardware.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import java.util.Locale
import kotlin.math.*

internal object Frame26 {
    data class Check(val original:Bitmap,val processed:Bitmap,val bins:Array<IntArray>,val score:Int,val advice:String)
    fun assess(source:Bitmap,detail:Int):Check{
        val w=source.width;val h=source.height
        val data=IntArray(w*h)
        source.getPixels(data,0,w,0,0,w,h)
        val bins=Array(3){IntArray(64)}
        val pixels=data.copyOf()
        val amount=detail/200f
        for(i in data.indices){
            val c=data[i]
            for(j in 0..2)bins[j][c ushr (18-8*j) and 63]++
            if(i<w || i>=data.size-w || i%w==0 || i%w==w-1)continue
            var result=Color.BLACK
            for(k in 0..2){
                val shift=k*8
                val v=c ushr shift and 255
                val neighbours=(data[i-1] ushr shift and 255)+(data[i+1] ushr shift and 255)+
                    (data[i-w] ushr shift and 255)+(data[i+w] ushr shift and 255)
                val output=(v+amount*(4*v-neighbours).coerceIn(-50,50)).roundToInt().coerceIn(0,255)
                result=result or (output shl shift)
            }
            pixels[i]=result
        }
        val scene=IslandAnalysis.read(source)
        val penalty=when{scene.covered->80;scene.clipped!=null->22;scene.lowContrast->12;else->0}
        val score=(35+.65*scene.detail-penalty).roundToInt().coerceIn(0,100)
        val advice=when{
            scene.covered->"Check the lens or add light"
            scene.clipped=="Bright highlights"->"Reduce exposure or reframe highlights"
            scene.clipped!=null->"Add light to lift deep shadows"
            scene.lowContrast->"Increase subject contrast"
            scene.detail<30->"Steady the camera and check focus"
            else->"Good detail and exposure"
        }
        return Check(source,Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888),bins,score,advice)
    }
}

private class Rgb26(c:Context):View(c){
    var bins=Array(3){IntArray(64)}
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas:Canvas){
        val max=bins.maxOf{it.maxOrNull() ?: 1}.coerceAtLeast(1)
        val w=width/64f
        for((j,tint) in listOf(0x99ff6257.toInt(),0x9970ea95.toInt(),0x9950baff.toInt()).withIndex()){
            p.color=tint
            for((i,n) in bins[j].withIndex())canvas.drawRect(i*w,height*(1-sqrt(n.toFloat()/max)),(i+1)*w,height.toFloat(),p)
        }
    }
}

internal class Horizon26(c:Context,val accent:Int):View(c),SensorEventListener{
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=2.5f;textAlign=Paint.Align.CENTER;textSize=13*resources.displayMetrics.scaledDensity}
    private val manager=c.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var tilt:Float?=null
    private var nextDraw=0L
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        val sensor=manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?:manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if(sensor!=null)manager.registerListener(this,sensor,SensorManager.SENSOR_DELAY_UI)
    }
    override fun onDetachedFromWindow(){manager.unregisterListener(this);super.onDetachedFromWindow()}
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(e:SensorEvent){
        if(e.timestamp<nextDraw)return
        nextDraw=e.timestamp+85_000_000L
        val x=e.values[0];val y=e.values[1]
        val angle=Math.toDegrees(atan2(x,y).toDouble()).toFloat()
        val next=if(hypot(x,y)<2)null else ((angle+225)%90)-45
        val old=tilt
        if(old==next || (old!=null && next!=null && abs(old-next)<.1f))return
        tilt=if(old!=null && next!=null && abs(old-next)<9f)old*.53f+next*.47f else next
        invalidate()
    }
    override fun onDraw(canvas:Canvas){
        val x=width*.5f;val y=height*.36f
        pen.color=0xff8ba1af.toInt()
        canvas.drawLine(0f,y,width.toFloat(),y,pen)
        val v=tilt
        pen.color=if(v!=null && abs(v)<2)accent else Color.WHITE
        if(v!=null){
            canvas.save();canvas.rotate(v,x,y)
            canvas.drawLine(x*.52f,y,x*1.48f,y,pen);canvas.restore()
        }
        canvas.drawText(v?.let{String.format(Locale.US,"%+.1f°",it)} ?: "Hold upright",x,height-6f,pen)
    }
}

private fun sample26(preview:View,done:(Bitmap?)->Unit){
    if(preview is PreviewView && preview.previewStreamState.value!=PreviewView.StreamState.STREAMING){done(null);return}
    val src=if(preview is PreviewView)(0 until preview.childCount).map{preview.getChildAt(it)}
        .firstOrNull{it is SurfaceView || it is TextureView} else preview
    if(src==null || src.width<8 || src.height<8){done(null);return}
    val scale=360f/max(src.width,src.height)
    val b=Bitmap.createBitmap(max(16,(src.width*scale).toInt()),max(16,(src.height*scale).toInt()),Bitmap.Config.ARGB_8888)
    fun result(ok:Boolean){
        if(!ok){done(null);return}
        val vec=floatArrayOf(1f,0f)
        src.matrix.mapVectors(vec)
        val angle=Math.toDegrees(atan2(vec[1],vec[0]).toDouble()).toFloat()
        done(if(abs(angle)<1)b else Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(angle)},true))
    }
    try{
        when(src){
            is TextureView->result(src.isAvailable && src.getBitmap(b)!=null)
            is SurfaceView->PixelCopy.request(src,b,{result(it==PixelCopy.SUCCESS)},Handler(Looper.getMainLooper()))
            else->done(null)
        }
    }catch(_:RuntimeException){done(null)}
}

internal fun IslandHub26.camera26(){
    val surface=preview
    if(surface==null){
        val launch=card("Open a viewfinder")
        line(launch,"The camera page uses the open viewfinder. Choose a camera, tap the Island, then Control centre → Camera.")
        for(p in DevelopUgandaCameraPage.entries){
            key(row(launch),IslandDesk.name(p),"start"+p.ordinal){open(ModeManager.intent(a,p,ShootMode.VIDEO).putExtra("island26camera",true))}
        }
        return
    }
    val interview=(a as? DevelopUgandaCameraActivity)?.readings27
    if(interview!=null){
        val b=card("Interview Intelligence",0)
        val live=line(b,interview.summary())
        every{live.text=interview.summary()}
        key(row(b),"Open readings and review","interview27"){close();interview.show()}
    }
    val pair=card("01   Live preview   /   Detail test",0)
    val images=row(pair)
    fun previewImage(tagName:String)=ImageView(a).apply{
        tag="hub26_"+tagName
        scaleType=ImageView.ScaleType.FIT_CENTER;setBackgroundColor(Color.BLACK)
        images.addView(this,LinearLayout.LayoutParams(0,dp(if(wide)168 else 140),1f).apply{setMargins(2,0,2,0)})
    }
    val before=previewImage("original")
    val after=previewImage("processed")
    line(pair,"Original                  Sharpened preview",12,skin.accent)
    val rating=line(pair,"Measuring the preview…")
    val bestLine=line(pair,"",13)
    val r=row(pair)
    var best:Frame26.Check?=null
    var hold=false
    key(r,"Best frame","best"){if(best!=null){hold=true;before.setImageBitmap(best?.original);after.setImageBitmap(best?.processed);rating.text="Best sample   /   "+best?.score+" out of 100"}}
    key(r,"Live","live"){hold=false}
    key(r,"Reset","resetBest"){best=null;hold=false}
    val intelligence=card("02   Scene and subjects",1)
    val detect=line(intelligence,"Analysing locally…")
    val scope=Rgb26(a)
    scope.tag="hub26_rgb"
    intelligence.addView(scope,-1,dp(64))
    line(intelligence,"RGB distribution    /    Horizon",12,skin.accent)
    intelligence.addView(Horizon26(a,skin.accent),-1,dp(64))
    val control=card("03   Manual controls",1)
    val dials=row(control)
    var detail=55
    fun knob(name:String,limit:Int,value:Int,format:(Int)->String,commit:(Int)->Boolean){
        if(limit<=0)return
        val dial=PictureDial23(a,name,limit,value.coerceIn(0,limit),skin.accent,format,true,{},commit)
        dial.tag="hub26_dial"+name
        dials.addView(dial,LinearLayout.LayoutParams(0,dp(122),1f))
    }
    val camera=lens?.invoke()
    camera?.cameraInfo?.zoomState?.value?.let{z->
        fun ratio(n:Int)=z.minZoomRatio*(z.maxZoomRatio/z.minZoomRatio).pow(n/100f)
        if(z.maxZoomRatio>z.minZoomRatio){
            val initial=(100*ln(z.zoomRatio/z.minZoomRatio)/ln(z.maxZoomRatio/z.minZoomRatio)).roundToInt()
            knob("Zoom",100,initial,{String.format(Locale.US,"%.1f×",ratio(it))}){camera.cameraControl.setZoomRatio(ratio(it));true}
        }
    }
    val engine=a.exposureEngine()
    val ev=engine?.limits?.ev
    if(engine!=null && ev!=null)knob("EV",ev.upper-ev.lower,engine.ev-ev.lower,{(it+ev.lower).toString()}){
        engine.setEv(it+ev.lower);true
    }
    knob("Detail",100,detail,{"$it%"}){detail=it;true}
    line(control,"Zoom and EV use available camera controls. Detail changes the comparison preview only.",12)
    val file=card("04   Recording estimate",0)
    var assumed=16
    var mins=5
    val size=line(file)
    val durations=row(file)
    for(m in listOf(1,5,15,60))key(durations,"$m min","mins"+m){mins=m}
    if((feed?.targetBits ?:0)<=0){
        key(row(file),"Change assumed bitrate","bitrate"){
            val options=listOf(8,12,16,24,32,45,60,80)
            assumed=options[(options.indexOf(assumed)+1)%options.size]
        }
    }
    val token=epoch
    val faces=FaceDetection.getClient(FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build())
    val labels=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
    val objects=ObjectDetection.getClient(ObjectDetectorOptions.Builder().setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE).enableMultipleObjects().build())
    end{faces.close();labels.close();objects.close();before.setImageDrawable(null);after.setImageDrawable(null);best=null}
    var processing=false
    var lastAI=0L
    var pending=0
    fun valid()=active && token==epoch
    every{
        val rate=feed?.targetBits?.takeIf{it>0}?.div(1e6) ?:feed?.mbps()
        val mbps=rate ?:assumed.toDouble()
        size.text=(if(rate==null)"Assumed   ·   " else "")+String.format(Locale.US,"%d min   ·   %.1f Mbps   ≈   %.0f MB",mins,mbps,mbps*mins*60/8)
    }
    val sampleLoop=object:Runnable{
        override fun run(){
            if(!valid())return
            before.postDelayed(this,if(devices.last.heat?.let{it>=2}==true)1300 else 340)
            if(processing || hold || !before.hasWindowFocus() || !IslandAlerts.unlocked(a))return
            processing=true
            sample26(surface){frame->
                if(!valid())return@sample26
                if(frame==null){processing=false;rating.text="Waiting for a live frame";return@sample26}
                val amount=detail
                devices.worker.execute{
                    val shot=Frame26.assess(frame,amount)
                    a.runOnUiThread{
                        processing=false
                        if(!valid() || hold)return@runOnUiThread
                        before.setImageBitmap(frame);after.setImageBitmap(shot.processed)
                        scope.bins=shot.bins;scope.invalidate()
                        if(shot.score>(best?.score ?: -1))best=shot
                        rating.text="Frame score   "+shot.score+"/100    ·    "+shot.advice
                        bestLine.text="Best sample   "+best?.score+"/100    ·    Detail and exposure estimate"
                        val now=SystemClock.uptimeMillis()
                        if(now-lastAI>=2400 && pending==0 && on("detect")){
                            pending=3;lastAI=now
                            val image=InputImage.fromBitmap(frame,0)
                            var face="—";var count="—";var scene="Unclassified"
                            fun update(){
                                pending--
                                if(valid())detect.text="Faces  "+face+"    /    Objects  "+count+"\n"+scene
                            }
                            faces.process(image).addOnCompleteListener{if(it.isSuccessful)face=it.result.size.toString();update()}
                            objects.process(image).addOnCompleteListener{if(it.isSuccessful)count=it.result.size.toString();update()}
                            labels.process(image).addOnCompleteListener{
                                if(it.isSuccessful)scene=it.result.take(3).joinToString("   ·   "){l->l.text+" "+(l.confidence*100).roundToInt()+"%"}.ifBlank{"Unclassified"}
                                update()
                            }
                        }else if(!on("detect"))detect.text="Recognition off"
                    }
                }
            }
        }
    }
    before.post(sampleLoop)
    end{before.removeCallbacks(sampleLoop)}
}
