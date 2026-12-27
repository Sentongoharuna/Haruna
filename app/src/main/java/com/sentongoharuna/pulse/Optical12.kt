package com.sentongoharuna.pulse

import android.graphics.*
import android.os.SystemClock
import kotlin.math.*

internal data class Zoom12(val min:Float,val max:Float,val z:Float,val lenses:List<Lens102.Lens>,val active:String?,val crop:Float?,val hz:Int,val logical:String)
internal data class Reading12(val light:Range12.Light?,val face:Point101?,val width:Float?,val z:Float,val time:Long,val wide:Bitmap?)

internal class Optical12(val v:Vision101){
    val a=v.a
    val prefs=a.duSharedPreferences("main.optical12",0)
    fun on(id:String)=prefs.getBoolean(id,false)
    var panel:Rail12?=null
    var holding=false;private set
    val needsFace get()=v.engine.coaching||holding||on("face")
    val enabled get()=v.field.wantsLight||v.engine.sampling||panel!=null||needsFace||on("protect")||on("wb")||on("tele")
    @Volatile var wantsWide=false
    var wide:Bitmap?=null;private set
    var wideZoom=1f;private set
    private var wideAt=0L
    private var read:Reading12?=null
    private var targetWidth=0f
    private var lastFace:Point101?=null
    private var lastFaceAt=0L
    private var lastStep=0L
    private var clip=0
    private var lastTrim=0L
    private var trims=0
    private var lastMeter:Point101?=null
    private var lastMeterAt=0L
    private var stable=0
    private var held=false
    private var shift=0
    private var base:Range12.Light?=null
    private var owner=""
    var status="";private set
    fun recentFace14()=read?.takeIf{v.active&&SystemClock.elapsedRealtime()-it.time<1200}?.face
    fun fresh()=read?.takeIf{v.active&&SystemClock.elapsedRealtime()-it.time<1700}?.light
    fun open(){
        if(panel!=null||!a.visible101())return
        panel=Rail12(this).also{it.show()}
    }
    fun pause(){
        panel?.close();wide=null;read=null;trims=0;clip=0;holding=false;retarget()
        held=false;stable=0;base=null;shift=0;owner=""
    }
    fun retarget(){targetWidth=0f;lastFace=null;lastMeter=null;lastFaceAt=0}
    fun toggleHold(){
        if(!v.active){status="Enable Analysis in Detail & focus first.";return}
        holding=!holding;retarget()
        status=if(holding)"Centre a face. Tap it to select. Manual zoom cancels." else "Subject size released."
    }
    fun manual(){if(holding){holding=false;retarget();status="Manual zoom"}}
    fun reset(){
        if(held)a.balance12(false)
        if(on("tele"))a.steady12(false)
        prefs.edit().clear().apply()
        held=false;stable=0;holding=false;retarget();clip=0;trims=0;wide=null;wantsWide=false
        status="Assist defaults restored. Camera overrides stay in Controls."
    }
    fun toggle(k:String){
        val next=!on(k)
        if(k=="wb"){
            val message=a.balance12(false)
            if(!message.startsWith("Auto ")){status=message;return}
            held=false;stable=0;shift=0;base=null
        }
        if(k=="face")retarget()
        if(k=="protect"){clip=0;trims=0}
        prefs.edit().putBoolean(k,next).apply()
        status=if(!v.active&&next)"Enable Analysis in Detail & focus." else ""
    }
    fun changeEv(steps:Int):Boolean{
        val d=a.mainEvDial()?:return false
        val next=(d.index+steps).coerceIn(d.indices)
        return next!=d.index&&d.set(next)
    }
    fun sample(r:Reading12){
        val l=r.light?:return
        if(!enabled||!a.visible101()||SystemClock.elapsedRealtime()-r.time>1550)return
        val z=a.range12()?:return
        if(owner!=z.logical){wide=null;owner=z.logical;retarget();clip=0;trims=0;read=null}
        val prior=read;read=r
        if(r.wide!=null&&wantsWide&&abs(z.z-r.z)<.04f){
            wide=r.wide;wideZoom=r.z;wideAt=r.time
        }
        if(r.time-wideAt>18000)wide=null
        if(on("tele")&&!a.studioRecording())a.steady12(true)
        val face=r.face
        if(face!=null&&r.width!=null&&r.width>.035f){
            val match=(lastFace?.distance(face)?:0f)<.19f
            if(holding&&targetWidth>0&&(r.time-lastFaceAt>2600||!match)){
                status="Size held still. Tap the subject again."
                return
            }
            if(holding&&r.time-lastStep>400){
                if(targetWidth==0f&&face.x in .25f.. .75f&&face.y in .23f.. .77f)targetWidth=r.width
                val to=Range12.hold(z.z,targetWidth,r.width,face.x,face.y).coerceIn(z.min,z.max)
                if(abs(to-z.z)>.01f)a.drive12(to)
                lastStep=r.time
                status=if(targetWidth>0)"Holding face size · keep subject centred" else "Centre your subject"
            }
            lastFace=face;lastFaceAt=r.time
            if(on("face")&&!a.studioRecording()&&r.time-lastMeterAt>2600 &&
                (lastMeter?.distance(face)?:1f)>.105f&&a.allowMeter12()){
                status=a.light12("face",face)
                lastMeter=face;lastMeterAt=r.time
            }
        }
        if(on("protect")&&!a.studioRecording()&&a.allowMeter12()){
            clip=if(l.bright>=3&&l.subject>70)clip+1 else 0
            if(clip>=3&&trims<2&&r.time-lastTrim>1800){
                if(changeEv(-1)){trims++;status="Highlight guard · lowered EV one step"}
                clip=0;lastTrim=r.time
            }
        }
        if(on("wb")&&!a.studioRecording()&&l.neutralCount>42&&!l.mixed){
            val ref=if(held)base else prior?.light
            val diff=if(ref==null)99 else abs(l.warmth-ref.warmth)+abs(l.tint-ref.tint)
            stable=if(diff<6)stable+1 else 0
            shift=if(diff>19)shift+1 else 0
            if(!held&&stable>=3){
                held=a.balance12(true).startsWith("White balance")
                base=l;stable=0;shift=0
            }else if(held&&shift>=3){
                a.balance12(false);held=false;shift=0;stable=0
            }
        }
        panel?.refresh()
    }
}
