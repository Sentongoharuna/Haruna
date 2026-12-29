package com.sentongoharuna.pulse

import kotlin.math.*

/** Fractions of the upright image, with depth measured in image widths. */
internal data class V117(val x:Float,val y:Float,val z:Float=0f) {
    fun distance(b:V117,aspect:Float)=hypot(x-b.x,(y-b.y)/aspect)
    fun mix(b:V117,t:Float)=V117(x+(b.x-x)*t,y+(b.y-y)*t,z+(b.z-z)*t)
    val valid get()=x in 0f..1f && y in 0f..1f && z.isFinite()
}

internal data class Blink117(val end:Long,val duration:Long,val interval:Long?)
internal class BlinkClock117 {
    private var last=-1L
    private var open=0f
    private var closed=-1L
    private var ready=false
    private val events=ArrayDeque<Blink117>()
    var count=0
        private set
    private var observed=0L
    val rate get()=if(observed>=10000)count*60000f/observed else null
    val latest get()=events.lastOrNull()
    fun read(t:Long,left:Float,right:Float,reliable:Boolean):Blink117? {
        val delta=t-last
        if(!reliable || delta !in 1L..220L){
            ready=false;closed=-1;last=if(reliable)t else -1
            if(!reliable)return null
        }else if(last>=0)observed+=delta
        last=t
        val small=min(left,right)
        if(small>=14)open=max(open*.996f,small.coerceAtMost(42f))
        if(open<14)return null
        if(small>=open*.73f){
            ready=true
            val duration=t-closed
            val wasClosed=closed>=0
            closed=-1
            if(wasClosed && duration in 35L..480L){
                val event=Blink117(t,duration,latest?.let{t-it.end})
                events.addLast(event);count++
                if(events.size>2)events.removeFirst()
                return event
            }
        }else if(ready && max(left,right)<open*.52f){
            closed=t;ready=false
        }
        return null
    }
}
internal object Geometry117 {
    fun degrees(y:Float,x:Float)=Math.toDegrees(atan2(y,x).toDouble()).toFloat()
    // Pose can return confident joints on a small occluding hand. Require an upright,
    // face-scale shoulder pair before using the pose to assign wrists or compute posture.
    fun plausiblePose(face:Face117,points:Map<Int,V117>,aspect:Float):Boolean{
        val a=points[11]?:return false
        val b=points[12]?:return false
        val nose=face.dots[1]
        val width=face.dots[234].distance(face.dots[454],aspect)
        if(width<.01f || !a.valid || !b.valid || !nose.valid)return false
        val center=a.mix(b,.5f)
        return a.distance(b,aspect)/width in .85f..5f &&
            (center.y-nose.y)/aspect/width in .42f..3.5f &&
            abs(center.x-nose.x)<width*1.8f && abs(slope(a,b,aspect))<=55f
    }
    fun slope(a:V117,b:V117,aspect:Float):Float{
        val (l,r)=if(a.x<=b.x)a to b else b to a
        return degrees((r.y-l.y)/aspect,r.x-l.x)
    }
    fun bend(a:V117,b:V117,c:V117,aspect:Float):Float?{
        val u=a.distance(b,aspect);val v=b.distance(c,aspect)
        if(min(u,v)<.002f)return null
        val ratio=((a.x-b.x)*(c.x-b.x)+(a.y-b.y)*(c.y-b.y)/(aspect*aspect))/(u*v)
        return 180f-Math.toDegrees(acos(ratio.coerceIn(-1f,1f)).toDouble()).toFloat()
    }
    fun fingers(d:List<V117>,aspect:Float):List<Float?> = listOf(3,6,10,14,18).map{i->
        if(d.size<21 || (i-1..i+1).any{!d[it].valid})null else bend(d[i-1],d[i],d[i+1],aspect)
    }
    fun closest(anchor:V117,options:Map<Int,V117>,aspect:Float,limit:Float):Int?{
        val sorted=options.map{it.key to anchor.distance(it.value,aspect)}.sortedBy{it.second}
        val first=sorted.firstOrNull()?:return null
        if(first.second>limit || (sorted.getOrNull(1)?.second?:2f)-first.second<limit*.25f)return null
        return first.first
    }
}
internal data class Angles117(val yaw:Float,val pitch:Float,val roll:Float)
internal data class Face117(val id:Int,val dots:List<V117>,val angles:Angles117?,val widthPixels:Float,val light:Boolean)
internal data class Finger117(val key:Int,val owner:Int?,val dots:List<V117>,val bends:List<Float?>,val path:List<V117>) {
    val sign get()=when{
        bends.count{it!=null}<5->"Partial"
        bends.drop(1).all{it!!<32f}->"Open"
        bends.drop(1).all{it!!>55f}->"Curled"
        bends[1]!!<25f && bends.drop(2).all{it!!>55f}->"Index out"
        else->"Mixed"
    }
}
internal data class Measure117(
    val t:Long,val id:Int,val face:List<V117>,val angles:Angles117?,val body:Map<Int,V117>,
    val eyeA:Float,val eyeB:Float,val irisA:Float?,val irisB:Float?,val browA:Float,val browB:Float,
    val lips:Float,val lipWidth:Float,val chin:Float,val side:Float,val symmetry:Float,
    val slope:Float?,val lean:Float?,val size:Float,val near:Boolean?,val entry:Boolean,
    val blink:Blink117?,val latest:Blink117?,val count:Int,val rate:Float?,
    val heat:List<Float?>,val warning:String
)
internal data class Reading117(val people:List<Measure117>,val hands:List<Finger117>,val active:Int,
                              val reduced:Boolean,val handStatus:String){
    val primary get()=people.find{it.id==active}
}
internal data class Options117(val body:Boolean=true,val hands:Boolean=true,val multi:Boolean=true,val reduced:Boolean=false,val recording:Boolean=false)

internal class Track117 {
    private val blinks=BlinkClock117()
    private var stamp=-1L
    private var last=listOf<V117>()
    private var lastBody=mapOf<Int,V117>()
    private var baseline:FloatArray?=null
    private var first=0L
    private var n=0
    private var near=false
    private var closeHits=0
    private var previousHand=-1L
    private var palms=emptyMap<Int,V117>()
    private var lastPalmAt=-1L
    private val heat=arrayOfNulls<Float>(6)
    fun measure(t:Long,f:Face117,body:Map<Int,V117>,hands:List<Finger117>,aspect:Float,baseTime:Long):Measure117 {
        val dt=t-stamp
        val contiguous=stamp>=0 && dt in 1L..500L
        val raw=f.dots
        val span=raw[234].distance(raw[454],aspect).coerceAtLeast(.01f)
        val jump=if(contiguous)raw[1].distance(last[1],aspect)/span else 0f
        val stable=if(!contiguous)raw else raw.mapIndexed{i,p->
            // Filter landmark jitter while retaining the leading edge of rapid eyelid and lip motion.
            val v=last[i].distance(p,aspect)/span
            last[i].mix(p,max((1f-exp(-dt/104f)).coerceIn(.25f,.95f),(v*19).coerceAtMost(1f)))
        }
        fun dist(a:Int,b:Int)=stable[a].distance(stable[b],aspect)
        val width=max(.01f,dist(234,454))
        fun norm(a:Int,b:Int)=100*dist(a,b)/width
        fun opening(a:Int,b:Int,u:Int,v:Int)=100*dist(u,v)/max(.002f,dist(a,b))
        val ea=opening(33,133,159,145);val eb=opening(362,263,386,374)
        fun offset(a:Int,b:Int,i:Int,open:Float):Float?{
            if(open<12)return null
            val delta=stable[b].x-stable[a].x;val dy=(stable[b].y-stable[a].y)/aspect
            val denom=delta*delta+dy*dy
            if(denom<.00002f)return null
            return (100*((stable[i].x-stable[a].x)*delta+(stable[i].y-stable[a].y)*dy/aspect)/denom-50).takeIf{abs(it)<=52}
        }
        val warning=when{
            f.widthPixels<68->"Face too small"
            listOf(10,152,234,454,33,263).any{!raw[it].valid}->"Face clipped"
            f.light->"Low light"
            abs(f.angles?.yaw?:0f)>48->"Side angle"
            jump>.23f->"Fast motion"
            dt>220 && stamp>=0->"Sparse frames"
            else->""
        }
        val event=blinks.read(t,ea,eb,warning.isEmpty())
        val axis=stable[454].x-stable[234].x;val vertical=(stable[454].y-stable[234].y)/aspect
        val jawX=stable[152].x-stable[1].x;val jawY=(stable[152].y-stable[1].y)/aspect
        val browA=norm(105,33);val browB=norm(334,263)
        val v=floatArrayOf(width,100*(axis*jawY-vertical*jawX)/(width*width),
            100*(axis*jawX+vertical*jawY)/(width*width),browA,browB,norm(61,1),norm(291,1))
        if(baseline==null){baseline=v.copyOf();first=t}
        val base=requireNotNull(baseline)
        if(t-first<=baseTime && (warning.isBlank() || n==0)){
            n++;for(i in v.indices)base[i]+=(v[i]-base[i])/n
        }
        fun diff(i:Int)=v[i]-base[i]
        val shoulders=body[11]?.let{a->body[12]?.let{b->a to b}}
        val slope=shoulders?.let{Geometry117.slope(it.first,it.second,aspect)}
        val lean=shoulders?.let{pair->body[23]?.let{a->body[24]?.let{b->
            val chest=pair.first.mix(pair.second,.5f);val hip=a.mix(b,.5f)
            Geometry117.degrees(chest.x-hip.x,(hip.y-chest.y)/aspect)
        }}}
        val fingers=hands.filter{it.owner==f.id}
        val contact=fingers.flatMap{hand->listOf(4,8,12,16,20).map{hand.dots[it]}}.filter{it.valid}
        val closest=contact.minOfOrNull{it.distance(stable[1],aspect)/width}
        var entry=false
        if(t-previousHand>650){near=false;closeHits=0}
        if(closest!=null){
            previousHand=t
            if(closest<.62f)closeHits++ else closeHits=0
            if(!near && closeHits>=2){entry=true;near=true}
            if(closest>.82f)near=false
        }
        fun motion(indices:List<Int>):Float?{
            if(!contiguous)return null
            return indices.map{stable[it].distance(last[it],aspect)}.average().toFloat()/width*1000/dt
        }
        fun bodyMotion(indices:List<Int>):Float?{
            if(!contiguous)return null
            return indices.mapNotNull{i->body[i]?.let{p->lastBody[i]?.distance(p,aspect)}}.takeIf{it.isNotEmpty()}?.average()?.toFloat()?.times(1000f/dt/width)
        }
        // Same track only. A newly visible second wrist must never create a jump across the frame.
        val observed=fingers.associate{it.key to it.dots[0]}
        val palmMovement=if(t-lastPalmAt in 1..550)observed.mapNotNull{(key,point)->
            palms[key]?.distance(point,aspect)?.times(1000f/(t-lastPalmAt)/width)
        }.maxOrNull() else null
        if(observed.isNotEmpty()){palms=observed;lastPalmAt=t}
        val moves=listOf(motion(listOf(159,386,105,334)),motion(listOf(13,14,61,291,152)),motion(listOf(1,10)),
            bodyMotion(listOf(11,12)),bodyMotion(listOf(13,14,15,16)),palmMovement)
        moves.forEachIndexed{i,value->
            if(i!=5 || observed.isNotEmpty() || t-lastPalmAt>550)
                heat[i]=value?.let{(heat[i]?:it)*.58f+it*.42f}
        }
        last=stable;lastBody=body;stamp=t
        return Measure117(t,f.id,stable,f.angles,body,ea,eb,offset(33,133,468,ea),offset(362,263,473,eb),
            diff(3),diff(4),norm(13,14),norm(61,291),diff(1),diff(2),(abs(diff(3)-diff(4))+abs(diff(5)-diff(6)))/2,
            slope,lean,100*diff(0)/base[0],if(closest==null)null else near,entry,event,blinks.latest,blinks.count,blinks.rate,heat.toList(),warning)
    }
}
