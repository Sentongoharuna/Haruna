package com.sentongoharuna.pulse

import android.content.SharedPreferences
import android.graphics.*
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import java.util.Locale
import kotlin.math.*

internal fun number117(n:Float?,unit:String="")=n?.takeIf{it.isFinite()}?.let{String.format(Locale.US,"%.1f",it)+unit}?:"—"

internal fun Reading117?.details117():String{
    val s=this?:return "Waiting for a reliable guest track. Keep the face and shoulders in view."
    val p=s.primary?:return "Tap the guest to select a track."
    fun pair(a:Float?,b:Float?)=number117(a)+"  /  "+number117(b)
    return buildString{
        appendLine("T${p.id}   ·   ${p.warning.ifEmpty{"Tracking"}}   ·   ${s.handStatus}")
        appendLine("Eye opening     "+pair(p.eyeA,p.eyeB)+" %")
        appendLine("Iris offset     "+pair(p.irisA,p.irisB)+" %")
        appendLine("Brow change     "+pair(p.browA,p.browB)+" %")
        appendLine("Lip gap / width     "+pair(p.lips,p.lipWidth)+" %")
        appendLine("Jaw down / across     "+pair(p.chin,p.side)+" %")
        appendLine("Movement imbalance     "+number117(p.symmetry,"%"))
        appendLine("Yaw / pitch / roll     "+listOf(p.angles?.yaw,p.angles?.pitch,p.angles?.roll).joinToString("   "){number117(it,"°")})
        appendLine("Observed blinks     "+p.count+"   ·   "+number117(p.rate,"/min"))
        appendLine("Last blink     "+(p.latest?.let{"~${it.duration} ms"}?:"—")+"    Interval   "+(p.latest?.interval?.let{"$it ms"}?:"—"))
        appendLine("Shoulder angle     "+number117(p.slope,"°")+"   Torso   "+number117(p.lean,"°"))
        appendLine("Apparent face size change     "+number117(p.size,"%"))
        for(hand in s.hands){
            appendLine("H${hand.key}   ·   "+(hand.owner?.let{"T$it"}?:"Unassigned")+"   ·   "+hand.sign)
            appendLine(hand.bends.joinToString("    "){number117(it,"°")})
        }
    }.trimEnd()
}

/** Preview only. Draw the camera-space readings directly, without modifying any video buffer. */
internal class MovementHud117(private val prefs:SharedPreferences) {
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    private val mono=Typeface.create("monospace",Typeface.BOLD)
    private val faceFont=Typeface.create("sans-serif-medium",0)
    private val ice=0xffe8f8ff.toInt()
    private val cyan=0xff00ddff.toInt()
    private val mint=0xff00ef9c.toInt()
    private val amber=0xffffb800.toInt()
    private val coral=0xffff4f55.toInt()
    private val muted=0xffaec4d3.toInt()
    private val deck=0xe3060d14.toInt()
    private val edges by lazy {FaceLandmarker.FACE_LANDMARKS_TESSELATION.map{it.start()*512+it.end()}.toIntArray()}
    private val lines by lazy {FloatArray(edges.size*4)}
    private fun on(key:String)=prefs.getBoolean("m117$key",true)
    private fun pen(tint:Int,stroke:Float=0f)=ink.apply{
        color=tint;style=if(stroke==0f)Paint.Style.FILL else Paint.Style.STROKE;strokeWidth=stroke;strokeCap=Paint.Cap.ROUND
    }
    private fun Canvas.label(s:String,x:Float,y:Float,sz:Float,space:Float,tint:Int,tech:Boolean=false){
        val p=pen(tint);p.typeface=if(tech)mono else faceFont;p.textSize=sz
        p.textSize*=min(1f,space/max(1f,p.measureText(s)))
        drawText(s,x,y,p)
    }
    private fun Canvas.panel(x:Float,y:Float,w:Float,h:Float){
        drawRoundRect(x,y,x+w,y+h,8f,8f,pen(deck))
        drawRoundRect(x,y,x+w,y+h,8f,8f,pen(0x75547c92,.7f))
    }
    private fun Canvas.mesh(dots:List<V117>,w:Float,h:Float,tilt:Boolean,weight:Float){
        if(dots.size<478)return
        var n=0
        for(edge in edges)for(i in 0..1){
            val q=dots[if(i==0)edge/512 else edge%512]
            lines[n++]=(if(tilt).79f*q.x+.61f*q.z else q.x)*w
            lines[n++]=q.y*h
        }
        drawLines(lines,0,n,pen(if(tilt)0x9900e5ff.toInt() else 0x5900deff,weight))
    }
    private fun Canvas.head(p:Measure117,w:Float,h:Float,x:Float,y:Float){
        panel(x,y,79f,91f)
        val minX=p.face.minOf{.79f*it.x+.61f*it.z};val maxX=p.face.maxOf{.79f*it.x+.61f*it.z}
        val minY=p.face.minOf{it.y};val maxY=p.face.maxOf{it.y}
        val scale=min(66f/max(.1f,(maxX-minX)*w),62f/max(.1f,(maxY-minY)*h))
        save();clipRect(x+3,y+3,x+76,y+71)
        translate(x+39.5f-(maxX+minX)*w*scale/2,y+37-(minY+maxY)*h*scale/2)
        mesh(p.face,w*scale,h*scale,true,.37f)
        restore()
        label("DEPTH  /  3D",x+8,y+83,9f,64f,cyan,true)
    }
    private fun Canvas.bone(a:V117?,b:V117?,w:Float,h:Float,col:Int,weight:Float){
        if(a?.valid!=true || b?.valid!=true)return
        drawLine(a.x*w,a.y*h,b.x*w,b.y*h,pen(0xaa031021.toInt(),weight+1.5f))
        drawLine(a.x*w,a.y*h,b.x*w,b.y*h,pen(col,weight))
        drawCircle(b.x*w,b.y*h,weight*1.42f,pen(ice))
    }
    private fun Canvas.hand(v:Finger117,w:Float,h:Float,weight:Float){
        val d=v.dots
        if(on("trails"))v.path.zipWithNext().forEach{(a,b)->bone(a,b,w,h,amber,.85f)}
        val col=if(v.owner==null)amber else mint
        for(i in listOf(1,5,9,13,17)){
            bone(d[0],d[i],w,h,col,weight)
            for(j in i until i+3)bone(d[j],d[j+1],w,h,col,weight)
            if(d[i+3].valid)drawCircle(d[i+3].x*w,d[i+3].y*h,3.5f,pen(col,1f))
        }
        val x=(d[0].x*w-26).coerceIn(0f,max(0f,w-84));val y=(d[0].y*h+7).coerceIn(0f,h-21)
        panel(x,y,83f,19f)
        label("H${v.key}  "+v.sign,x+6,y+13,10f,71f,col,true)
    }
    fun draw(c:Canvas,reading:Reading117?,status:String,density:Float){
        if(c.width<80 || c.height<80)return
        val scale=minOf(density,c.width/350f,c.height/470f)
        val w=c.width/scale;val h=c.height/scale;val wide=w>=610f
        val weight=prefs.getInt("m117stroke",13)/10f
        val p=reading?.primary
        val top=h*.153f
        val pad=w*.039f
        val right=w-pad
        val span=right-pad
        c.save();c.scale(scale,scale)
        with(c){
            if(reading!=null && p!=null){
                val reduced=reading.reduced
                for(person in reading.people){
                    val tint=if(person==p)cyan else amber
                    if(!reduced && on("heat")){
                        fun tintAt(q:V117?,region:Int){
                            val speed=person.heat[region]?:return
                            if(q==null || speed<.025f)return
                            val shade=if(speed>.72f)coral else if(speed>.24f)amber else mint
                            val ink=pen((shade and 0xffffff) or 0x24000000)
                            for(j in 1..3)drawCircle(q.x*w,q.y*h,j*(3f+4f*min(1f,speed)),ink)
                        }
                        for(i in listOf(33,263))tintAt(person.face[i],0)
                        tintAt(person.face[152],1)
                        tintAt(person.face[1],2)
                        for(i in 11..16)tintAt(person.body[i],if(i<=12)3 else 4)
                        for(hand in reading.hands)if(hand.owner==person.id)tintAt(hand.dots[0],5)
                    }
                    if(!reduced && on("mesh"))mesh(person.face,w,h,false,.37f*weight)
                    if(on("body")){
                        val q=person.body
                        for((a,b) in bones)bone(q[a],q[b],w,h,tint,weight)
                        val l=q[11];val r=q[12]
                        if(l!=null && r!=null)bone(q[0],l.mix(r,.5f),w,h,tint,weight)
                    }
                    if(on("features")){
                        for(loop in paths)for(i in 1 until loop.size)bone(person.face[loop[i-1]],person.face[loop[i]],w,h,tint,.62f*weight)
                        for(i in listOf(468,473)){
                            val eye=person.face[i];drawCircle(eye.x*w,eye.y*h,2.4f,pen(amber,1f))
                        }
                    }
                    val x=(person.face[10].x*w-18).coerceIn(pad,right-43)
                    val y=person.face[10].y*h-23
                    if(y>top+38){panel(x,y,41f,17f);label("T"+person.id,x+7,y+12,10f,28f,tint,true)}
                }

                if(!reduced && on("depth"))head(p,w,h,pad,top+45)
                if(on("stats")){
                    val x=right-96
                    panel(x,top+45,96f,91f)
                    val pairs=listOf("YAW" to p.angles?.yaw,"PITCH" to p.angles?.pitch,"ROLL" to p.angles?.roll,"SHLDR" to p.slope)
                    for((i,entry) in pairs.withIndex()){
                        val y=top+62+21*i
                        label(entry.first,x+7,y,10f,36f,muted,true)
                        label(number117(entry.second,"°"),x+47,y,12f,43f,if(i==3)amber else ice,true)
                    }
                    if(wide || h>660){
                        panel(x,top+142,96f,60f)
                        label("BLINKS   "+p.count,x+7,top+158,10f,80f,amber,true)
                        label(p.latest?.let{"~${it.duration} ms"}?:"No interval",x+7,top+179,14f,82f,ice)
                        label(number117(p.rate," / MIN"),x+7,top+194,10f,82f,muted,true)
                    }
                }
                if(on("heat")){
                    val rw=span/6
                    // Keep the instrument strip clear of tracked hands where space allows.
                    val y=if(reading.hands.any{hand->hand.dots.any{it.y in .63f..(.68f+40/h)}})h*.758f else h*.655f
                    panel(pad,y,span,40f)
                    for(i in 0..5){
                        val x=pad+i*rw+5;val v=p.heat[i]
                        label(regions[i],x,y+14,9f,rw-10,if(v!=null)ice else muted,true)
                        if(v==null){label("—",x,y+30,12f,rw-10,muted);continue}
                        val n=(sqrt(v.coerceIn(0f,2f)/2)*8).roundToInt()
                        for(j in 0..7){
                            val a=x+(rw-10)*j/8
                            val col=when{j>=n->0xff334859.toInt();j>=6->coral;j>=4->amber;else->mint}
                            drawRoundRect(a,y+21,a+(rw-10)/8-1.2f,y+32,1f,1f,pen(col))
                        }
                    }
                }
            }
            if(on("hands"))reading?.hands?.forEach{hand(it,w,h,weight)}
            panel(pad,top,span,38f)
            drawCircle(pad+12,top+12,2.7f,pen(if(p==null || p.warning.isNotBlank())amber else mint))
            label("MOTION   /   "+(p?.let{"T"+it.id+"    ·    "+reading.people.size+if(reading.people.size==1)" track" else " tracks"}?:"STANDBY"),pad+21,top+16,11f,span*.53f,cyan,true)
            val notice=when{
                p==null->status
                p.near==true->"Hand near face"
                p.warning.isNotBlank()->p.warning
                reading.reduced->"Recording priority"
                on("body") && p.slope==null->"Show both shoulders"
                else->"Face tracked"
            }
            label(notice,pad+10,top+31,11f,span*.53f,ice)
            label(reading?.handStatus?:"Check lighting",pad+span*.61f,top+16,11f,span*.37f,amber)
            val eye=p?.let{"Eyes  "+number117(it.eyeA)+" / "+number117(it.eyeB)+"%"}?:"Face in view required"
            label(eye,pad+span*.61f,top+31,10f,span*.37f,muted)
        }
        c.restore()
    }
    companion object{
        private val regions=listOf("EYES","JAW","HEAD","TORSO","ARMS","HANDS")
        private val bones=listOf(11 to 12,11 to 13,13 to 15,12 to 14,14 to 16,11 to 23,12 to 24,23 to 24)
        private val paths=listOf(intArrayOf(33,159,133,145,33),intArrayOf(362,386,263,374,362),intArrayOf(61,0,291,17,61),
            intArrayOf(70,105,107),intArrayOf(336,334,300),intArrayOf(234,172,150,152,379,397,454))
    }
}
