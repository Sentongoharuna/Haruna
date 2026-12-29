package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import java.util.Locale
import kotlin.math.*

data class Pick27(val ms:Long, val x:Float, val y:Float, val aspect:Float, val mirror:Boolean, val fill:Boolean)
data class Plan27(
    val style:Int=0, val tint:Int=0xff5be9e1.toInt(), val opacity:Int=94, val size:Int=100,
    val sensitivity:Int=50, val pace:Int=100, val density:Int=2, val baseMs:Int=1200,
    val off:Set<String> = emptySet(), val picks:List<Pick27> = emptyList(), val requireTap:Boolean=false,
    val speaker:String="",val marks:List<Long> = emptyList(),val sweep45:Boolean=true,val grid45:Boolean=true,
    val thickness47:Int=100,val cues47:List<Cue47> = emptyList(),val draft50:String="",val speech51:Boolean=false
) {
    fun on(key:String)=key !in off
    companion object {
        val looks=listOf("Cinematic Intelligence","Biometric Precision","Scientific Analysis","Broadcast Professional","Minimal Intelligence","Full Intelligence")
        val features=listOf("Live preview","Burn into video","Auto bookmarks","Local report","Multi-person","Subject lock",
            "Face brackets","Landmarks","Leader lines","Crosshairs","Scan","Movement heat","Direction arrows",
            "History","Detail zoom","Event captions","Timestamps","Tracking status","Interview title","Shoulder line","Event priority","Change trace","Eye indicators","Show peaks")
        val colours=listOf("Island","Ice","Mint","Amber","White")
        val palette=listOf(0,0xff63d9ff.toInt(),0xff5af5bf.toInt(),0xffffc56c.toInt(),Color.WHITE)
    }
}
internal fun display27(value:Float?,unit:String="")=if(value==null || !value.isFinite()) "—" else String.format(Locale.US,"%.1f%s",value,unit)
internal fun clock27(ms:Long)=String.format(Locale.US,"%02d:%02d.%d",ms/60000,ms/1000%60,ms/100%10)

internal enum class Signal27(val title:String,val point:Int,val unit:String,val scale:Float,val threshold:Float) {
    EYE("Eye opening",159,"%",45f,11f), IRIS("Iris offset",468,"%",30f,10f),
    BLINK("Blinks",386,"/min",50f,1000f), BROW("Brow lift",105,"%",22f,2f),
    ASYM("Brow difference",334,"%",15f,2f), FOREHEAD("Forehead shift",10,"%",18f,3f),
    GAP("Lip opening",13,"%",16f,3f), LIP("Lip thickness",17,"%",20f,3f), MOUTH("Lip travel",61,"%",18f,4f),
    SPEECH("Mouth activity",291,"/s",6f,2f), CHIN("Chin travel",152,"%",22f,3.5f),
    SIDE("Chin sideways",152,"%",18f,4f), JAW("Jaw range",172,"%",22f,5f), CYCLE("Jaw cycles",397,"/s",6f,2f),
    YAW("Head yaw",1,"°",65f,10f), PITCH("Head pitch",6,"°",50f,8f), ROLL("Head roll",263,"°",40f,7f),
    SLOPE("Shoulder tilt",479,"°",30f,5f), LIFT("Shoulder lift",478,"%",15f,3f),
    NECK("Neck lean",480,"°",45f,8f), BODY("Body motion",480,"%/s",40f,12f),
    POSTURE("Torso lean",481,"°",40f,8f), VIS("Shoulders visible",479,"%",100f,1000f),
    EYE_A("Eye A",159,"%",45f,12f), EYE_B("Eye B",386,"%",45f,12f),
    SPAN("Lip width",291,"%",52f,4f),TIP("Lip tilt",61,"°",24f,6f),
    HEAD("Head speed",1,"°/s",120f,38f),CLOSE("Last blink",145," ms",480f,1000f),
    BROW_A("Brow A",105,"%",24f,1.3f),BROW_B("Brow B",334,"%",24f,1.3f),
    UP_A("Upper lid A",159,"%",12f,.8f),LOW_A("Lower lid A",145,"%",12f,.8f),
    UP_B("Upper lid B",386,"%",12f,.8f),LOW_B("Lower lid B",374,"%",12f,.8f),
    IRIS_A("Iris A",468,"%",40f,8f),IRIS_B("Iris B",473,"%",40f,8f),
    PUPIL_A("Pupil A est.",468,"%",40f,10f),PUPIL_B("Pupil B est.",473,"%",40f,10f),
    NOSE("Nose length",1,"%",42f,1.2f),NOSTRIL_A("Nasal wing A",98,"%",17f,1f),NOSTRIL_B("Nasal wing B",327,"%",17f,1f),
    CHEEK_A("Cheek A",50,"%",42f,1.6f),CHEEK_B("Cheek B",280,"%",42f,1.6f),
    UPPER("Upper lip",0,"%",10f,.85f),LOWER("Lower lip",17,"%",10f,.85f),
    CORNER_A("Lip corner A",61,"%",28f,1.7f),CORNER_B("Lip corner B",291,"%",28f,1.7f),
    COMPRESS("Lip ratio",13,"%",40f,3f),MIRROR("Lip imbalance",291,"%",14f,1.5f),
    JAW_A("Jaw A",172,"%",65f,2f),JAW_B("Jaw B",397,"%",65f,2f),
    PRESS("Lip press est.",13,"%",60f,12f), FLARE("Nasal span",2,"%",25f,1.2f),
    DRIFT("Scene drift",168,"%/s",30f,1000f), TRAVEL("Face speed",168,"%/s",50f,12f)
}
internal data class Note27(val ms:Long,val signal:Signal27,val from:Float,val to:Float) {
    val message get()=signal.title+"   "+display27(from,signal.unit)+"  →  "+display27(to,signal.unit)
}
internal data class Sample27(val ms:Long,val track:Int,val values:Map<Signal27,Float>)
internal data class Frame27(val ms:Long,val boxes:List<RectF>,val active:Int,val track:Int,
    val dots:List<PointF>,val values:Map<Signal27,Float>,val history:List<Sample27>,
    val heat:Map<Int,Float>,val delta:Map<Int,PointF>,val event:Note27?,val status:String,val detail:Bitmap?=null,
    val guests:List<Int> = emptyList(),val coverage:String="", val regions47:List<Region47> = emptyList(),val depth50:FloatArray?=null,val low50:Boolean=false,val lips116:List<Float?> = emptyList(),val eyes116:List<Float?> = emptyList(),val movement:Reading117?=null)

/** Single worker owns both Tasks instances. Coordinates are fractions of the upright source frame. */
internal class Motion27(private val context:Context):AutoCloseable {
    private fun model(name:String)=BaseOptions.builder().setModelAssetPath("interview-$name.task").build()
    private val detector=lazy { FaceLandmarker.createFromOptions(context.applicationContext,
        FaceLandmarker.FaceLandmarkerOptions.builder().setBaseOptions(model("face")).setNumFaces(4)
            .setMinFaceDetectionConfidence(.48f).setMinFacePresenceConfidence(.55f)
            .setOutputFacialTransformationMatrixes(true).build()) }
    private val skeleton=lazy { PoseLandmarker.createFromOptions(context.applicationContext,
        PoseLandmarker.PoseLandmarkerOptions.builder().setBaseOptions(model("pose")).setNumPoses(2)
            .setMinPoseDetectionConfidence(.46f).build()) }
    private val sensors117=InterviewSensors117(context.applicationContext)
    override fun close(){sensors117.close();background.close();if(detector.isInitialized())detector.value.close();if(skeleton.isInitialized())skeleton.value.close()}
    // Follow the secondary brackets spatially. No appearance vectors or names are retained.
    private val regions47=Regions47()
    private val background=Background51()
    private var guestId=0
    private var known=emptyList<Pair<Int,RectF>>()
    private var guestTime=-1L
    private var speed53=emptyMap<Int,PointF>()
    private var active53=-1
    private val recent=ArrayDeque<Pair<Long,Boolean>>()
    private fun follow(boxes:List<RectF>,ms:Long):List<Int>{
        if(boxes.isEmpty())return emptyList()
        val dt=ms-guestTime
        val old=if(dt in 1..600L)known else emptyList()
        val score=boxes.map{box->old.map{(id,b)->
            val v=speed53[id] ?: PointF()
            val horizon=min(dt,160L).toFloat()
            val dx=box.centerX()-b.centerX()-v.x*horizon
            val dy=box.centerY()-b.centerY()-v.y*horizon
            hypot(dx/max(.025f,b.width()),dy/max(.025f,b.height()))+
                abs(ln(max(.01f,box.width())/max(.01f,b.width())))*.60f
        }}
        // A candidate must win in both directions. Ambiguous crossings start new histories.
        val motion=mutableMapOf<Int,PointF>()
        known=boxes.mapIndexed{i,box->
            val m=score[i].indices.minByOrNull{score[i][it]}
            val maxDistance=if(dt>270L) 0.38f else 0.61f
            if(m!=null && maxDistance > score[i][m] &&
                score[i].indices.none{it!=m && score[i][it] < score[i][m]+.15f} &&
                boxes.indices.none{it!=i && score[it][m] < score[i][m]+.15f}){
                val (id,last)=old[m]
                val scale=1f/max(dt,16L)
                val v=PointF((box.centerX()-last.centerX())*scale,(box.centerY()-last.centerY())*scale)
                motion[id]=speed53[id]?.let{blend(it,v,.55f)} ?: v
                id to box
            }else (++guestId) to box
        }
        speed53=motion
        guestTime=ms
        return known.map{it.first}
    }
    private fun coverage(ms:Long,matched:Boolean):String{
        recent.addLast(ms to matched)
        while(recent.first().first<ms-2000)recent.removeFirst()
        return "Lock "+recent.count{it.second}+"/"+recent.size
    }
    private var previous:List<PointF>?=null
    private var lastBox:RectF?=null
    private var lastAt=-1L
    private var start=0L
    private var track=0
    private var pick:Pick27?=null
    private var lost=false
    private val baseline=mutableMapOf<Signal27,Float>()
    private val count=mutableMapOf<Signal27,Int>()
    private val history=ArrayDeque<Sample27>()
    private var event:Note27?=null
    private var resetAt=-1L
    private var mouthOpen=false
    private var jawLow=false
    private val openings=ArrayDeque<Long>()
    private val cycles=ArrayDeque<Long>()
    private var lastPose=-1L
    private var poseDots=listOf<PointF>()
    private var poseScore:Float?=null
    fun reset(){
        sensors117.clear();regions47.clear();background.reset()
        recent.clear();known=emptyList();guestTime=-1L;speed53=emptyMap();active53=-1
        previous=null;lastBox=null;lastAt=-1L;lost=false;pick=null
        baseline.clear();count.clear();history.clear();openings.clear();cycles.clear()
        event=null;mouthOpen=false;jawLow=false
        lastPose=-1L;poseDots=emptyList();poseScore=null;resetAt=-1L
    }
    private fun degrees(y:Float,x:Float)=Math.toDegrees(atan2(y,x).toDouble()).toFloat()
    private fun box(p:List<PointF>)=RectF(p.minOf{it.x},p.minOf{it.y},p.maxOf{it.x},p.maxOf{it.y})
    private fun point(x:Float,y:Float)=PointF(x.coerceIn(0f,1f),y.coerceIn(0f,1f))
    private fun blend(p:PointF,q:PointF,a:Float)=PointF(p.x+(q.x-p.x)*a,p.y+(q.y-p.y)*a)
    private fun distance(a:PointF,b:PointF,aspect:Float)=hypot(a.x-b.x,(a.y-b.y)/aspect)
    private fun empty(ms:Long,boxes:List<RectF>,title:String):Frame27 { background.reset();return Frame27(ms,boxes,-1,track,emptyList(),emptyMap(),emptyList(),emptyMap(),emptyMap(),null,title,guests=known.map{it.first},coverage=coverage(ms,false))}
    fun read(input:Bitmap,ms:Long,plan:Plan27,boardOnly:Boolean=false,lab:Options117?=null):Frame27 {
        if(ms<lastAt)reset()
        val aspect=input.width.toFloat()/input.height
        val next=plan.picks.lastOrNull{it.ms<=ms}
        if(next!=pick){reset();pick=next}
        // Normalised landmark geometry is mapped back to the original pixels. Exposure
        // assistance is used for detection only, never for the clean or magnified views.
        var grey=0
        for(i in 1..8)for(j in 1..6)grey+=Color.green(input.getPixel(input.width*i/9,input.height*j/7))
        val target=lastBox
        val brightness=if(target!=null)min(grey/48,exposure51(input,target.centerX(),target.centerY(),target.width()*.24f).roundToInt())else grey/48
        val lift=brightness<66 && plan.on("Low light assistance")
        val scale=min(1f,1280f/max(input.width,input.height))
        val analysis=if(lift || scale<1f){
            Bitmap.createBitmap((input.width*scale).roundToInt().coerceAtLeast(1),(input.height*scale).roundToInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888).also{b->
                val brush=Paint(Paint.FILTER_BITMAP_FLAG)
                if(lift){
                    val gain=(92f/max(30,brightness)).coerceIn(1.08f,2.1f)
                    brush.colorFilter=ColorMatrixColorFilter(floatArrayOf(gain,0f,0f,0f,7f,0f,gain,0f,0f,7f,0f,0f,gain,0f,7f,0f,0f,0f,1f,0f))
                }
                Canvas(b).drawBitmap(input,null,Rect(0,0,b.width,b.height),brush)
            }
        }else input.copy(Bitmap.Config.ARGB_8888,false)
        val frame=BitmapImageBuilder(analysis).build()
        try {
            // A second exposure pass is only used to find a real face when the first
            // pass returned no landmarks. A bright background can conceal a dark face.
            val initial=detector.value.detect(frame)
            val retry=initial.faceLandmarks().isEmpty() && plan.on("Low light assistance") &&
                plan.on("Exposure retry") && grey/48<155
            val found=if(retry){
                val alt=Bitmap.createBitmap(analysis.width,analysis.height,Bitmap.Config.ARGB_8888)
                val g=if(lift)1f else 1.85f
                val brush=Paint(Paint.FILTER_BITMAP_FLAG).apply{
                    colorFilter=ColorMatrixColorFilter(floatArrayOf(g,0f,0f,0f,12f,0f,g,0f,0f,12f,0f,0f,g,0f,12f,0f,0f,0f,1f,0f))
                }
                Canvas(alt).drawBitmap(input,null,Rect(0,0,alt.width,alt.height),brush)
                val other=BitmapImageBuilder(alt).build()
                try{detector.value.detect(other)}finally{other.close()}
            }else initial
            val faces=found.faceLandmarks().map{f->f.map{point(it.x(),it.y())}}
            val boxes=faces.map(::box)
            val ids=follow(boxes,ms)
            if(next==null && plan.requireTap)return empty(ms,boxes,"Tap a face to measure")
            val locked=plan.requireTap || next!=null || (!plan.on("Automatic reacquisition") && plan.on("Subject lock"))
            val old=lastBox
            if(old!=null && ms-lastAt>850L){
                if(locked)lost=true else {reset();known=boxes.mapIndexed{i,b->ids[i] to b};guestTime=ms}
            }
            if(lost)return empty(ms,boxes,"Lock lost  /  Tap to reacquire")
            if(faces.isEmpty()){
                val blank=empty(ms,boxes,"Waiting for a face")
                if(lab==null || !lab.hands || lab.reduced)return blank
                val handOnly=runCatching{sensors117.sample(frame,ms,lab,-1,plan.baseMs.toLong(),emptyList(),aspect)}.getOrNull()
                return blank.copy(movement=handOnly)
            }
            val active=when {
                lastBox!=null -> {
                    val anchor=requireNotNull(lastBox)
                    val ranked=boxes.indices.map{i->
                        val b=boxes[i]
                        val d=hypot((b.centerX()-anchor.centerX())/anchor.width().coerceAtLeast(.04f),
                            (b.centerY()-anchor.centerY())/anchor.height().coerceAtLeast(.04f))
                        i to d+abs(ln((b.width()/anchor.width().coerceAtLeast(.01f)).coerceAtLeast(.01f)))*.48f
                    }.sortedBy{it.second}
                    if(ranked.first().second>.67f || (ranked.size>1 && ranked[1].second-ranked[0].second<.20f)){
                        if(locked)return empty(ms,boxes,"Uncertain match  /  tracking paused")
                        reset();known=boxes.mapIndexed{i,b->ids[i] to b};guestTime=ms;boxes.indices.maxBy{boxes[it].width()}
                    }else ranked.first().first
                }
                next!=null -> {
                    val u=next.aspect/aspect
                    val fx=if(next.fill)min(1f,u) else max(1f,u)
                    val fy=if(next.fill)min(1f,1f/u) else max(1f,1f/u)
                    val x=.5f+(next.x-.5f)*fx*(if(next.mirror)-1 else 1)
                    val y=.5f+(next.y-.5f)*fy
                    val hit=boxes.indices.filter{boxes[it].contains(x,y)}
                    if(hit.size!=1)return empty(ms,boxes,"Select a visible face")
                    hit.first()
                }
                else -> boxes.indices.maxBy{boxes[it].width()*boxes[it].height()}
            }
            val face=faces[active]
            if(lastBox!=null && active53!=ids[active]){
                if(locked)return empty(ms,boxes,"Continuity uncertain / reselect guest")
                reset();known=boxes.mapIndexed{i,b->ids[i] to b};guestTime=ms
            }
            if(face.size<478 || boxes[active].width()*input.width < 46f)return empty(ms,boxes,"Move closer")
            if(lastBox==null){start=ms;track++}
            active53=ids[active]
            if(ms-lastAt>330L){
                lastPose=-1L;poseDots=emptyList();poseScore=null
                mouthOpen=false;jawLow=false;event=null;openings.clear();cycles.clear()
            }
            val dt=(ms-lastAt).coerceAtLeast(1L)
            val oldDots=previous?.takeIf{dt<=330}
            val jump=if(oldDots==null)0f else listOf(13,14,159,145,386,374,61,291).maxOf{j->
                distance(face[j],oldDots[j],aspect)/boxes[active].width().coerceAtLeast(.03f)}
            val smooth=if(oldDots==null)1f else max((1f-exp(-dt/(100f-plan.sensitivity*.72f))).coerceIn(.35f,.98f),
                if(plan.on("Rapid movement"))(jump*14f).coerceIn(.0f,.98f) else 0f)
            val points=face.mapIndexed{i,v->if(oldDots==null)v else blend(oldDots[i],v,smooth)}.toMutableList()
            lastBox=box(points)
            val v=linkedMapOf<Signal27,Float>()
            fun add(s:Signal27,x:Float){if(x.isFinite())v[s]=x}
            fun dist(i:Int,j:Int)=distance(points[i],points[j],aspect)
            val depth=found.faceLandmarks()[active].map{it.z()}.toFloatArray()
            val axes=if(plan.on("Head relative readings"))Axes51.make(points,depth,aspect)else null
            val shift=if(plan.on("Scene stabilisation"))background.sample(input,ms,boxes)else null
            if(shift!=null && oldDots!=null){
                add(Signal27.DRIFT,100000f*hypot(shift.x,shift.y/aspect)/dt)
                add(Signal27.TRAVEL,100000f*hypot(points[168].x-oldDots[168].x-shift.x,
                    (points[168].y-oldDots[168].y-shift.y)/aspect)/dt)
            }
            val width=dist(234,454).coerceAtLeast(.035f)
            fun units(i:Int,j:Int)=axes?.distance(i,j) ?: (100f*dist(i,j)/width)
            fun first(s:Signal27,x:Float):Float {
                if(ms-start<=plan.baseMs || s !in baseline){
                    val n=(count[s]?:0)+1
                    count[s]=n;baseline[s]=(baseline[s]?:0f)*(n-1f)/n+x/n
                }
                return baseline.getValue(s)
            }
            val eyeA=100*dist(159,145)/dist(33,133).coerceAtLeast(.005f)
            val eyeB=100*dist(386,374)/dist(362,263).coerceAtLeast(.005f)
            val eye=(eyeA+eyeB)*.5f
            add(Signal27.EYE_A,eyeA);add(Signal27.EYE_B,eyeB)
            add(Signal27.SPAN,units(61,291))
            add(Signal27.TIP,degrees((points[291].y-points[61].y)/aspect,abs(points[291].x-points[61].x)))
            add(Signal27.EYE,eye)
            if(eye>15){
                fun iris(i:Int,l:Int,r:Int):Float {
                    val a=points[l];val b=points[r];val c=points[i]
                    val x=b.x-a.x;val y=(b.y-a.y)/aspect
                    return 100*(((c.x-a.x)*x+(c.y-a.y)/aspect*y)/(x*x+y*y).coerceAtLeast(.00001f)-.5f)
                }
                val offset=(iris(468,33,133)+iris(473,362,263))/2
                if(abs(offset)<50)add(Signal27.IRIS,offset)
            }
            val l=units(105,159);val r=units(334,386)
            add(Signal27.BROW,(l+r)*.5f);add(Signal27.ASYM,abs(l-r))
            val forehead=units(10,9)
            add(Signal27.FOREHEAD,forehead-first(Signal27.FOREHEAD,forehead))
            val gap=units(13,14)
            add(Signal27.GAP,gap);add(Signal27.LIP,units(0,13)+units(14,17))
            val lip=units(61,1)
            add(Signal27.MOUTH,lip-first(Signal27.MOUTH,lip))
            val chin=axes?.y(152,1) ?: (points[152].y-points[1].y)*100/aspect/width
            val side=axes?.x(152,1) ?: (points[152].x-points[1].x)*100/width
            val travel=chin-first(Signal27.CHIN,chin)
            add(Signal27.CHIN,travel);add(Signal27.SIDE,side-first(Signal27.SIDE,side))
            val window=history.filter{ms-it.ms<=2000}.mapNotNull{it.values[Signal27.CHIN]}+travel
            if(window.size>2)add(Signal27.JAW,window.max()-window.min())
            if(gap>3.6f)mouthOpen=true
            if(gap<1.8f && mouthOpen){openings.addLast(ms);mouthOpen=false}
            if(travel>2.4f)jawLow=true
            if(travel<.8f && jawLow){cycles.addLast(ms);jawLow=false}
            for(q in listOf(openings,cycles))while(q.isNotEmpty() && ms-q.first()>2000L)q.removeFirst()
            if(ms-start>=2000){add(Signal27.SPEECH,openings.size/2f);add(Signal27.CYCLE,cycles.size/2f)}
            val matrix=found.facialTransformationMatrixes().orElse(emptyList()).getOrNull(active)
            if(matrix!=null && matrix.size==16){
                add(Signal27.YAW,degrees(-matrix[2],hypot(matrix[0],matrix[1])))
                add(Signal27.PITCH,degrees(matrix[6],matrix[10]))
                add(Signal27.ROLL,degrees(-matrix[1],matrix[0]))
                val prior=history.lastOrNull{ms-it.ms in 110L..360L}
                val yaw=prior?.values?.get(Signal27.YAW)
                val pitch=prior?.values?.get(Signal27.PITCH)
                if(prior!=null && yaw!=null && pitch!=null && Signal27.YAW in v && Signal27.PITCH in v)
                    add(Signal27.HEAD,1000f*hypot(
                        (v.getValue(Signal27.YAW)-yaw+540f)%360f-180f,
                        (v.getValue(Signal27.PITCH)-pitch+540f)%360f-180f)/(ms-prior.ms))
            }
            if(lastPose<0 || ms-lastPose>=145){
                poseDots=emptyList();poseScore=null;lastPose=ms
                val observations=skeleton.value.detect(frame).landmarks()
                if(lab!=null && !lab.reduced)sensors117.pose(ms,observations,ids,boxes)
                val pose=observations.filter{p->
                    p.size>24 && boxes[active].contains(p[0].x(),p[0].y()) &&
                        listOf(11,12).all{j->p[j].visibility().orElse(0f)>.55f && p[j].x() in 0f..1f && p[j].y() in 0f..1f}
                }.singleOrNull()
                if(pose!=null) {
                    poseScore=min(pose[11].visibility().orElse(0f),pose[12].visibility().orElse(0f))*100
                    val a=point(pose[12].x(),pose[12].y());val b=point(pose[11].x(),pose[11].y())
                    val mid=blend(a,b,.5f)
                    poseDots=listOf(a,b,mid)
                    if(listOf(23,24).all{pose[it].visibility().orElse(0f)>.6f && pose[it].y() in 0f..1f})
                        poseDots+=point((pose[23].x()+pose[24].x())/2,(pose[23].y()+pose[24].y())/2)
                    val prev=oldDots?.getOrNull(480)
                    if(prev!=null && dt<=320 && resetAt>=0 && ms>resetAt)
                        add(Signal27.BODY,100000f*distance(prev,mid,aspect)/(ms-resetAt))
                    resetAt=ms
                }
            }
            if(poseDots.isNotEmpty()){
                points.addAll(poseDots)
                val a=points[478];val b=points[479];val m=points[480]
                add(Signal27.SLOPE,degrees((b.y-a.y)/aspect,abs(b.x-a.x)))
                add(Signal27.LIFT,first(Signal27.LIFT,m.y*100)-m.y*100)
                add(Signal27.NECK,degrees(points[152].x-m.x,(m.y-points[152].y)/aspect))
                points.getOrNull(481)?.let{add(Signal27.POSTURE,degrees(m.x-it.x,(it.y-m.y)/aspect))}
                poseScore?.let{add(Signal27.VIS,it)}
            }
            val regions=mutableListOf<Region47>()
            val primary=regions47.read(input,ms,plan,ids[active],points,v.filterKeys{plan.on(it.name)},v[Signal27.YAW],axes)
            regions.add(primary)
            if(plan.on("Multi-person"))for(j in faces.indices){
                if(j==active || faces[j].size<478 || boxes[j].width()*input.width<46f)continue
                val mat=found.facialTransformationMatrixes().orElse(emptyList()).getOrNull(j)
                val yaw=if(mat!=null && mat.size==16)degrees(-mat[2],hypot(mat[0],mat[1])) else null
                regions.add(regions47.read(input,ms,plan,ids[j],faces[j],emptyMap(),yaw,if(plan.on("Head relative readings"))Axes51.make(faces[j],found.faceLandmarks()[j].map{it.z()}.toFloatArray(),aspect)else null))
            }
            val enabled=primary.values
            val candidate47=primary.peak()
            if(plan.on("Baseline events") && candidate47!=null && (primary.ratios[candidate47] ?:0f)>=1f &&
                ms-(event?.ms ?: -2000L)>1150){
                event=Note27(ms,candidate47,primary.reference.getValue(candidate47),enabled.getValue(candidate47))
            }
            val back=history.lastOrNull{ms-it.ms>=300}?.takeIf{ms-it.ms<620}
            if(!plan.on("Baseline events") && ms-start>=plan.baseMs && back!=null && ms-(event?.ms?:-2000L)>1250){
                val high=enabled.keys.maxByOrNull{s->abs(enabled.getValue(s)-(back.values[s]?:enabled.getValue(s)))/s.threshold}
                if(high!=null) {
                    val before=back.values[high]
                    val after=enabled.getValue(high)
                    if(before!=null && abs(after-before)>high.threshold*(1.45f-.009f*plan.sensitivity))event=Note27(ms,high,before,after)
                }
            }
            val heat=mutableMapOf<Int,Float>();val delta=mutableMapOf<Int,PointF>()
            if(oldDots!=null)for(i in (enabled.keys.map{it.point}+listOf(50,280,9,1,234,454)).distinct()){
                val q=oldDots.getOrNull(i)?:continue
                val p=points.getOrNull(i)?:continue
                val dx=p.x-q.x-(shift?.x ?:0f);val dy=p.y-q.y-(shift?.y ?:0f)
                heat[i]=(hypot(dx,dy/aspect)*2200f/dt/width).coerceIn(0f,1f)
                delta[i]=PointF(dx,dy)
            }
            history.addLast(Sample27(ms,track,enabled))
            while(ms-history.first().ms>5000L)history.removeFirst()
            previous=points;lastAt=ms
            val detail=if(!boardOnly && plan.on("Detail zoom") && plan.density>=2 && plan.style!=4){
                val center=points[13]
                val w=(width*input.width*.55f).roundToInt().coerceIn(8,input.width)
                val h=(w*.54f).toInt().coerceIn(4,input.height)
                Bitmap.createBitmap(input,(center.x*input.width-w/2).toInt().coerceIn(0,input.width-w),
                    (center.y*input.height-h/2).toInt().coerceIn(0,input.height-h),w,h)
            }else null
            // Reuse the detected faces and poses. A missing optional model must not stop capture.
            val movement=lab?.let{opts->runCatching{
                val matrices=found.facialTransformationMatrixes().orElse(emptyList())
                val raw=found.faceLandmarks().mapIndexed{i,landmarks->
                    val angles=matrices.getOrNull(i)?.takeIf{it.size==16}?.let{m->
                        Angles117(degrees(-m[2],hypot(m[0],m[1])),degrees(m[6],m[10]),degrees(-m[1],m[0]))
                    }
                    Face117(ids[i],landmarks.map{V117(it.x(),it.y(),it.z())},angles,boxes[i].width()*input.width,lift || retry)
                }
                sensors117.sample(frame,ms,opts,ids[active],plan.baseMs.toLong(),raw,aspect)
            }.getOrNull()}
            return Frame27(ms,boxes,active,track,points,enabled,history.toList(),heat,delta,
                event?.takeIf{ms-it.ms<1550},if(ms-start<plan.baseMs)"Calibrating" else if(locked)"Locked" else "Following",detail,ids,coverage(ms,true),regions,
                depth,lift || retry,faces.map{f->if(f.size>291)distance(f[13],f[14],aspect)/distance(f[61],f[291],aspect).coerceAtLeast(.01f) else null},
                faces.map{f->if(f.size>263)(f[33].y+f[263].y)*.5f else null},movement)
        }finally{frame.close()}
    }
}

