package com.sentongoharuna.pulse

import kotlin.math.*

/** Upright, normalised preview coordinates. The master never receives this transform. */
internal data class Subject116(val id:Int,val x:Float,val top:Float,val w:Float,val h:Float,val lips:Float?=null) {
    val eye get()=top+h*.41f
}
internal data class Crop116(val x:Float=0f,val y:Float=0f,val size:Float=1f) {
    fun towards(b:Crop116,k:Float)=Crop116(x+(b.x-x)*k,y+(b.y-y)*k,size+(b.size-size)*k)
}
internal data class Shot116(val name:String,val fill:Int,val margin:Int,val lead:Int=50)
internal object Presets116 {
    val shots=listOf(Shot116("Close",53,12),Shot116("Medium",33,13),Shot116("Wide",19,16),Shot116("Two",28,14))
    val profiles=listOf("Journalism","Documentary","Podcast","Studio","Outdoor")
    val displays=listOf("Clean","Broadcast","Scientific","Documentary","Night","Alien")
    val colours=listOf("Gold","Emerald","Crimson","Pink","Violet","Cyan","White","Blue")
    val inks=intArrayOf(0xffffb800.toInt(),0xff00c56c.toInt(),0xffed193f.toInt(),0xffff006d.toInt(),0xffa26aff.toInt(),0xff00e5ff.toInt(),-1,0xff198bff.toInt())
    fun budget(heat:Int,lag:Long,rolling:Boolean):Long=when{
        heat>=4 -> 740
        heat>=3 || lag>450 -> 465
        heat>=2 || lag>230 -> 240
        rolling -> 125
        else -> 85
    }
}
internal class Framing116 {
    var crop=Crop116()
        private set
    private var last=0L
    private var candidate=-1
    private var since=0L
    private var previous=emptyMap<Int,Float>()
    private var score=emptyMap<Int,Float>()
    private var focus=-1
    private var lostAt=0L
    private var anchor:Subject116?=null
    var speaker=-1
        private set
    // Only switch on sustained relative mouth motion coincident with measured mic activity.
    fun follow(now:Long,faces:List<Subject116>,selected:Int,shot:Shot116,voice:Boolean,auto:Boolean,recover:Boolean):Crop116 {
        val dt=(now-last).coerceIn(1,400)
        val initial=last==0L
        last=now
        val openings=faces.mapNotNull{f->f.lips?.let{f.id to it}}.toMap()
        score=openings.mapValues{(id,gap)->(score[id]?:0f)*.58f+abs(gap-(previous[id]?:gap))*.42f}
        previous=openings
        val ranked=score.entries.sortedByDescending{it.value}
        val pick=ranked.firstOrNull()?.takeIf{auto && voice && faces.size>1 && it.value>.009f && it.value>(ranked.getOrNull(1)?.value?:0f)*1.65f}?.key?:-1
        if(candidate!=pick){candidate=pick;since=now}
        if(pick>=0 && now-since>=700)speaker=pick
        if(!auto || faces.none{it.id==speaker} || pick<0 && now-since>1700)speaker=-1
        val active=faces.find{it.id==speaker}?:faces.find{it.id==selected}
        val target=if(active==null){
            if(lostAt==0L)lostAt=now
            if(now-lostAt<950 || !recover)return crop
            Crop116()
        }else{
            lostAt=0L
            if(active.id!=speaker){focus=active.id;anchor=active}
            val second=faces.filter{it.id!=active.id}.maxByOrNull{it.w*it.h}
            compose(if(shot.name=="Two" && second!=null) listOf(active,second) else listOf(active),shot)
        }
        crop=if(initial)target else crop.towards(target,1f-exp(-dt/360f))
        return crop
    }
    // A return is a framing cue only. Never assign a returning face another guest's analysis track.
    fun recovered(faces:List<Subject116>):Int {
        val ref=anchor?:return -1
        return faces.singleOrNull{it.id==focus || (abs(it.x-ref.x)<.16f && abs(it.eye-ref.eye)<.18f && it.h in ref.h*.6f..ref.h*1.55f)}?.id?:-1
    }
    companion object {
        fun compose(faces:List<Subject116>,s:Shot116):Crop116{
            if(faces.isEmpty())return Crop116()
            val l=faces.minOf{it.x-it.w/2};val r=faces.maxOf{it.x+it.w/2}
            val top=faces.minOf{it.top};val bottom=faces.maxOf{it.top+it.h}
            val size=maxOf((r-l)/.88f,(bottom-top)/.80f,faces.maxOf{it.h}*100/s.fill).coerceIn(.32f,1f)
            val x=((l+r)/2-size*s.lead/100).coerceIn(min(r-size,l),l)
            val y=(top-size*s.margin/100).coerceAtLeast(bottom-size)
            return Crop116(x.coerceIn(0f,1-size),y.coerceIn(0f,1-size),size)
        }
    }
}
